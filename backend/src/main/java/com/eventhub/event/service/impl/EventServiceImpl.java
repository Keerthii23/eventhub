package com.eventhub.event.service.impl;

import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.dto.CreateEventRequest;
import com.eventhub.event.dto.EventResponse;
import com.eventhub.event.dto.UpdateEventRequest;
import com.eventhub.event.exception.EventNotFoundException;
import com.eventhub.event.mapper.EventMapper;
import com.eventhub.event.repository.EventRepository;
import com.eventhub.event.service.EventService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Transactional implementation of event application use cases. */
@Service
@Transactional
public class EventServiceImpl implements EventService {

    private final EventRepository eventRepository;
    private final EventMapper eventMapper;

    public EventServiceImpl(EventRepository eventRepository, EventMapper eventMapper) {
        this.eventRepository = eventRepository;
        this.eventMapper = eventMapper;
    }

    @Override
    public EventResponse createEvent(CreateEventRequest request) {
        Event event = eventMapper.toEntity(request);
        return eventMapper.toResponse(eventRepository.save(event));
    }

    @Override
    public EventResponse updateEvent(Long eventId, UpdateEventRequest request) {
        Event event = findEventOrThrow(eventId);
        eventMapper.updateEntity(event, request);
        return eventMapper.toResponse(eventRepository.save(event));
    }

    @Override
    @Transactional(readOnly = true)
    public EventResponse getEvent(Long eventId) {
        return eventMapper.toResponse(findEventOrThrow(eventId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventResponse> getPublishedEvents(String search, Pageable pageable) {
        Page<Event> events = StringUtils.hasText(search)
                ? eventRepository.findByStatusAndTitleContainingIgnoreCase(
                        EventStatus.PUBLISHED, search.trim(), pageable)
                : eventRepository.findByStatus(EventStatus.PUBLISHED, pageable);
        return events.map(eventMapper::toResponse);
    }

    @Override
    public EventResponse publishEvent(Long eventId) {
        Event event = findEventOrThrow(eventId);
        event.publish();
        return eventMapper.toResponse(eventRepository.save(event));
    }

    @Override
    public EventResponse cancelEvent(Long eventId) {
        Event event = findEventOrThrow(eventId);
        event.cancel();
        return eventMapper.toResponse(eventRepository.save(event));
    }

    private Event findEventOrThrow(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));
    }
}
