package com.eventhub.booking.dto;

/** Aggregate booking and seat totals for the authenticated attendee. */
public record AttendeeBookingSummary(
        long confirmedBookings,
        long cancelledBookings,
        long confirmedSeats,
        long cancelledSeats
) {
    public long totalBookings() { return confirmedBookings + cancelledBookings; }
}
