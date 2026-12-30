package com.eventhub.booking.repository;

import com.eventhub.account.domain.Account;
import com.eventhub.account.domain.AccountRole;
import com.eventhub.account.repository.AccountRepository;
import com.eventhub.booking.domain.Booking;
import com.eventhub.booking.domain.Ticket;
import com.eventhub.event.domain.Event;
import com.eventhub.event.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class TicketRepositoryTests {
    @Autowired private TicketRepository ticketRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private AccountRepository accountRepository;

    @Test
    void resolvesOrganizerTicketLookupsWithoutCaseSensitivity() {
        Account organizer = accountRepository.save(new Account(
                "Case Host", "case-host@example.com", "encoded", AccountRole.ORGANIZER));
        Account attendee = accountRepository.save(new Account(
                "Ticket Attendee", "ticket-attendee@example.com", "encoded"));
        LocalDateTime start = LocalDateTime.now().plusDays(5);
        Event event = eventRepository.save(new Event(organizer, "Case Test Event", null,
                "Vijayawada", start, start.plusHours(2), 10));
        Booking booking = bookingRepository.save(new Booking(event, attendee, 1));
        Ticket ticket = new Ticket(booking);
        ReflectionTestUtils.setField(ticket, "ticketCode", "AbC-123");
        ticketRepository.saveAndFlush(ticket);

        assertThat(ticketRepository.findByTicketCodeAndOrganizerEmailForUpdate(
                "abc-123", organizer.getEmail())).isPresent();
        assertThat(ticketRepository.findByEventIdAndTicketCodeAndOrganizerEmail(
                event.getId(), "abc-123", organizer.getEmail())).isPresent();
        assertThat(ticketRepository.findByEventIdAndTicketCodeAndOrganizerEmailForUpdate(
                event.getId(), "abc-123", organizer.getEmail())).isPresent();
    }
}
