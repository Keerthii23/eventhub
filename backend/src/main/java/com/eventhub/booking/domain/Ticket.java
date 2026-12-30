package com.eventhub.booking.domain;

import com.eventhub.booking.exception.TicketStateConflictException;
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

import java.time.LocalDateTime;
import java.util.UUID;

/** One admission credential issued for a single seat in a booking. */
@Entity
@Table(name = "tickets", uniqueConstraints = {
        @UniqueConstraint(name = "uk_tickets_code", columnNames = "ticket_code")
})
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ticket_code", nullable = false, updatable = false, length = 36)
    private String ticketCode = UUID.randomUUID().toString();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketStatus status = TicketStatus.ACTIVE;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private LocalDateTime issuedAt = LocalDateTime.now();

    @Column(name = "checked_in_at")
    private LocalDateTime checkedInAt;

    protected Ticket() {
        // Required by JPA.
    }

    public Ticket(Booking booking) {
        this.booking = booking;
    }

    public void markUsed() {
        if (status != TicketStatus.ACTIVE) {
            throw new TicketStateConflictException(
                    "Only active tickets can be checked in; current status is " + status);
        }
        status = TicketStatus.USED;
        checkedInAt = LocalDateTime.now();
    }

    public void voidTicket() {
        if (status != TicketStatus.ACTIVE) {
            throw new TicketStateConflictException(
                    "Only active tickets can be voided; current status is " + status);
        }
        status = TicketStatus.VOID;
    }

    @PrePersist
    void onCreate() {
        if (ticketCode == null) {
            ticketCode = UUID.randomUUID().toString();
        }
        if (status == null) {
            status = TicketStatus.ACTIVE;
        }
        if (issuedAt == null) {
            issuedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public String getTicketCode() { return ticketCode; }
    public Booking getBooking() { return booking; }
    public TicketStatus getStatus() { return status; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
    public LocalDateTime getCheckedInAt() { return checkedInAt; }
}
