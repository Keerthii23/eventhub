package com.eventhub.booking.controller;

import com.eventhub.booking.dto.BookingResponse;
import com.eventhub.booking.service.BookingService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only attendee reservation view for the organizer who owns an event. */
@RestController
@RequestMapping("/api/v1/organizer/events/{eventId}/bookings")
public class OrganizerBookingController {
    private final BookingService bookingService;

    public OrganizerBookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public Page<BookingResponse> getEventBookings(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer,
            @PageableDefault(size = 20, sort = "bookedAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return bookingService.getEventBookings(eventId, organizer.getUsername(), pageable);
    }
}
