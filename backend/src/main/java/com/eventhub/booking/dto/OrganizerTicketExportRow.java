package com.eventhub.booking.dto;

import com.eventhub.booking.domain.TicketStatus;
import java.time.LocalDateTime;

/** Ticket and attendee details included in an organizer-owned event manifest. */
public record OrganizerTicketExportRow(
        String ticketCode,
        String bookingReference,
        String attendeeName,
        String attendeeEmail,
        TicketStatus status,
        LocalDateTime issuedAt,
        LocalDateTime checkedInAt
) {
}
