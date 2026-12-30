package com.eventhub.booking.export;

import com.eventhub.booking.dto.OrganizerEventAnalytics;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Serializes one organizer-owned event's aggregate analytics as a spreadsheet-safe CSV. */
public final class OrganizerEventAnalyticsCsvExporter {

    private static final List<String> HEADERS = List.of(
            "event_id", "event_title", "event_status", "capacity",
            "confirmed_bookings", "cancelled_bookings", "registered_attendees",
            "active_tickets", "checked_in_tickets", "remaining_capacity", "check_in_rate_percentage", "cancellation_rate_percentage");

    private OrganizerEventAnalyticsCsvExporter() {
    }

    public static byte[] export(OrganizerEventAnalytics analytics) {
        List<String> values = List.of(
                Long.toString(analytics.eventId()),
                analytics.eventTitle(),
                analytics.eventStatus().name(),
                Integer.toString(analytics.capacity()),
                Long.toString(analytics.confirmedBookings()),
                Long.toString(analytics.cancelledBookings()),
                Long.toString(analytics.registeredAttendees()),
                Long.toString(analytics.activeTickets()),
                Long.toString(analytics.checkedInTickets()),
                Long.toString(analytics.remainingCapacity()),
                analytics.checkInRatePercentage().toPlainString(),
                analytics.cancellationRatePercentage().toPlainString());

        StringBuilder csv = new StringBuilder();
        appendRow(csv, HEADERS);
        appendRow(csv, values);
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void appendRow(StringBuilder csv, List<String> values) {
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) {
                csv.append(',');
            }
            String value = values.get(index);
            String safeValue = value.replace("\"", "\"\"");
            if (!safeValue.isEmpty() && "=+-@\t\r".indexOf(safeValue.charAt(0)) >= 0) {
                safeValue = "'" + safeValue;
            }
            csv.append('"').append(safeValue).append('"');
        }
        csv.append("\r\n");
    }
}
