package com.eventhub.booking.service.impl;

import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.OrganizerTicketCheckInSummary;
import com.eventhub.booking.dto.OrganizerTicketCheckInRow;
import com.eventhub.booking.dto.OrganizerTicketExportRow;
import com.eventhub.booking.dto.OrganizerTicketLookupResponse;
import com.eventhub.booking.dto.TicketCheckInBatchResult;
import com.eventhub.booking.dto.TicketResponse;
import com.eventhub.booking.exception.TicketNotFoundException;
import com.eventhub.booking.exception.TicketStateConflictException;
import com.eventhub.booking.repository.TicketRepository;
import com.eventhub.booking.service.TicketService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Collection;
import java.util.ArrayList;

@Service
@Transactional
public class TicketServiceImpl implements TicketService {
    private final TicketRepository ticketRepository;

    public TicketServiceImpl(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> getBookingTickets(Long bookingId, String attendeeEmail) {
        return getBookingTickets(bookingId, attendeeEmail, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> getBookingTickets(Long bookingId, String attendeeEmail, TicketStatus status) {
        return ticketRepository.findByBookingIdAndAttendeeEmailAndStatus(bookingId, attendeeEmail, status)
                .stream()
                .map(ticket -> new TicketResponse(
                        ticket.getTicketCode(),
                        ticket.getStatus(),
                        ticket.getIssuedAt(),
                        ticket.getCheckedInAt()))
                .toList();
    }

    @Override
    public TicketResponse checkIn(String ticketCode, String organizerEmail) {
        String normalizedCode = ticketCode.trim();
        Ticket ticket = ticketRepository.findByTicketCodeAndOrganizerEmailForUpdate(
                        normalizedCode, organizerEmail)
                .orElseThrow(() -> new TicketNotFoundException(normalizedCode));
        if (ticket.getStatus() != TicketStatus.ACTIVE) {
            throw new TicketStateConflictException(
                    "Ticket cannot be checked in because its status is " + ticket.getStatus());
        }
        ticket.markUsed();
        return new TicketResponse(ticket.getTicketCode(), ticket.getStatus(),
                ticket.getIssuedAt(), ticket.getCheckedInAt());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TicketResponse> getBookingTicketsPage(
            Long bookingId, String attendeeEmail, TicketStatus status, Pageable pageable) {
        return ticketRepository.findWalletPage(bookingId, attendeeEmail, status, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrganizerTicketCheckInRow> getEventCheckInHistory(
            Long eventId, String organizerEmail, Pageable pageable) {
        return getEventCheckInHistory(eventId, organizerEmail, null, null, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrganizerTicketCheckInRow> getEventCheckInHistory(
            Long eventId, String organizerEmail, java.time.LocalDateTime fromInclusive,
            java.time.LocalDateTime toExclusive, Pageable pageable) {
        return ticketRepository.findCheckInHistoryByEventIdAndOrganizerEmail(
                eventId, organizerEmail, fromInclusive, toExclusive, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizerTicketCheckInSummary getEventCheckInSummary(Long eventId, String organizerEmail) {
        long active = ticketRepository.countByEventIdAndOrganizerEmailAndStatus(
                eventId, organizerEmail, TicketStatus.ACTIVE);
        long checkedIn = ticketRepository.countByEventIdAndOrganizerEmailAndStatus(
                eventId, organizerEmail, TicketStatus.USED);
        long voided = ticketRepository.countByEventIdAndOrganizerEmailAndStatus(
                eventId, organizerEmail, TicketStatus.VOID);
        return new OrganizerTicketCheckInSummary(eventId, active, checkedIn, voided);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrganizerTicketExportRow> getEventTicketManifest(Long eventId, String organizerEmail) {
        return ticketRepository.findManifestByEventIdAndOrganizerEmail(eventId, organizerEmail)
                .stream()
                .map(ticket -> new OrganizerTicketExportRow(
                        ticket.getTicketCode(),
                        ticket.getBooking().getBookingReference(),
                        ticket.getBooking().getAttendeeName(),
                        ticket.getBooking().getAttendeeEmail(),
                        ticket.getStatus(),
                        ticket.getIssuedAt(),
                        ticket.getCheckedInAt()))
                .toList();
    }
    @Override
    @Transactional(readOnly = true)
    public Page<OrganizerTicketExportRow> getEventTicketManifestPage(
            Long eventId, String organizerEmail, Pageable pageable) {
        return getEventTicketManifestPage(eventId, organizerEmail, null, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrganizerTicketExportRow> getEventTicketManifestPage(
            Long eventId, String organizerEmail, TicketStatus status, Pageable pageable) {
        return ticketRepository.findManifestRowsByEventIdAndOrganizerEmail(
                eventId, organizerEmail, status, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizerTicketLookupResponse getTicketDetails(
            Long eventId, String ticketCode, String organizerEmail) {
        String normalizedCode = ticketCode.trim();
        Ticket ticket = ticketRepository.findByEventIdAndTicketCodeAndOrganizerEmail(
                        eventId, normalizedCode, organizerEmail)
                .orElseThrow(() -> new TicketNotFoundException(normalizedCode));
        return new OrganizerTicketLookupResponse(
                ticket.getTicketCode(),
                ticket.getBooking().getBookingReference(),
                ticket.getBooking().getAttendeeName(),
                ticket.getBooking().getAttendeeEmail(),
                ticket.getStatus(),
                ticket.getIssuedAt(),
                ticket.getCheckedInAt());
    }
    @Override
    public TicketCheckInBatchResult checkInBatch(
            Long eventId, Collection<String> ticketCodes, String organizerEmail) {
        List<TicketCheckInBatchResult.TicketCheckInBatchItem> results = new ArrayList<>();
        int successful = 0;
        for (String rawCode : ticketCodes) {
            String code = rawCode.trim();
            try {
                Ticket ticket = ticketRepository.findByEventIdAndTicketCodeAndOrganizerEmailForUpdate(
                                eventId, code, organizerEmail)
                        .orElseThrow(() -> new TicketNotFoundException(code));
                if (ticket.getStatus() != TicketStatus.ACTIVE) {
                    throw new TicketStateConflictException(
                            "Ticket cannot be checked in because its status is " + ticket.getStatus());
                }
                ticket.markUsed();
                results.add(new TicketCheckInBatchResult.TicketCheckInBatchItem(
                        code, true, TicketStatus.USED.name(), "Ticket checked in successfully"));
                successful++;
            } catch (TicketNotFoundException exception) {
                results.add(new TicketCheckInBatchResult.TicketCheckInBatchItem(
                        code, false, "NOT_FOUND", "Ticket was not found for this event and organizer"));
            } catch (TicketStateConflictException exception) {
                results.add(new TicketCheckInBatchResult.TicketCheckInBatchItem(
                        code, false, "CONFLICT", exception.getMessage()));
            }
        }
        return new TicketCheckInBatchResult(ticketCodes.size(), successful,
                ticketCodes.size() - successful, List.copyOf(results));
    }
}
