package com.eventhub.booking.export;

import com.eventhub.booking.dto.OrganizerTicketExportRow;

import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Serializes organizer ticket manifests as UTF-8 CSV with spreadsheet-safe cells. */
public final class OrganizerTicketCsvExporter {

    private static final List<String> HEADERS = List.of(
            "ticket_code", "booking_reference", "attendee_name", "attendee_email",
            "ticket_status", "issued_at", "checked_in_at");

    private OrganizerTicketCsvExporter() {
    }

    public static byte[] export(List<OrganizerTicketExportRow> rows) {
        StringWriter writer = new StringWriter();
        try {
            writeHeader(writer);
            writeRows(writer, rows);
        } catch (IOException impossibleForStringWriter) {
            throw new IllegalStateException("Could not serialize ticket manifest CSV", impossibleForStringWriter);
        }
        return writer.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static void writeHeader(Writer writer) throws IOException {
        appendRow(writer, HEADERS);
    }

    public static void writeRows(Writer writer, List<OrganizerTicketExportRow> rows) throws IOException {
        for (OrganizerTicketExportRow row : rows) {
            appendRow(writer, List.of(
                    row.ticketCode(),
                    row.bookingReference(),
                    row.attendeeName(),
                    row.attendeeEmail(),
                    row.status().name(),
                    row.issuedAt().toString(),
                    row.checkedInAt() == null ? "" : row.checkedInAt().toString()));
        }
    }

    private static void appendRow(Writer writer, List<String> values) throws IOException {
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) {
                writer.write(',');
            }
            writer.write('"');
            writer.write(escapeCell(values.get(index)));
            writer.write('"');
        }
        writer.write("\r\n");
    }

    private static String escapeCell(String value) {
        String safeValue = value.replace("\"", "\"\"");
        String firstMeaningfulCharacter = safeValue.stripLeading();
        if ((!safeValue.isEmpty() && "\\t\\r\\n".indexOf(safeValue.charAt(0)) >= 0)
                || (!firstMeaningfulCharacter.isEmpty()
                    && "=+-@".indexOf(firstMeaningfulCharacter.charAt(0)) >= 0)) {
            safeValue = "'" + safeValue;
        }
        return safeValue;
    }
}
