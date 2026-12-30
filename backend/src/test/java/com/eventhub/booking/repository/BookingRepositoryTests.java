package com.eventhub.booking.repository;

import com.eventhub.account.domain.Account;
import com.eventhub.account.domain.AccountRole;
import com.eventhub.account.repository.AccountRepository;
import com.eventhub.booking.domain.Booking;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.event.domain.Event;
import com.eventhub.event.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class BookingRepositoryTests {

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private EventRepository eventRepository;

    @Test
    void searchesAttendeeBookingsByEventTitleOrBookingReference() {
        Account organizer = accountRepository.save(new Account(
                "Event Host", "host@example.com", "encoded", AccountRole.ORGANIZER));
        Account attendee = accountRepository.save(new Account(
                "Event Attendee", "attendee@example.com", "encoded"));
        Account anotherAttendee = accountRepository.save(new Account(
                "Other Attendee", "other@example.com", "encoded"));
        LocalDateTime start = LocalDateTime.now().plusDays(3);
        Event event = eventRepository.save(new Event(
                organizer, "Developer Summit", null, "Vijayawada",
                start, start.plusHours(2), 100));
        Booking matching = bookingRepository.save(new Booking(event, attendee, 1));
        bookingRepository.save(new Booking(event, anotherAttendee, 1));

        var results = bookingRepository.searchAttendeeBookings(
                "attendee@example.com", null, "developer",
                PageRequest.of(0, 10));

        assertThat(results.getContent()).hasSize(1);
        assertThat(results.getContent().getFirst().getId()).isEqualTo(matching.getId());
        assertThat(results.getTotalElements()).isEqualTo(1);
    }

    @Test
    void filtersBookingsByStatusAndAuthenticatedAccount() {
        Account organizer = accountRepository.save(new Account(
                "Event Host", "host@example.com", "encoded", AccountRole.ORGANIZER));
        Account attendee = accountRepository.save(new Account(
                "Event Attendee", "attendee@example.com", "encoded"));
        Account anotherAttendee = accountRepository.save(new Account(
                "Other Attendee", "other@example.com", "encoded"));
        LocalDateTime start = LocalDateTime.now().plusDays(3);
        Event event = eventRepository.save(new Event(
                organizer, "Community Meetup", null, "Vijayawada",
                start, start.plusHours(2), 100));

        Booking confirmed = new Booking(event, attendee, 1);
        Booking cancelled = new Booking(event, attendee, 2);
        cancelled.cancel();
        Booking otherAttendeesCancelled = new Booking(event, anotherAttendee, 1);
        otherAttendeesCancelled.cancel();
        bookingRepository.saveAll(java.util.List.of(confirmed, cancelled, otherAttendeesCancelled));

        var results = bookingRepository.findAttendeeBookingsByEmailAndStatus(
                "attendee@example.com", BookingStatus.CANCELLED, PageRequest.of(0, 10));

        assertThat(results.getContent()).hasSize(1);
        assertThat(results.getContent().getFirst().getAttendeeEmail()).isEqualTo("attendee@example.com");
        assertThat(results.getContent().getFirst().getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(results.getTotalElements()).isEqualTo(1);
    }
}
