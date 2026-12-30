package com.eventhub.booking.controller;

import com.eventhub.booking.dto.OrganizerDashboardSummary;
import com.eventhub.booking.service.OrganizerAnalyticsService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.userdetails.UserDetails;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrganizerDashboardControllerTests {

    @Test
    void exportsTheAuthenticatedOrganizersDashboardAsAnAttachment() {
        OrganizerAnalyticsService analyticsService = mock(OrganizerAnalyticsService.class);
        UserDetails organizer = mock(UserDetails.class);
        when(organizer.getUsername()).thenReturn("host@example.com");
        when(analyticsService.getDashboardSummary("host@example.com")).thenReturn(
                new OrganizerDashboardSummary(4, 1, 2, 1, 250, 20, 3, 60, 45, 15, 190, java.math.BigDecimal.valueOf(24)));
        OrganizerDashboardController controller = new OrganizerDashboardController(analyticsService);

        var response = controller.exportDashboardSummary(organizer);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getContentType().toString()).isEqualTo("text/csv");
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
                .contains("attachment")
                .contains("eventhub-organizer-dashboard.csv");
        assertThat(response.getHeaders().getCacheControl()).isEqualTo("no-store");
        assertThat(new String(response.getBody(), StandardCharsets.UTF_8))
                .contains("\"Total events\",\"4\"")
                .contains("\"Registered attendees\",\"60\"");
        verify(analyticsService).getDashboardSummary("host@example.com");
    }
}
