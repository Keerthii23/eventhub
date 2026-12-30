package com.eventhub.booking.controller;

import com.eventhub.booking.dto.OrganizerTicketCheckInSummary;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.OrganizerTicketCheckInRow;
import com.eventhub.booking.dto.OrganizerTicketLookupResponse;
import com.eventhub.booking.dto.OrganizerTicketExportRow;
import com.eventhub.booking.dto.BatchTicketCheckInRequest;
import com.eventhub.booking.dto.TicketCheckInBatchResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import com.eventhub.booking.export.OrganizerTicketCsvExporter;
import com.eventhub.booking.export.OrganizerTicketCheckInCsvExporter;
import com.eventhub.booking.service.TicketService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/** Organizer-only ticket lifecycle and manifest operations for an individual event. */
@RestController
@RequestMapping("/api/v1/organizer/events/{eventId}/tickets")
public class OrganizerTicketController {

    private final TicketService ticketService;

    public OrganizerTicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/check-ins")
    public Page<OrganizerTicketCheckInRow> getCheckInHistory(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @PageableDefault(size = 25, sort = "checkedInAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("The start date must be on or before the end date.");
        }
        return ticketService.getEventCheckInHistory(
                eventId, organizer.getUsername(),
                fromDate == null ? null : fromDate.atStartOfDay(),
                toDate == null ? null : toDate.plusDays(1).atStartOfDay(), pageable);
    }

    @GetMapping("/check-in-summary")
    public OrganizerTicketCheckInSummary getCheckInSummary(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer) {
        return ticketService.getEventCheckInSummary(eventId, organizer.getUsername());
    }

    @PostMapping("/check-in/batch")
    public TicketCheckInBatchResult checkInBatch(
            @PathVariable Long eventId,
            @Valid @RequestBody BatchTicketCheckInRequest request,
            @AuthenticationPrincipal UserDetails organizer) {
        return ticketService.checkInBatch(eventId, request.ticketCodes(), organizer.getUsername());
    }

    @GetMapping("/lookup/{ticketCode}")
    public OrganizerTicketLookupResponse lookupTicket(
            @PathVariable Long eventId,
            @PathVariable String ticketCode,
            @AuthenticationPrincipal UserDetails organizer) {
        return ticketService.getTicketDetails(eventId, ticketCode, organizer.getUsername());
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<StreamingResponseBody> exportManifest(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer,
            @RequestParam(required = false) TicketStatus status) {
        StreamingResponseBody stream = output -> {
            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(output, StandardCharsets.UTF_8))) {
                OrganizerTicketCsvExporter.writeHeader(writer);
                int pageNumber = 0;
                Page<OrganizerTicketExportRow> page;
                do {
                    Pageable pageable = PageRequest.of(pageNumber, 500,
                            Sort.by(Sort.Direction.ASC, "issuedAt"));
                    page = ticketService.getEventTicketManifestPage(
                            eventId, organizer.getUsername(), status, pageable);
                    OrganizerTicketCsvExporter.writeRows(writer, page.getContent());
                    pageNumber++;
                } while (page.hasNext());
            }
        };
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"event-" + eventId + "-ticket-manifest.csv\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(stream);
    }
    @GetMapping(value = "/check-ins/export", produces = "text/csv")
    public ResponseEntity<StreamingResponseBody> exportCheckInHistory(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("The start date must be on or before the end date.");
        }
        StreamingResponseBody stream = output -> {
            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(output, StandardCharsets.UTF_8))) {
                OrganizerTicketCheckInCsvExporter.writeHeader(writer);
                int pageNumber = 0;
                Page<OrganizerTicketCheckInRow> page;
                do {
                    Pageable pageable = PageRequest.of(pageNumber, 500,
                            Sort.by(Sort.Direction.DESC, "checkedInAt"));
                    page = ticketService.getEventCheckInHistory(eventId, organizer.getUsername(),
                            fromDate == null ? null : fromDate.atStartOfDay(),
                            toDate == null ? null : toDate.plusDays(1).atStartOfDay(), pageable);
                    OrganizerTicketCheckInCsvExporter.writeRows(writer, page.getContent());
                    pageNumber++;
                } while (page.hasNext());
            }
        };
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"event-" + eventId + "-check-in-history.csv\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(stream);
    }

}