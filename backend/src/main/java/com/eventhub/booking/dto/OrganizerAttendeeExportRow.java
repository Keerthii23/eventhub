package com.eventhub.booking.dto;

import com.eventhub.booking.domain.BookingStatus;

import java.time.LocalDateTime;

/** Minimal attendee and reservation fields intended for organizer CSV exports. */
public record OrganizerAttendeeExportRow(
        String bookingReference,
        String attendeeName,
        String attendeeEmail,
        int quantity,
        BookingStatus status,
        LocalDateTime bookedAt
) {
}
