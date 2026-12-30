package com.eventhub.booking.controller;

import com.eventhub.booking.dto.OrganizerEventAnalytics;
import com.eventhub.booking.export.OrganizerEventAnalyticsCsvExporter;
import com.eventhub.booking.service.OrganizerAnalyticsService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> exportEventAnalytics(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer) {
        OrganizerEventAnalytics analytics = analyticsService.getEventAnalytics(
                eventId, organizer.getUsername());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("eventhub-event-" + eventId + "-analytics.csv")
                .build());
        headers.setCacheControl("no-store");

        return ResponseEntity.ok()
                .headers(headers)
                .body(OrganizerEventAnalyticsCsvExporter.export(analytics));
    }
}
