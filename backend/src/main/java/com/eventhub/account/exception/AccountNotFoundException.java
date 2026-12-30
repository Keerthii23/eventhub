package com.eventhub.account.exception;

/** Raised when an authenticated account cannot be resolved. */
public class AccountNotFoundException extends RuntimeException {

    public AccountNotFoundException(String email) {
        super("Account not found for authenticated email " + email);
    }
}
