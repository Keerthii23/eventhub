package com.eventhub.booking.controller;

import com.eventhub.booking.dto.BookingResponse;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.dto.OrganizerAttendeeExportRow;
import com.eventhub.booking.service.BookingService;
import com.eventhub.booking.support.BookingDateRangeValidator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** Read-only attendee reservation view and export for the organizer who owns an event. */
@RestController
@RequestMapping("/api/v1/organizer/events/{eventId}/bookings")
public class OrganizerBookingController {
    private static final int EXPORT_PAGE_SIZE = 500;

    private final BookingService bookingService;

    public OrganizerBookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public Page<BookingResponse> getEventBookings(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @PageableDefault(size = 20, sort = "bookedAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        BookingDateRangeValidator.validate(fromDate, toDate);
        return bookingService.searchEventBookings(
                eventId, organizer.getUsername(), status, search, fromDate, toDate, pageable);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<StreamingResponseBody> exportEventAttendees(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("The start date must be on or before the end date.");
        }
        StreamingResponseBody stream = output -> {
            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(output, StandardCharsets.UTF_8))) {
                writer.write("booking_reference,attendee_name,attendee_email,ticket_quantity,booking_status,booked_at");
                writer.newLine();

                int pageNumber = 0;
                Page<OrganizerAttendeeExportRow> page;
                do {
                    Pageable pageable = PageRequest.of(pageNumber, EXPORT_PAGE_SIZE,
                            Sort.by(Sort.Direction.DESC, "bookedAt"));
                    page = bookingService.exportEventAttendees(eventId, organizer.getUsername(), status, fromDate, toDate, pageable);
                    for (OrganizerAttendeeExportRow row : page.getContent()) {
                        writeCsvRow(writer, row);
                    }
                    pageNumber++;
                } while (page.hasNext());
            }
        };

        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"event-" + eventId + "-attendees.csv\"")
                .body(stream);
    }

    private static void writeCsvRow(BufferedWriter writer, OrganizerAttendeeExportRow row)
            throws IOException {
        writer.write(csv(row.bookingReference()));
        writer.write(',');
        writer.write(csv(row.attendeeName()));
        writer.write(',');
        writer.write(csv(row.attendeeEmail()));
        writer.write(',');
        writer.write(Integer.toString(row.quantity()));
        writer.write(',');
        writer.write(csv(row.status().name()));
        writer.write(',');
        writer.write(csv(row.bookedAt().toString()));
        writer.newLine();
    }

    private static String csv(String value) {
        String safeValue = value == null ? "" : value;
        String firstMeaningfulCharacter = safeValue.stripLeading();
        if (!firstMeaningfulCharacter.isEmpty()
                && "=+-@".indexOf(firstMeaningfulCharacter.charAt(0)) >= 0) {
            safeValue = "'" + safeValue;
        }
        return "\"" + safeValue.replace("\"", "\"\"") + "\"";
    }
}
