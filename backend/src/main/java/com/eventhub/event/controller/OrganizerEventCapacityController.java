package com.eventhub.event.controller;

import com.eventhub.event.dto.OrganizerEventCapacitySummary;
import com.eventhub.event.service.EventService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only capacity reporting for the authenticated event organizer. */
@RestController
@RequestMapping("/api/v1/organizer/events/{eventId}/capacity")
public class OrganizerEventCapacityController {

    private final EventService eventService;

    public OrganizerEventCapacityController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public OrganizerEventCapacitySummary getCapacity(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer) {
        return eventService.getOrganizerEventCapacity(eventId, organizer.getUsername());
    }
}
