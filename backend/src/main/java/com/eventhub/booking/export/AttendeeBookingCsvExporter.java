package com.eventhub.booking.export;

import com.eventhub.booking.dto.AttendeeBookingExportRow;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Writes export-safe CSV rows for booking history owned by the requesting attendee. */
public final class AttendeeBookingCsvExporter {

    private static final List<String> HEADERS = List.of(
            "booking_reference", "event_title", "event_venue", "event_start_at", "ticket_quantity", "booking_status", "booked_at");

    private AttendeeBookingCsvExporter() {
    }

    public static byte[] export(List<AttendeeBookingExportRow> rows) {
        java.io.StringWriter writer = new java.io.StringWriter();
        try {
            writeHeader(writer);
            writeRows(writer, rows);
        } catch (IOException impossibleForStringWriter) {
            throw new IllegalStateException("Could not serialize booking CSV", impossibleForStringWriter);
        }
        return writer.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static void writeHeader(Writer writer) throws IOException {
        appendRow(writer, HEADERS);
    }

    public static void writeRows(Writer writer, List<AttendeeBookingExportRow> rows) throws IOException {
        for (AttendeeBookingExportRow row : rows) {
            appendRow(writer, List.of(
                    row.bookingReference(),
                    row.eventTitle(),
                    row.eventVenue(),
                    row.eventStartAt() == null ? "" : row.eventStartAt().toString(),
                    Integer.toString(row.quantity()),
                    row.status().name(),
                    row.bookedAt().toString()));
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