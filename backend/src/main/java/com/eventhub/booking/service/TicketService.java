package com.eventhub.booking.service;

import com.eventhub.booking.dto.OrganizerTicketCheckInSummary;
import com.eventhub.booking.dto.TicketResponse;

/** Application operations for validating and checking in organizer-owned tickets. */
public interface TicketService {
    TicketResponse checkIn(String ticketCode, String organizerEmail);

    OrganizerTicketCheckInSummary getEventCheckInSummary(Long eventId, String organizerEmail);
}
