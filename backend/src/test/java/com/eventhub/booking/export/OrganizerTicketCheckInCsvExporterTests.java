package com.eventhub.booking.export;

import com.eventhub.booking.dto.OrganizerTicketCheckInRow;
import org.junit.jupiter.api.Test;
import java.io.BufferedWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class OrganizerTicketCheckInCsvExporterTests {
    @Test
    void writesHeaderAndEscapesAttendeeValues() throws Exception {
        StringWriter output = new StringWriter();
        BufferedWriter writer = new BufferedWriter(output);
        OrganizerTicketCheckInCsvExporter.writeHeader(writer);
        OrganizerTicketCheckInCsvExporter.writeRows(writer, List.of(
                new OrganizerTicketCheckInRow("T-1", "B-1", "A \"Guest\"", "guest@example.com",
                        LocalDateTime.of(2026, 12, 30, 10, 15))));
        writer.flush();

        assertThat(output.toString())
                .contains("\"ticket_code\",\"booking_reference\",\"attendee_name\",\"attendee_email\",\"checked_in_at\"")
                .contains("\"T-1\",\"B-1\",\"A \"\"Guest\"\"\",\"guest@example.com\",\"2026-12-30T10:15\"");
    }
    @Test
    void neutralizesFormulaPrefixesInAttendeeSuppliedFields() throws Exception {
        StringWriter output = new StringWriter();
        BufferedWriter writer = new BufferedWriter(output);
        OrganizerTicketCheckInCsvExporter.writeRows(writer, List.of(
                new OrganizerTicketCheckInRow("T-2", "B-2", "  =HYPERLINK(\"https://bad.example\")",
                        "@attacker.example", LocalDateTime.of(2026, 12, 30, 11, 0))));
        writer.flush();

        assertThat(output.toString())
                .contains("'  =HYPERLINK(\"\"https://bad.example\"\")")
                .contains(",'@attacker.example',");
    }

}