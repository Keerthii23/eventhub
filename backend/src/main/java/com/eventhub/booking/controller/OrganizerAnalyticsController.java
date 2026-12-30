package com.eventhub.booking.controller;

import com.eventhub.booking.dto.OrganizerEventAnalytics;
import com.eventhub.booking.service.OrganizerAnalyticsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Organizer-only endpoint for event attendance and capacity analytics. */
@RestController
@RequestMapping("/api/v1/organizer/events/{eventId}/analytics")
public class OrganizerAnalyticsController {

    private final OrganizerAnalyticsService analyticsService;

    public OrganizerAnalyticsController(OrganizerAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping
    public OrganizerEventAnalytics getEventAnalytics(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer) {
        return analyticsService.getEventAnalytics(eventId, organizer.getUsername());
    }
}
