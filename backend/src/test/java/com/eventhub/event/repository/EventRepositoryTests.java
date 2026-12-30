package com.eventhub.event.repository;

import com.eventhub.account.domain.Account;
import com.eventhub.account.domain.AccountRole;
import com.eventhub.account.repository.AccountRepository;
import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class EventRepositoryTests {

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Test
    void savesEventWithDraftStatusAndAuditTimestamps() {
        Event event = eventRepository.save(new Event(
                "Java Community Meetup",
                "A practical session for Java developers.",
                "Guntur",
                LocalDateTime.now().plusDays(7),
                LocalDateTime.now().plusDays(7).plusHours(2),
                120
        ));

        assertThat(event.getId()).isNotNull();
        assertThat(event.getStatus()).isEqualTo(EventStatus.DRAFT);
        assertThat(event.getCreatedAt()).isNotNull();
        assertThat(event.getUpdatedAt()).isNotNull();
    }

    @Test
    void findsOnlyUpcomingPublishedEventsInStartTimeOrder() {
        LocalDateTime now = LocalDateTime.now();

        Event later = new Event("Later Meetup", null, "Vijayawada",
                now.plusDays(5), now.plusDays(5).plusHours(2), 80);
        later.setStatus(EventStatus.PUBLISHED);

        Event sooner = new Event("Sooner Meetup", null, "Guntur",
                now.plusDays(2), now.plusDays(2).plusHours(2), 60);
        sooner.setStatus(EventStatus.PUBLISHED);

        Event draft = new Event("Private Meetup", null, "Tenali",
                now.plusDays(1), now.plusDays(1).plusHours(2), 30);

        eventRepository.saveAll(java.util.List.of(later, sooner, draft));

        var results = eventRepository.findByStatusAndStartAtAfterOrderByStartAtAsc(
                EventStatus.PUBLISHED, now);

        assertThat(results)
                .extracting(Event::getTitle)
                .containsExactly("Sooner Meetup", "Later Meetup");
    }

    @Test
    void searchesAndFiltersOnlyEventsBelongingToTheRequestedOrganizer() {
        Account owner = accountRepository.save(new Account(
                "Event Host", "host@example.com", "encoded", AccountRole.ORGANIZER));
        Account anotherOwner = accountRepository.save(new Account(
                "Other Host", "other@example.com", "encoded", AccountRole.ORGANIZER));
        LocalDateTime start = LocalDateTime.now().plusDays(4);

        Event matchingDraft = new Event(owner, "Java Community Meetup", null, "Vijayawada",
                start, start.plusHours(2), 80);
        Event matchingPublished = new Event(owner, "Java Conference", null, "Guntur",
                start.plusDays(1), start.plusDays(1).plusHours(3), 120);
        matchingPublished.setStatus(EventStatus.PUBLISHED);
        Event otherOwnersEvent = new Event(anotherOwner, "Java Meetup", null, "Vijayawada",
                start.plusDays(2), start.plusDays(2).plusHours(2), 50);
        eventRepository.saveAll(java.util.List.of(matchingDraft, matchingPublished, otherOwnersEvent));

        var results = eventRepository.searchOrganizerEvents(
                "host@example.com", EventStatus.DRAFT, "java",
                org.springframework.data.domain.PageRequest.of(0, 10));

        assertThat(results.getContent())
                .extracting(Event::getTitle)
                .containsExactly("Java Community Meetup");
        assertThat(results.getTotalElements()).isEqualTo(1);
    }

    @Test
    void searchesPublishedEventsWithinInclusiveCalendarDateBounds() {
        LocalDateTime firstDay = LocalDateTime.of(2027, 1, 1, 0, 0);
        Event first = new Event("January Workshop", null, "Vijayawada",
                firstDay.plusHours(9), firstDay.plusHours(11), 80);
        first.setStatus(EventStatus.PUBLISHED);
        Event last = new Event("Month End Meetup", null, "Guntur",
                LocalDateTime.of(2027, 1, 31, 23, 0),
                LocalDateTime.of(2027, 2, 1, 1, 0), 60);
        last.setStatus(EventStatus.PUBLISHED);
        Event outside = new Event("February Conference", null, "Tenali",
                LocalDateTime.of(2027, 2, 1, 0, 0),
                LocalDateTime.of(2027, 2, 1, 2, 0), 100);
        outside.setStatus(EventStatus.PUBLISHED);
        eventRepository.saveAll(java.util.List.of(first, last, outside));

        var results = eventRepository.searchPublishedEventsByDateRange(
                EventStatus.PUBLISHED, null,
                LocalDateTime.of(2027, 1, 1, 0, 0),
                LocalDateTime.of(2027, 2, 1, 0, 0), null, null,
                org.springframework.data.domain.PageRequest.of(0, 10));

        assertThat(results.getContent())
                .extracting(Event::getTitle)
                .containsExactlyInAnyOrder("January Workshop", "Month End Meetup");
    }

    @Test
    void countsEventsByLifecycleStatus() {
        LocalDateTime start = LocalDateTime.now().plusDays(3);
        Event event = new Event("Cancelled Workshop", null, "Guntur",
                start, start.plusHours(1), 40);
        event.setStatus(EventStatus.CANCELLED);
        eventRepository.save(event);

        assertThat(eventRepository.countByStatus(EventStatus.CANCELLED)).isEqualTo(1);
        assertThat(eventRepository.countByStatus(EventStatus.PUBLISHED)).isZero();
    }
    @Test
    void publicEventSearchMatchesOrganizerDisplayName() {
        Account organizer = accountRepository.save(new Account(
                "Keerthi Chennupalli", "keerthi@example.com", "encoded", AccountRole.ORGANIZER));
        LocalDateTime start = LocalDateTime.now().plusDays(8);
        Event event = new Event(organizer, "Community Tech Day", null, "Guntur",
                start, start.plusHours(3), 100);
        event.setStatus(EventStatus.PUBLISHED);
        eventRepository.save(event);

        var results = eventRepository.searchPublishedEventsByDateRange(
                EventStatus.PUBLISHED, "keerthi", null, null, null, null,
                org.springframework.data.domain.PageRequest.of(0, 10));

        assertThat(results.getContent()).extracting(Event::getTitle)
                .containsExactly("Community Tech Day");
    }
    @Test
    void publicEventSearchMatchesDescriptionText() {
        LocalDateTime start = LocalDateTime.now().plusDays(12);
        Event event = new Event("Community Day", "Hands-on cloud native workshop",
                "Guntur", start, start.plusHours(2), 90);
        event.setStatus(EventStatus.PUBLISHED);
        eventRepository.save(event);

        var results = eventRepository.searchPublishedEventsByDateRange(
                EventStatus.PUBLISHED, "cloud native", null, null, null, null,
                org.springframework.data.domain.PageRequest.of(0, 10));

        assertThat(results.getContent()).extracting(Event::getTitle)
                .containsExactly("Community Day");
    }

    @Test
    void filtersPublishedEventsByMinimumAndMaximumCapacity() {
        LocalDateTime start = LocalDateTime.now().plusDays(10);
        Event small = new Event("Small Workshop", null, "Guntur", start, start.plusHours(1), 40);
        small.setStatus(EventStatus.PUBLISHED);
        Event large = new Event("Large Conference", null, "Vijayawada",
                start.plusDays(1), start.plusDays(1).plusHours(2), 300);
        large.setStatus(EventStatus.PUBLISHED);
        eventRepository.saveAll(java.util.List.of(small, large));
        var results = eventRepository.searchPublishedEventsByDateRange(
                EventStatus.PUBLISHED, null, null, null, 100, 400,
                org.springframework.data.domain.PageRequest.of(0, 10));
        assertThat(results.getContent()).extracting(Event::getTitle).containsExactly("Large Conference");
    }


    @Test
    void filtersOrganizerEventsByInclusiveStartDateRange() {
        Account owner = accountRepository.save(new Account(
                "Date Filter Host", "date-host@example.com", "encoded", AccountRole.ORGANIZER));
        LocalDateTime first = LocalDateTime.of(2027, 3, 1, 9, 0);
        Event inside = new Event(owner, "March Meetup", null, "Guntur",
                first, first.plusHours(2), 60);
        Event outside = new Event(owner, "April Meetup", null, "Guntur",
                first.plusMonths(1), first.plusMonths(1).plusHours(2), 60);
        eventRepository.saveAll(java.util.List.of(inside, outside));

        var results = eventRepository.searchOrganizerEventsByDateRange(
                "date-host@example.com", null, null,
                LocalDateTime.of(2027, 3, 1, 0, 0),
                LocalDateTime.of(2027, 4, 1, 0, 0),
                org.springframework.data.domain.PageRequest.of(0, 10));

        assertThat(results.getContent()).extracting(Event::getTitle)
                .containsExactly("March Meetup");
    }

    @Test
    void organizerEventSearchMatchesDescriptionTextWithoutLeakingOtherOrganizers() {
        Account owner = accountRepository.save(new Account(
                "Description Host", "description-host@example.com", "encoded", AccountRole.ORGANIZER));
        Account other = accountRepository.save(new Account(
                "Other Description Host", "other-description@example.com", "encoded", AccountRole.ORGANIZER));
        LocalDateTime start = LocalDateTime.now().plusDays(14);
        eventRepository.save(new Event(owner, "Cloud Meetup",
                "Hands-on Kubernetes observability", "Vijayawada",
                start, start.plusHours(2), 80));
        eventRepository.save(new Event(other, "Private Cloud Meetup",
                "Hands-on Kubernetes observability", "Guntur",
                start.plusDays(1), start.plusDays(1).plusHours(2), 80));

        var results = eventRepository.searchOrganizerEventsByDateRange(
                "description-host@example.com", null, "kubernetes", null, null,
                org.springframework.data.domain.PageRequest.of(0, 10));

        assertThat(results.getContent()).extracting(Event::getTitle)
                .containsExactly("Cloud Meetup");
    }

}