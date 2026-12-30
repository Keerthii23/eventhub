package com.eventhub.booking.service;

import com.eventhub.account.domain.Account;
import com.eventhub.account.repository.AccountRepository;
import com.eventhub.booking.domain.Booking;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.BookingResponse;
import com.eventhub.booking.dto.AttendeeBookingExportRow;
import com.eventhub.booking.dto.CreateBookingRequest;
import com.eventhub.booking.dto.OrganizerAttendeeExportRow;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingServiceTests {

    private static final String ATTENDEE_EMAIL = "attendee@example.com";

    private BookingRepository bookingRepository;
    private EventRepository eventRepository;
    private TicketRepository ticketRepository;
    private AccountRepository accountRepository;
    private BookingServiceImpl bookingService;
    private Event publishedEvent;
    private Account attendee;

    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);
        eventRepository = mock(EventRepository.class);
        ticketRepository = mock(TicketRepository.class);
        accountRepository = mock(AccountRepository.class);
        bookingService = new BookingServiceImpl(
                bookingRepository, eventRepository, ticketRepository, accountRepository);

        attendee = new Account("Event Attendee", ATTENDEE_EMAIL, "encoded-password");
        when(accountRepository.findByEmailIgnoreCase(ATTENDEE_EMAIL)).thenReturn(Optional.of(attendee));

        LocalDateTime start = LocalDateTime.now().plusDays(5);
        publishedEvent = new Event("Developer Summit", "Tech talks", "Vijayawada",
                start, start.plusHours(4), 20);
        publishedEvent.setStatus(EventStatus.PUBLISHED);
        ReflectionTestUtils.setField(publishedEvent, "id", 7L);
    }

    @Test
    void createsBookingForAuthenticatedAccountAndIssuesOneTicketPerSeat() {
        CreateBookingRequest request = new CreateBookingRequest(7L, 3);
        when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(publishedEvent));
        when(bookingRepository.sumQuantityByEventAndStatuses(
                7L, List.of(BookingStatus.CONFIRMED))).thenReturn(5L);
        when(bookingRepository.save(org.mockito.ArgumentMatchers.any(Booking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(ticketRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse response = bookingService.createBooking(request, ATTENDEE_EMAIL);

        assertThat(response.attendeeName()).isEqualTo("Event Attendee");
        assertThat(response.attendeeEmail()).isEqualTo(ATTENDEE_EMAIL);
        assertThat(response.quantity()).isEqualTo(3);
        assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
        verify(bookingRepository).save(org.mockito.ArgumentMatchers.argThat(
                booking -> booking.getAccount() == attendee));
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
                new CreateBookingRequest(7L, 2), ATTENDEE_EMAIL))
                .isInstanceOf(EventCapacityExceededException.class);
        verify(ticketRepository, never()).saveAll(anyList());
    }

    @Test
    void rejectsBookingForDraftEvent() {
        publishedEvent.setStatus(EventStatus.DRAFT);
        when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(publishedEvent));

        assertThatThrownBy(() -> bookingService.createBooking(
                new CreateBookingRequest(7L, 1), ATTENDEE_EMAIL))
                .isInstanceOf(EventStateConflictException.class);
        verify(ticketRepository, never()).saveAll(anyList());
    }

    @Test
    void returnsBookingOnlyToItsAuthenticatedOwner() {
        Booking booking = new Booking(publishedEvent, attendee, 1);
        ReflectionTestUtils.setField(booking, "id", 43L);
        when(bookingRepository.findByIdAndAccountEmail(43L, ATTENDEE_EMAIL))
                .thenReturn(Optional.of(booking));
        when(ticketRepository.findByBookingIdOrderByIssuedAtAsc(43L)).thenReturn(List.of());

        BookingResponse response = bookingService.getBooking(43L, ATTENDEE_EMAIL);

        assertThat(response.attendeeEmail()).isEqualTo(ATTENDEE_EMAIL);
        verify(bookingRepository).findByIdAndAccountEmail(43L, ATTENDEE_EMAIL);
    }

    @Test
    void hidesBookingWhenRequestedByAnotherAccount() {
        when(bookingRepository.findByIdAndAccountEmail(44L, "other@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.getBooking(44L, "other@example.com"))
                .isInstanceOf(BookingNotFoundException.class);
    }

    @Test
    void cancelsOnlyOwnersBookingAndVoidsEveryActiveTicket() {
        Booking booking = new Booking(publishedEvent, attendee, 2);
        ReflectionTestUtils.setField(booking, "id", 44L);
        Ticket firstTicket = new Ticket(booking);
        Ticket secondTicket = new Ticket(booking);
        List<Ticket> tickets = List.of(firstTicket, secondTicket);

        when(bookingRepository.findByIdAndAccountEmailForUpdate(44L, ATTENDEE_EMAIL))
                .thenReturn(Optional.of(booking));
        when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(publishedEvent));
        when(ticketRepository.findByBookingIdForUpdate(44L)).thenReturn(tickets);
        when(ticketRepository.findByBookingIdOrderByIssuedAtAsc(44L)).thenReturn(tickets);

        BookingResponse response = bookingService.cancelBooking(44L, ATTENDEE_EMAIL);

        assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(response.tickets()).hasSize(2)
                .allSatisfy(ticket -> assertThat(ticket.status()).isEqualTo(TicketStatus.VOID));
        verify(eventRepository).findByIdForUpdate(7L);
    }

    @Test
    void rejectsCancellationWhenAnyTicketHasAlreadyBeenUsed() {
        Booking booking = new Booking(publishedEvent, attendee, 1);
        ReflectionTestUtils.setField(booking, "id", 45L);
        Ticket usedTicket = new Ticket(booking);
        usedTicket.markUsed();

        when(bookingRepository.findByIdAndAccountEmailForUpdate(45L, ATTENDEE_EMAIL))
                .thenReturn(Optional.of(booking));
        when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(publishedEvent));
        when(ticketRepository.findByBookingIdForUpdate(45L)).thenReturn(List.of(usedTicket));

        assertThatThrownBy(() -> bookingService.cancelBooking(45L, ATTENDEE_EMAIL))
                .isInstanceOf(BookingStateConflictException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void rejectsRepeatedBookingCancellation() {
        Booking booking = new Booking(publishedEvent, attendee, 1);
        booking.cancel();
        when(bookingRepository.findByIdAndAccountEmailForUpdate(46L, ATTENDEE_EMAIL))
                .thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(46L, ATTENDEE_EMAIL))
                .isInstanceOf(BookingStateConflictException.class);
    }

    @Test
    void reportsMissingBookingDuringCancellationWithoutLeakingItsExistence() {
        when(bookingRepository.findByIdAndAccountEmailForUpdate(999L, "other@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.cancelBooking(999L, "other@example.com"))
                .isInstanceOf(BookingNotFoundException.class);
    }

    @Test
    void returnsPaginatedBookingHistoryForAuthenticatedAttendeeOnly() {
        Booking booking = new Booking(publishedEvent, attendee, 2);
        ReflectionTestUtils.setField(booking, "id", 47L);
        PageRequest pageable = PageRequest.of(0, 10);
        when(bookingRepository.findAllByAccountEmail(ATTENDEE_EMAIL, pageable))
                .thenReturn(new PageImpl<>(List.of(booking), pageable, 1));
        when(ticketRepository.findByBookingIdOrderByIssuedAtAsc(47L)).thenReturn(List.of());

        var response = bookingService.getMyBookings(ATTENDEE_EMAIL, pageable);

        assertThat(response.getContent()).hasSize(1);
        assertThat(response.getContent().getFirst().attendeeEmail()).isEqualTo(ATTENDEE_EMAIL);
        verify(bookingRepository).findAllByAccountEmail(ATTENDEE_EMAIL, pageable);
    }


    @Test
    void filtersBookingHistoryByStatusWithoutChangingAccountScope() {
        Booking booking = new Booking(publishedEvent, attendee, 1);
        ReflectionTestUtils.setField(booking, "id", 49L);
        PageRequest pageable = PageRequest.of(0, 10);
        when(bookingRepository.findAttendeeBookingsByEmailAndStatus(
                ATTENDEE_EMAIL, BookingStatus.CANCELLED, pageable))
                .thenReturn(new PageImpl<>(List.of(booking), pageable, 1));
        when(ticketRepository.findByBookingIdOrderByIssuedAtAsc(49L)).thenReturn(List.of());

        var result = bookingService.getMyBookings(ATTENDEE_EMAIL, BookingStatus.CANCELLED, pageable);

        assertThat(result.getContent()).hasSize(1);
        verify(bookingRepository).findAttendeeBookingsByEmailAndStatus(
                ATTENDEE_EMAIL, BookingStatus.CANCELLED, pageable);
    }

    @Test
    void searchesAttendeeBookingsByEventTitleOrReferenceAndKeepsStatusFilter() {
        Booking booking = new Booking(publishedEvent, attendee, 1);
        ReflectionTestUtils.setField(booking, "id", 50L);
        PageRequest pageable = PageRequest.of(0, 10);
        when(bookingRepository.searchAttendeeBookingsByDateRange(
                ATTENDEE_EMAIL, BookingStatus.CONFIRMED, "summit", null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(booking), pageable, 1));
        when(ticketRepository.findByBookingIdOrderByIssuedAtAsc(50L)).thenReturn(List.of());

        var result = bookingService.searchMyBookings(
                ATTENDEE_EMAIL, BookingStatus.CONFIRMED, "  summit  ", pageable);

        assertThat(result.getContent()).hasSize(1);
        verify(bookingRepository).searchAttendeeBookingsByDateRange(
                ATTENDEE_EMAIL, BookingStatus.CONFIRMED, "summit", null, null, pageable);
    }

    @Test
    void exportsOnlyTheAuthenticatedAttendeesBookingSummaryRows() {
        PageRequest pageable = PageRequest.of(0, 500);
        AttendeeBookingExportRow row = new AttendeeBookingExportRow(
                "booking-ref", "Developer Summit", 2, BookingStatus.CONFIRMED, LocalDateTime.now());
        when(bookingRepository.findAttendeeBookingExportRows(ATTENDEE_EMAIL, pageable))
                .thenReturn(new PageImpl<>(List.of(row), pageable, 1));

        var result = bookingService.exportMyBookings(ATTENDEE_EMAIL, pageable);

        assertThat(result.getContent()).containsExactly(row);
        verify(bookingRepository).findAttendeeBookingExportRows(ATTENDEE_EMAIL, pageable);
    }

    @Test
    void returnsAttendeeBookingsOnlyForTheOrganizerWhoOwnsTheEvent() {
        Booking booking = new Booking(publishedEvent, attendee, 1);
        ReflectionTestUtils.setField(booking, "id", 48L);
        PageRequest pageable = PageRequest.of(0, 20);
        when(bookingRepository.findAllByEventIdAndOrganizerEmail(7L, "host@example.com", pageable))
                .thenReturn(new PageImpl<>(List.of(booking), pageable, 1));
        when(ticketRepository.findByBookingIdOrderByIssuedAtAsc(48L)).thenReturn(List.of());

        var response = bookingService.getEventBookings(7L, "host@example.com", pageable);

        assertThat(response.getContent()).hasSize(1);
        assertThat(response.getContent().getFirst().attendeeEmail()).isEqualTo(ATTENDEE_EMAIL);
        verify(bookingRepository).findAllByEventIdAndOrganizerEmail(7L, "host@example.com", pageable);
    }

    @Test
    void exportsAttendeeRowsOnlyForTheOrganizerWhoOwnsTheEvent() {
        PageRequest pageable = PageRequest.of(0, 500);
        OrganizerAttendeeExportRow row = new OrganizerAttendeeExportRow(
                "booking-ref", "Event Attendee", ATTENDEE_EMAIL, 2,
                BookingStatus.CONFIRMED, LocalDateTime.now());
        when(bookingRepository.findAttendeeExportRowsByEventIdAndOrganizerEmail(
                7L, "host@example.com", null, pageable))
                .thenReturn(new PageImpl<>(List.of(row), pageable, 1));

        var response = bookingService.exportEventAttendees(7L, "host@example.com", pageable);

        assertThat(response.getContent()).containsExactly(row);
        verify(bookingRepository).findAttendeeExportRowsByEventIdAndOrganizerEmail(
                7L, "host@example.com", null, pageable);
    }

    @Test
    void returnsNoExportRowsWhenOrganizerDoesNotOwnTheEvent() {
        PageRequest pageable = PageRequest.of(0, 500);
        when(bookingRepository.findAttendeeExportRowsByEventIdAndOrganizerEmail(
                7L, "other-host@example.com", null, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        var response = bookingService.exportEventAttendees(7L, "other-host@example.com", null, pageable);

        assertThat(response.getContent()).isEmpty();
        verify(bookingRepository).findAttendeeExportRowsByEventIdAndOrganizerEmail(
                7L, "other-host@example.com", null, pageable);
    }

    @Test
    void returnsNoAttendeeBookingsForAnOrganizerWhoDoesNotOwnTheEvent() {
        PageRequest pageable = PageRequest.of(0, 20);
        when(bookingRepository.findAllByEventIdAndOrganizerEmail(7L, "other-host@example.com", pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        var response = bookingService.getEventBookings(7L, "other-host@example.com", pageable);

        assertThat(response.getContent()).isEmpty();
        verify(bookingRepository).findAllByEventIdAndOrganizerEmail(7L, "other-host@example.com", pageable);
    }


    @Test
    void filtersOrganizerBookingsByStatusWithoutDroppingEventOwnershipScope() {
        PageRequest pageable = PageRequest.of(0, 10);
        when(bookingRepository.findEventBookingsByOrganizerEmailAndStatus(
                72L, "host@example.com", BookingStatus.CANCELLED, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        var result = bookingService.getEventBookings(
                72L, "host@example.com", BookingStatus.CANCELLED, pageable);

        assertThat(result.getContent()).isEmpty();
        verify(bookingRepository).findEventBookingsByOrganizerEmailAndStatus(
                72L, "host@example.com", BookingStatus.CANCELLED, pageable);
    }

    @Test
    void rejectsInvalidAttendeeBookingDateRange() {
        assertThatThrownBy(() -> bookingService.searchMyBookings(
                ATTENDEE_EMAIL, BookingStatus.CONFIRMED, null,
                LocalDate.of(2027, 5, 2), LocalDate.of(2027, 5, 1),
                PageRequest.of(0, 10)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("on or before");
        verify(bookingRepository, never()).findAttendeeBookingsByDateRange(
                any(), any(), any(), any(), any());
    }
    @Test
    void summarizesOnlyTheAuthenticatedAttendeesBookingsAndSeats() {
        when(bookingRepository.countByAttendeeEmailAndStatus(ATTENDEE_EMAIL, BookingStatus.CONFIRMED))
                .thenReturn(3L);
        when(bookingRepository.countByAttendeeEmailAndStatus(ATTENDEE_EMAIL, BookingStatus.CANCELLED))
                .thenReturn(2L);
        when(bookingRepository.sumQuantityByAttendeeEmailAndStatus(ATTENDEE_EMAIL, BookingStatus.CONFIRMED))
                .thenReturn(7L);
        when(bookingRepository.sumQuantityByAttendeeEmailAndStatus(ATTENDEE_EMAIL, BookingStatus.CANCELLED))
                .thenReturn(4L);

        var summary = bookingService.getMyBookingSummary(ATTENDEE_EMAIL);

        assertThat(summary.confirmedBookings()).isEqualTo(3L);
        assertThat(summary.cancelledBookings()).isEqualTo(2L);
        assertThat(summary.totalBookings()).isEqualTo(5L);
        assertThat(summary.confirmedSeats()).isEqualTo(7L);
        assertThat(summary.cancelledSeats()).isEqualTo(4L);
        verify(bookingRepository).countByAttendeeEmailAndStatus(ATTENDEE_EMAIL, BookingStatus.CONFIRMED);
    }

}