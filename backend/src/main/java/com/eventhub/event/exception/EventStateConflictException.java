package com.eventhub.event.exception;

/** Raised when an event cannot move to the requested lifecycle state. */
public class EventStateConflictException extends RuntimeException {

    public EventStateConflictException(String message) {
        super(message);
    }
}
