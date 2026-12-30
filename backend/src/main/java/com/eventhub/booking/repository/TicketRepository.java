package com.eventhub.booking.repository;

import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByBookingIdOrderByIssuedAtAsc(Long bookingId);

    long countByBooking_Event_IdAndStatus(Long eventId, TicketStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ticket from Ticket ticket where ticket.booking.id = :bookingId order by ticket.issuedAt asc")
    List<Ticket> findByBookingIdForUpdate(@Param("bookingId") Long bookingId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select ticket from Ticket ticket
            join ticket.booking booking
            join booking.event event
            join event.organizer organizer
            where ticket.ticketCode = :ticketCode
              and lower(organizer.email) = lower(:organizerEmail)
            """)
    Optional<Ticket> findByTicketCodeAndOrganizerEmailForUpdate(
            @Param("ticketCode") String ticketCode,
            @Param("organizerEmail") String organizerEmail);
}
