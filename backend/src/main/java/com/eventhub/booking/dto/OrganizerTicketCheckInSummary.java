package com.eventhub.booking.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Ticket lifecycle totals and derived admission metrics for one organizer-owned event. */
public record OrganizerTicketCheckInSummary(
        Long eventId,
        long activeTickets,
        long checkedInTickets,
        long voidTickets
) {
    public long totalTickets() {
        return activeTickets + checkedInTickets + voidTickets;
    }

    /** Percentage of all issued tickets that have been checked in, rounded to two decimals. */
    public BigDecimal checkedInPercentage() {
        long total = totalTickets();
        if (total == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(checkedInTickets)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    /** Tickets still available for admission. */
    public long remainingTickets() {
        return activeTickets;
    }
}
