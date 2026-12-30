package com.eventhub.event.exception;

import java.time.LocalDateTime;
import java.util.Map;

/** Stable error payload returned by the EventHub REST API. */
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        Map<String, String> fieldErrors
) {
}
