package com.eventhub.event.service.impl;

import com.eventhub.account.domain.Account;
import com.eventhub.account.domain.AccountRole;
import com.eventhub.account.exception.AccountNotFoundException;
import com.eventhub.account.repository.AccountRepository;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.exception.EventCapacityExceededException;
import com.eventhub.booking.repository.BookingRepository;
import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.dto.CreateEventRequest;
import com.eventhub.event.dto.EventResponse;
import com.eventhub.event.dto.EventAvailabilityResponse;
import com.eventhub.event.dto.OrganizerEventCapacitySummary;
import com.eventhub.event.dto.UpdateEventRequest;
import com.eventhub.event.exception.EventNotFoundException;
import com.eventhub.event.exception.EventStateConflictException;
import com.eventhub.event.mapper.EventMapper;
import com.eventhub.event.repository.EventRepository;
import com.eventhub.event.service.EventService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Transactional event operations constrained to the authenticated organizer. */
@Service
@Transactional
public class EventServiceImpl implements EventService {
    private final EventRepository eventRepository;
    private final EventMapper eventMapper;
    private final AccountRepository accountRepository;
    private final BookingRepository bookingRepository;

    public EventServiceImpl(EventRepository eventRepository, EventMapper eventMapper,
                            AccountRepository accountRepository, BookingRepository bookingRepository) {
        this.eventRepository = eventRepository;
        this.eventMapper = eventMapper;
        this.accountRepository = accountRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    public EventResponse createEvent(CreateEventRequest request, String organizerEmail) {
        Account organizer = accountRepository.findByEmailIgnoreCase(organizerEmail)
                .filter(account -> account.getRole() == AccountRole.ORGANIZER)
                .orElseThrow(() -> new AccountNotFoundException(organizerEmail));
        Event event = new Event(organizer, request.title(), request.description(), request.venue(),
                request.startAt(), request.endAt(), request.capacity());
        return eventMapper.toResponse(eventRepository.save(event));
    }

    @Override
    public EventResponse updateEvent(Long eventId, UpdateEventRequest request, String organizerEmail) {
        Event event = findOwnedEventOrThrow(eventId, organizerEmail);
        long confirmedAttendees = bookingRepository.sumQuantityByEventAndStatuses(
                eventId, java.util.List.of(BookingStatus.CONFIRMED));
        if (request.capacity() < confirmedAttendees) {
            throw new EventCapacityExceededException(
                    "Event capacity cannot be reduced below the " + confirmedAttendees
                            + " attendees with confirmed bookings.");
        }
        eventMapper.updateEntity(event, request);
        return eventMapper.toResponse(eventRepository.save(event));
    }

    @Override
    @Transactional(readOnly = true)
    public EventAvailabilityResponse getEventAvailability(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));
        long confirmedSeats = bookingRepository.sumQuantityByEventAndStatuses(
                eventId, java.util.List.of(BookingStatus.CONFIRMED));
        long availableSeats = Math.max(0L, (long) event.getCapacity() - confirmedSeats);
        java.math.BigDecimal occupancy = java.math.BigDecimal.valueOf(confirmedSeats)
                .multiply(java.math.BigDecimal.valueOf(100))
                .divide(java.math.BigDecimal.valueOf(event.getCapacity()), 2,
                        java.math.RoundingMode.HALF_UP);
        return new EventAvailabilityResponse(
                event.getId(), event.getCapacity(), confirmedSeats, availableSeats,
                event.getStatus(), occupancy);
    }

    @Override
    @Transactional(readOnly = true)
    public EventResponse getEvent(Long eventId) {
        return eventMapper.toResponse(eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId)));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventResponse> getPublishedEvents(String search, Pageable pageable) {
        return getPublishedEvents(search, null, null, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventResponse> getPublishedEvents(
            String search, LocalDate fromDate, LocalDate toDate, Pageable pageable) {
        return getPublishedEvents(search, fromDate, toDate, null, null, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventResponse> getPublishedEvents(
            String search, LocalDate fromDate, LocalDate toDate,
            Integer minCapacity, Integer maxCapacity, Pageable pageable) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("The start date must be on or before the end date.");
        }
        if (minCapacity != null && minCapacity < 1 || maxCapacity != null && maxCapacity < 1) {
            throw new IllegalArgumentException("Capacity filters must be positive values.");
        }
        if (minCapacity != null && maxCapacity != null && minCapacity > maxCapacity) {
            throw new IllegalArgumentException("Minimum capacity cannot exceed maximum capacity.");
        }
        String normalizedSearch = StringUtils.hasText(search) ? search.trim() : null;
        Page<Event> events = eventRepository.searchPublishedEventsByDateRange(
                EventStatus.PUBLISHED,
                normalizedSearch,
                fromDate == null ? null : fromDate.atStartOfDay(),
                toDate == null ? null : toDate.plusDays(1).atStartOfDay(),
                minCapacity, maxCapacity, pageable);
        return events.map(eventMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventResponse> getUpcomingEvents(LocalDateTime referenceTime, Pageable pageable) {
        return eventRepository.findByStatusAndStartAtAfter(
                EventStatus.PUBLISHED, referenceTime, pageable).map(eventMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventResponse> getOrganizerEvents(String organizerEmail, Pageable pageable) {
        return eventRepository.findAllByOrganizerEmail(organizerEmail, pageable)
                .map(eventMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventResponse> searchOrganizerEvents(
            String organizerEmail, EventStatus status, String search, Pageable pageable) {
        return searchOrganizerEvents(organizerEmail, status, search, null, null, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventResponse> searchOrganizerEvents(
            String organizerEmail, EventStatus status, String search,
            LocalDate fromDate, LocalDate toDate, Pageable pageable) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("The start date must be on or before the end date.");
        }
        String normalizedSearch = StringUtils.hasText(search) ? search.trim() : null;
        return eventRepository.searchOrganizerEventsByDateRange(
                organizerEmail, status, normalizedSearch,
                fromDate == null ? null : fromDate.atStartOfDay(),
                toDate == null ? null : toDate.plusDays(1).atStartOfDay(), pageable)
                .map(eventMapper::toResponse);
    }

    @Override
    public EventResponse publishEvent(Long eventId, String organizerEmail) {
        Event event = findOwnedEventOrThrow(eventId, organizerEmail);
        event.publish();
        return eventMapper.toResponse(eventRepository.save(event));
    }

    @Override
    public EventResponse duplicateEvent(Long eventId, String organizerEmail) {
        return duplicateEvent(eventId, organizerEmail, null);
    }

    @Override
    public EventResponse duplicateEvent(Long eventId, String organizerEmail, String customTitle) {
        Event source = findOwnedEventOrThrow(eventId, organizerEmail);
        String copiedTitle = StringUtils.hasText(customTitle) ? customTitle.trim() : source.getTitle();
        String suffix = " (Copy)";
        if (!StringUtils.hasText(customTitle) && copiedTitle.length() + suffix.length() > 150) {
            copiedTitle = copiedTitle.substring(0, 150 - suffix.length());
        }
        if (!StringUtils.hasText(customTitle)) {
            copiedTitle += suffix;
        }
        Event copy = new Event(source.getOrganizer(), copiedTitle,
                source.getDescription(), source.getVenue(), source.getStartAt(),
                source.getEndAt(), source.getCapacity());
        return eventMapper.toResponse(eventRepository.save(copy));
    }

    @Override
    public EventResponse cancelEvent(Long eventId, String organizerEmail) {
        Event event = findOwnedEventOrThrow(eventId, organizerEmail);
        event.cancel();
        return eventMapper.toResponse(eventRepository.save(event));
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizerEventCapacitySummary getOrganizerEventCapacity(Long eventId, String organizerEmail) {
        Event event = eventRepository.findByIdAndOrganizerEmail(eventId, organizerEmail)
                .orElseThrow(() -> new EventNotFoundException(eventId));
        long confirmed = bookingRepository.sumQuantityByEventAndStatuses(
                eventId, java.util.List.of(BookingStatus.CONFIRMED));
        long remaining = Math.max(0L, event.getCapacity() - confirmed);
        java.math.BigDecimal utilization = java.math.BigDecimal.valueOf(confirmed)
                .multiply(java.math.BigDecimal.valueOf(100))
                .divide(java.math.BigDecimal.valueOf(event.getCapacity()), 2,
                        java.math.RoundingMode.HALF_UP);
        return new OrganizerEventCapacitySummary(
                event.getId(), event.getCapacity(), confirmed, remaining, utilization);
    }

    @Override
    public void deleteDraftEvent(Long eventId, String organizerEmail) {
        Event event = findOwnedEventOrThrow(eventId, organizerEmail);
        if (event.getStatus() != EventStatus.DRAFT) {
            throw new EventStateConflictException("Only draft events can be deleted");
        }
        if (bookingRepository.existsByEvent_Id(eventId)) {
            throw new EventStateConflictException("An event with bookings cannot be deleted");
        }
        eventRepository.delete(event);
    }

    private Event findOwnedEventOrThrow(Long eventId, String organizerEmail) {
        return eventRepository.findByIdAndOrganizerEmailForUpdate(eventId, organizerEmail)
                .orElseThrow(() -> new EventNotFoundException(eventId));
    }
}
