package com.eventhub.booking.service.impl;

import com.eventhub.booking.domain.Booking;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.BookingResponse;
import com.eventhub.booking.dto.CreateBookingRequest;
import com.eventhub.booking.dto.TicketResponse;
import com.eventhub.booking.exception.BookingNotFoundException;
import com.eventhub.booking.exception.BookingStateConflictException;
import com.eventhub.booking.exception.EventCapacityExceededException;
import com.eventhub.booking.repository.BookingRepository;
import com.eventhub.booking.repository.TicketRepository;
import com.eventhub.booking.service.BookingService;
import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.exception.EventNotFoundException;
import com.eventhub.event.exception.EventStateConflictException;
import com.eventhub.event.repository.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.IntStream;

/** Transactional booking operations with serialized capacity checks and ticket issuance. */
@Service
@Transactional
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final TicketRepository ticketRepository;

    public BookingServiceImpl(
            BookingRepository bookingRepository,
            EventRepository eventRepository,
            TicketRepository ticketRepository) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
        this.ticketRepository = ticketRepository;
    }

    @Override
    public BookingResponse createBooking(CreateBookingRequest request) {
        Event event = eventRepository.findByIdForUpdate(request.eventId())
                .orElseThrow(() -> new EventNotFoundException(request.eventId()));

        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new EventStateConflictException("Bookings are available only for published events");
        }

        long reserved = bookingRepository.sumQuantityByEventAndStatuses(
                event.getId(), List.of(BookingStatus.CONFIRMED));
        long remaining = event.getCapacity() - reserved;
        if (request.quantity() > remaining) {
            throw new EventCapacityExceededException(event.getId(), Math.max(remaining, 0L));
        }

        Booking booking = new Booking(
                event,
                request.attendeeName().trim(),
                request.attendeeEmail().trim().toLowerCase(),
                request.quantity());
        Booking savedBooking = bookingRepository.save(booking);

        List<Ticket> issuedTickets = IntStream.range(0, savedBooking.getQuantity())
                .mapToObj(index -> new Ticket(savedBooking))
                .toList();
        ticketRepository.saveAll(issuedTickets);

        return toResponse(savedBooking);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));
        return toResponse(booking);
    }

    @Override
    public BookingResponse cancelBooking(Long bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BookingStateConflictException("Only confirmed bookings can be cancelled");
        }

        eventRepository.findByIdForUpdate(booking.getEvent().getId())
                .orElseThrow(() -> new EventNotFoundException(booking.getEvent().getId()));

        List<Ticket> tickets = ticketRepository.findByBookingIdForUpdate(bookingId);
        boolean hasNonActiveTicket = tickets.stream()
                .anyMatch(ticket -> ticket.getStatus() != TicketStatus.ACTIVE);
        if (hasNonActiveTicket) {
            throw new BookingStateConflictException(
                    "A booking cannot be cancelled after one of its tickets has been used or voided");
        }

        booking.cancel();
        tickets.forEach(Ticket::voidTicket);
        return toResponse(booking);
    }

    private BookingResponse toResponse(Booking booking) {
        List<TicketResponse> tickets = ticketRepository
                .findByBookingIdOrderByIssuedAtAsc(booking.getId())
                .stream()
                .map(ticket -> new TicketResponse(
                        ticket.getTicketCode(),
                        ticket.getStatus(),
                        ticket.getIssuedAt(),
                        ticket.getCheckedInAt()))
                .toList();

        return new BookingResponse(
                booking.getId(),
                booking.getBookingReference(),
                booking.getEvent().getId(),
                booking.getEvent().getTitle(),
                booking.getAttendeeName(),
                booking.getAttendeeEmail(),
                booking.getQuantity(),
                booking.getStatus(),
                booking.getBookedAt(),
                tickets);
    }
}
