package com.eventhub.booking.controller;

import com.eventhub.booking.dto.CheckInRequest;
import com.eventhub.booking.dto.TicketResponse;
import com.eventhub.booking.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Authenticated endpoint used by event staff to validate attendee admission. */
@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PatchMapping("/check-in")
    public TicketResponse checkIn(@Valid @RequestBody CheckInRequest request,
                                  @AuthenticationPrincipal UserDetails organizer) {
        return ticketService.checkIn(request.ticketCode(), organizer.getUsername());
    }
}
