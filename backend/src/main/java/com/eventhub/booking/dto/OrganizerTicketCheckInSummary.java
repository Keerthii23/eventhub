package com.eventhub.booking.dto;

/** Ticket lifecycle totals for one event owned by the requesting organizer. */
public record OrganizerTicketCheckInSummary(
        Long eventId,
        long activeTickets,
        long checkedInTickets,
        long voidTickets
) {
    public long totalTickets() {
        return activeTickets + checkedInTickets + voidTickets;
    }
}
