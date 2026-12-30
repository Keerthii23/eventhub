package com.eventhub.event.exception;

/** Raised when an event identifier does not match a stored event. */
public class EventNotFoundException extends RuntimeException {

    public EventNotFoundException(Long eventId) {
        super("Event not found with id: " + eventId);
    }
}
