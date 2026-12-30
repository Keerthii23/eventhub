package com.eventhub.booking.repository;

import com.eventhub.booking.domain.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByBookingIdOrderByIssuedAtAsc(Long bookingId);
}
