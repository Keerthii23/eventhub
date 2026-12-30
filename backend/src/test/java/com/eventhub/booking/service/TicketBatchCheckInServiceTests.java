package com.eventhub.booking.service;

import com.eventhub.booking.domain.Booking;
import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.exception.TicketStateConflictException;
import com.eventhub.booking.repository.TicketRepository;
import com.eventhub.booking.service.impl.TicketServiceImpl;
import com.eventhub.event.domain.Event;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TicketBatchCheckInServiceTests {
    @Test
    void processesEachTicketAndReturnsIndependentOutcomes() {
        TicketRepository repository = mock(TicketRepository.class);
        TicketServiceImpl service = new TicketServiceImpl(repository);
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        Event event = new Event("Meetup", "Details", "Guntur", start, start.plusHours(2), 20);
        Ticket active = new Ticket(new Booking(event, "Attendee", "attendee@example.com", 1));
        String validCode = active.getTicketCode();
        when(repository.findByEventIdAndTicketCodeAndOrganizerEmailForUpdate(
                7L, validCode, "host@example.com")).thenReturn(Optional.of(active));
        when(repository.findByEventIdAndTicketCodeAndOrganizerEmailForUpdate(
                7L, "missing-code", "host@example.com")).thenReturn(Optional.empty());

        var result = service.checkInBatch(7L, List.of(validCode, "missing-code"), "host@example.com");

        assertThat(result.totalRequested()).isEqualTo(2);
        assertThat(result.successful()).isEqualTo(1);
        assertThat(result.failed()).isEqualTo(1);
        assertThat(result.results()).extracting("success").containsExactly(true, false);
        assertThat(active.getStatus()).isEqualTo(TicketStatus.USED);
        assertThat(result.results().get(1).status()).isEqualTo("NOT_FOUND");
    }

    @Test
    void reportsAlreadyUsedTicketsAsConflictsWithoutFailingTheBatch() {
        TicketRepository repository = mock(TicketRepository.class);
        TicketServiceImpl service = new TicketServiceImpl(repository);
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        Event event = new Event("Meetup", "Details", "Guntur", start, start.plusHours(2), 20);
        Ticket used = new Ticket(new Booking(event, "Attendee", "attendee@example.com", 1));
        used.markUsed();
        when(repository.findByEventIdAndTicketCodeAndOrganizerEmailForUpdate(
                7L, used.getTicketCode(), "host@example.com")).thenReturn(Optional.of(used));

        var result = service.checkInBatch(7L, List.of(used.getTicketCode()), "host@example.com");

        assertThat(result.successful()).isZero();
        assertThat(result.failed()).isEqualTo(1);
        assertThat(result.results().getFirst().status()).isEqualTo("CONFLICT");
    }

    @Test
    void normalizesTicketCodesBeforeRepositoryLookup() {
        TicketRepository repository = mock(TicketRepository.class);
        TicketServiceImpl service = new TicketServiceImpl(repository);
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        Event event = new Event("Meetup", "Details", "Guntur", start, start.plusHours(2), 20);
        Ticket active = new Ticket(new Booking(event, "Attendee", "attendee@example.com", 1));
        when(repository.findByEventIdAndTicketCodeAndOrganizerEmailForUpdate(
                7L, active.getTicketCode(), "host@example.com")).thenReturn(Optional.of(active));

        var result = service.checkInBatch(
                7L, List.of("  " + active.getTicketCode() + "  "), "host@example.com");

        assertThat(result.successful()).isEqualTo(1);
        assertThat(result.results().getFirst().ticketCode()).isEqualTo(active.getTicketCode());
    }

    @Test
    void returnsZeroCountsForAnEmptyBatchWithoutRepositoryCalls() {
        TicketRepository repository = mock(TicketRepository.class);
        TicketServiceImpl service = new TicketServiceImpl(repository);

        var result = service.checkInBatch(7L, List.of(), "host@example.com");

        assertThat(result.totalRequested()).isZero();
        assertThat(result.successful()).isZero();
        assertThat(result.failed()).isZero();
        assertThat(result.results()).isEmpty();
        org.mockito.Mockito.verifyNoInteractions(repository);
    }

}
