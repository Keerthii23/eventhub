package com.eventhub.booking.controller;

import com.eventhub.booking.dto.OrganizerDashboardSummary;
import com.eventhub.booking.export.OrganizerDashboardCsvExporter;
import com.eventhub.booking.service.OrganizerAnalyticsService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Organizer-only aggregate summary across the authenticated organizer's events. */
@RestController
@RequestMapping("/api/v1/organizer/dashboard")
public class OrganizerDashboardController {

    private final OrganizerAnalyticsService analyticsService;

    public OrganizerDashboardController(OrganizerAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping
    public OrganizerDashboardSummary getDashboardSummary(
            @AuthenticationPrincipal UserDetails organizer) {
        return analyticsService.getDashboardSummary(organizer.getUsername());
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> exportDashboardSummary(
            @AuthenticationPrincipal UserDetails organizer) {
        OrganizerDashboardSummary summary = analyticsService.getDashboardSummary(organizer.getUsername());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("eventhub-organizer-dashboard.csv")
                .build());
        headers.setCacheControl("no-store");

        return ResponseEntity.ok()
                .headers(headers)
                .body(OrganizerDashboardCsvExporter.export(summary));
    }
}
