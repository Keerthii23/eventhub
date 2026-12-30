package com.eventhub.booking.dto;

import com.eventhub.booking.domain.BookingStatus;

import java.time.LocalDateTime;
import java.util.List;

/** Public booking confirmation details and its individual admission tickets. */
public record BookingResponse(
        Long id,
        String bookingReference,
        Long eventId,
        String eventTitle,
        String attendeeName,
        String attendeeEmail,
        int quantity,
        BookingStatus status,
        LocalDateTime bookedAt,
        List<TicketResponse> tickets
) {
}
