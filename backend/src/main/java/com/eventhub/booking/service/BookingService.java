package com.eventhub.booking.service;

import com.eventhub.booking.dto.BookingResponse;
import com.eventhub.booking.dto.CreateBookingRequest;

/** Application operations for attendee-owned reservations. */
public interface BookingService {

    BookingResponse createBooking(CreateBookingRequest request, String authenticatedEmail);

    BookingResponse getBooking(Long bookingId, String authenticatedEmail);

    BookingResponse cancelBooking(Long bookingId, String authenticatedEmail);
}
