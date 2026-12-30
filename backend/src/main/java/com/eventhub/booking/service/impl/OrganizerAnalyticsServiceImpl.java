package com.eventhub.booking.service.impl;

import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.OrganizerEventAnalytics;
import com.eventhub.booking.dto.OrganizerDashboardSummary;
import com.eventhub.booking.repository.BookingRepository;
import com.eventhub.booking.repository.TicketRepository;
import com.eventhub.booking.service.OrganizerAnalyticsService;
import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.exception.EventNotFoundException;
import com.eventhub.event.repository.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Computes event performance from persisted booking and ticket lifecycle data. */
@Service
@Transactional(readOnly = true)
public class OrganizerAnalyticsServiceImpl implements OrganizerAnalyticsService {

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;

    public OrganizerAnalyticsServiceImpl(
            EventRepository eventRepository,
            BookingRepository bookingRepository,
            TicketRepository ticketRepository) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
        this.ticketRepository = ticketRepository;
    }

    @Override
    public OrganizerDashboardSummary getDashboardSummary(String organizerEmail) {
        long drafts = eventRepository.countByOrganizerEmailAndStatus(organizerEmail, EventStatus.DRAFT);
        long published = eventRepository.countByOrganizerEmailAndStatus(organizerEmail, EventStatus.PUBLISHED);
        long cancelledEvents = eventRepository.countByOrganizerEmailAndStatus(organizerEmail, EventStatus.CANCELLED);
        long capacity = eventRepository.sumCapacityByOrganizerEmail(organizerEmail);
        long confirmedBookings = bookingRepository.countByOrganizerEmailAndStatus(
                organizerEmail, BookingStatus.CONFIRMED);
        long cancelledBookings = bookingRepository.countByOrganizerEmailAndStatus(
                organizerEmail, BookingStatus.CANCELLED);
        long registeredAttendees = bookingRepository.sumQuantityByOrganizerEmailAndStatus(
                organizerEmail, BookingStatus.CONFIRMED);
        long activeTickets = ticketRepository.countByOrganizerEmailAndStatus(
                organizerEmail, TicketStatus.ACTIVE);
        long checkedInTickets = ticketRepository.countByOrganizerEmailAndStatus(
                organizerEmail, TicketStatus.USED);
        long totalEvents = drafts + published + cancelledEvents;

        java.math.BigDecimal utilization = capacity == 0 ? java.math.BigDecimal.ZERO
                : java.math.BigDecimal.valueOf(registeredAttendees)
                    .multiply(java.math.BigDecimal.valueOf(100))
                    .divide(java.math.BigDecimal.valueOf(capacity), 2, java.math.RoundingMode.HALF_UP);
        return new OrganizerDashboardSummary(
                totalEvents, drafts, published, cancelledEvents, capacity,
                confirmedBookings, cancelledBookings, registeredAttendees,
                activeTickets, checkedInTickets, Math.max(0L, capacity - registeredAttendees), utilization);
    }

    @Override
    public OrganizerEventAnalytics getEventAnalytics(Long eventId, String organizerEmail) {
        Event event = eventRepository.findByIdAndOrganizerEmail(eventId, organizerEmail)
                .orElseThrow(() -> new EventNotFoundException(eventId));

        long confirmedBookings = bookingRepository.countByEvent_IdAndStatus(eventId, BookingStatus.CONFIRMED);
        long cancelledBookings = bookingRepository.countByEvent_IdAndStatus(eventId, BookingStatus.CANCELLED);
        long registeredAttendees = bookingRepository.sumQuantityByEventAndStatuses(
                eventId, List.of(BookingStatus.CONFIRMED));
        long activeTickets = ticketRepository.countByBooking_Event_IdAndStatus(eventId, TicketStatus.ACTIVE);
        long checkedInTickets = ticketRepository.countByBooking_Event_IdAndStatus(eventId, TicketStatus.USED);

        long totalTickets = activeTickets + checkedInTickets;
        java.math.BigDecimal checkInRate = totalTickets == 0 ? java.math.BigDecimal.ZERO
                : java.math.BigDecimal.valueOf(checkedInTickets)
                    .multiply(java.math.BigDecimal.valueOf(100))
                    .divide(java.math.BigDecimal.valueOf(totalTickets), 2, java.math.RoundingMode.HALF_UP);

        long totalBookings = confirmedBookings + cancelledBookings;
        java.math.BigDecimal cancellationRate = totalBookings == 0 ? java.math.BigDecimal.ZERO
                : java.math.BigDecimal.valueOf(cancelledBookings)
                    .multiply(java.math.BigDecimal.valueOf(100))
                    .divide(java.math.BigDecimal.valueOf(totalBookings), 2, java.math.RoundingMode.HALF_UP);

        return new OrganizerEventAnalytics(
                event.getId(),
                event.getTitle(),
                event.getStatus(),
                event.getCapacity(),
                confirmedBookings,
                cancelledBookings,
                registeredAttendees,
                activeTickets,
                checkedInTickets,
                Math.max(0L, event.getCapacity() - registeredAttendees),
                checkInRate,
                cancellationRate);
    }
}
