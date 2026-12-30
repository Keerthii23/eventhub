package com.eventhub.event.service;

import com.eventhub.event.dto.CreateEventRequest;
import com.eventhub.event.dto.EventResponse;
import com.eventhub.event.dto.UpdateEventRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Application operations for managing and discovering events. */
public interface EventService {

    EventResponse createEvent(CreateEventRequest request);

    EventResponse updateEvent(Long eventId, UpdateEventRequest request);

    EventResponse getEvent(Long eventId);

    Page<EventResponse> getPublishedEvents(String search, Pageable pageable);

    EventResponse publishEvent(Long eventId);

    EventResponse cancelEvent(Long eventId);
}
