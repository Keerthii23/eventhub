package com.eventhub.booking.controller;

import com.eventhub.booking.dto.OrganizerTicketCheckInSummary;
import com.eventhub.booking.dto.OrganizerTicketLookupResponse;
import com.eventhub.booking.export.OrganizerTicketCsvExporter;
import com.eventhub.booking.service.TicketService;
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

import java.nio.charset.StandardCharsets;

/** Organizer-only ticket lifecycle and manifest operations for an individual event. */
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

    @GetMapping("/lookup/{ticketCode}")
    public OrganizerTicketLookupResponse lookupTicket(
            @PathVariable Long eventId,
            @PathVariable String ticketCode,
            @AuthenticationPrincipal UserDetails organizer) {
        return ticketService.getTicketDetails(eventId, ticketCode, organizer.getUsername());
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> exportManifest(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer) {
        byte[] csv = OrganizerTicketCsvExporter.export(
                ticketService.getEventTicketManifest(eventId, organizer.getUsername()));
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename("event-" + eventId + "-ticket-manifest.csv", StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(csv);
    }
}
