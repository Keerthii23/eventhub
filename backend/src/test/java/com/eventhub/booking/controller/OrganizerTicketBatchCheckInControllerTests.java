package com.eventhub.booking.controller;

import com.eventhub.booking.dto.BatchTicketCheckInRequest;
import com.eventhub.booking.dto.TicketCheckInBatchResult;
import com.eventhub.booking.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrganizerTicketBatchCheckInControllerTests {
    @Test
    void passesEventAndAuthenticatedOrganizerToBatchService() {
        TicketService service = mock(TicketService.class);
        OrganizerTicketController controller = new OrganizerTicketController(service);
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();
        var request = new BatchTicketCheckInRequest(List.of("ticket-a", "ticket-b"));
        var expected = new TicketCheckInBatchResult(2, 1, 1, List.of());
        when(service.checkInBatch(9L, request.ticketCodes(), "host@example.com")).thenReturn(expected);

        var response = controller.checkInBatch(9L, request, organizer);

        assertThat(response).isEqualTo(expected);
        verify(service).checkInBatch(9L, request.ticketCodes(), "host@example.com");
    }
}
