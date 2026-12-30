package com.eventhub.booking.domain;

import com.eventhub.account.domain.Account;
import com.eventhub.booking.exception.BookingStateConflictException;
import com.eventhub.event.domain.Event;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

/** A capacity-reserving booking made by an attendee for an event. */
@Entity
@Table(name = "bookings", uniqueConstraints = {
        @UniqueConstraint(name = "uk_bookings_reference", columnNames = "booking_reference")
})
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_reference", nullable = false, updatable = false, length = 36)
    private String bookingReference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    /**
     * Nullable only for historical bookings created before account ownership
     * was introduced. New bookings must always be created with an account.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id")
    private Account account;

    @NotBlank
    @Size(max = 120)
    @Column(name = "attendee_name", nullable = false, length = 120)
    private String attendeeName;

    @NotBlank
    @Email
    @Size(max = 254)
    @Column(name = "attendee_email", nullable = false, length = 254)
    private String attendeeEmail;

    @Min(1)
    @Column(nullable = false)
    private int quantity;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.CONFIRMED;

    @Column(name = "booked_at", nullable = false, updatable = false)
    private LocalDateTime bookedAt;

    protected Booking() {
        // Required by JPA.
    }

    public Booking(Event event, Account account, int quantity) {
        this.event = event;
        this.account = account;
        this.attendeeName = account.getFullName();
        this.attendeeEmail = account.getEmail();
        this.quantity = quantity;
    }

    /** Retained for mapping historical booking records in focused domain tests. */
    public Booking(Event event, String attendeeName, String attendeeEmail, int quantity) {
        this.event = event;
        this.attendeeName = attendeeName;
        this.attendeeEmail = attendeeEmail;
        this.quantity = quantity;
    }

    @PrePersist
    void onCreate() {
        bookedAt = LocalDateTime.now();
        if (bookingReference == null) {
            bookingReference = UUID.randomUUID().toString();
        }
        if (status == null) {
            status = BookingStatus.CONFIRMED;
        }
    }

    public void cancel() {
        if (status != BookingStatus.CONFIRMED) {
            throw new BookingStateConflictException("Only confirmed bookings can be cancelled");
        }
        status = BookingStatus.CANCELLED;
    }

    public Long getId() { return id; }
    public String getBookingReference() { return bookingReference; }
    public Event getEvent() { return event; }
    public Account getAccount() { return account; }
    public String getAttendeeName() { return attendeeName; }
    public String getAttendeeEmail() { return attendeeEmail; }
    public int getQuantity() { return quantity; }
    public BookingStatus getStatus() { return status; }
    public LocalDateTime getBookedAt() { return bookedAt; }
}
