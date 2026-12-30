package com.eventhub.booking.service;

import com.eventhub.booking.dto.TicketResponse;

/** Application operations for validating and checking in issued tickets. */
public interface TicketService {

    TicketResponse checkIn(String ticketCode);
}
