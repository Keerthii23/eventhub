package com.eventhub.event.domain;

import com.eventhub.account.domain.Account;

import com.eventhub.event.exception.EventStateConflictException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Persistent event information managed by the EventHub platform.
 */
@Entity
@Table(name = "events", indexes = {
        @Index(name = "idx_events_status_start_at", columnList = "status, start_at"),
        @Index(name = "idx_events_start_at", columnList = "start_at")
})
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organizer_id")
    private Account organizer;

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String title;

    @Size(max = 2000)
    @Column(length = 2000)
    private String description;

    @NotBlank
    @Size(max = 200)
    @Column(nullable = false, length = 200)
    private String venue;

    @NotNull
    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @NotNull
    @Column(name = "end_at", nullable = false)
    private LocalDateTime endAt;

    @Min(1)
    @Column(nullable = false)
    private int capacity;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventStatus status = EventStatus.DRAFT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Event() {
        // Required by JPA.
    }

    public Event(String title, String description, String venue,
                 LocalDateTime startAt, LocalDateTime endAt, int capacity) {
        this.title = title;
        this.description = description;
        this.venue = venue;
        this.startAt = startAt;
        this.endAt = endAt;
        this.capacity = capacity;
    }

    public Event(Account organizer, String title, String description, String venue,
                 LocalDateTime startAt, LocalDateTime endAt, int capacity) {
        this(title, description, venue, startAt, endAt, capacity);
        this.organizer = organizer;
    }

    public void publish() {
        if (status != EventStatus.DRAFT) {
            throw new EventStateConflictException(
                    "Only draft events can be published; current status is " + status);
        }
        status = EventStatus.PUBLISHED;
    }

    public void cancel() {
        if (status != EventStatus.PUBLISHED) {
            throw new EventStateConflictException(
                    "Only published events can be cancelled; current status is " + status);
        }
        status = EventStatus.CANCELLED;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) {
            status = EventStatus.DRAFT;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @AssertTrue(message = "Event end time must be after its start time")
    public boolean isScheduleValid() {
        return startAt == null || endAt == null || endAt.isAfter(startAt);
    }

    public Account getOrganizer() {
        return organizer;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public void setStartAt(LocalDateTime startAt) {
        this.startAt = startAt;
    }

    public LocalDateTime getEndAt() {
        return endAt;
    }

    public void setEndAt(LocalDateTime endAt) {
        this.endAt = endAt;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public EventStatus getStatus() {
        return status;
    }

    /**
     * Intended for persistence mapping and controlled test setup. Business
     * transitions should use publish() and cancel().
     */
    public void setStatus(EventStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
