package com.eventhub.booking.export;

import com.eventhub.booking.dto.OrganizerTicketCheckInRow;
import java.io.BufferedWriter;
import java.io.IOException;
import java.util.List;

/** Writes escaped CSV rows for an organizer's ticket check-in audit history. */
public final class OrganizerTicketCheckInCsvExporter {
    private OrganizerTicketCheckInCsvExporter() { }

    public static void writeHeader(BufferedWriter writer) throws IOException {
        writer.write("\"ticket_code\",\"booking_reference\",\"attendee_name\",\"attendee_email\",\"checked_in_at\"");
        writer.newLine();
    }

    public static void writeRows(BufferedWriter writer, List<OrganizerTicketCheckInRow> rows) throws IOException {
        for (OrganizerTicketCheckInRow row : rows) {
            writer.write(csv(row.ticketCode())); writer.write(',');
            writer.write(csv(row.bookingReference())); writer.write(',');
            writer.write(csv(row.attendeeName())); writer.write(',');
            writer.write(csv(row.attendeeEmail())); writer.write(',');
            writer.write(csv(row.checkedInAt() == null ? "" : row.checkedInAt().toString()));
            writer.newLine();
        }
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        String meaningful = safe.stripLeading();
        if (!meaningful.isEmpty() && "=+-@".indexOf(meaningful.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
