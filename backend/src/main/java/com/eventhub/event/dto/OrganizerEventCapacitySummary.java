package com.eventhub.event.dto;

import java.math.BigDecimal;

/** Capacity and confirmed-attendee totals for an organizer-owned event. */
public record OrganizerEventCapacitySummary(
        Long eventId,
        int capacity,
        long confirmedAttendees,
        long remainingCapacity,
        BigDecimal utilizationPercentage
) {
}
