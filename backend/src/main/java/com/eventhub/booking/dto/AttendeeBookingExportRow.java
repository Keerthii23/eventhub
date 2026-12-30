package com.eventhub.booking.dto;

import com.eventhub.booking.domain.BookingStatus;
import java.time.LocalDateTime;

/** Export-safe summary fields for one booking owned by the authenticated attendee. */
public record AttendeeBookingExportRow(
        String bookingReference,
        String eventTitle,
        int quantity,
        BookingStatus status,
        LocalDateTime bookedAt,
        String eventVenue,
        LocalDateTime eventStartAt
) {
    public AttendeeBookingExportRow(String bookingReference, String eventTitle, int quantity,
            BookingStatus status, LocalDateTime bookedAt) {
        this(bookingReference, eventTitle, quantity, status, bookedAt, "", null);
    }
}
