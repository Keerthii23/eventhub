package com.eventhub.booking.controller;

import com.eventhub.booking.dto.OrganizerEventAnalytics;
import com.eventhub.booking.export.OrganizerEventAnalyticsCsvExporter;
import com.eventhub.booking.service.OrganizerAnalyticsService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Organizer-only endpoints for event attendance and capacity analytics. */
@RestController
@RequestMapping("/api/v1/organizer/events/{eventId}/analytics")
public class OrganizerAnalyticsController {

    private static final MediaType CSV_MEDIA_TYPE = MediaType.parseMediaType("text/csv");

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
        OrganizerEventAnalytics analytics =
                analyticsService.getEventAnalytics(eventId, organizer.getUsername());
        byte[] csv = OrganizerEventAnalyticsCsvExporter.export(analytics);

        return ResponseEntity.ok()
                .contentType(CSV_MEDIA_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"eventhub-event-" + eventId + "-analytics.csv\"")
                .cacheControl(CacheControl.noStore())
                .body(csv);
    }
}
