package com.eventhub.booking.export;

import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.dto.AttendeeBookingExportRow;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AttendeeBookingCsvExporterTests {

    @Test
    void exportsBookingSummaryFieldsWithoutTicketSecrets() {
        var row = new AttendeeBookingExportRow(
                "ref-001", "Developer Summit", 2, BookingStatus.CONFIRMED,
                LocalDateTime.parse("2026-12-30T10:15:00"), "Vijayawada Convention Centre",
                LocalDateTime.parse("2027-01-15T09:00:00"));

        String csv = new String(AttendeeBookingCsvExporter.export(List.of(row)), StandardCharsets.UTF_8);

        assertThat(csv).contains(
                "\"booking_reference\",\"event_title\",\"event_venue\",\"event_start_at\",\"ticket_quantity\",\"booking_status\",\"booked_at\"",
                "\"ref-001\",\"Developer Summit\",\"Vijayawada Convention Centre\",\"2027-01-15T09:00\",\"2\",\"CONFIRMED\",\"2026-12-30T10:15\"");
        assertThat(csv).doesNotContain("ticketCode", "ticket_code");
    }

    @Test
    void neutralizesSpreadsheetFormulaPrefixesInEventTitles() {
        var row = new AttendeeBookingExportRow(
                "ref-002", "=HYPERLINK(\"https://example.com\")", 1, BookingStatus.CANCELLED,
                LocalDateTime.parse("2026-12-30T11:00:00"), "Guntur", LocalDateTime.parse("2027-02-01T10:00:00"));

        String csv = new String(AttendeeBookingCsvExporter.export(List.of(row)), StandardCharsets.UTF_8);

        assertThat(csv).contains("'=HYPERLINK(\"\"https://example.com\"\")");
    }
    @Test
    void neutralizesFormulaPrefixesAfterLeadingWhitespaceAndLineBreaks() {
        var whitespaceFormula = new AttendeeBookingExportRow(
                "ref-003", "  =HYPERLINK(\"https://example.com\")", 1, BookingStatus.CONFIRMED,
                LocalDateTime.parse("2026-12-30T12:00:00"), "Guntur",
                LocalDateTime.parse("2027-03-01T10:00:00"));
        var newlineFormula = new AttendeeBookingExportRow(
                "ref-004", String.valueOf((char) 10) + "+SUM(1,2)", 1, BookingStatus.CONFIRMED,
                LocalDateTime.parse("2026-12-30T12:05:00"), "Guntur",
                LocalDateTime.parse("2027-03-01T10:00:00"));

        String csv = new String(AttendeeBookingCsvExporter.export(
                List.of(whitespaceFormula, newlineFormula)), StandardCharsets.UTF_8);

        assertThat(csv).contains("\"'  =HYPERLINK(\"\"https://example.com\"\")\"");
        assertThat(csv).contains("\"'" + String.valueOf((char) 10) + "+SUM(1,2)\"");
    }
}
