package com.eventhub.booking.service;

import com.eventhub.booking.dto.OrganizerTicketCheckInSummary;
import com.eventhub.booking.dto.OrganizerTicketCheckInRow;
import com.eventhub.booking.dto.OrganizerTicketExportRow;
import com.eventhub.booking.dto.OrganizerTicketLookupResponse;
import com.eventhub.booking.dto.TicketCheckInBatchResult;
import java.util.Collection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.eventhub.booking.dto.TicketResponse;
import com.eventhub.booking.domain.TicketStatus;

import java.util.List;

/** Application operations for validating and managing organizer-owned tickets. */
public interface TicketService {
    TicketResponse checkIn(String ticketCode, String organizerEmail);

    List<TicketResponse> getBookingTickets(Long bookingId, String attendeeEmail);
    List<TicketResponse> getBookingTickets(Long bookingId, String attendeeEmail, TicketStatus status);
    Page<TicketResponse> getBookingTicketsPage(
            Long bookingId, String attendeeEmail, TicketStatus status, Pageable pageable);

    Page<OrganizerTicketCheckInRow> getEventCheckInHistory(Long eventId, String organizerEmail, Pageable pageable);
    Page<OrganizerTicketCheckInRow> getEventCheckInHistory(Long eventId, String organizerEmail,
            java.time.LocalDateTime fromInclusive, java.time.LocalDateTime toExclusive, Pageable pageable);

    OrganizerTicketCheckInSummary getEventCheckInSummary(Long eventId, String organizerEmail);

    List<OrganizerTicketExportRow> getEventTicketManifest(Long eventId, String organizerEmail);

    Page<OrganizerTicketExportRow> getEventTicketManifestPage(Long eventId, String organizerEmail, Pageable pageable);
    Page<OrganizerTicketExportRow> getEventTicketManifestPage(
            Long eventId, String organizerEmail, TicketStatus status, Pageable pageable);

    OrganizerTicketLookupResponse getTicketDetails(Long eventId, String ticketCode, String organizerEmail);

    TicketCheckInBatchResult checkInBatch(Long eventId, Collection<String> ticketCodes, String organizerEmail);
}
