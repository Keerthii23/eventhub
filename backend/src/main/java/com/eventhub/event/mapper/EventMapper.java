package com.eventhub.event.mapper;

import com.eventhub.event.domain.Event;
import com.eventhub.event.dto.CreateEventRequest;
import com.eventhub.event.dto.EventResponse;
import com.eventhub.event.dto.UpdateEventRequest;
import org.springframework.stereotype.Component;

/** Converts between event domain objects and API-facing DTOs. */
@Component
public class EventMapper {

    public Event toEntity(CreateEventRequest request) {
        return new Event(
                request.title(),
                request.description(),
                request.venue(),
                request.startAt(),
                request.endAt(),
                request.capacity()
        );
    }

    public void updateEntity(Event event, UpdateEventRequest request) {
        event.setTitle(request.title());
        event.setDescription(request.description());
        event.setVenue(request.venue());
        event.setStartAt(request.startAt());
        event.setEndAt(request.endAt());
        event.setCapacity(request.capacity());
    }

    public EventResponse toResponse(Event event) {
        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getVenue(),
                event.getStartAt(),
                event.getEndAt(),
                event.getCapacity(),
                event.getStatus(),
                event.getCreatedAt(),
                event.getUpdatedAt(),
                event.getOrganizer() == null ? null : event.getOrganizer().getFullName()
        );
    }
}
