package com.eventhub.booking.service;

import com.eventhub.booking.dto.OrganizerTicketCheckInSummary;
import com.eventhub.booking.dto.OrganizerTicketExportRow;
import com.eventhub.booking.dto.OrganizerTicketLookupResponse;
import com.eventhub.booking.dto.TicketCheckInBatchResult;
import java.util.Collection;
import com.eventhub.booking.dto.TicketResponse;

import java.util.List;

/** Application operations for validating and managing organizer-owned tickets. */
public interface TicketService {
    TicketResponse checkIn(String ticketCode, String organizerEmail);

    OrganizerTicketCheckInSummary getEventCheckInSummary(Long eventId, String organizerEmail);

    List<OrganizerTicketExportRow> getEventTicketManifest(Long eventId, String organizerEmail);

    OrganizerTicketLookupResponse getTicketDetails(Long eventId, String ticketCode, String organizerEmail);

    TicketCheckInBatchResult checkInBatch(Long eventId, Collection<String> ticketCodes, String organizerEmail);
}
