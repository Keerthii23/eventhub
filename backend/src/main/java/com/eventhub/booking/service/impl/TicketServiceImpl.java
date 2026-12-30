package com.eventhub.booking.service.impl;

import com.eventhub.booking.domain.Ticket;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.TicketResponse;
import com.eventhub.booking.exception.TicketNotFoundException;
import com.eventhub.booking.exception.TicketStateConflictException;
import com.eventhub.booking.repository.TicketRepository;
import com.eventhub.booking.service.TicketService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Serializes check-in attempts so a ticket can only be consumed once. */
@Service
@Transactional
public class TicketServiceImpl implements TicketService {

    private final TicketRepository ticketRepository;

    public TicketServiceImpl(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Override
    public TicketResponse checkIn(String ticketCode) {
        String normalizedCode = ticketCode.trim();
        Ticket ticket = ticketRepository.findByTicketCodeForUpdate(normalizedCode)
                .orElseThrow(() -> new TicketNotFoundException(normalizedCode));

        if (ticket.getStatus() != TicketStatus.ACTIVE) {
            throw new TicketStateConflictException(
                    "Ticket cannot be checked in because its status is " + ticket.getStatus());
        }

        ticket.markUsed();
        return new TicketResponse(
                ticket.getTicketCode(),
                ticket.getStatus(),
                ticket.getIssuedAt(),
                ticket.getCheckedInAt());
    }
}
