package com.eventhub.booking.exception;

/** Raised when a booking cannot transition from its current state. */
public class BookingStateConflictException extends RuntimeException {

    public BookingStateConflictException(String message) {
        super(message);
    }
}
