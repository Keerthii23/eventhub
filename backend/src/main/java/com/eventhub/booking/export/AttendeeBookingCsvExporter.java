package com.eventhub.booking.export;

import com.eventhub.booking.dto.AttendeeBookingExportRow;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Builds a CSV containing only booking history fields owned by the requesting attendee. */
public final class AttendeeBookingCsvExporter {

    private static final List<String> HEADERS = List.of(
            "booking_reference", "event_title", "ticket_quantity", "booking_status", "booked_at");

    private AttendeeBookingCsvExporter() {
    }

    public static byte[] export(List<AttendeeBookingExportRow> rows) {
        StringBuilder csv = new StringBuilder();
        appendRow(csv, HEADERS);
        for (AttendeeBookingExportRow row : rows) {
            appendRow(csv, List.of(
                    row.bookingReference(),
                    row.eventTitle(),
                    Integer.toString(row.quantity()),
                    row.status().name(),
                    row.bookedAt().toString()));
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void appendRow(StringBuilder csv, List<String> values) {
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) {
                csv.append(',');
            }
            csv.append('"').append(escapeCell(values.get(index))).append('"');
        }
        csv.append("\r\n");
    }

    private static String escapeCell(String value) {
        String safeValue = value.replace("\"", "\"\"");
        if (!safeValue.isEmpty() && "=+-@\t\r".indexOf(safeValue.charAt(0)) >= 0) {
            safeValue = "'" + safeValue;
        }
        return safeValue;
    }
}
