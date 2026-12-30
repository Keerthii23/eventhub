package com.eventhub.booking.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Validated attendee details required to reserve event capacity. */
public record CreateBookingRequest(
        @NotNull @Min(1) Long eventId,
        @NotBlank @Size(max = 120) String attendeeName,
        @NotBlank @Email @Size(max = 254) String attendeeEmail,
        @Min(1) int quantity
) {
}
