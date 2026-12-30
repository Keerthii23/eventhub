package com.eventhub.booking.dto;

import java.util.List;

/** Per-ticket outcomes for a single organizer batch check-in request. */
public record TicketCheckInBatchResult(
        int totalRequested,
        int successful,
        int failed,
        List<TicketCheckInBatchItem> results
) {
    public record TicketCheckInBatchItem(
            String ticketCode,
            boolean success,
            String status,
            String message
    ) {
    }
}
