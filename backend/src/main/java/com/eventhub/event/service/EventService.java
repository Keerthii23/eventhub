package com.eventhub.event.service;

import com.eventhub.event.dto.CreateEventRequest;
import com.eventhub.event.dto.EventResponse;
import com.eventhub.event.dto.EventAvailabilityResponse;
import com.eventhub.event.dto.OrganizerEventCapacitySummary;
import com.eventhub.event.dto.UpdateEventRequest;
import com.eventhub.event.domain.EventStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Application operations for discovering events and managing organizer-owned events. */
public interface EventService {
    EventResponse createEvent(CreateEventRequest request, String organizerEmail);
    EventResponse updateEvent(Long eventId, UpdateEventRequest request, String organizerEmail);
    EventResponse getEvent(Long eventId);
    EventAvailabilityResponse getEventAvailability(Long eventId);
    Page<EventResponse> getPublishedEvents(String search, Pageable pageable);
    Page<EventResponse> getUpcomingEvents(LocalDateTime referenceTime, Pageable pageable);
    Page<EventResponse> getPublishedEvents(String search, LocalDate fromDate, LocalDate toDate, Pageable pageable);
    Page<EventResponse> getPublishedEvents(String search, LocalDate fromDate, LocalDate toDate,
                                           Integer minCapacity, Integer maxCapacity, Pageable pageable);
    Page<EventResponse> getOrganizerEvents(String organizerEmail, Pageable pageable);
    Page<EventResponse> searchOrganizerEvents(String organizerEmail, EventStatus status, String search, Pageable pageable);
    Page<EventResponse> searchOrganizerEvents(String organizerEmail, EventStatus status, String search,
                                              LocalDate fromDate, LocalDate toDate, Pageable pageable);
    EventResponse publishEvent(Long eventId, String organizerEmail);
    EventResponse cancelEvent(Long eventId, String organizerEmail);
    void deleteDraftEvent(Long eventId, String organizerEmail);
    EventResponse duplicateEvent(Long eventId, String organizerEmail);
    EventResponse duplicateEvent(Long eventId, String organizerEmail, String customTitle);
    OrganizerEventCapacitySummary getOrganizerEventCapacity(Long eventId, String organizerEmail);
}
