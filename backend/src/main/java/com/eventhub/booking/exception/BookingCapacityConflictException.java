package com.eventhub.booking.exception;

/** Raised when an event has insufficient remaining ticket capacity. */
public class BookingCapacityConflictException extends RuntimeException {

    public BookingCapacityConflictException(Long eventId, int remainingCapacity) {
        super("Requested tickets exceed remaining capacity for event " + eventId
                + "; remaining capacity: " + remainingCapacity);
    }
}
