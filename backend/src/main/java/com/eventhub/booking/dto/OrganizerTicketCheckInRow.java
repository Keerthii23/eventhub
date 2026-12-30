package com.eventhub.booking.dto;

import java.time.LocalDateTime;

/** One successful admission scan in an organizer's event check-in history. */
public record OrganizerTicketCheckInRow(
        String ticketCode,
        String bookingReference,
        String attendeeName,
        String attendeeEmail,
        LocalDateTime checkedInAt
) {
}
