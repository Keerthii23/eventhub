package com.eventhub.event.controller;

import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.dto.CreateEventRequest;
import com.eventhub.event.dto.EventResponse;
import com.eventhub.event.dto.OrganizerEventCapacitySummary;
import com.eventhub.event.service.EventService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.userdetails.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EventControllerTests {

    private final EventService eventService = mock(EventService.class);
    private final EventController controller = new EventController(eventService);

    @Test
    void delegatesPublicDiscoveryWithSearchAndPaging() {
        var pageable = PageRequest.of(0, 20);
        when(eventService.getPublishedEvents("java", null, null, null, null, pageable))
                .thenReturn(new PageImpl<>(List.of()));

        var response = controller.discoverEvents("java", null, null, null, null, pageable);

        assertThat(response.getContent()).isEmpty();
        verify(eventService).getPublishedEvents("java", null, null, null, null, pageable);
    }

    @Test
    void delegatesDiscoveryDateRangeToTheEventService() {
        var pageable = PageRequest.of(0, 20);
        LocalDate from = LocalDate.of(2027, 1, 1);
        LocalDate to = LocalDate.of(2027, 1, 31);
        when(eventService.getPublishedEvents("java", from, to, null, null, pageable))
                .thenReturn(new PageImpl<>(List.of()));

        var response = controller.discoverEvents("java", from, to, null, null, pageable);

        assertThat(response.getContent()).isEmpty();
        verify(eventService).getPublishedEvents("java", from, to, null, null, pageable);
    }

    @Test
    void delegatesOrganizerEventFiltersWithAuthenticatedOwner() {
        var pageable = PageRequest.of(0, 10);
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();
        when(eventService.searchOrganizerEvents("host@example.com", EventStatus.DRAFT, "meetup", null, null, pageable))
                .thenReturn(new PageImpl<>(List.of()));

        var response = controller.getMyEvents(organizer, EventStatus.DRAFT, "meetup", null, null, pageable);

        assertThat(response.getContent()).isEmpty();
        verify(eventService).searchOrganizerEvents("host@example.com", EventStatus.DRAFT, "meetup", null, null, pageable);
    }

    @Test
    void delegatesEventCreationToApplicationService() {
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        CreateEventRequest request = new CreateEventRequest(
                "Java Meetup", null, "Guntur", start, start.plusHours(2), 80);
        EventResponse expected = new EventResponse(
                7L, "Java Meetup", null, "Guntur", start, start.plusHours(2),
                80, EventStatus.DRAFT, start.minusDays(1), start.minusDays(1));
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();
        when(eventService.createEvent(request, "host@example.com")).thenReturn(expected);

        EventResponse response = controller.createEvent(request, organizer);

        assertThat(response).isEqualTo(expected);
        verify(eventService).createEvent(request, "host@example.com");
    }
    @Test
    void delegatesUpcomingEventDiscoveryWithPaging() {
        var pageable = PageRequest.of(0, 20);
        when(eventService.getUpcomingEvents(
                org.mockito.ArgumentMatchers.any(LocalDateTime.class),
                org.mockito.ArgumentMatchers.eq(pageable))).thenReturn(new PageImpl<>(List.of()));

        var response = controller.getUpcomingEvents(pageable);

        assertThat(response.getContent()).isEmpty();
        verify(eventService).getUpcomingEvents(
                org.mockito.ArgumentMatchers.any(LocalDateTime.class),
                org.mockito.ArgumentMatchers.eq(pageable));
    }
    @Test
    void downloadsCalendarForRequestedPublicEvent() {
        LocalDateTime start = LocalDateTime.of(2027, 2, 10, 9, 30);
        EventResponse event = new EventResponse(
                9L, "Tech Expo", "Developer sessions", "Vijayawada",
                start, start.plusHours(2), 120, EventStatus.PUBLISHED, start, start);
        when(eventService.getEvent(9L)).thenReturn(event);

        var response = controller.downloadEventCalendar(9L);

        assertThat(response.getHeaders().getContentType().toString())
                .isEqualTo("text/calendar;charset=UTF-8");
        assertThat(response.getHeaders().getFirst("Content-Disposition"))
                .contains("attachment")
                .contains("event-9.ics");
        assertThat(response.getBody())
                .contains("BEGIN:VCALENDAR")
                .contains("SUMMARY:Tech Expo")
                .contains("DTSTART:20270210T093000");
        verify(eventService).getEvent(9L);
    }

    @Test
    void downloadsFilteredCalendarForAuthenticatedOrganizer() {
        var pageable = PageRequest.of(0, 100);
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();
        LocalDateTime start = LocalDateTime.of(2027, 5, 10, 9, 0);
        EventResponse event = new EventResponse(15L, "Organizer Meetup", "Team event", "Vijayawada",
                start, start.plusHours(2), 80, EventStatus.PUBLISHED, start, start);
        when(eventService.searchOrganizerEvents("host@example.com", EventStatus.PUBLISHED,
                "meetup", null, null, pageable)).thenReturn(new PageImpl<>(List.of(event)));

        var response = controller.downloadMyEventsCalendar(
                organizer, EventStatus.PUBLISHED, "meetup", null, null, pageable);

        assertThat(response.getHeaders().getContentType().toString()).isEqualTo("text/calendar;charset=UTF-8");
        assertThat(response.getHeaders().getFirst("Content-Disposition")).contains("eventhub-my-events.ics");
        assertThat(response.getBody()).contains("SUMMARY:Organizer Meetup", "END:VCALENDAR");
        verify(eventService).searchOrganizerEvents("host@example.com", EventStatus.PUBLISHED,
                "meetup", null, null, pageable);
    }


    @Test
    void delegatesOrganizerCapacitySummaryUsingAuthenticatedOrganizer() {
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();
        var expected = new OrganizerEventCapacitySummary(42L, 100, 65, 35,
                new java.math.BigDecimal("65.00"));
        when(eventService.getOrganizerEventCapacity(42L, "host@example.com")).thenReturn(expected);

        var response = controller.getOrganizerEventCapacity(42L, organizer);

        assertThat(response).isEqualTo(expected);
        verify(eventService).getOrganizerEventCapacity(42L, "host@example.com");
    }
}
