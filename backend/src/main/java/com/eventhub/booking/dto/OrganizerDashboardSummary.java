package com.eventhub.booking.dto;

/** Aggregate event, booking, and ticket metrics for one authenticated organizer. */
public record OrganizerDashboardSummary(
        long totalEvents,
        long draftEvents,
        long publishedEvents,
        long cancelledEvents,
        long totalCapacity,
        long confirmedBookings,
        long cancelledBookings,
        long registeredAttendees,
        long activeTickets,
        long checkedInTickets,
        long remainingCapacity,
        java.math.BigDecimal capacityUtilizationPercentage
) {
}
