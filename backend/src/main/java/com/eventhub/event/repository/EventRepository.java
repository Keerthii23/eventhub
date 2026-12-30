package com.eventhub.event.repository;

import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Database access operations for events. */
public interface EventRepository extends JpaRepository<Event, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select event from Event event where event.id = :eventId")
    Optional<Event> findByIdForUpdate(@Param("eventId") Long eventId);

    @Query("select event from Event event join event.organizer organizer where event.id = :eventId and lower(organizer.email) = lower(:email)")
    Optional<Event> findByIdAndOrganizerEmail(@Param("eventId") Long eventId, @Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select event from Event event join event.organizer organizer where event.id = :eventId and lower(organizer.email) = lower(:email)")
    Optional<Event> findByIdAndOrganizerEmailForUpdate(@Param("eventId") Long eventId, @Param("email") String email);

    @Query("""
            select event from Event event
            join event.organizer organizer
            where lower(organizer.email) = lower(:organizerEmail)
            """)
    Page<Event> findAllByOrganizerEmail(
            @Param("organizerEmail") String organizerEmail,
            Pageable pageable);

    @Query("""
            select event from Event event
            join event.organizer organizer
            where lower(organizer.email) = lower(:organizerEmail)
              and (:status is null or event.status = :status)
              and (:search is null
                   or lower(event.title) like lower(concat('%', :search, '%'))
                   or lower(event.venue) like lower(concat('%', :search, '%')))
            """)
    Page<Event> searchOrganizerEvents(
            @Param("organizerEmail") String organizerEmail,
            @Param("status") EventStatus status,
            @Param("search") String search,
            Pageable pageable);

    @Query("""
            select event from Event event
            join event.organizer organizer
            where lower(organizer.email) = lower(:organizerEmail)
              and (:status is null or event.status = :status)
              and (:search is null or lower(event.title) like lower(concat('%', :search, '%'))
                   or lower(event.venue) like lower(concat('%', :search, '%'))
                   or lower(coalesce(event.description, '')) like lower(concat('%', :search, '%')))
              and (:fromInclusive is null or event.startAt >= :fromInclusive)
              and (:toExclusive is null or event.startAt < :toExclusive)
            """)
    Page<Event> searchOrganizerEventsByDateRange(
            @Param("organizerEmail") String organizerEmail,
            @Param("status") EventStatus status,
            @Param("search") String search,
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            Pageable pageable);

    @Query("""
            select count(event)
            from Event event
            join event.organizer organizer
            where lower(organizer.email) = lower(:organizerEmail)
              and event.status = :status
            """)
    long countByOrganizerEmailAndStatus(
            @Param("organizerEmail") String organizerEmail,
            @Param("status") EventStatus status);

    @Query("""
            select coalesce(sum(event.capacity), 0)
            from Event event
            join event.organizer organizer
            where lower(organizer.email) = lower(:organizerEmail)
            """)
    long sumCapacityByOrganizerEmail(@Param("organizerEmail") String organizerEmail);

    List<Event> findByStatusAndStartAtAfterOrderByStartAtAsc(
            EventStatus status, LocalDateTime referenceTime);

    Page<Event> findByStatusAndStartAtAfter(
            EventStatus status, LocalDateTime referenceTime, Pageable pageable);

    @Query("""
            select event from Event event
            where event.status = :status
              and (
                    :search is null
                    or lower(event.title) like lower(concat('%', :search, '%'))
                    or lower(event.venue) like lower(concat('%', :search, '%'))
              )
            """)
    Page<Event> searchByStatusAndTitleOrVenue(
            @Param("status") EventStatus status,
            @Param("search") String search,
            Pageable pageable);

    @Query("""
            select event from Event event
            left join event.organizer organizer
            where event.status = :status
              and (:search is null
                   or lower(event.title) like lower(concat('%', :search, '%'))
                   or lower(event.venue) like lower(concat('%', :search, '%'))
                   or lower(coalesce(organizer.fullName, '')) like lower(concat('%', :search, '%'))
                   or lower(coalesce(event.description, '')) like lower(concat('%', :search, '%')))
              and (:fromInclusive is null or event.startAt >= :fromInclusive)
              and (:toExclusive is null or event.startAt < :toExclusive)
              and (:minCapacity is null or event.capacity >= :minCapacity)
              and (:maxCapacity is null or event.capacity <= :maxCapacity)
            """)
    Page<Event> searchPublishedEventsByDateRange(
            @Param("status") EventStatus status,
            @Param("search") String search,
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("minCapacity") Integer minCapacity,
            @Param("maxCapacity") Integer maxCapacity,
            Pageable pageable);

    Page<Event> findByStatusAndTitleContainingIgnoreCase(
            EventStatus status, String title, Pageable pageable);

    Page<Event> findByStatus(EventStatus status, Pageable pageable);

    long countByStatus(EventStatus status);

    boolean existsByTitleIgnoreCaseAndStartAt(String title, LocalDateTime startAt);
}
