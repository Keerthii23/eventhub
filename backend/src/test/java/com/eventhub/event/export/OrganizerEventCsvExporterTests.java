package com.eventhub.event.export;

import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.dto.EventResponse;
import org.junit.jupiter.api.Test;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class OrganizerEventCsvExporterTests {
    @Test
    void writesEventDetailsAndNeutralizesFormulaLikeText() throws Exception {
        LocalDateTime start = LocalDateTime.of(2027, 8, 1, 10, 0);
        EventResponse event = new EventResponse(8L, "=SUM(1,2)", "Community \"day\"",
                "Vijayawada", start, start.plusHours(2), 100,
                EventStatus.PUBLISHED, start.minusDays(1), start);

        StringWriter writer = new StringWriter();
        OrganizerEventCsvExporter.writeHeader(writer);
        OrganizerEventCsvExporter.writeRows(writer, List.of(event));

        assertThat(writer.toString()).contains(
                "\"event_id\",\"title\",\"description\",\"venue\",\"start_at\",\"end_at\",\"capacity\",\"status\"",
                "\"8\",\"'=SUM(1,2)\",\"Community \"\"day\"\"\",\"Vijayawada\"");
    }
    @Test
    void neutralizesFormulaMarkersAfterLeadingWhitespaceInEventFields() throws Exception {
        LocalDateTime start = LocalDateTime.of(2027, 8, 2, 10, 0);
        EventResponse event = new EventResponse(9L, "  =HYPERLINK(\"https://example.com\")",
                String.valueOf((char) 10) + "@SUM(1,2)", "Vijayawada", start, start.plusHours(1), 80,
                EventStatus.PUBLISHED, start.minusDays(1), start);

        StringWriter writer = new StringWriter();
        OrganizerEventCsvExporter.writeRows(writer, List.of(event));

        assertThat(writer.toString()).contains(
                "\"9\",\"'  =HYPERLINK(\"\"https://example.com\"\")\",\"'" + String.valueOf((char) 10) + "@SUM(1,2)\"");
    }
}
