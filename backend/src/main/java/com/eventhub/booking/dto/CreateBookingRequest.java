package com.eventhub.booking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Validated event and quantity supplied by an authenticated attendee. */
public record CreateBookingRequest(
        @NotNull @Min(1) Long eventId,
        @Min(1) int quantity
) {
}
