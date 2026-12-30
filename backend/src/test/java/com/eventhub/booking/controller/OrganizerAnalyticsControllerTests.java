package com.eventhub.booking.controller;

import com.eventhub.booking.dto.OrganizerEventAnalytics;
import com.eventhub.booking.service.OrganizerAnalyticsService;
import com.eventhub.event.domain.EventStatus;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.userdetails.UserDetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrganizerAnalyticsControllerTests {

    @Test
    void exportsOnlyTheAuthenticatedOrganizersEventAnalyticsAsAnAttachment() {
        OrganizerAnalyticsService analyticsService = mock(OrganizerAnalyticsService.class);
        UserDetails organizer = mock(UserDetails.class);
        when(organizer.getUsername()).thenReturn("host@example.com");
        when(analyticsService.getEventAnalytics(42L, "host@example.com")).thenReturn(
                new OrganizerEventAnalytics(42L, "Community Summit", EventStatus.PUBLISHED,
                        200, 45, 3, 120, 70, 50, 80, java.math.BigDecimal.valueOf(41.67)));
        OrganizerAnalyticsController controller = new OrganizerAnalyticsController(analyticsService);

        var response = controller.exportEventAnalytics(42L, organizer);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getContentType().toString()).isEqualTo("text/csv");
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
                .contains("attachment")
                .contains("eventhub-event-42-analytics.csv");
        assertThat(response.getHeaders().getCacheControl()).isEqualTo("no-store");
        assertThat(new String(response.getBody(), java.nio.charset.StandardCharsets.UTF_8))
                .contains("\"42\",\"Community Summit\",\"PUBLISHED\"");
        verify(analyticsService).getEventAnalytics(42L, "host@example.com");
    }
}
