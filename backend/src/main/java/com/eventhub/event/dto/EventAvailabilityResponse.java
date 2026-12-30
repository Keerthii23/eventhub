package com.eventhub.event.dto;

import com.eventhub.event.domain.EventStatus;

/** Public seat availability snapshot for a published event. */
public record EventAvailabilityResponse(
        Long eventId,
        int capacity,
        long confirmedSeats,
        long availableSeats,
        EventStatus status,
        java.math.BigDecimal occupancyPercentage
) {
}
