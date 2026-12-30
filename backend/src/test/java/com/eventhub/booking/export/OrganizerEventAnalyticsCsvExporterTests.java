package com.eventhub.booking.export;

import com.eventhub.booking.dto.OrganizerEventAnalytics;
import com.eventhub.event.domain.EventStatus;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class OrganizerEventAnalyticsCsvExporterTests {

    @Test
    void exportsAllEventMetricsWithStableHeadersAndUtf8Encoding() {
        OrganizerEventAnalytics analytics = new OrganizerEventAnalytics(
                42L, "Community Summit", EventStatus.PUBLISHED,
                200, 45, 3, 120, 70, 50, 80);

        String csv = new String(OrganizerEventAnalyticsCsvExporter.export(analytics),
                StandardCharsets.UTF_8);

        assertThat(csv).startsWith("\"event_id\",\"event_title\",\"event_status\",\"capacity\"");
        assertThat(csv).contains(
                "\"42\",\"Community Summit\",\"PUBLISHED\",\"200\",\"45\",\"3\",\"120\",\"70\",\"50\",\"80\"");
        assertThat(csv.lines()).hasSize(2);
    }

    @Test
    void escapesQuotesAndNeutralizesSpreadsheetFormulaPrefixesInEventTitles() {
        OrganizerEventAnalytics analytics = new OrganizerEventAnalytics(
                7L, "=SUM(1,2) \"Community\"", EventStatus.DRAFT,
                10, 0, 0, 0, 0, 0, 10);

        String csv = new String(OrganizerEventAnalyticsCsvExporter.export(analytics),
                StandardCharsets.UTF_8);

        assertThat(csv).contains("\"7\",\"'=SUM(1,2) \"\"Community\"\"\",\"DRAFT\"");
    }
}
