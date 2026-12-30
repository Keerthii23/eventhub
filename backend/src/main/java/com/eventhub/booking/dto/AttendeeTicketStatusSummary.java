package com.eventhub.booking.dto;

/** Ticket totals grouped by lifecycle status for one attendee-owned booking. */
public record AttendeeTicketStatusSummary(
        Long bookingId,
        long totalTickets,
        long activeTickets,
        long usedTickets,
        long voidTickets
) {
}
