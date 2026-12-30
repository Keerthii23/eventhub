package com.eventhub.booking.service;

import com.eventhub.booking.dto.BookingResponse;
import com.eventhub.booking.dto.CreateBookingRequest;

/** Application operations for attendee reservations. */
public interface BookingService {

    BookingResponse createBooking(CreateBookingRequest request);

    BookingResponse getBooking(Long bookingId);

    BookingResponse cancelBooking(Long bookingId);
}
