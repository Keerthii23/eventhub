package com.eventhub.booking.service.impl;

import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.OrganizerTicketCheckInSummary;
import com.eventhub.booking.dto.OrganizerTicketExportRow;
import com.eventhub.booking.dto.OrganizerTicketLookupResponse;
import com.eventhub.booking.dto.TicketResponse;
import com.eventhub.booking.exception.TicketNotFoundException;
import com.eventhub.booking.exception.TicketStateConflictException;
import com.eventhub.booking.repository.TicketRepository;
import com.eventhub.booking.service.TicketService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TicketServiceImpl implements TicketService {
    private final TicketRepository ticketRepository;

    public TicketServiceImpl(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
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
}
