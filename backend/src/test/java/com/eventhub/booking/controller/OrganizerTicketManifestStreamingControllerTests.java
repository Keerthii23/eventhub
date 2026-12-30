package com.eventhub.booking.controller;

import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.OrganizerTicketExportRow;
import com.eventhub.booking.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.userdetails.User;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrganizerTicketManifestStreamingControllerTests {
    @Test
    void streamsManifestRowsAndSetsDownloadHeaders() throws Exception {
        TicketService service = mock(TicketService.class);
        OrganizerTicketController controller = new OrganizerTicketController(service);
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();
        var row = new OrganizerTicketExportRow("ticket-1", "booking-1", "Attendee",
                "attendee@example.com", TicketStatus.ACTIVE, LocalDateTime.of(2026, 12, 30, 10, 0), null);
        var pageable = PageRequest.of(0, 500, Sort.by(Sort.Direction.ASC, "issuedAt"));
        when(service.getEventTicketManifestPage(15L, "host@example.com", null, pageable))
                .thenReturn(new PageImpl<>(List.of(row), pageable, 1));

        var response = controller.exportManifest(15L, organizer, null);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        response.getBody().writeTo(output);
        String csv = output.toString(java.nio.charset.StandardCharsets.UTF_8);

        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
                .contains("event-15-ticket-manifest.csv");
        assertThat(response.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL)).isEqualTo("no-store");
        assertThat(csv).contains("\"ticket-1\",\"booking-1\",\"Attendee\",\"attendee@example.com\"");
        verify(service).getEventTicketManifestPage(15L, "host@example.com", null, pageable);
    }

    @Test
    void rejectsReversedCheckInExportDateRangeBeforeStreaming() {
        TicketService service = mock(TicketService.class);
        OrganizerTicketController controller = new OrganizerTicketController(service);
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();

        assertThatThrownBy(() -> controller.exportCheckInHistory(
                15L, organizer, java.time.LocalDate.of(2026, 12, 31),
                java.time.LocalDate.of(2026, 12, 30)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("on or before");
        org.mockito.Mockito.verifyNoInteractions(service);
    }

    @Test
    void includesEntireEndDateWhenFilteringCheckInHistory() {
        TicketService service = mock(TicketService.class);
        OrganizerTicketController controller = new OrganizerTicketController(service);
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();
        var pageable = PageRequest.of(0, 500, Sort.by(Sort.Direction.DESC, "checkedInAt"));
        when(service.getEventCheckInHistory(15L, "host@example.com",
                LocalDateTime.of(2026, 12, 29, 0, 0),
                LocalDateTime.of(2026, 12, 31, 0, 0), pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        var response = controller.getCheckInHistory(
                15L, organizer, java.time.LocalDate.of(2026, 12, 29),
                java.time.LocalDate.of(2026, 12, 30), pageable);

        assertThat(response.getContent()).isEmpty();
        verify(service).getEventCheckInHistory(15L, "host@example.com",
                LocalDateTime.of(2026, 12, 29, 0, 0),
                LocalDateTime.of(2026, 12, 31, 0, 0), pageable);
    }

}
