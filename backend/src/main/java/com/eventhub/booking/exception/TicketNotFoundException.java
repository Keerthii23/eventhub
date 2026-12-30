package com.eventhub.booking.exception;

/** Raised when a ticket code does not identify an issued ticket. */
public class TicketNotFoundException extends RuntimeException {

    public TicketNotFoundException(String ticketCode) {
        super("Ticket not found with code: " + ticketCode);
    }
}
