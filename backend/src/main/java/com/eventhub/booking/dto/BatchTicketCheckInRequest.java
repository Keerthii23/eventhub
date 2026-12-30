package com.eventhub.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Bounded list of ticket codes submitted for one event's check-in desk. */
public record BatchTicketCheckInRequest(
        @NotEmpty
        @Size(max = 200)
        List<@NotBlank @Size(max = 64) String> ticketCodes
) {
}
