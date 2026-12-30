package com.eventhub.booking.repository;

import com.eventhub.booking.domain.Booking;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.dto.OrganizerAttendeeExportRow;
import com.eventhub.booking.dto.AttendeeBookingExportRow;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    boolean existsByEvent_Id(Long eventId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select booking from Booking booking where booking.id = :bookingId")
    Optional<Booking> findByIdForUpdate(@Param("bookingId") Long bookingId);

    @Query("""
            select booking
            from Booking booking
            join booking.account account
            where booking.id = :bookingId
              and lower(account.email) = lower(:email)
            """)
    Optional<Booking> findByIdAndAccountEmail(
            @Param("bookingId") Long bookingId,
            @Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select booking
            from Booking booking
            join booking.account account
            where booking.id = :bookingId
              and lower(account.email) = lower(:email)
            """)
    Optional<Booking> findByIdAndAccountEmailForUpdate(
            @Param("bookingId") Long bookingId,
            @Param("email") String email);

    @Query("""
            select booking
            from Booking booking
            join booking.account account
            where lower(account.email) = lower(:email)
            """)
    Page<Booking> findAllByAccountEmail(
            @Param("email") String email,
            Pageable pageable);

    @Query("""
            select booking
            from Booking booking
            join booking.account account
            where lower(account.email) = lower(:email)
              and (:status is null or booking.status = :status)
            """)
    Page<Booking> findAttendeeBookingsByEmailAndStatus(
            @Param("email") String email,
            @Param("status") BookingStatus status,
            Pageable pageable);

    @Query("""
            select booking
            from Booking booking
            join booking.account account
            where lower(account.email) = lower(:email)
              and (:status is null or booking.status = :status)
              and (:search is null
                   or lower(booking.bookingReference) like lower(concat('%', :search, '%'))
                   or lower(booking.event.title) like lower(concat('%', :search, '%'))
                   or lower(booking.event.venue) like lower(concat('%', :search, '%')))
            """)
    Page<Booking> searchAttendeeBookings(
            @Param("email") String email,
            @Param("status") BookingStatus status,
            @Param("search") String search,
            Pageable pageable);

    @Query("""
            select booking
            from Booking booking
            join booking.account account
            where lower(account.email) = lower(:email)
              and (:status is null or booking.status = :status)
              and (:fromInclusive is null or booking.bookedAt >= :fromInclusive)
              and (:toExclusive is null or booking.bookedAt < :toExclusive)
            """)
    Page<Booking> findAttendeeBookingsByDateRange(
            @Param("email") String email,
            @Param("status") BookingStatus status,
            @Param("fromInclusive") java.time.LocalDateTime fromInclusive,
            @Param("toExclusive") java.time.LocalDateTime toExclusive,
            Pageable pageable);

    @Query("""
            select booking from Booking booking join booking.account account
            where lower(account.email) = lower(:email)
              and (:status is null or booking.status = :status)
              and (:search is null or lower(booking.bookingReference) like lower(concat('%', :search, '%'))
                   or lower(booking.event.title) like lower(concat('%', :search, '%'))
                   or lower(booking.event.venue) like lower(concat('%', :search, '%')))
              and (:fromInclusive is null or booking.bookedAt >= :fromInclusive)
              and (:toExclusive is null or booking.bookedAt < :toExclusive)
            """)
    Page<Booking> searchAttendeeBookingsByDateRange(
            @Param("email") String email, @Param("status") BookingStatus status,
            @Param("search") String search, @Param("fromInclusive") java.time.LocalDateTime fromInclusive,
            @Param("toExclusive") java.time.LocalDateTime toExclusive, Pageable pageable);

    @Query("""
            select new com.eventhub.booking.dto.AttendeeBookingExportRow(
                booking.bookingReference,
                booking.event.title,
                booking.quantity,
                booking.status,
                booking.bookedAt,
                booking.event.venue,
                booking.event.startAt)
            from Booking booking
            join booking.account account
            where lower(account.email) = lower(:attendeeEmail)
            """)
    Page<AttendeeBookingExportRow> findAttendeeBookingExportRows(
            @Param("attendeeEmail") String attendeeEmail,
            Pageable pageable);

    @Query("""
            select booking
            from Booking booking
            join booking.event event
            join event.organizer organizer
            where event.id = :eventId
              and lower(organizer.email) = lower(:organizerEmail)
            """)
    Page<Booking> findAllByEventIdAndOrganizerEmail(
            @Param("eventId") Long eventId,
            @Param("organizerEmail") String organizerEmail,
            Pageable pageable);

    @Query("""
            select booking
            from Booking booking
            join booking.event event
            join event.organizer organizer
            where event.id = :eventId
              and lower(organizer.email) = lower(:organizerEmail)
              and (:status is null or booking.status = :status)
            """)
    Page<Booking> findEventBookingsByOrganizerEmailAndStatus(
            @Param("eventId") Long eventId,
            @Param("organizerEmail") String organizerEmail,
            @Param("status") BookingStatus status,
            Pageable pageable);

    @Query("""
            select booking
            from Booking booking
            join booking.event event
            join event.organizer organizer
            where event.id = :eventId
              and lower(organizer.email) = lower(:organizerEmail)
              and (:status is null or booking.status = :status)
              and (:search is null
                   or lower(booking.attendeeName) like lower(concat('%', :search, '%'))
                   or lower(booking.attendeeEmail) like lower(concat('%', :search, '%'))
                   or lower(booking.bookingReference) like lower(concat('%', :search, '%')))
            """)
    Page<Booking> searchEventBookings(
            @Param("eventId") Long eventId,
            @Param("organizerEmail") String organizerEmail,
            @Param("status") BookingStatus status,
            @Param("search") String search,
            Pageable pageable);

    @Query("""
            select booking from Booking booking join booking.event event join event.organizer organizer
            where event.id = :eventId and lower(organizer.email) = lower(:organizerEmail)
              and (:status is null or booking.status = :status)
              and (:search is null or lower(booking.attendeeName) like lower(concat('%', :search, '%'))
                   or lower(booking.attendeeEmail) like lower(concat('%', :search, '%'))
                   or lower(booking.bookingReference) like lower(concat('%', :search, '%')))
              and (:fromInclusive is null or booking.bookedAt >= :fromInclusive)
              and (:toExclusive is null or booking.bookedAt < :toExclusive)
            """)
    Page<Booking> searchEventBookingsByDateRange(
            @Param("eventId") Long eventId, @Param("organizerEmail") String organizerEmail,
            @Param("status") BookingStatus status, @Param("search") String search,
            @Param("fromInclusive") java.time.LocalDateTime fromInclusive,
            @Param("toExclusive") java.time.LocalDateTime toExclusive, Pageable pageable);

    @Query("""
            select new com.eventhub.booking.dto.OrganizerAttendeeExportRow(
                booking.bookingReference,
                booking.attendeeName,
                booking.attendeeEmail,
                booking.quantity,
                booking.status,
                booking.bookedAt)
            from Booking booking
            join booking.event event
            join event.organizer organizer
            where event.id = :eventId
              and lower(organizer.email) = lower(:organizerEmail)
              and (:status is null or booking.status = :status)
            """)
    Page<OrganizerAttendeeExportRow> findAttendeeExportRowsByEventIdAndOrganizerEmail(
            @Param("eventId") Long eventId,
            @Param("organizerEmail") String organizerEmail,
            @Param("status") BookingStatus status,
            Pageable pageable);

    @Query("""
            select new com.eventhub.booking.dto.OrganizerAttendeeExportRow(
                booking.bookingReference, booking.attendeeName, booking.attendeeEmail,
                booking.quantity, booking.status, booking.bookedAt)
            from Booking booking join booking.event event join event.organizer organizer
            where event.id = :eventId and lower(organizer.email) = lower(:organizerEmail)
              and (:status is null or booking.status = :status)
              and (:fromInclusive is null or booking.bookedAt >= :fromInclusive)
              and (:toExclusive is null or booking.bookedAt < :toExclusive)
            """)
    Page<OrganizerAttendeeExportRow> findAttendeeExportRowsByDateRange(
            @Param("eventId") Long eventId, @Param("organizerEmail") String organizerEmail,
            @Param("status") BookingStatus status,
            @Param("fromInclusive") java.time.LocalDateTime fromInclusive,
            @Param("toExclusive") java.time.LocalDateTime toExclusive, Pageable pageable);

    @Query("""
            select count(booking)
            from Booking booking
            join booking.event event
            join event.organizer organizer
            where lower(organizer.email) = lower(:organizerEmail)
              and booking.status = :status
            """)
    long countByOrganizerEmailAndStatus(
            @Param("organizerEmail") String organizerEmail,
            @Param("status") BookingStatus status);

    @Query("""
            select coalesce(sum(booking.quantity), 0)
            from Booking booking
            join booking.event event
            join event.organizer organizer
            where lower(organizer.email) = lower(:organizerEmail)
              and booking.status = :status
            """)
    long sumQuantityByOrganizerEmailAndStatus(
            @Param("organizerEmail") String organizerEmail,
            @Param("status") BookingStatus status);

    long countByEvent_IdAndStatus(Long eventId, BookingStatus status);

    @Query("""
            select coalesce(sum(b.quantity), 0)
            from Booking b
            where b.event.id = :eventId and b.status in :statuses
            """)
    long sumQuantityByEventAndStatuses(
            @Param("eventId") Long eventId,
            @Param("statuses") Collection<BookingStatus> statuses);
    @Query("""
            select count(booking)
            from Booking booking
            join booking.account account
            where lower(account.email) = lower(:attendeeEmail)
              and booking.status = :status
            """)
    long countByAttendeeEmailAndStatus(
            @Param("attendeeEmail") String attendeeEmail,
            @Param("status") BookingStatus status);

    @Query("""
            select coalesce(sum(booking.quantity), 0)
            from Booking booking
            join booking.account account
            where lower(account.email) = lower(:attendeeEmail)
              and booking.status = :status
            """)
    long sumQuantityByAttendeeEmailAndStatus(
            @Param("attendeeEmail") String attendeeEmail,
            @Param("status") BookingStatus status);

}