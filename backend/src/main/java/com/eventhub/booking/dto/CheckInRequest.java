package com.eventhub.booking.dto;

import jakarta.validation.constraints.NotBlank;

/** Request carrying the ticket code scanned at the event entrance. */
public record CheckInRequest(
        @NotBlank(message = "Ticket code is required")
        String ticketCode
) {
}
