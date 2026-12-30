package com.eventhub.booking.service;

import com.eventhub.booking.domain.Booking;
import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.repository.TicketRepository;
import com.eventhub.booking.service.impl.TicketServiceImpl;
import com.eventhub.event.domain.Event;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TicketManifestServiceTests {
    @Test
    void mapsRepositoryResultsAndPassesOrganizerIdentityToScopedQuery() {
        TicketRepository repository = mock(TicketRepository.class);
        TicketServiceImpl service = new TicketServiceImpl(repository);
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        Event event = new Event("Meetup", "Details", "Vijayawada", start, start.plusHours(2), 20);
        Booking booking = new Booking(event, "Attendee", "attendee@example.com", 1);
        Ticket ticket = new Ticket(booking);
        when(repository.findManifestByEventIdAndOrganizerEmail(42L, "host@example.com"))
                .thenReturn(List.of(ticket));

        var manifest = service.getEventTicketManifest(42L, "host@example.com");

        assertThat(manifest).hasSize(1);
        assertThat(manifest.get(0).ticketCode()).isEqualTo(ticket.getTicketCode());
        assertThat(manifest.get(0).bookingReference()).isEqualTo(booking.getBookingReference());
        assertThat(manifest.get(0).attendeeEmail()).isEqualTo("attendee@example.com");
        assertThat(manifest.get(0).status()).isEqualTo(TicketStatus.ACTIVE);
        verify(repository).findManifestByEventIdAndOrganizerEmail(42L, "host@example.com");
    }

    @Test
    void returnsEmptyManifestWhenScopedQueryFindsNoOwnedTickets() {
        TicketRepository repository = mock(TicketRepository.class);
        TicketServiceImpl service = new TicketServiceImpl(repository);
        when(repository.findManifestByEventIdAndOrganizerEmail(404L, "other@example.com"))
                .thenReturn(List.of());

        assertThat(service.getEventTicketManifest(404L, "other@example.com")).isEmpty();
    }
}