package com.eventhub.booking.dto;

import com.eventhub.event.domain.EventStatus;

/** Aggregated attendance and capacity figures for an organizer-owned event. */
public record OrganizerEventAnalytics(
        Long eventId,
        String eventTitle,
        EventStatus eventStatus,
        int capacity,
        long confirmedBookings,
        long cancelledBookings,
        long registeredAttendees,
        long activeTickets,
        long checkedInTickets,
        long remainingCapacity,
        java.math.BigDecimal checkInRatePercentage,
        java.math.BigDecimal cancellationRatePercentage
) {
    public OrganizerEventAnalytics(Long eventId, String eventTitle, EventStatus eventStatus,
            int capacity, long confirmedBookings, long cancelledBookings, long registeredAttendees,
            long activeTickets, long checkedInTickets, long remainingCapacity,
            java.math.BigDecimal checkInRatePercentage) {
        this(eventId, eventTitle, eventStatus, capacity, confirmedBookings, cancelledBookings,
                registeredAttendees, activeTickets, checkedInTickets, remainingCapacity,
                checkInRatePercentage, java.math.BigDecimal.ZERO);
    }
}
