package com.eventhub.booking.controller;

import com.eventhub.booking.dto.OrganizerTicketLookupResponse;
import com.eventhub.booking.dto.OrganizerTicketCheckInRow;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.util.List;
import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrganizerTicketLookupControllerTests {
    @Test
    void delegatesLookupUsingAuthenticatedOrganizerAndEvent() {
        TicketService service = mock(TicketService.class);
        OrganizerTicketController controller = new OrganizerTicketController(service);
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();
        var expected = new OrganizerTicketLookupResponse("code-1", "booking-1", "Attendee",
                "attendee@example.com", TicketStatus.ACTIVE, LocalDateTime.now(), null);
        when(service.getTicketDetails(7L, "code-1", "host@example.com")).thenReturn(expected);

        var response = controller.lookupTicket(7L, "code-1", organizer);

        assertThat(response).isEqualTo(expected);
        verify(service).getTicketDetails(7L, "code-1", "host@example.com");
    }
    @Test
    void returnsPagedCheckInHistoryForAuthenticatedOrganizer() {
        TicketService service = mock(TicketService.class);
        OrganizerTicketController controller = new OrganizerTicketController(service);
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();
        var pageable = PageRequest.of(0, 25, Sort.by(Sort.Direction.DESC, "checkedInAt"));
        var row = new OrganizerTicketCheckInRow(
                "code-2", "booking-2", "Attendee Two", "attendee2@example.com",
                LocalDateTime.of(2026, 12, 30, 10, 30));
        when(service.getEventCheckInHistory(7L, "host@example.com", null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(row), pageable, 1));

        var response = controller.getCheckInHistory(7L, organizer, null, null, pageable);

        assertThat(response.getContent()).containsExactly(row);
        verify(service).getEventCheckInHistory(7L, "host@example.com", null, null, pageable);
    }

    @Test
    void forwardsInclusiveCheckInHistoryDateRange() {
        TicketService service = mock(TicketService.class);
        OrganizerTicketController controller = new OrganizerTicketController(service);
        var organizer = User.withUsername("host@example.com").password("unused").roles("ORGANIZER").build();
        var pageable = PageRequest.of(0, 25, Sort.by(Sort.Direction.DESC, "checkedInAt"));
        var from = java.time.LocalDate.of(2026, 12, 1);
        var to = java.time.LocalDate.of(2026, 12, 30);
        when(service.getEventCheckInHistory(7L, "host@example.com",
                from.atStartOfDay(), to.plusDays(1).atStartOfDay(), pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        var response = controller.getCheckInHistory(7L, organizer, from, to, pageable);

        assertThat(response.getContent()).isEmpty();
        verify(service).getEventCheckInHistory(7L, "host@example.com",
                from.atStartOfDay(), to.plusDays(1).atStartOfDay(), pageable);
    }

}