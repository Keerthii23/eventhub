package com.eventhub.booking.dto;

import com.eventhub.booking.domain.TicketStatus;
import java.time.LocalDateTime;

/** Read-only ticket and attendee details visible to the event's organizer. */
public record OrganizerTicketLookupResponse(
        String ticketCode,
        String bookingReference,
        String attendeeName,
        String attendeeEmail,
        TicketStatus status,
        LocalDateTime issuedAt,
        LocalDateTime checkedInAt
) {
}
