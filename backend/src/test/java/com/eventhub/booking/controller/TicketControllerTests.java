package com.eventhub.booking.controller;

import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.TicketResponse;
import com.eventhub.booking.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TicketControllerTests {
    private final TicketService ticketService = mock(TicketService.class);
    private final TicketController controller = new TicketController(ticketService);

    @Test
    void exportsOnlyTicketsMatchingRequestedStatus() {
        var attendee = User.withUsername("attendee@example.com").password("unused").roles("ATTENDEE").build();
        var used = new TicketResponse("T-USED", TicketStatus.USED,
                LocalDateTime.of(2026, 12, 30, 9, 0),
                LocalDateTime.of(2026, 12, 30, 10, 0));
        when(ticketService.getBookingTickets(42L, "attendee@example.com", TicketStatus.USED))
                .thenReturn(List.of(used));

        var response = controller.exportBookingTickets(42L, attendee, TicketStatus.USED);
        String csv = new String(response.getBody(), StandardCharsets.UTF_8);

        assertThat(csv).contains("T-USED", "USED").doesNotContain("T-ACTIVE");
        assertThat(response.getHeaders().getFirst("Content-Disposition"))
                .contains("booking-42-tickets.csv");
        verify(ticketService).getBookingTickets(42L, "attendee@example.com", TicketStatus.USED);
    }

    @Test
    void summarizesTicketStatusesForAuthenticatedAttendeeBooking() {
        var attendee = User.withUsername("attendee@example.com").password("unused").roles("ATTENDEE").build();
        var active = new TicketResponse("T-ACTIVE", TicketStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 30, 9, 0), null);
        var used = new TicketResponse("T-USED", TicketStatus.USED,
                LocalDateTime.of(2026, 12, 30, 9, 5),
                LocalDateTime.of(2026, 12, 30, 10, 0));
        var voided = new TicketResponse("T-VOID", TicketStatus.VOID,
                LocalDateTime.of(2026, 12, 30, 9, 10), null);
        when(ticketService.getBookingTickets(42L, "attendee@example.com"))
                .thenReturn(List.of(active, used, voided, active));

        var summary = controller.getBookingTicketSummary(42L, attendee);

        assertThat(summary.bookingId()).isEqualTo(42L);
        assertThat(summary.totalTickets()).isEqualTo(4);
        assertThat(summary.activeTickets()).isEqualTo(2);
        assertThat(summary.usedTickets()).isEqualTo(1);
        assertThat(summary.voidTickets()).isEqualTo(1);
        verify(ticketService).getBookingTickets(42L, "attendee@example.com");
    }
}
