package com.eventhub.booking.service;

import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.domain.TicketStatus;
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
        verify(eventRepository).findByIdAndOrganizerEmail(31L, ORGANIZER_EMAIL);
    }

    @Test
    void hidesAnalyticsForEventsOwnedByAnotherOrganizer() {
        when(eventRepository.findByIdAndOrganizerEmail(31L, "other@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> analyticsService.getEventAnalytics(31L, "other@example.com"))
                .isInstanceOf(EventNotFoundException.class);
    }
}
