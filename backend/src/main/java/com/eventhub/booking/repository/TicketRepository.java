package com.eventhub.booking.repository;

import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.OrganizerTicketCheckInRow;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByBookingIdOrderByIssuedAtAsc(Long bookingId);

    @Query("""
            select new com.eventhub.booking.dto.TicketResponse(
                ticket.ticketCode, ticket.status, ticket.issuedAt, ticket.checkedInAt)
            from Ticket ticket
            join ticket.booking booking
            join booking.account account
            where booking.id = :bookingId
              and lower(account.email) = lower(:attendeeEmail)
              and (:status is null or ticket.status = :status)
            """)
    Page<com.eventhub.booking.dto.TicketResponse> findWalletPage(
            @Param("bookingId") Long bookingId,
            @Param("attendeeEmail") String attendeeEmail,
            @Param("status") TicketStatus status,
            Pageable pageable);

    @Query("""
            select ticket
            from Ticket ticket
            join fetch ticket.booking booking
            join booking.account account
            where booking.id = :bookingId
              and lower(account.email) = lower(:attendeeEmail)
            order by ticket.issuedAt asc, ticket.id asc
            """)
    List<Ticket> findByBookingIdAndAttendeeEmail(
            @Param("bookingId") Long bookingId,
            @Param("attendeeEmail") String attendeeEmail);

    @Query("""
            select ticket from Ticket ticket
            join fetch ticket.booking booking
            join booking.account account
            where booking.id = :bookingId
              and lower(account.email) = lower(:attendeeEmail)
              and (:status is null or ticket.status = :status)
            order by ticket.issuedAt asc, ticket.id asc
            """)
    List<Ticket> findByBookingIdAndAttendeeEmailAndStatus(
            @Param("bookingId") Long bookingId,
            @Param("attendeeEmail") String attendeeEmail,
            @Param("status") TicketStatus status);


    @Query("""
            select ticket
            from Ticket ticket
            join fetch ticket.booking booking
            join booking.account account
            where booking.id = :bookingId
              and lower(account.email) = lower(:attendeeEmail)
            order by ticket.issuedAt asc, ticket.id asc
            """)
    List<Ticket> findByBookingIdAndAttendeeEmail(
            @Param("bookingId") Long bookingId,
            @Param("attendeeEmail") String attendeeEmail);

    @Query("""
            select ticket from Ticket ticket
            join fetch ticket.booking booking
            join booking.account account
            where booking.id = :bookingId
              and lower(account.email) = lower(:attendeeEmail)
              and (:status is null or ticket.status = :status)
            order by ticket.issuedAt asc, ticket.id asc
            """)
    List<Ticket> findByBookingIdAndAttendeeEmailAndStatus(
            @Param("bookingId") Long bookingId,
            @Param("attendeeEmail") String attendeeEmail,
            @Param("status") TicketStatus status);

    @Query("""
            select new com.eventhub.booking.dto.OrganizerTicketCheckInRow(
                ticket.ticketCode,
                booking.bookingReference,
                booking.attendeeName,
                booking.attendeeEmail,
                ticket.checkedInAt)
            from Ticket ticket
            join ticket.booking booking
            join booking.event event
            join event.organizer organizer
            where event.id = :eventId
              and lower(organizer.email) = lower(:organizerEmail)
              and ticket.status = com.eventhub.booking.domain.TicketStatus.USED
              and (:fromInclusive is null or ticket.checkedInAt >= :fromInclusive)
              and (:toExclusive is null or ticket.checkedInAt < :toExclusive)
            order by ticket.checkedInAt desc, ticket.id desc
            """)
    org.springframework.data.domain.Page<com.eventhub.booking.dto.OrganizerTicketCheckInRow>
    findCheckInHistoryByEventIdAndOrganizerEmail(
            @Param("eventId") Long eventId,
            @Param("organizerEmail") String organizerEmail,
            @Param("fromInclusive") java.time.LocalDateTime fromInclusive,
            @Param("toExclusive") java.time.LocalDateTime toExclusive,
            Pageable pageable);

    long countByBooking_Event_IdAndStatus(Long eventId, TicketStatus status);

    @Query("""
            select count(ticket)
            from Ticket ticket
            join ticket.booking booking
            join booking.event event
            join event.organizer organizer
            where lower(organizer.email) = lower(:organizerEmail)
              and ticket.status = :status
            """)
    long countByOrganizerEmailAndStatus(
            @Param("organizerEmail") String organizerEmail,
            @Param("status") TicketStatus status);

    @Query("""
            select count(ticket)
            from Ticket ticket
            join ticket.booking booking
            join booking.event event
            join event.organizer organizer
            where event.id = :eventId
              and lower(organizer.email) = lower(:organizerEmail)
              and ticket.status = :status
            """)
    long countByEventIdAndOrganizerEmailAndStatus(
            @Param("eventId") Long eventId,
            @Param("organizerEmail") String organizerEmail,
            @Param("status") TicketStatus status);

    @Query("""
            select new com.eventhub.booking.dto.OrganizerTicketExportRow(
                ticket.ticketCode,
                booking.bookingReference,
                booking.attendeeName,
                booking.attendeeEmail,
                ticket.status,
                ticket.issuedAt,
                ticket.checkedInAt)
            from Ticket ticket
            join ticket.booking booking
            join booking.event event
            join event.organizer organizer
            where event.id = :eventId
              and lower(organizer.email) = lower(:organizerEmail)
              and (:status is null or ticket.status = :status)
            """)
    org.springframework.data.domain.Page<com.eventhub.booking.dto.OrganizerTicketExportRow>
    findManifestRowsByEventIdAndOrganizerEmail(
            @Param("eventId") Long eventId,
            @Param("organizerEmail") String organizerEmail,
            @Param("status") TicketStatus status,
            Pageable pageable);

    @Query("""
            select ticket
            from Ticket ticket
            join fetch ticket.booking booking
            join booking.event event
            join event.organizer organizer
            where event.id = :eventId
              and lower(organizer.email) = lower(:organizerEmail)
            order by ticket.issuedAt asc, ticket.id asc
            """)
    List<Ticket> findManifestByEventIdAndOrganizerEmail(
            @Param("eventId") Long eventId,
            @Param("organizerEmail") String organizerEmail);

    @Query("""
            select ticket
            from Ticket ticket
            join fetch ticket.booking booking
            join booking.event event
            join event.organizer organizer
            where event.id = :eventId
              and lower(ticket.ticketCode) = lower(:ticketCode)
              and lower(organizer.email) = lower(:organizerEmail)
            """)
    Optional<Ticket> findByEventIdAndTicketCodeAndOrganizerEmail(
            @Param("eventId") Long eventId,
            @Param("ticketCode") String ticketCode,
            @Param("organizerEmail") String organizerEmail);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ticket from Ticket ticket where ticket.booking.id = :bookingId order by ticket.issuedAt asc")
    List<Ticket> findByBookingIdForUpdate(@Param("bookingId") Long bookingId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select ticket
            from Ticket ticket
            join ticket.booking booking
            join booking.event event
            join event.organizer organizer
            where event.id = :eventId
              and lower(ticket.ticketCode) = lower(:ticketCode)
              and lower(organizer.email) = lower(:organizerEmail)
            """)
    Optional<Ticket> findByEventIdAndTicketCodeAndOrganizerEmailForUpdate(
            @Param("eventId") Long eventId,
            @Param("ticketCode") String ticketCode,
            @Param("organizerEmail") String organizerEmail);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select ticket from Ticket ticket
            join ticket.booking booking
            join booking.event event
            join event.organizer organizer
            where lower(ticket.ticketCode) = lower(:ticketCode)
              and lower(organizer.email) = lower(:organizerEmail)
            """)
    Optional<Ticket> findByTicketCodeAndOrganizerEmailForUpdate(
            @Param("ticketCode") String ticketCode,
            @Param("organizerEmail") String organizerEmail);
}
