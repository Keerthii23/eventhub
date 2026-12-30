package com.eventhub.booking.exception;

/** Raised when a booking identifier does not exist. */
public class BookingNotFoundException extends RuntimeException {

    public BookingNotFoundException(Long bookingId) {
        super("Booking not found with id: " + bookingId);
    }
}
