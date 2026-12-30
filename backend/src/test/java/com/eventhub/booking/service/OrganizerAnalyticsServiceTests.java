package com.eventhub.booking.service;

import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.event.domain.EventStatus;
import com.eventhub.booking.repository.BookingRepository;
import com.eventhub.booking.repository.TicketRepository;
import com.eventhub.booking.service.impl.OrganizerAnalyticsServiceImpl;
import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.exception.EventNotFoundException;
import com.eventhub.event.repository.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrganizerAnalyticsServiceTests {

    private static final String ORGANIZER_EMAIL = "host@example.com";
    private EventRepository eventRepository;
    private BookingRepository bookingRepository;
    private TicketRepository ticketRepository;
    private OrganizerAnalyticsServiceImpl analyticsService;
    private Event event;

    @BeforeEach
    void setUp() {
        eventRepository = mock(EventRepository.class);
        bookingRepository = mock(BookingRepository.class);
        ticketRepository = mock(TicketRepository.class);
        analyticsService = new OrganizerAnalyticsServiceImpl(
                eventRepository, bookingRepository, ticketRepository);
        LocalDateTime start = LocalDateTime.now().plusDays(3);
        event = new Event("Community Summit", "Talks", "Vijayawada",
                start, start.plusHours(4), 100);
        event.setStatus(EventStatus.PUBLISHED);
        ReflectionTestUtils.setField(event, "id", 31L);
    }

    @Test
    void calculatesRegistrationCheckInAndRemainingCapacityForOwner() {
        when(eventRepository.findByIdAndOrganizerEmail(31L, ORGANIZER_EMAIL))
                .thenReturn(Optional.of(event));
        when(bookingRepository.countByEvent_IdAndStatus(31L, BookingStatus.CONFIRMED)).thenReturn(12L);
        when(bookingRepository.countByEvent_IdAndStatus(31L, BookingStatus.CANCELLED)).thenReturn(2L);
        when(bookingRepository.sumQuantityByEventAndStatuses(31L,
                java.util.List.of(BookingStatus.CONFIRMED))).thenReturn(30L);
        when(ticketRepository.countByBooking_Event_IdAndStatus(31L, TicketStatus.ACTIVE)).thenReturn(18L);
        when(ticketRepository.countByBooking_Event_IdAndStatus(31L, TicketStatus.USED)).thenReturn(12L);

        var result = analyticsService.getEventAnalytics(31L, ORGANIZER_EMAIL);

        assertThat(result.eventId()).isEqualTo(31L);
        assertThat(result.capacity()).isEqualTo(100);
        assertThat(result.confirmedBookings()).isEqualTo(12L);
        assertThat(result.cancelledBookings()).isEqualTo(2L);
        assertThat(result.registeredAttendees()).isEqualTo(30L);
        assertThat(result.activeTickets()).isEqualTo(18L);
        assertThat(result.checkedInTickets()).isEqualTo(12L);
        assertThat(result.remainingCapacity()).isEqualTo(70L);
        assertThat(result.checkInRatePercentage()).isEqualByComparingTo("40.00");
        assertThat(result.cancellationRatePercentage()).isEqualByComparingTo("14.29");
        verify(eventRepository).findByIdAndOrganizerEmail(31L, ORGANIZER_EMAIL);
    }

    @Test
    void aggregatesDashboardMetricsOnlyForTheAuthenticatedOrganizer() {
        when(eventRepository.countByOrganizerEmailAndStatus(ORGANIZER_EMAIL, EventStatus.DRAFT)).thenReturn(2L);
        when(eventRepository.countByOrganizerEmailAndStatus(ORGANIZER_EMAIL, EventStatus.PUBLISHED)).thenReturn(3L);
        when(eventRepository.countByOrganizerEmailAndStatus(ORGANIZER_EMAIL, EventStatus.CANCELLED)).thenReturn(1L);
        when(eventRepository.sumCapacityByOrganizerEmail(ORGANIZER_EMAIL)).thenReturn(500L);
        when(bookingRepository.countByOrganizerEmailAndStatus(ORGANIZER_EMAIL, BookingStatus.CONFIRMED)).thenReturn(40L);
        when(bookingRepository.countByOrganizerEmailAndStatus(ORGANIZER_EMAIL, BookingStatus.CANCELLED)).thenReturn(5L);
        when(bookingRepository.sumQuantityByOrganizerEmailAndStatus(ORGANIZER_EMAIL, BookingStatus.CONFIRMED)).thenReturn(120L);
        when(ticketRepository.countByOrganizerEmailAndStatus(ORGANIZER_EMAIL, TicketStatus.ACTIVE)).thenReturn(75L);
        when(ticketRepository.countByOrganizerEmailAndStatus(ORGANIZER_EMAIL, TicketStatus.USED)).thenReturn(45L);

        var result = analyticsService.getDashboardSummary(ORGANIZER_EMAIL);

        assertThat(result.totalEvents()).isEqualTo(6L);
        assertThat(result.draftEvents()).isEqualTo(2L);
        assertThat(result.publishedEvents()).isEqualTo(3L);
        assertThat(result.cancelledEvents()).isEqualTo(1L);
        assertThat(result.totalCapacity()).isEqualTo(500L);
        assertThat(result.confirmedBookings()).isEqualTo(40L);
        assertThat(result.cancelledBookings()).isEqualTo(5L);
        assertThat(result.registeredAttendees()).isEqualTo(120L);
        assertThat(result.activeTickets()).isEqualTo(75L);
        assertThat(result.checkedInTickets()).isEqualTo(45L);
        assertThat(result.remainingCapacity()).isEqualTo(380L);
        assertThat(result.capacityUtilizationPercentage()).isEqualByComparingTo("24.00");
        verify(eventRepository).sumCapacityByOrganizerEmail(ORGANIZER_EMAIL);
    }

    @Test
    void dashboardSummaryIsScopedToTheRequestedOrganizerEmail() {
        String otherOrganizer = "different-host@example.com";

        var result = analyticsService.getDashboardSummary(otherOrganizer);

        assertThat(result.totalEvents()).isZero();
        assertThat(result.totalCapacity()).isZero();
        assertThat(result.registeredAttendees()).isZero();
        assertThat(result.checkedInTickets()).isZero();
        verify(eventRepository).countByOrganizerEmailAndStatus(otherOrganizer, EventStatus.DRAFT);
        verify(bookingRepository).sumQuantityByOrganizerEmailAndStatus(
                otherOrganizer, BookingStatus.CONFIRMED);
    }

    @Test
    void hidesAnalyticsForEventsOwnedByAnotherOrganizer() {
        when(eventRepository.findByIdAndOrganizerEmail(31L, "other@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> analyticsService.getEventAnalytics(31L, "other@example.com"))
                .isInstanceOf(EventNotFoundException.class);
    }
    @Test
    void reportsZeroCapacityUtilizationWhenOrganizerHasNoEvents() {
        when(eventRepository.sumCapacityByOrganizerEmail(ORGANIZER_EMAIL)).thenReturn(0L);
        var result = analyticsService.getDashboardSummary(ORGANIZER_EMAIL);
        assertThat(result.capacityUtilizationPercentage()).isEqualByComparingTo("0.00");
    }

}