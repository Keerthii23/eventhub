package com.eventhub.booking.export;

import com.eventhub.booking.dto.TicketResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** CSV representation of tickets owned by an authenticated attendee. */
public final class AttendeeTicketCsvExporter {
    private AttendeeTicketCsvExporter() { }

    public static byte[] export(List<TicketResponse> tickets) {
        StringBuilder csv = new StringBuilder(
                "\"ticket_code\",\"ticket_status\",\"issued_at\",\"checked_in_at\"\r\n");
        for (TicketResponse ticket : tickets) {
            csv.append(field(ticket.ticketCode())).append(',')
                    .append(field(ticket.status().name())).append(',')
                    .append(field(ticket.issuedAt().toString())).append(',')
                    .append(field(ticket.checkedInAt() == null ? "" : ticket.checkedInAt().toString()))
                    .append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String field(String value) {
        String safe = value == null ? "" : value;
        String meaningful = safe.stripLeading();
        if ((!safe.isEmpty() && "\\t\\r".indexOf(safe.charAt(0)) >= 0)
                || (!meaningful.isEmpty() && "=+-@".indexOf(meaningful.charAt(0)) >= 0)) {
            safe = "'" + safe;
        }
        return "\""+safe.replace("\"", "\"\"")+"\"";
    }
}
