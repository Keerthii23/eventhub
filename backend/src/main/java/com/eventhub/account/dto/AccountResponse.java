package com.eventhub.account.dto;

import com.eventhub.account.domain.AccountRole;

import java.time.LocalDateTime;

/** Safe account representation that never exposes password hashes. */
public record AccountResponse(
        Long id,
        String fullName,
        String email,
        AccountRole role,
        LocalDateTime createdAt) {
}
