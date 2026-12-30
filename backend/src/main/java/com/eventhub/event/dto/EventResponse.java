package com.eventhub.event.dto;

import com.eventhub.event.domain.EventStatus;
import java.time.LocalDateTime;

/** Read-only event representation returned by application services. */
public record EventResponse(
        Long id, String title, String description, String venue,
        LocalDateTime startAt, LocalDateTime endAt, int capacity,
        EventStatus status, LocalDateTime createdAt, LocalDateTime updatedAt,
        String organizerName
) {
    public EventResponse(Long id, String title, String description, String venue,
            LocalDateTime startAt, LocalDateTime endAt, int capacity, EventStatus status,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        this(id, title, description, venue, startAt, endAt, capacity, status,
                createdAt, updatedAt, null);
    }
}
