package com.eventhub.booking.export;

import com.eventhub.booking.dto.OrganizerDashboardSummary;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Serializes organizer-wide aggregate metrics as a spreadsheet-friendly CSV document. */
public final class OrganizerDashboardCsvExporter {

    private static final List<String> HEADERS = List.of(
            "Metric", "Value");

    private OrganizerDashboardCsvExporter() {
    }

    public static byte[] export(OrganizerDashboardSummary summary) {
        List<List<String>> rows = List.of(
                List.of("Total events", Long.toString(summary.totalEvents())),
                List.of("Draft events", Long.toString(summary.draftEvents())),
                List.of("Published events", Long.toString(summary.publishedEvents())),
                List.of("Cancelled events", Long.toString(summary.cancelledEvents())),
                List.of("Total capacity", Long.toString(summary.totalCapacity())),
                List.of("Confirmed bookings", Long.toString(summary.confirmedBookings())),
                List.of("Cancelled bookings", Long.toString(summary.cancelledBookings())),
                List.of("Registered attendees", Long.toString(summary.registeredAttendees())),
                List.of("Active tickets", Long.toString(summary.activeTickets())),
                List.of("Checked-in tickets", Long.toString(summary.checkedInTickets())),
                List.of("Remaining capacity", Long.toString(summary.remainingCapacity())),
                List.of("Capacity utilization (%)", summary.capacityUtilizationPercentage().toPlainString()));

        StringBuilder csv = new StringBuilder();
        appendRow(csv, HEADERS);
        rows.forEach(row -> appendRow(csv, row));
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void appendRow(StringBuilder csv, List<String> values) {
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) {
                csv.append(',');
            }
            String value = values.get(index);
            csv.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        csv.append("\r\n");
    }
}
