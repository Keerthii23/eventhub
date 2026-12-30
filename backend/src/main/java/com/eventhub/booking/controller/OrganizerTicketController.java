package com.eventhub.booking.controller;

import com.eventhub.booking.dto.OrganizerTicketCheckInSummary;
import com.eventhub.booking.service.TicketService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Organizer-only ticket lifecycle summary for an individual event. */
@RestController
@RequestMapping("/api/v1/organizer/events/{eventId}/tickets")
public class OrganizerTicketController {

    private final TicketService ticketService;

    public OrganizerTicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/check-in-summary")
    public OrganizerTicketCheckInSummary getCheckInSummary(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer) {
        return ticketService.getEventCheckInSummary(eventId, organizer.getUsername());
    }
}
