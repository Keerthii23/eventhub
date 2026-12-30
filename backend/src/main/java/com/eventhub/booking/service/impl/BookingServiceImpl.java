package com.eventhub.booking.service.impl;

import com.eventhub.account.domain.Account;
import com.eventhub.account.exception.AccountNotFoundException;
import com.eventhub.account.repository.AccountRepository;
import com.eventhub.booking.domain.Booking;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.BookingResponse;
import com.eventhub.booking.dto.AttendeeBookingExportRow;
import com.eventhub.booking.dto.CreateBookingRequest;
import com.eventhub.booking.dto.OrganizerAttendeeExportRow;
import com.eventhub.booking.dto.TicketResponse;
import com.eventhub.booking.exception.BookingNotFoundException;
import com.eventhub.booking.exception.BookingStateConflictException;
import com.eventhub.booking.exception.EventCapacityExceededException;
import com.eventhub.booking.repository.BookingRepository;
import com.eventhub.booking.repository.TicketRepository;
import com.eventhub.booking.service.BookingService;
import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.exception.EventNotFoundException;
import com.eventhub.event.exception.EventStateConflictException;
import com.eventhub.event.repository.EventRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.time.LocalDate;
import java.util.stream.IntStream;

/** Transactional booking operations with serialized capacity and account-ownership checks. */
@Service
@Transactional
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final TicketRepository ticketRepository;
    private final AccountRepository accountRepository;

    public BookingServiceImpl(
            BookingRepository bookingRepository,
            EventRepository eventRepository,
            TicketRepository ticketRepository,
            AccountRepository accountRepository) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
        this.ticketRepository = ticketRepository;
        this.accountRepository = accountRepository;
    }

    @Override
    public BookingResponse createBooking(CreateBookingRequest request, String authenticatedEmail) {
        Account attendee = accountRepository.findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new AccountNotFoundException(authenticatedEmail));

        Event event = eventRepository.findByIdForUpdate(request.eventId())
                .orElseThrow(() -> new EventNotFoundException(request.eventId()));

        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new EventStateConflictException("Bookings are available only for published events");
        }

        long reserved = bookingRepository.sumQuantityByEventAndStatuses(
                event.getId(), List.of(BookingStatus.CONFIRMED));
        long remaining = event.getCapacity() - reserved;
        if (request.quantity() > remaining) {
            throw new EventCapacityExceededException(event.getId(), Math.max(remaining, 0L));
        }

        Booking booking = new Booking(event, attendee, request.quantity());
        Booking savedBooking = bookingRepository.save(booking);

        List<Ticket> issuedTickets = IntStream.range(0, savedBooking.getQuantity())
                .mapToObj(index -> new Ticket(savedBooking))
                .toList();
        ticketRepository.saveAll(issuedTickets);

        return toResponse(savedBooking);
    }

    @Override
    @Transactional(readOnly = true)
    public com.eventhub.booking.dto.AttendeeBookingSummary getMyBookingSummary(String authenticatedEmail) {
        long confirmedBookings = bookingRepository.countByAttendeeEmailAndStatus(
                authenticatedEmail, BookingStatus.CONFIRMED);
        long cancelledBookings = bookingRepository.countByAttendeeEmailAndStatus(
                authenticatedEmail, BookingStatus.CANCELLED);
        long confirmedSeats = bookingRepository.sumQuantityByAttendeeEmailAndStatus(
                authenticatedEmail, BookingStatus.CONFIRMED);
        long cancelledSeats = bookingRepository.sumQuantityByAttendeeEmailAndStatus(
                authenticatedEmail, BookingStatus.CANCELLED);
        return new com.eventhub.booking.dto.AttendeeBookingSummary(
                confirmedBookings, cancelledBookings, confirmedSeats, cancelledSeats);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingResponse> getMyBookings(String authenticatedEmail, Pageable pageable) {
        return bookingRepository.findAllByAccountEmail(authenticatedEmail, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingResponse> getMyBookings(
            String authenticatedEmail, BookingStatus status, Pageable pageable) {
        return bookingRepository.findAttendeeBookingsByEmailAndStatus(
                authenticatedEmail, status, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingResponse> searchMyBookings(
            String authenticatedEmail, BookingStatus status, String search, Pageable pageable) {
        return searchMyBookings(authenticatedEmail, status, search, null, null, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingResponse> searchMyBookings(
            String authenticatedEmail, BookingStatus status, String search,
            LocalDate fromDate, LocalDate toDate, Pageable pageable) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("The start date must be on or before the end date.");
        }
        String normalizedSearch = StringUtils.hasText(search) ? search.trim() : null;
        return bookingRepository.searchAttendeeBookingsByDateRange(
                authenticatedEmail, status, normalizedSearch,
                fromDate == null ? null : fromDate.atStartOfDay(),
                toDate == null ? null : toDate.plusDays(1).atStartOfDay(), pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AttendeeBookingExportRow> exportMyBookings(String authenticatedEmail, Pageable pageable) {
        return bookingRepository.findAttendeeBookingExportRows(authenticatedEmail, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingResponse> getEventBookings(Long eventId, String organizerEmail, Pageable pageable) {
        return bookingRepository.findAllByEventIdAndOrganizerEmail(eventId, organizerEmail, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingResponse> getEventBookings(
            Long eventId, String organizerEmail, BookingStatus status, Pageable pageable) {
        return bookingRepository.findEventBookingsByOrganizerEmailAndStatus(
                eventId, organizerEmail, status, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingResponse> searchEventBookings(
            Long eventId, String organizerEmail, BookingStatus status,
            String search, Pageable pageable) {
        return searchEventBookings(eventId, organizerEmail, status, search, null, null, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingResponse> searchEventBookings(
            Long eventId, String organizerEmail, BookingStatus status, String search,
            LocalDate fromDate, LocalDate toDate, Pageable pageable) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("The start date must be on or before the end date.");
        }
        String normalizedSearch = StringUtils.hasText(search) ? search.trim() : null;
        return bookingRepository.searchEventBookingsByDateRange(eventId, organizerEmail, status,
                normalizedSearch, fromDate == null ? null : fromDate.atStartOfDay(),
                toDate == null ? null : toDate.plusDays(1).atStartOfDay(), pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrganizerAttendeeExportRow> exportEventAttendees(
            Long eventId, String organizerEmail, Pageable pageable) {
        return exportEventAttendees(eventId, organizerEmail, null, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrganizerAttendeeExportRow> exportEventAttendees(
            Long eventId, String organizerEmail, BookingStatus status, Pageable pageable) {
        return bookingRepository.findAttendeeExportRowsByEventIdAndOrganizerEmail(
                eventId, organizerEmail, status, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrganizerAttendeeExportRow> exportEventAttendees(
            Long eventId, String organizerEmail, BookingStatus status,
            LocalDate fromDate, LocalDate toDate, Pageable pageable) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("The start date must be on or before the end date.");
        }
        return bookingRepository.findAttendeeExportRowsByDateRange(eventId, organizerEmail, status,
                fromDate == null ? null : fromDate.atStartOfDay(),
                toDate == null ? null : toDate.plusDays(1).atStartOfDay(), pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long bookingId, String authenticatedEmail) {
        Booking booking = bookingRepository.findByIdAndAccountEmail(bookingId, authenticatedEmail)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));
        return toResponse(booking);
    }

    @Override
    public BookingResponse cancelBooking(Long bookingId, String authenticatedEmail) {
        Booking booking = bookingRepository.findByIdAndAccountEmailForUpdate(bookingId, authenticatedEmail)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BookingStateConflictException("Only confirmed bookings can be cancelled");
        }

        eventRepository.findByIdForUpdate(booking.getEvent().getId())
                .orElseThrow(() -> new EventNotFoundException(booking.getEvent().getId()));

        List<Ticket> tickets = ticketRepository.findByBookingIdForUpdate(bookingId);
        boolean hasNonActiveTicket = tickets.stream()
                .anyMatch(ticket -> ticket.getStatus() != TicketStatus.ACTIVE);
        if (hasNonActiveTicket) {
            throw new BookingStateConflictException(
                    "A booking cannot be cancelled after one of its tickets has been used or voided");
        }

        booking.cancel();
        tickets.forEach(Ticket::voidTicket);
        return toResponse(booking);
    }

    private BookingResponse toResponse(Booking booking) {
        List<TicketResponse> tickets = ticketRepository
                .findByBookingIdOrderByIssuedAtAsc(booking.getId())
                .stream()
                .map(ticket -> new TicketResponse(
                        ticket.getTicketCode(),
                        ticket.getStatus(),
                        ticket.getIssuedAt(),
                        ticket.getCheckedInAt()))
                .toList();

        return new BookingResponse(
                booking.getId(),
                booking.getBookingReference(),
                booking.getEvent().getId(),
                booking.getEvent().getTitle(),
                booking.getAttendeeName(),
                booking.getAttendeeEmail(),
                booking.getQuantity(),
                booking.getStatus(),
                booking.getBookedAt(),
                tickets);
    }
}
