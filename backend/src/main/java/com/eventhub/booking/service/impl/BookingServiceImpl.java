package com.eventhub.booking.service.impl;

import com.eventhub.booking.domain.Booking;
import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.dto.BookingResponse;
import com.eventhub.booking.dto.CreateBookingRequest;
import com.eventhub.booking.exception.BookingNotFoundException;
import com.eventhub.booking.exception.EventCapacityExceededException;
import com.eventhub.booking.repository.BookingRepository;
import com.eventhub.booking.service.BookingService;
import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.exception.EventNotFoundException;
import com.eventhub.event.exception.EventStateConflictException;
import com.eventhub.event.repository.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Transactional booking operations with serialized event-capacity checks. */
@Service
@Transactional
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;

    public BookingServiceImpl(
            BookingRepository bookingRepository,
            EventRepository eventRepository) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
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
        int remaining = event.getCapacity() - Math.toIntExact(reserved);
        if (request.quantity() > remaining) {
            throw new EventCapacityExceededException(event.getId(), Math.max(remaining, 0));
        }

        Booking booking = new Booking(
                event,
                request.attendeeName().trim(),
                request.attendeeEmail().trim().toLowerCase(),
                request.quantity());
        return toResponse(bookingRepository.save(booking));
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));
        return toResponse(booking);
    }

    private BookingResponse toResponse(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getBookingReference(),
                booking.getEvent().getId(),
                booking.getEvent().getTitle(),
                booking.getAttendeeName(),
                booking.getAttendeeEmail(),
                booking.getQuantity(),
                booking.getStatus(),
                booking.getBookedAt());
    }
}
