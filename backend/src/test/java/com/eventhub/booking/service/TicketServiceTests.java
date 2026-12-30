package com.eventhub.booking.service;

import com.eventhub.booking.domain.Booking;
import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.TicketResponse;
import com.eventhub.booking.dto.OrganizerTicketCheckInSummary;
import com.eventhub.booking.exception.TicketNotFoundException;
import com.eventhub.booking.exception.TicketStateConflictException;
import com.eventhub.booking.repository.TicketRepository;
import com.eventhub.booking.service.impl.TicketServiceImpl;
import com.eventhub.event.domain.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TicketServiceTests {

    private static final String ORGANIZER_EMAIL = "host@example.com";

    private TicketRepository ticketRepository;
    private TicketServiceImpl ticketService;
    private Ticket activeTicket;

    @BeforeEach
    void setUp() {
        ticketRepository = mock(TicketRepository.class);
        ticketService = new TicketServiceImpl(ticketRepository);
        LocalDateTime start = LocalDateTime.now().plusDays(3);
        Event event = new Event("Community Meetup", "Networking", "Vijayawada",
                start, start.plusHours(2), 30);
        Booking booking = new Booking(event, "Attendee", "attendee@example.com", 1);
        activeTicket = new Ticket(booking);
    }

    @Test
    void checksInActiveTicket() {
        when(ticketRepository.findByTicketCodeAndOrganizerEmailForUpdate("ticket-code", ORGANIZER_EMAIL))
                .thenReturn(Optional.of(activeTicket));

        TicketResponse response = ticketService.checkIn(" ticket-code ", ORGANIZER_EMAIL);

        assertThat(response.status()).isEqualTo(TicketStatus.USED);
        verify(ticketRepository).findByTicketCodeAndOrganizerEmailForUpdate("ticket-code", ORGANIZER_EMAIL);
    }

    @Test
    void rejectsRepeatedCheckIn() {
        activeTicket.markUsed();
        when(ticketRepository.findByTicketCodeAndOrganizerEmailForUpdate("ticket-code", ORGANIZER_EMAIL))
                .thenReturn(Optional.of(activeTicket));

        assertThatThrownBy(() -> ticketService.checkIn("ticket-code", ORGANIZER_EMAIL))
                .isInstanceOf(TicketStateConflictException.class);
    }

    @Test
    void rejectsUnknownTicketCode() {
        when(ticketRepository.findByTicketCodeAndOrganizerEmailForUpdate("missing", ORGANIZER_EMAIL))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.checkIn("missing", ORGANIZER_EMAIL))
                .isInstanceOf(TicketNotFoundException.class);
    }

    @Test
    void doesNotExposeTicketsBelongingToAnotherOrganizer() {
        when(ticketRepository.findByTicketCodeAndOrganizerEmailForUpdate(
                "ticket-code", "different-host@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.checkIn("ticket-code", "different-host@example.com"))
                .isInstanceOf(TicketNotFoundException.class);
    }


    @Test
    void returnsEventTicketLifecycleCountsForTheOrganizer() {
        when(ticketRepository.countByEventIdAndOrganizerEmailAndStatus(42L, ORGANIZER_EMAIL, TicketStatus.ACTIVE))
                .thenReturn(8L);
        when(ticketRepository.countByEventIdAndOrganizerEmailAndStatus(42L, ORGANIZER_EMAIL, TicketStatus.USED))
                .thenReturn(5L);
        when(ticketRepository.countByEventIdAndOrganizerEmailAndStatus(42L, ORGANIZER_EMAIL, TicketStatus.VOID))
                .thenReturn(2L);

        OrganizerTicketCheckInSummary summary =
                ticketService.getEventCheckInSummary(42L, ORGANIZER_EMAIL);

        assertThat(summary.eventId()).isEqualTo(42L);
        assertThat(summary.activeTickets()).isEqualTo(8L);
        assertThat(summary.checkedInTickets()).isEqualTo(5L);
        assertThat(summary.voidTickets()).isEqualTo(2L);
        assertThat(summary.totalTickets()).isEqualTo(15L);
        verify(ticketRepository).countByEventIdAndOrganizerEmailAndStatus(42L, ORGANIZER_EMAIL, TicketStatus.ACTIVE);
        verify(ticketRepository).countByEventIdAndOrganizerEmailAndStatus(42L, ORGANIZER_EMAIL, TicketStatus.USED);
        verify(ticketRepository).countByEventIdAndOrganizerEmailAndStatus(42L, ORGANIZER_EMAIL, TicketStatus.VOID);
    }

    @Test
    void returnsZeroCountsWhenEventIsNotOwnedByOrganizer() {
        OrganizerTicketCheckInSummary summary =
                ticketService.getEventCheckInSummary(99L, "other-host@example.com");

        assertThat(summary.activeTickets()).isZero();
        assertThat(summary.checkedInTickets()).isZero();
        assertThat(summary.voidTickets()).isZero();
    }

    @Test
    void returnsTicketAndAttendeeDetailsWithinOrganizerEventScope() {
        String ticketCode = activeTicket.getTicketCode();
        when(ticketRepository.findByEventIdAndTicketCodeAndOrganizerEmail(
                42L, ticketCode, ORGANIZER_EMAIL)).thenReturn(Optional.of(activeTicket));

        var details = ticketService.getTicketDetails(42L, " " + ticketCode + " ", ORGANIZER_EMAIL);

        assertThat(details.ticketCode()).isEqualTo(ticketCode);
        assertThat(details.attendeeName()).isEqualTo("Attendee");
        assertThat(details.attendeeEmail()).isEqualTo("attendee@example.com");
        assertThat(details.status()).isEqualTo(TicketStatus.ACTIVE);
        verify(ticketRepository).findByEventIdAndTicketCodeAndOrganizerEmail(
                42L, ticketCode, ORGANIZER_EMAIL);
    }

    @Test
    void hidesTicketLookupWhenEventOrOrganizerDoesNotMatch() {
        when(ticketRepository.findByEventIdAndTicketCodeAndOrganizerEmail(
                99L, "unknown-code", "other@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getTicketDetails(
                99L, "unknown-code", "other@example.com"))
                .isInstanceOf(TicketNotFoundException.class);
    }
    @Test
    void returnsBookingTicketsOnlyWithinAuthenticatedAttendeeScope() {
        String attendeeEmail = "attendee@example.com";
        when(ticketRepository.findByBookingIdAndAttendeeEmailAndStatus(77L, attendeeEmail, null))
                .thenReturn(java.util.List.of(activeTicket));

        var tickets = ticketService.getBookingTickets(77L, attendeeEmail);

        assertThat(tickets).hasSize(1);
        assertThat(tickets.get(0).ticketCode()).isEqualTo(activeTicket.getTicketCode());
        assertThat(tickets.get(0).status()).isEqualTo(TicketStatus.ACTIVE);
        verify(ticketRepository).findByBookingIdAndAttendeeEmailAndStatus(77L, attendeeEmail, null);
    }

    @Test
    void returnsNoTicketsWhenBookingIsNotOwnedByAttendee() {
        when(ticketRepository.findByBookingIdAndAttendeeEmailAndStatus(88L, "other@example.com", null))
                .thenReturn(java.util.List.of());

        assertThat(ticketService.getBookingTickets(88L, "other@example.com")).isEmpty();
        verify(ticketRepository).findByBookingIdAndAttendeeEmailAndStatus(88L, "other@example.com", null);
    }


    @Test
    void filtersAttendeeWalletTicketsByStatusWithoutChangingOwnershipScope() {
        String attendeeEmail = "attendee@example.com";
        when(ticketRepository.findByBookingIdAndAttendeeEmailAndStatus(
                77L, attendeeEmail, TicketStatus.USED)).thenReturn(java.util.List.of(activeTicket));
        var tickets = ticketService.getBookingTickets(77L, attendeeEmail, TicketStatus.USED);
        assertThat(tickets).hasSize(1);
        verify(ticketRepository).findByBookingIdAndAttendeeEmailAndStatus(
                77L, attendeeEmail, TicketStatus.USED);
    }
    @Test
    void filtersManifestRowsByTicketStatusWithinOrganizerEventScope() {
        var pageable = org.springframework.data.domain.PageRequest.of(0, 20);
        when(ticketRepository.findManifestRowsByEventIdAndOrganizerEmail(
                42L, ORGANIZER_EMAIL, TicketStatus.USED, pageable))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(java.util.List.of()));
        var page = ticketService.getEventTicketManifestPage(
                42L, ORGANIZER_EMAIL, TicketStatus.USED, pageable);
        assertThat(page.getContent()).isEmpty();
        verify(ticketRepository).findManifestRowsByEventIdAndOrganizerEmail(
                42L, ORGANIZER_EMAIL, TicketStatus.USED, pageable);
    }


    @Test
    void rejectsCheckInForVoidedTicket() {
        activeTicket.voidTicket();
        when(ticketRepository.findByTicketCodeAndOrganizerEmailForUpdate("voided-code", ORGANIZER_EMAIL))
                .thenReturn(Optional.of(activeTicket));

        assertThatThrownBy(() -> ticketService.checkIn("voided-code", ORGANIZER_EMAIL))
                .isInstanceOf(TicketStateConflictException.class)
                .hasMessageContaining("VOID");
        assertThat(activeTicket.getStatus()).isEqualTo(TicketStatus.VOID);
        assertThat(activeTicket.getCheckedInAt()).isNull();
    }

    @Test
    void rejectsVoidingTicketAfterItHasBeenCheckedIn() {
        activeTicket.markUsed();

        assertThatThrownBy(activeTicket::voidTicket)
                .isInstanceOf(TicketStateConflictException.class);
        assertThat(activeTicket.getStatus()).isEqualTo(TicketStatus.USED);
        assertThat(activeTicket.getCheckedInAt()).isNotNull();
    }

    @Test
    void rejectsRepeatedTicketVoiding() {
        activeTicket.voidTicket();

        assertThatThrownBy(activeTicket::voidTicket)
                .isInstanceOf(TicketStateConflictException.class);
        assertThat(activeTicket.getStatus()).isEqualTo(TicketStatus.VOID);
    }

}
