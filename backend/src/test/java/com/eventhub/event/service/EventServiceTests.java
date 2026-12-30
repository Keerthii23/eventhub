package com.eventhub.event.service;

import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.dto.CreateEventRequest;
import com.eventhub.event.dto.EventResponse;
import com.eventhub.event.exception.EventNotFoundException;
import com.eventhub.event.mapper.EventMapper;
import com.eventhub.event.repository.EventRepository;
import com.eventhub.event.service.impl.EventServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceTests {

    @Mock
    private EventRepository eventRepository;

    private EventMapper eventMapper;
    private EventServiceImpl eventService;

    @BeforeEach
    void setUp() {
        eventMapper = new EventMapper();
        eventService = new EventServiceImpl(eventRepository, eventMapper);
    }

    @Test
    void createsEventAndReturnsMappedResponse() {
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        Event event = new Event("Developer Meetup", "Community session", "Guntur",
                start, start.plusHours(2), 100);
        when(eventRepository.save(any(Event.class))).thenReturn(event);

        EventResponse response = eventService.createEvent(new CreateEventRequest(
                "Developer Meetup", "Community session", "Guntur",
                start, start.plusHours(2), 100));

        assertThat(response.title()).isEqualTo("Developer Meetup");
        assertThat(response.status()).isEqualTo(EventStatus.DRAFT);
        verify(eventRepository).save(any(Event.class));
    }

    @Test
    void throwsNotFoundWhenRequestedEventDoesNotExist() {
        when(eventRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.getEvent(42L))
                .isInstanceOf(EventNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void returnsOnlyPublishedEventsForDiscovery() {
        LocalDateTime start = LocalDateTime.now().plusDays(4);
        Event event = new Event("Tech Conference", null, "Vijayawada",
                start, start.plusHours(3), 250);
        event.setStatus(EventStatus.PUBLISHED);
        when(eventRepository.searchByStatusAndTitleOrVenue(
                EventStatus.PUBLISHED, null, PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(event)));

        var result = eventService.getPublishedEvents(null, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().status()).isEqualTo(EventStatus.PUBLISHED);
        verify(eventRepository).searchByStatusAndTitleOrVenue(
                EventStatus.PUBLISHED, null, PageRequest.of(0, 10));
    }

    @Test
    void trimsSearchTextBeforeSearchingPublishedEventTitlesAndVenues() {
        LocalDateTime start = LocalDateTime.now().plusDays(4);
        Event event = new Event("Developer Meetup", null, "Vijayawada",
                start, start.plusHours(3), 120);
        event.setStatus(EventStatus.PUBLISHED);
        when(eventRepository.searchByStatusAndTitleOrVenue(
                EventStatus.PUBLISHED, "Vijayawada", PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(event)));

        var result = eventService.getPublishedEvents("  Vijayawada  ", PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().venue()).isEqualTo("Vijayawada");
        verify(eventRepository).searchByStatusAndTitleOrVenue(
                EventStatus.PUBLISHED, "Vijayawada", PageRequest.of(0, 10));
    }

    @Test
    void treatsBlankSearchTextAsNoFilter() {
        when(eventRepository.searchByStatusAndTitleOrVenue(
                EventStatus.PUBLISHED, null, PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of()));

        var result = eventService.getPublishedEvents("   ", PageRequest.of(0, 10));

        assertThat(result.getContent()).isEmpty();
        verify(eventRepository).searchByStatusAndTitleOrVenue(
                EventStatus.PUBLISHED, null, PageRequest.of(0, 10));
    }
}
