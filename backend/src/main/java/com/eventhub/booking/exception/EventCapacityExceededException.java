package com.eventhub.booking.exception;

/** Raised when a reservation would exceed the event's remaining capacity. */
public class EventCapacityExceededException extends RuntimeException {

    public EventCapacityExceededException(Long eventId, int remainingCapacity) {
        super("Requested tickets exceed remaining capacity for event " + eventId
                + "; remaining capacity: " + remainingCapacity);
    }
}
