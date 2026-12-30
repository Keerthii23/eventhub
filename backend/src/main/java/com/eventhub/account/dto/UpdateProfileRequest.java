package com.eventhub.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Editable fields for the authenticated account profile. */
public record UpdateProfileRequest(
        @NotBlank @Size(max = 120) String fullName) {
}
