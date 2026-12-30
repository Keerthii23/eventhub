package com.eventhub.booking.service;

import com.eventhub.booking.dto.BookingResponse;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.dto.AttendeeBookingExportRow;
import com.eventhub.booking.dto.CreateBookingRequest;
import com.eventhub.booking.dto.OrganizerAttendeeExportRow;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Application operations for attendee-owned reservations. */
public interface BookingService {
    com.eventhub.booking.dto.AttendeeBookingSummary getMyBookingSummary(String authenticatedEmail);

    BookingResponse createBooking(CreateBookingRequest request, String authenticatedEmail);

    Page<BookingResponse> getMyBookings(String authenticatedEmail, Pageable pageable);

    Page<BookingResponse> getMyBookings(String authenticatedEmail, BookingStatus status, Pageable pageable);

    Page<BookingResponse> searchMyBookings(String authenticatedEmail, BookingStatus status, String search, Pageable pageable);
    Page<BookingResponse> searchMyBookings(String authenticatedEmail, BookingStatus status, String search,
                                           LocalDate fromDate, LocalDate toDate, Pageable pageable);

    Page<AttendeeBookingExportRow> exportMyBookings(String authenticatedEmail, Pageable pageable);

    Page<BookingResponse> getEventBookings(Long eventId, String organizerEmail, Pageable pageable);

    Page<BookingResponse> getEventBookings(
            Long eventId, String organizerEmail, BookingStatus status, Pageable pageable);

    Page<BookingResponse> searchEventBookings(
            Long eventId, String organizerEmail, BookingStatus status, String search, Pageable pageable);
    Page<BookingResponse> searchEventBookings(
            Long eventId, String organizerEmail, BookingStatus status, String search,
            LocalDate fromDate, LocalDate toDate, Pageable pageable);

    Page<OrganizerAttendeeExportRow> exportEventAttendees(Long eventId, String organizerEmail, Pageable pageable);
    Page<OrganizerAttendeeExportRow> exportEventAttendees(
            Long eventId, String organizerEmail, BookingStatus status, Pageable pageable);
    Page<OrganizerAttendeeExportRow> exportEventAttendees(
            Long eventId, String organizerEmail, BookingStatus status,
            LocalDate fromDate, LocalDate toDate, Pageable pageable);

    BookingResponse getBooking(Long bookingId, String authenticatedEmail);

    BookingResponse cancelBooking(Long bookingId, String authenticatedEmail);
}
