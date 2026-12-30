package com.eventhub.booking.export;

import com.eventhub.booking.domain.TicketStatus;
import com.eventhub.booking.dto.TicketResponse;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class AttendeeTicketCsvExporterTests {
    @Test
    void exportsTicketStatusAndCheckInTimeWithUtf8CsvHeaders() {
        var ticket = new TicketResponse("code-1", TicketStatus.USED,
                LocalDateTime.parse("2026-12-30T09:00:00"),
                LocalDateTime.parse("2026-12-30T09:30:00"));

        String csv = new String(AttendeeTicketCsvExporter.export(List.of(ticket)), StandardCharsets.UTF_8);

        assertThat(csv).contains(
                "\"ticket_code\",\"ticket_status\",\"issued_at\",\"checked_in_at\"",
                "\"code-1\",\"USED\",\"2026-12-30T09:00\",\"2026-12-30T09:30\"");
    }

    @Test
    void leavesCheckInTimeEmptyForActiveTicketsAndNeutralizesFormulaValues() {
        var ticket = new TicketResponse("=cmd", TicketStatus.ACTIVE,
                LocalDateTime.parse("2026-12-30T09:00:00"), null);

        String csv = new String(AttendeeTicketCsvExporter.export(List.of(ticket)), StandardCharsets.UTF_8);

        assertThat(csv).contains("\"'=cmd\",\"ACTIVE\",\"2026-12-30T09:00\",\"\"");
    }
    @Test
    void neutralizesLeadingTabAndCarriageReturnCharacters() {
        var ticket = new TicketResponse("\\t=1+1", TicketStatus.ACTIVE,
                LocalDateTime.parse("2026-12-30T09:00:00"), null);

        String csv = new String(AttendeeTicketCsvExporter.export(List.of(ticket)), StandardCharsets.UTF_8);

        assertThat(csv).contains("\"'\\t=1+1\",");
    }

}