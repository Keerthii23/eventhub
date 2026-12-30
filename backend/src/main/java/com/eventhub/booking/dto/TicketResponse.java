package com.eventhub.booking.dto;

import com.eventhub.booking.domain.TicketStatus;

import java.time.LocalDateTime;

/** Safe ticket details returned with an attendee booking confirmation or check-in. */
public record TicketResponse(
        String ticketCode,
        TicketStatus status,
        LocalDateTime issuedAt,
        LocalDateTime checkedInAt
) {
}
