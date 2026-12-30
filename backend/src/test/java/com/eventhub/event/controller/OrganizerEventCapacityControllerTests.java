package com.eventhub.event.controller;

import com.eventhub.event.dto.OrganizerEventCapacitySummary;
import com.eventhub.event.service.EventService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrganizerEventCapacityControllerTests {
    @Test
    void usesAuthenticatedOrganizerWhenRequestingCapacity() {
        EventService service = mock(EventService.class);
        OrganizerEventCapacityController controller = new OrganizerEventCapacityController(service);
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();
        var expected = new OrganizerEventCapacitySummary(7L, 100, 65, 35, new BigDecimal("65.00"));
        when(service.getOrganizerEventCapacity(7L, "host@example.com")).thenReturn(expected);

        var response = controller.getCapacity(7L, organizer);

        assertThat(response).isEqualTo(expected);
        verify(service).getOrganizerEventCapacity(7L, "host@example.com");
    }
}
