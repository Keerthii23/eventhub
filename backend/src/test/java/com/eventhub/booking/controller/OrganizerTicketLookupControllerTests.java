package com.eventhub.booking.controller;

import com.eventhub.booking.dto.OrganizerTicketLookupResponse;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrganizerTicketLookupControllerTests {
    @Test
    void delegatesLookupUsingAuthenticatedOrganizerAndEvent() {
        TicketService service = mock(TicketService.class);
        OrganizerTicketController controller = new OrganizerTicketController(service);
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();
        var expected = new OrganizerTicketLookupResponse("code-1", "booking-1", "Attendee",
                "attendee@example.com", TicketStatus.ACTIVE, LocalDateTime.now(), null);
        when(service.getTicketDetails(7L, "code-1", "host@example.com")).thenReturn(expected);

        var response = controller.lookupTicket(7L, "code-1", organizer);

        assertThat(response).isEqualTo(expected);
        verify(service).getTicketDetails(7L, "code-1", "host@example.com");
    }
}
