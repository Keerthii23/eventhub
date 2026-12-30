package com.eventhub.account.dto;

import com.eventhub.account.domain.AccountRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Public registration payload; new accounts default to attendee unless organizer is requested. */
public record RegisterAccountRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        AccountRole role) {
    public RegisterAccountRequest(String fullName, String email, String password) {
        this(fullName, email, password, AccountRole.ATTENDEE);
    }
}
