package com.eventhub.account.exception;

/** Raised when a registration email is already associated with an account. */
public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException(String email) {
        super("An account with email " + email + " is already registered");
    }
}
