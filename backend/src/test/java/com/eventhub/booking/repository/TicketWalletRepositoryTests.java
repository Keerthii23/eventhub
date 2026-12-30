package com.eventhub.booking.repository;

import com.eventhub.account.domain.Account;
import com.eventhub.account.domain.AccountRole;
import com.eventhub.account.repository.AccountRepository;
import com.eventhub.booking.domain.Booking;
import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.event.domain.Event;
import com.eventhub.event.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class TicketWalletRepositoryTests {
    @Autowired private TicketRepository ticketRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private AccountRepository accountRepository;

    @Test
    void pagesOnlyTheAuthenticatedAttendeesTicketsAndAppliesStatusFilter() {
        Account organizer = accountRepository.save(new Account(
                "Wallet Host", "wallet-host@example.com", "encoded", AccountRole.ORGANIZER));
        Account attendee = accountRepository.save(new Account(
                "Wallet Attendee", "wallet-attendee@example.com", "encoded"));
        Account otherAttendee = accountRepository.save(new Account(
                "Other Wallet Attendee", "other-wallet@example.com", "encoded"));
        LocalDateTime start = LocalDateTime.now().plusDays(7);
        Event event = eventRepository.save(new Event(organizer, "Wallet Meetup", null,
                "Vijayawada", start, start.plusHours(2), 20));
        Booking booking = bookingRepository.save(new Booking(event, attendee, 2));
        Booking otherBooking = bookingRepository.save(new Booking(event, otherAttendee, 1));
        Ticket active = new Ticket(booking);
        Ticket used = new Ticket(booking);
        used.markUsed();
        ticketRepository.saveAll(java.util.List.of(active, used, new Ticket(otherBooking)));

        var page = ticketRepository.findWalletPage(
                booking.getId(), attendee.getEmail(), TicketStatus.USED, PageRequest.of(0, 1));

        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().getFirst().ticketCode()).isEqualTo(used.getTicketCode());
        assertThat(page.getContent().getFirst().status()).isEqualTo(TicketStatus.USED);
        assertThat(page.getTotalElements()).isEqualTo(1);
    }
}
