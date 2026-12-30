package com.eventhub.booking.export;

import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.OrganizerTicketExportRow;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class OrganizerTicketCsvExporterTests {
    @Test
    void writesHeadersAndTicketDetailsWithEmptyCheckInForActiveTicket() {
        var row = new OrganizerTicketExportRow("ticket-123", "booking-456", "Asha Rao",
                "asha@example.com", TicketStatus.ACTIVE, LocalDateTime.of(2026, 12, 30, 9, 15), null);
        String csv = new String(OrganizerTicketCsvExporter.export(List.of(row)), StandardCharsets.UTF_8);
        assertThat(csv).startsWith("\"ticket_code\",\"booking_reference\",\"attendee_name\",\"attendee_email\",\"ticket_status\",\"issued_at\",\"checked_in_at\"\r\n");
        assertThat(csv).contains("\"ticket-123\",\"booking-456\",\"Asha Rao\",\"asha@example.com\",\"ACTIVE\",\"2026-12-30T09:15\",\"\"\r\n");
    }

    @Test
    void escapesQuotesAndNeutralizesSpreadsheetFormulaCells() {
        var row = new OrganizerTicketExportRow("ticket-789", "booking-987", "Asha \"Admin\"",
                "=cmd@example.com", TicketStatus.USED, LocalDateTime.of(2026, 12, 30, 10, 0),
                LocalDateTime.of(2026, 12, 30, 10, 5));
        String csv = new String(OrganizerTicketCsvExporter.export(List.of(row)), StandardCharsets.UTF_8);
        assertThat(csv).contains("\"Asha \"\"Admin\"\"\",\"'=cmd@example.com\"");
        assertThat(csv).contains("\"2026-12-30T10:05\"");
    }

    @Test
    void writesOnlyHeaderForAnEmptyManifest() {
        String csv = new String(OrganizerTicketCsvExporter.export(List.of()), StandardCharsets.UTF_8);
        assertThat(csv.lines()).hasSize(1);
    }

    @Test
    void neutralizesFormulaCellsAfterLeadingWhitespaceAndControlCharacters() {
        var spacedFormula = new OrganizerTicketExportRow("ticket-111", "booking-111", "  =SUM(1,1)",
                "attendee@example.com", TicketStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 30, 9, 0), null);
        var tabPrefixedFormula = new OrganizerTicketExportRow("ticket-222", "booking-222", "Attendee",
                "\t+cmd@example.com", TicketStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 30, 9, 5), null);

        String csv = new String(OrganizerTicketCsvExporter.export(
                List.of(spacedFormula, tabPrefixedFormula)), StandardCharsets.UTF_8);

        assertThat(csv).contains("\"'  =SUM(1,1)\"");
        assertThat(csv).contains("\"'\t+cmd@example.com\"");
    }
    @Test
    void neutralizesFormulaCellsBeginningWithNewlinesAndWhitespace() {
        var newlineFormula = new OrganizerTicketExportRow(
                "ticket-333", "booking-333", String.valueOf((char) 10) + "=SUM(1,2)",
                "attendee@example.com", TicketStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 30, 9, 10), null);
        var spacedFormula = new OrganizerTicketExportRow(
                "ticket-444", "booking-444", "  @HYPERLINK(\"https://example.com\")",
                "attendee@example.com", TicketStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 30, 9, 15), null);

        String csv = new String(OrganizerTicketCsvExporter.export(
                List.of(newlineFormula, spacedFormula)), StandardCharsets.UTF_8);

        assertThat(csv).contains("\"'" + String.valueOf((char) 10) + "=SUM(1,2)\"");
        assertThat(csv).contains("\"'  @HYPERLINK(\"\"https://example.com\"\")\"");
    }

}
