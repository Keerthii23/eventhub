package com.eventhub.booking.controller;

import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.dto.BookingResponse;
import com.eventhub.booking.dto.AttendeeBookingExportRow;
import com.eventhub.booking.export.AttendeeBookingCsvExporter;
import com.eventhub.booking.dto.CreateBookingRequest;
import com.eventhub.booking.service.BookingService;
import com.eventhub.booking.support.BookingDateRangeValidator;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** HTTP endpoints for authenticated attendee reservations. */
@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {
    private static final int EXPORT_PAGE_SIZE = 500;

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse createBooking(
            @Valid @RequestBody CreateBookingRequest request,
            @AuthenticationPrincipal UserDetails attendee) {
        return bookingService.createBooking(request, attendee.getUsername());
    }

    @GetMapping("/summary")
    public com.eventhub.booking.dto.AttendeeBookingSummary getMyBookingSummary(
            @AuthenticationPrincipal UserDetails attendee) {
        return bookingService.getMyBookingSummary(attendee.getUsername());
    }

    @GetMapping
    public Page<BookingResponse> getMyBookings(
            @AuthenticationPrincipal UserDetails attendee,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @PageableDefault(size = 10, sort = "bookedAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        BookingDateRangeValidator.validate(fromDate, toDate);
        return bookingService.searchMyBookings(attendee.getUsername(), status, search, fromDate, toDate, pageable);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<StreamingResponseBody> exportMyBookings(
            @AuthenticationPrincipal UserDetails attendee) {
        StreamingResponseBody stream = output -> {
            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(output, StandardCharsets.UTF_8))) {
                AttendeeBookingCsvExporter.writeHeader(writer);
                int pageNumber = 0;
                Page<AttendeeBookingExportRow> page;
                do {
                    Pageable pageable = PageRequest.of(pageNumber, EXPORT_PAGE_SIZE,
                            Sort.by(Sort.Direction.DESC, "bookedAt"));
                    page = bookingService.exportMyBookings(attendee.getUsername(), pageable);
                    AttendeeBookingCsvExporter.writeRows(writer, page.getContent());
                    pageNumber++;
                } while (page.hasNext());
            }
        };

        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"eventhub-my-bookings.csv\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(stream);
    }

    @GetMapping("/{bookingId}")
    public BookingResponse getBooking(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserDetails attendee) {
        return bookingService.getBooking(bookingId, attendee.getUsername());
    }

    @PatchMapping("/{bookingId}/cancel")
    public BookingResponse cancelBooking(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserDetails attendee) {
        return bookingService.cancelBooking(bookingId, attendee.getUsername());
    }
}
