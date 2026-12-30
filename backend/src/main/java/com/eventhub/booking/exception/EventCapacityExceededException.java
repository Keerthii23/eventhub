package com.eventhub.booking.exception;

/** Raised when a reservation would exceed the event's remaining capacity. */
public class EventCapacityExceededException extends RuntimeException {

    public EventCapacityExceededException(String message) {
        super(message);
    }

    public EventCapacityExceededException(Long eventId, long remainingCapacity) {
        super("Requested tickets exceed remaining capacity for event " + eventId
                + "; remaining capacity: " + Math.max(remainingCapacity, 0));
    }
}
