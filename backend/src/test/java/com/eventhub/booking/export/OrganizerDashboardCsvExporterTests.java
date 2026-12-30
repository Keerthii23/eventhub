package com.eventhub.booking.export;

import com.eventhub.booking.dto.OrganizerDashboardSummary;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class OrganizerDashboardCsvExporterTests {

    @Test
    void exportsEveryDashboardMetricWithStableHeadings() {
        OrganizerDashboardSummary summary = new OrganizerDashboardSummary(
                6, 2, 3, 1, 500, 40, 5, 120, 75, 45, 380);

        String csv = new String(OrganizerDashboardCsvExporter.export(summary), StandardCharsets.UTF_8);

        assertThat(csv).startsWith("\"Metric\",\"Value\"\r\n");
        assertThat(csv).contains(
                "\"Total events\",\"6\"",
                "\"Draft events\",\"2\"",
                "\"Published events\",\"3\"",
                "\"Cancelled events\",\"1\"",
                "\"Total capacity\",\"500\"",
                "\"Confirmed bookings\",\"40\"",
                "\"Cancelled bookings\",\"5\"",
                "\"Registered attendees\",\"120\"",
                "\"Active tickets\",\"75\"",
                "\"Checked-in tickets\",\"45\"",
                "\"Remaining capacity\",\"380\"");
        assertThat(csv.split("\\r\\n")).hasSize(13);
    }

    @Test
    void exportsZeroValuesWithoutDroppingMetrics() {
        OrganizerDashboardSummary summary = new OrganizerDashboardSummary(
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

        String csv = new String(OrganizerDashboardCsvExporter.export(summary), StandardCharsets.UTF_8);

        assertThat(csv).contains("\"Total events\",\"0\"", "\"Remaining capacity\",\"0\"");
        assertThat(csv.split("\\r\\n")).hasSize(13);
    }
}
