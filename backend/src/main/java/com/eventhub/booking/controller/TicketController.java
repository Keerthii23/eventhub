package com.eventhub.booking.controller;

import com.eventhub.booking.dto.CheckInRequest;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.TicketResponse;
import com.eventhub.booking.dto.AttendeeTicketStatusSummary;
import com.eventhub.booking.service.TicketService;
import com.eventhub.booking.export.AttendeeTicketCsvExporter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

/** Authenticated endpoint used by event staff to validate attendee admission. */
@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/booking/{bookingId}")
    public List<TicketResponse> getBookingTickets(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserDetails attendee,
            @RequestParam(required = false) TicketStatus status) {
        return ticketService.getBookingTickets(bookingId, attendee.getUsername(), status);
    }

    @GetMapping("/booking/{bookingId}/summary")
    public AttendeeTicketStatusSummary getBookingTicketSummary(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserDetails attendee) {
        List<TicketResponse> tickets = ticketService.getBookingTickets(bookingId, attendee.getUsername());
        long active = tickets.stream().filter(ticket -> ticket.status() == TicketStatus.ACTIVE).count();
        long used = tickets.stream().filter(ticket -> ticket.status() == TicketStatus.USED).count();
        long voided = tickets.stream().filter(ticket -> ticket.status() == TicketStatus.VOID).count();
        return new AttendeeTicketStatusSummary(bookingId, tickets.size(), active, used, voided);
    }

    @GetMapping("/booking/{bookingId}/page")
    public Page<TicketResponse> getBookingTicketsPage(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserDetails attendee,
            @RequestParam(required = false) TicketStatus status,
            @PageableDefault(size = 20, sort = "issuedAt") Pageable pageable) {
        return ticketService.getBookingTicketsPage(
                bookingId, attendee.getUsername(), status, pageable);
    }

    @GetMapping(value = "/booking/{bookingId}/export", produces = "text/csv")
    public ResponseEntity<byte[]> exportBookingTickets(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserDetails attendee,
            @RequestParam(required = false) TicketStatus status) {
        byte[] csv = AttendeeTicketCsvExporter.export(
                ticketService.getBookingTickets(bookingId, attendee.getUsername(), status));
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"booking-" + bookingId + "-tickets.csv\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(csv);
    }

    @PatchMapping("/check-in")
    public TicketResponse checkIn(@Valid @RequestBody CheckInRequest request,
                                  @AuthenticationPrincipal UserDetails organizer) {
        return ticketService.checkIn(request.ticketCode(), organizer.getUsername());
    }
}
