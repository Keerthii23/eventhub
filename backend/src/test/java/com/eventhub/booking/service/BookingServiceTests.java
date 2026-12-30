package com.eventhub.booking.service;

import com.eventhub.booking.domain.Booking;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.BookingResponse;
import com.eventhub.booking.dto.CreateBookingRequest;
import com.eventhub.booking.exception.BookingNotFoundException;
import com.eventhub.booking.exception.BookingStateConflictException;
import com.eventhub.booking.exception.EventCapacityExceededException;
import com.eventhub.booking.repository.BookingRepository;
import com.eventhub.booking.repository.TicketRepository;
import com.eventhub.booking.service.impl.BookingServiceImpl;
import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.exception.EventStateConflictException;
import com.eventhub.event.repository.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingServiceTests {

    private BookingRepository bookingRepository;
    private EventRepository eventRepository;
    private TicketRepository ticketRepository;
    private BookingServiceImpl bookingService;
    private Event publishedEvent;

    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);
        eventRepository = mock(EventRepository.class);
        ticketRepository = mock(TicketRepository.class);
        bookingService = new BookingServiceImpl(bookingRepository, eventRepository, ticketRepository);

        LocalDateTime start = LocalDateTime.now().plusDays(5);
        publishedEvent = new Event("Developer Summit", "Tech talks", "Vijayawada",
                start, start.plusHours(4), 20);
        publishedEvent.setStatus(EventStatus.PUBLISHED);
        ReflectionTestUtils.setField(publishedEvent, "id", 7L);
    }

    @Test
    void createsBookingAndIssuesOneTicketForEachReservedSeat() {
        CreateBookingRequest request = new CreateBookingRequest(
                7L, "  Keerthi  ", " USER@EXAMPLE.COM ", 3);
        when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(publishedEvent));
        when(bookingRepository.sumQuantityByEventAndStatuses(
                7L, List.of(BookingStatus.CONFIRMED))).thenReturn(5L);
        when(bookingRepository.save(org.mockito.ArgumentMatchers.any(Booking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(ticketRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse response = bookingService.createBooking(request);

        assertThat(response.attendeeName()).isEqualTo("Keerthi");
        assertThat(response.attendeeEmail()).isEqualTo("user@example.com");
        assertThat(response.quantity()).isEqualTo(3);
        assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
        verify(eventRepository).findByIdForUpdate(7L);
        verify(ticketRepository).saveAll(org.mockito.ArgumentMatchers.argThat(tickets -> {
            List<Ticket> issued = StreamSupport.stream(tickets.spliterator(), false).toList();
            return issued.size() == 3
                    && issued.stream().map(Ticket::getTicketCode).distinct().count() == 3;
        }));
    }

    @Test
    void rejectsReservationThatExceedsRemainingCapacityWithoutIssuingTickets() {
        when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(publishedEvent));
        when(bookingRepository.sumQuantityByEventAndStatuses(
                7L, List.of(BookingStatus.CONFIRMED))).thenReturn(19L);

        assertThatThrownBy(() -> bookingService.createBooking(
                new CreateBookingRequest(7L, "Attendee", "attendee@example.com", 2)))
                .isInstanceOf(EventCapacityExceededException.class);
        verify(ticketRepository, never()).saveAll(anyList());
    }

    @Test
    void rejectsBookingForDraftEvent() {
        publishedEvent.setStatus(EventStatus.DRAFT);
        when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(publishedEvent));

        assertThatThrownBy(() -> bookingService.createBooking(
                new CreateBookingRequest(7L, "Attendee", "attendee@example.com", 1)))
                .isInstanceOf(EventStateConflictException.class);
        verify(ticketRepository, never()).saveAll(anyList());
    }

    @Test
    void cancelsConfirmedBookingAndVoidsEveryActiveTicket() {
        Booking booking = new Booking(publishedEvent, "Attendee", "attendee@example.com", 2);
        ReflectionTestUtils.setField(booking, "id", 44L);
        Ticket firstTicket = new Ticket(booking);
        Ticket secondTicket = new Ticket(booking);
        List<Ticket> tickets = List.of(firstTicket, secondTicket);

        when(bookingRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(booking));
        when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(publishedEvent));
        when(ticketRepository.findByBookingIdForUpdate(44L)).thenReturn(tickets);
        when(ticketRepository.findByBookingIdOrderByIssuedAtAsc(44L)).thenReturn(tickets);

        BookingResponse response = bookingService.cancelBooking(44L);

        assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(response.tickets()).hasSize(2)
                .allSatisfy(ticket -> assertThat(ticket.status()).isEqualTo(TicketStatus.VOID));
        verify(eventRepository).findByIdForUpdate(7L);
    }

    @Test
    void rejectsCancellationWhenAnyTicketHasAlreadyBeenUsed() {
        Booking booking = new Booking(publishedEvent, "Attendee", "attendee@example.com", 1);
        ReflectionTestUtils.setField(booking, "id", 45L);
        Ticket usedTicket = new Ticket(booking);
        usedTicket.markUsed();

        when(bookingRepository.findByIdForUpdate(45L)).thenReturn(Optional.of(booking));
        when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(publishedEvent));
        when(ticketRepository.findByBookingIdForUpdate(45L)).thenReturn(List.of(usedTicket));

        assertThatThrownBy(() -> bookingService.cancelBooking(45L))
                .isInstanceOf(BookingStateConflictException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void rejectsRepeatedBookingCancellation() {
        Booking booking = new Booking(publishedEvent, "Attendee", "attendee@example.com", 1);
        booking.cancel();
        when(bookingRepository.findByIdForUpdate(46L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(46L))
                .isInstanceOf(BookingStateConflictException.class);
    }

    @Test
    void reportsMissingBookingDuringCancellation() {
        when(bookingRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.cancelBooking(999L))
                .isInstanceOf(BookingNotFoundException.class);
    }
}
