package com.eventhub.event.service;

import com.eventhub.account.domain.Account;
import com.eventhub.account.domain.AccountRole;
import com.eventhub.account.repository.AccountRepository;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.repository.BookingRepository;
import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.dto.CreateEventRequest;
import com.eventhub.event.exception.EventNotFoundException;
import com.eventhub.event.mapper.EventMapper;
import com.eventhub.event.repository.EventRepository;
import com.eventhub.event.service.impl.EventServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EventServiceTests {
    private static final String ORGANIZER_EMAIL = "host@example.com";
    private EventRepository eventRepository;
    private AccountRepository accountRepository;
    private BookingRepository bookingRepository;
    private EventServiceImpl eventService;
    private Account organizer;
    private Event ownedEvent;

    @BeforeEach
    void setUp() {
        eventRepository = mock(EventRepository.class);
        accountRepository = mock(AccountRepository.class);
        bookingRepository = mock(BookingRepository.class);
        eventService = new EventServiceImpl(eventRepository, new EventMapper(), accountRepository, bookingRepository);
        organizer = new Account("Event Host", ORGANIZER_EMAIL, "encoded", AccountRole.ORGANIZER);
        when(accountRepository.findByEmailIgnoreCase(ORGANIZER_EMAIL)).thenReturn(Optional.of(organizer));
        LocalDateTime start = LocalDateTime.now().plusDays(4);
        ownedEvent = new Event(organizer, "Tech Conference", "Community session", "Vijayawada",
                start, start.plusHours(3), 250);
    }

    @Test
    void createsEventAndAssociatesAuthenticatedOrganizer() {
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = eventService.createEvent(new CreateEventRequest(
                "Developer Meetup", "Community session", "Guntur",
                start, start.plusHours(2), 100), ORGANIZER_EMAIL);

        assertThat(response.title()).isEqualTo("Developer Meetup");
        assertThat(response.status()).isEqualTo(EventStatus.DRAFT);
        verify(eventRepository).save(org.mockito.ArgumentMatchers.argThat(
                event -> event.getOrganizer() == organizer));
    }

    @Test
    void rejectsEventCreationForAttendeeAccounts() {
        Account attendee = new Account("Attendee", "attendee@example.com", "encoded");
        when(accountRepository.findByEmailIgnoreCase("attendee@example.com")).thenReturn(Optional.of(attendee));
        LocalDateTime start = LocalDateTime.now().plusDays(2);

        assertThatThrownBy(() -> eventService.createEvent(new CreateEventRequest(
                "Developer Meetup", null, "Guntur", start, start.plusHours(2), 100),
                "attendee@example.com"))
                .isInstanceOf(com.eventhub.account.exception.AccountNotFoundException.class);
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void rejectsCapacityReductionBelowConfirmedAttendeeCount() {
        when(eventRepository.findByIdAndOrganizerEmailForUpdate(7L, ORGANIZER_EMAIL))
                .thenReturn(Optional.of(ownedEvent));
        when(bookingRepository.sumQuantityByEventAndStatuses(7L, List.of(BookingStatus.CONFIRMED)))
                .thenReturn(120L);
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        var request = new com.eventhub.event.dto.UpdateEventRequest(
                "Tech Conference", "Updated details", "Vijayawada",
                start, start.plusHours(2), 100);

        assertThatThrownBy(() -> eventService.updateEvent(7L, request, ORGANIZER_EMAIL))
                .isInstanceOf(com.eventhub.booking.exception.EventCapacityExceededException.class)
                .hasMessageContaining("120 attendees");
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void allowsCapacityToRemainAtOrAboveConfirmedAttendeeCount() {
        when(eventRepository.findByIdAndOrganizerEmailForUpdate(7L, ORGANIZER_EMAIL))
                .thenReturn(Optional.of(ownedEvent));
        when(bookingRepository.sumQuantityByEventAndStatuses(7L, List.of(BookingStatus.CONFIRMED)))
                .thenReturn(120L);
        when(eventRepository.save(ownedEvent)).thenReturn(ownedEvent);
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        var request = new com.eventhub.event.dto.UpdateEventRequest(
                "Tech Conference", "Updated details", "Vijayawada",
                start, start.plusHours(2), 120);

        var response = eventService.updateEvent(7L, request, ORGANIZER_EMAIL);

        assertThat(response.capacity()).isEqualTo(120);
        verify(eventRepository).save(ownedEvent);
    }

    @Test
    void hidesEventsOwnedByAnotherOrganizerWhenUpdating() {
        when(eventRepository.findByIdAndOrganizerEmailForUpdate(7L, "other@example.com"))
                .thenReturn(Optional.empty());
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        var request = new com.eventhub.event.dto.UpdateEventRequest(
                "Changed title", null, "Vijayawada", start, start.plusHours(2), 100);

        assertThatThrownBy(() -> eventService.updateEvent(7L, request, "other@example.com"))
                .isInstanceOf(EventNotFoundException.class);
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void searchesOrganizerEventsByStatusAndNormalizedTextWithoutLeavingOwnerScope() {
        var pageable = PageRequest.of(0, 10);
        ownedEvent.setStatus(EventStatus.PUBLISHED);
        when(eventRepository.searchOrganizerEventsByDateRange(
                ORGANIZER_EMAIL, EventStatus.PUBLISHED, "conference", null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(ownedEvent), pageable, 1));

        var response = eventService.searchOrganizerEvents(
                ORGANIZER_EMAIL, EventStatus.PUBLISHED, "  conference  ", pageable);

        assertThat(response.getContent()).hasSize(1);
        assertThat(response.getContent().getFirst().title()).isEqualTo("Tech Conference");
        verify(eventRepository).searchOrganizerEventsByDateRange(
                ORGANIZER_EMAIL, EventStatus.PUBLISHED, "conference", null, null, pageable);
    }

    @Test
    void treatsBlankOrganizerSearchAsNoTextFilter() {
        var pageable = PageRequest.of(0, 10);
        when(eventRepository.searchOrganizerEventsByDateRange(ORGANIZER_EMAIL, null, null, null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(ownedEvent), pageable, 1));

        var response = eventService.searchOrganizerEvents(ORGANIZER_EMAIL, null, "   ", pageable);

        assertThat(response.getContent()).hasSize(1);
        verify(eventRepository).searchOrganizerEventsByDateRange(ORGANIZER_EMAIL, null, null, null, null, pageable);
    }

    @Test
    void publishesOnlyAnEventOwnedByTheAuthenticatedOrganizer() {
        when(eventRepository.findByIdAndOrganizerEmailForUpdate(7L, ORGANIZER_EMAIL))
                .thenReturn(Optional.of(ownedEvent));
        when(eventRepository.save(ownedEvent)).thenReturn(ownedEvent);

        var response = eventService.publishEvent(7L, ORGANIZER_EMAIL);

        assertThat(response.status()).isEqualTo(EventStatus.PUBLISHED);
        verify(eventRepository).findByIdAndOrganizerEmailForUpdate(7L, ORGANIZER_EMAIL);
    }

    @Test
    void throwsNotFoundWhenRequestedEventDoesNotExist() {
        when(eventRepository.findById(42L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> eventService.getEvent(42L))
                .isInstanceOf(EventNotFoundException.class).hasMessageContaining("42");
    }

    @Test
    void returnsOnlyPublishedEventsForDiscovery() {
        ownedEvent.setStatus(EventStatus.PUBLISHED);
        when(eventRepository.searchPublishedEventsByDateRange(
                EventStatus.PUBLISHED, null, null, null, null, null, PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(ownedEvent)));
        var result = eventService.getPublishedEvents(null, PageRequest.of(0, 10));
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().status()).isEqualTo(EventStatus.PUBLISHED);
    }

    @Test
    void trimsSearchTextAndTreatsBlankSearchAsNoFilter() {
        when(eventRepository.searchPublishedEventsByDateRange(
                EventStatus.PUBLISHED, "Vijayawada", null, null, null, null, PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(ownedEvent)));
        assertThat(eventService.getPublishedEvents(" Vijayawada ", PageRequest.of(0, 10))
                .getContent()).hasSize(1);
        when(eventRepository.searchPublishedEventsByDateRange(
                EventStatus.PUBLISHED, null, null, null, null, null, PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of()));
        assertThat(eventService.getPublishedEvents("  ", PageRequest.of(0, 10)).getContent()).isEmpty();
    }

    @Test
    void appliesInclusiveDateRangeToPublishedEventDiscovery() {
        var pageable = PageRequest.of(0, 10);
        LocalDate from = LocalDate.of(2027, 1, 1);
        LocalDate to = LocalDate.of(2027, 1, 31);
        when(eventRepository.searchPublishedEventsByDateRange(
                EventStatus.PUBLISHED, "meetup",
                from.atStartOfDay(), to.plusDays(1).atStartOfDay(), null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(ownedEvent), pageable, 1));

        var result = eventService.getPublishedEvents(" meetup ", from, to, pageable);

        assertThat(result.getContent()).hasSize(1);
        verify(eventRepository).searchPublishedEventsByDateRange(
                EventStatus.PUBLISHED, "meetup",
                from.atStartOfDay(), to.plusDays(1).atStartOfDay(), null, null, pageable);
    }

    @Test
    void rejectsDateRangesWhereStartIsAfterEnd() {
        assertThatThrownBy(() -> eventService.getPublishedEvents(
                null, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 1, 1), PageRequest.of(0, 10)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("on or before");
    }

    @Test
    void listsOnlyEventsOwnedByTheAuthenticatedOrganizer() {
        var pageable = PageRequest.of(0, 10);
        when(eventRepository.findAllByOrganizerEmail(ORGANIZER_EMAIL, pageable))
                .thenReturn(new PageImpl<>(List.of(ownedEvent), pageable, 1));

        var response = eventService.getOrganizerEvents(ORGANIZER_EMAIL, pageable);

        assertThat(response.getContent()).hasSize(1);
        assertThat(response.getContent().getFirst().title()).isEqualTo("Tech Conference");
        verify(eventRepository).findAllByOrganizerEmail(ORGANIZER_EMAIL, pageable);
    }

    @Test
    void returnsOnlyPublishedEventsStartingAfterTheReferenceTime() {
        var pageable = PageRequest.of(0, 10);
        var referenceTime = LocalDateTime.of(2027, 1, 1, 9, 0);
        ownedEvent.setStatus(EventStatus.PUBLISHED);
        when(eventRepository.findByStatusAndStartAtAfter(EventStatus.PUBLISHED, referenceTime, pageable))
                .thenReturn(new PageImpl<>(List.of(ownedEvent), pageable, 1));

        var result = eventService.getUpcomingEvents(referenceTime, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().status()).isEqualTo(EventStatus.PUBLISHED);
        verify(eventRepository).findByStatusAndStartAtAfter(EventStatus.PUBLISHED, referenceTime, pageable);
    }
    @Test
    void calculatesOrganizerCapacityAndUtilizationFromConfirmedBookings() {
        when(eventRepository.findByIdAndOrganizerEmail(7L, ORGANIZER_EMAIL))
                .thenReturn(Optional.of(ownedEvent));
        when(bookingRepository.sumQuantityByEventAndStatuses(7L, List.of(BookingStatus.CONFIRMED)))
                .thenReturn(125L);

        var summary = eventService.getOrganizerEventCapacity(7L, ORGANIZER_EMAIL);

        assertThat(summary.capacity()).isEqualTo(250);
        assertThat(summary.confirmedAttendees()).isEqualTo(125L);
        assertThat(summary.remainingCapacity()).isEqualTo(125L);
        assertThat(summary.utilizationPercentage()).isEqualByComparingTo("50.00");
        verify(eventRepository).findByIdAndOrganizerEmail(7L, ORGANIZER_EMAIL);
    }

    @Test
    void doesNotRevealCapacityForEventsOwnedByAnotherOrganizer() {
        when(eventRepository.findByIdAndOrganizerEmail(7L, "other@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.getOrganizerEventCapacity(7L, "other@example.com"))
                .isInstanceOf(EventNotFoundException.class);
        verify(bookingRepository, never()).sumQuantityByEventAndStatuses(
                org.mockito.ArgumentMatchers.eq(7L), any());
    }
    @Test
    void calculatesPublicEventAvailabilityFromConfirmedBookingQuantity() {
        when(eventRepository.findById(51L)).thenReturn(Optional.of(ownedEvent));
        when(bookingRepository.sumQuantityByEventAndStatuses(
                51L, List.of(BookingStatus.CONFIRMED))).thenReturn(120L);

        var availability = eventService.getEventAvailability(51L);

        assertThat(availability.capacity()).isEqualTo(250);
        assertThat(availability.confirmedSeats()).isEqualTo(120L);
        assertThat(availability.availableSeats()).isEqualTo(130L);
        assertThat(availability.occupancyPercentage()).isEqualByComparingTo("48.00");
        assertThat(availability.status()).isEqualTo(EventStatus.DRAFT);
    }

    @Test
    void neverReportsNegativeAvailabilityWhenCapacityIsAlreadyExceeded() {
        ownedEvent.setCapacity(100);
        when(eventRepository.findById(52L)).thenReturn(Optional.of(ownedEvent));
        when(bookingRepository.sumQuantityByEventAndStatuses(
                52L, List.of(BookingStatus.CONFIRMED))).thenReturn(115L);

        var availability = eventService.getEventAvailability(52L);

        assertThat(availability.availableSeats()).isZero();
        assertThat(availability.occupancyPercentage()).isEqualByComparingTo("115.00");
        assertThat(availability.confirmedSeats()).isEqualTo(115L);
    }

    @Test
    void reportsMissingEventWhenAvailabilityIsRequestedForUnknownId() {
        when(eventRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.getEventAvailability(999L))
                .isInstanceOf(EventNotFoundException.class);
        verify(bookingRepository, never()).sumQuantityByEventAndStatuses(
                org.mockito.ArgumentMatchers.eq(999L), any());
    }

    @Test
    void duplicatesOwnedEventAsANewDraftWithoutCopyingItsIdentity() {
        when(eventRepository.findByIdAndOrganizerEmailForUpdate(7L, ORGANIZER_EMAIL))
                .thenReturn(Optional.of(ownedEvent));
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = eventService.duplicateEvent(7L, ORGANIZER_EMAIL);

        assertThat(response.title()).isEqualTo("Tech Conference (Copy)");
        assertThat(response.description()).isEqualTo("Community session");
        assertThat(response.venue()).isEqualTo("Vijayawada");
        assertThat(response.capacity()).isEqualTo(250);
        assertThat(response.status()).isEqualTo(EventStatus.DRAFT);
        verify(eventRepository).save(org.mockito.ArgumentMatchers.argThat(copy ->
                copy != ownedEvent && copy.getOrganizer() == organizer
                        && copy.getStatus() == EventStatus.DRAFT));
    }

    @Test
    void cannotDuplicateAnotherOrganizersEvent() {
        when(eventRepository.findByIdAndOrganizerEmailForUpdate(99L, ORGANIZER_EMAIL))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.duplicateEvent(99L, ORGANIZER_EMAIL))
                .isInstanceOf(EventNotFoundException.class);

        verify(eventRepository, never()).save(any(Event.class));
    }
    @Test
    void deletesAnUnbookedDraftOwnedByTheOrganizer() {
        when(eventRepository.findByIdAndOrganizerEmailForUpdate(7L, ORGANIZER_EMAIL))
                .thenReturn(Optional.of(ownedEvent));
        when(bookingRepository.existsByEvent_Id(7L)).thenReturn(false);

        eventService.deleteDraftEvent(7L, ORGANIZER_EMAIL);

        verify(eventRepository).delete(ownedEvent);
    }

    @Test
    void refusesToDeleteDraftEventsThatAlreadyHaveBookings() {
        when(eventRepository.findByIdAndOrganizerEmailForUpdate(7L, ORGANIZER_EMAIL))
                .thenReturn(Optional.of(ownedEvent));
        when(bookingRepository.existsByEvent_Id(7L)).thenReturn(true);

        assertThatThrownBy(() -> eventService.deleteDraftEvent(7L, ORGANIZER_EMAIL))
                .isInstanceOf(com.eventhub.event.exception.EventStateConflictException.class);

        verify(eventRepository, never()).delete(any(Event.class));
    }


    @Test
    void rejectsOrganizerEventDateRangeWhenStartIsAfterEnd() {
        assertThatThrownBy(() -> eventService.searchOrganizerEvents(
                ORGANIZER_EMAIL, EventStatus.DRAFT, null,
                LocalDate.of(2027, 4, 2), LocalDate.of(2027, 4, 1),
                PageRequest.of(0, 10)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("on or before");
        verify(eventRepository, never()).searchOrganizerEventsByDateRange(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void duplicatesOwnedEventWithAnOrganizerProvidedTitle() {
        when(eventRepository.findByIdAndOrganizerEmailForUpdate(7L, ORGANIZER_EMAIL))
                .thenReturn(Optional.of(ownedEvent));
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var response = eventService.duplicateEvent(7L, ORGANIZER_EMAIL, "  Spring Boot Workshop  ");
        assertThat(response.title()).isEqualTo("Spring Boot Workshop");
        assertThat(response.status()).isEqualTo(EventStatus.DRAFT);
    }

}