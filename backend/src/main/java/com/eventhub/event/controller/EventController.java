package com.eventhub.event.controller;

import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.dto.CreateEventRequest;
import com.eventhub.event.dto.DuplicateEventRequest;
import com.eventhub.event.dto.EventResponse;
import com.eventhub.event.dto.EventAvailabilityResponse;
import com.eventhub.event.dto.OrganizerEventCapacitySummary;
import com.eventhub.event.dto.UpdateEventRequest;
import com.eventhub.event.export.EventCalendarExporter;
import com.eventhub.event.export.OrganizerEventCsvExporter;
import com.eventhub.event.service.EventService;
import com.eventhub.event.support.EventPageablePolicy;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.nio.charset.StandardCharsets;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/** HTTP endpoints for event discovery and organizer event management. */
@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public Page<EventResponse> discoverEvents(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) Integer maxCapacity,
            @PageableDefault(size = 20, sort = "startAt") Pageable pageable) {
        return eventService.getPublishedEvents(search, fromDate, toDate, minCapacity, maxCapacity, EventPageablePolicy.limit(pageable));
    }

    @GetMapping("/upcoming")
    public Page<EventResponse> getUpcomingEvents(
            @PageableDefault(size = 20, sort = "startAt") Pageable pageable) {
        return eventService.getUpcomingEvents(java.time.LocalDateTime.now(), EventPageablePolicy.limit(pageable));
    }

    @GetMapping("/mine")
    public Page<EventResponse> getMyEvents(
            @AuthenticationPrincipal UserDetails organizer,
            @RequestParam(required = false) EventStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @PageableDefault(size = 10, sort = "startAt") Pageable pageable) {
        return eventService.searchOrganizerEvents(
                organizer.getUsername(), status, search, fromDate, toDate,
                EventPageablePolicy.limit(pageable));
    }

    @GetMapping(value = "/mine/export", produces = "text/csv")
    public ResponseEntity<StreamingResponseBody> exportMyEvents(
            @AuthenticationPrincipal UserDetails organizer,
            @RequestParam(required = false) EventStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        StreamingResponseBody stream = output -> {
            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(output, StandardCharsets.UTF_8))) {
                OrganizerEventCsvExporter.writeHeader(writer);
                int pageNumber = 0;
                Page<EventResponse> page;
                do {
                    Pageable pageable = PageRequest.of(pageNumber, 500,
                            Sort.by(Sort.Direction.ASC, "startAt"));
                    page = eventService.searchOrganizerEvents(
                            organizer.getUsername(), status, search, fromDate, toDate, pageable);
                    OrganizerEventCsvExporter.writeRows(writer, page.getContent());
                    pageNumber++;
                } while (page.hasNext());
            }
        };
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"eventhub-my-events.csv\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(stream);
    }

    @GetMapping("/{eventId}/capacity")
    public OrganizerEventCapacitySummary getOrganizerEventCapacity(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer) {
        return eventService.getOrganizerEventCapacity(eventId, organizer.getUsername());
    }

    @GetMapping("/{eventId}/availability")
    public EventAvailabilityResponse getEventAvailability(@PathVariable Long eventId) {
        return eventService.getEventAvailability(eventId);
    }

    @GetMapping(value = "/mine/calendar", produces = "text/calendar")
    public ResponseEntity<String> downloadMyEventsCalendar(
            @AuthenticationPrincipal UserDetails organizer,
            @RequestParam(required = false) EventStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @PageableDefault(size = 100, sort = "startAt") Pageable pageable) {
        Page<EventResponse> events = eventService.searchOrganizerEvents(
                organizer.getUsername(), status, search, fromDate, toDate, pageable);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "calendar", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"eventhub-my-events.ics\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(EventCalendarExporter.toCalendar(events.getContent()));
    }

    @GetMapping(value = "/{eventId}/calendar", produces = "text/calendar")
    public ResponseEntity<String> downloadEventCalendar(@PathVariable Long eventId) {
        EventResponse event = eventService.getEvent(eventId);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "calendar", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"event-" + eventId + ".ics\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(EventCalendarExporter.toCalendar(event));
    }

    @GetMapping("/{eventId}")
    public EventResponse getEvent(@PathVariable Long eventId) {
        return eventService.getEvent(eventId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse createEvent(@Valid @RequestBody CreateEventRequest request,
                                     @AuthenticationPrincipal UserDetails organizer) {
        return eventService.createEvent(request, organizer.getUsername());
    }

    @PutMapping("/{eventId}")
    public EventResponse updateEvent(
            @PathVariable Long eventId,
            @Valid @RequestBody UpdateEventRequest request,
            @AuthenticationPrincipal UserDetails organizer) {
        return eventService.updateEvent(eventId, request, organizer.getUsername());
    }

    @PatchMapping("/{eventId}/publish")
    public EventResponse publishEvent(@PathVariable Long eventId,
                                      @AuthenticationPrincipal UserDetails organizer) {
        return eventService.publishEvent(eventId, organizer.getUsername());
    }

    @PostMapping("/{eventId}/duplicate")
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse duplicateEvent(
            @PathVariable Long eventId,
            @RequestBody(required = false) @Valid DuplicateEventRequest request,
            @AuthenticationPrincipal UserDetails organizer) {
        return eventService.duplicateEvent(eventId, organizer.getUsername(),
                request == null ? null : request.title());
    }

    @DeleteMapping("/{eventId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDraftEvent(
            @PathVariable Long eventId,
            @AuthenticationPrincipal UserDetails organizer) {
        eventService.deleteDraftEvent(eventId, organizer.getUsername());
    }

    @PatchMapping("/{eventId}/cancel")
    public EventResponse cancelEvent(@PathVariable Long eventId,
                                     @AuthenticationPrincipal UserDetails organizer) {
        return eventService.cancelEvent(eventId, organizer.getUsername());
    }
}
