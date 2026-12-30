package com.eventhub.booking.exception;

/** Raised when a ticket cannot be checked in from its current state. */
public class TicketStateConflictException extends RuntimeException {

    public TicketStateConflictException(String message) {
        super(message);
    }
}
