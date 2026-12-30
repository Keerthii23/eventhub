package com.eventhub.event.service;

import com.eventhub.event.dto.CreateEventRequest;
import com.eventhub.event.dto.EventResponse;
import com.eventhub.event.dto.UpdateEventRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Application operations for discovering events and managing organizer-owned events. */
public interface EventService {
    EventResponse createEvent(CreateEventRequest request, String organizerEmail);
    EventResponse updateEvent(Long eventId, UpdateEventRequest request, String organizerEmail);
    EventResponse getEvent(Long eventId);
    Page<EventResponse> getPublishedEvents(String search, Pageable pageable);
    Page<EventResponse> getOrganizerEvents(String organizerEmail, Pageable pageable);
    EventResponse publishEvent(Long eventId, String organizerEmail);
    EventResponse cancelEvent(Long eventId, String organizerEmail);
}
