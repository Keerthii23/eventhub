package com.eventhub.account.exception;

/** Raised when a password change cannot be completed safely. */
public class PasswordChangeRejectedException extends RuntimeException {
    public PasswordChangeRejectedException(String message) { super(message); }
}
