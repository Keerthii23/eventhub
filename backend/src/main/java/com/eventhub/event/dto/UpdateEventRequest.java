package com.eventhub.event.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** Complete editable event details supplied by an organizer. */
public record UpdateEventRequest(
        @NotBlank @Size(max = 150) String title,
        @Size(max = 2000) String description,
        @NotBlank @Size(max = 200) String venue,
        @NotNull LocalDateTime startAt,
        @NotNull LocalDateTime endAt,
        @Min(1) int capacity
) {
    @AssertTrue(message = "Event end time must be after its start time")
    public boolean hasValidSchedule() {
        return startAt == null || endAt == null || endAt.isAfter(startAt);
    }
}
