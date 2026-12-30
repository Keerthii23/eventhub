package com.eventhub.booking.controller;

import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.TicketResponse;
import com.eventhub.booking.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import java.time.LocalDateTime;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendeeTicketWalletControllerTests {
    @Test
    void returnsOnlyTicketsResolvedForTheAuthenticatedAttendee() {
        TicketService service = mock(TicketService.class);
        TicketController controller = new TicketController(service);
        var attendee = User.withUsername("attendee@example.com")
                .password("unused").roles("ATTENDEE").build();
        var issuedAt = LocalDateTime.of(2026, 12, 30, 9, 0);
        var expected = List.of(new TicketResponse(
                "ticket-code-1", TicketStatus.ACTIVE, issuedAt, null));
        when(service.getBookingTickets(77L, "attendee@example.com", null)).thenReturn(expected);

        var response = controller.getBookingTickets(77L, attendee, null);

        assertThat(response).containsExactlyElementsOf(expected);
        verify(service).getBookingTickets(77L, "attendee@example.com", null);
    }

    @Test
    void returnsEmptyListWhenAttendeeHasNoTicketsForBooking() {
        TicketService service = mock(TicketService.class);
        TicketController controller = new TicketController(service);
        var attendee = User.withUsername("other@example.com")
                .password("unused").roles("ATTENDEE").build();
        when(service.getBookingTickets(77L, "other@example.com", null)).thenReturn(List.of());

        assertThat(controller.getBookingTickets(77L, attendee, null)).isEmpty();
        verify(service).getBookingTickets(77L, "other@example.com", null);
    }
}
