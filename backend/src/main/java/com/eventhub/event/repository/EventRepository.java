package com.eventhub.event.repository;

import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

/** Database access operations for events. */
public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByStatusAndStartAtAfterOrderByStartAtAsc(
            EventStatus status, LocalDateTime referenceTime);

    Page<Event> findByStatusAndTitleContainingIgnoreCase(
            EventStatus status, String title, Pageable pageable);

    Page<Event> findByStatus(EventStatus status, Pageable pageable);

    long countByStatus(EventStatus status);

    boolean existsByTitleIgnoreCaseAndStartAt(String title, LocalDateTime startAt);
}
