package com.eventhub.booking.dto;

import com.eventhub.booking.domain.BookingStatus;

import java.time.LocalDateTime;

/** Public booking confirmation details. */
public record BookingResponse(
        Long id,
        String bookingReference,
        Long eventId,
        String eventTitle,
        String attendeeName,
        String attendeeEmail,
        int quantity,
        BookingStatus status,
        LocalDateTime bookedAt
) {
}
