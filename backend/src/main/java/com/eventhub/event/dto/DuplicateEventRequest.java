package com.eventhub.event.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Optional title override when an organizer duplicates an event. */
public record DuplicateEventRequest(@NotBlank @Size(max = 150) String title) { }
