package com.eventhub.booking.controller;

import com.eventhub.booking.dto.AttendeeBookingExportRow;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingControllerTests {

    @Test
    void passesStatusFilterWithAuthenticatedAttendeeIdentity() {
        BookingService bookingService = mock(BookingService.class);
        UserDetails attendee = mock(UserDetails.class);
        when(attendee.getUsername()).thenReturn("attendee@example.com");
        var pageable = PageRequest.of(0, 10);
        when(bookingService.searchMyBookings("attendee@example.com", BookingStatus.CONFIRMED, "summit", null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));
        BookingController controller = new BookingController(bookingService);

        var response = controller.getMyBookings(attendee, BookingStatus.CONFIRMED, "summit", null, null, pageable);

        assertThat(response.getContent()).isEmpty();
        verify(bookingService).searchMyBookings("attendee@example.com", BookingStatus.CONFIRMED, "summit", null, null, pageable);
    }

    @Test
    void streamsTheAuthenticatedAttendeesBookingHistoryAsCsv() throws Exception {
        BookingService bookingService = mock(BookingService.class);
        UserDetails attendee = mock(UserDetails.class);
        when(attendee.getUsername()).thenReturn("attendee@example.com");
        var row = new AttendeeBookingExportRow(
                "booking-123", "Developer Summit", 2, BookingStatus.CONFIRMED, LocalDateTime.parse("2026-12-30T10:00:00"));
        when(bookingService.exportMyBookings(
                org.mockito.ArgumentMatchers.eq("attendee@example.com"),
                org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PageImpl<>(List.of(row), PageRequest.of(0, 500), 1));
        BookingController controller = new BookingController(bookingService);

        var response = controller.exportMyBookings(attendee);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        response.getBody().writeTo(output);
        String csv = output.toString(java.nio.charset.StandardCharsets.UTF_8);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getContentType().toString()).isEqualTo("text/csv;charset=UTF-8");
        assertThat(response.getHeaders().getFirst("Content-Disposition"))
                .contains("attachment")
                .contains("eventhub-my-bookings.csv");
        assertThat(response.getHeaders().getCacheControl()).isEqualTo("no-store");
        assertThat(csv).contains("\"booking_reference\",\"event_title\",\"event_venue\",\"event_start_at\",\"ticket_quantity\",\"booking_status\",\"booked_at\"")
                .contains("\"booking-123\",\"Developer Summit\",\"\",\"\",\"2\",\"CONFIRMED\"");
        verify(bookingService).exportMyBookings(
                org.mockito.ArgumentMatchers.eq("attendee@example.com"),
                org.mockito.ArgumentMatchers.any());
    }
}
