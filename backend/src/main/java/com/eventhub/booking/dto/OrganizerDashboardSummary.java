package com.eventhub.booking.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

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
        BigDecimal capacityUtilizationPercentage
) {
    /** Returns checked-in tickets as a percentage of all active tickets. */
    public BigDecimal ticketCheckInRatePercentage() {
        return percentage(checkedInTickets, checkedInTickets + activeTickets);
    }

    /** Returns cancelled bookings as a percentage of all recorded bookings. */
    public BigDecimal bookingCancellationRatePercentage() {
        return percentage(cancelledBookings, confirmedBookings + cancelledBookings);
    }

    private static BigDecimal percentage(long numerator, long denominator) {
        if (denominator <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(numerator)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }
}
