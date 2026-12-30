package com.eventhub.event.export;

import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.dto.EventResponse;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.assertThat;

class EventCalendarExporterTests {
    @Test
    void createsCalendarWithEventTimesAndEscapedText() {
        var start = LocalDateTime.of(2027, 2, 10, 9, 30);
        var event = new EventResponse(9L, "Tech, Expo; 2027", "Line one\r\nLine two",
                "Hall, A; Main", start, start.plusHours(2), 120,
                EventStatus.PUBLISHED, start.minusDays(5), start.minusDays(1));

        String calendar = EventCalendarExporter.toCalendar(event);

        assertThat(calendar).contains("BEGIN:VCALENDAR\r\n")
                .contains("VERSION:2.0\r\n")
                .contains("UID:eventhub-event-9@eventhub\r\n")
                .contains("DTSTART:20270210T093000\r\n")
                .contains("DTEND:20270210T113000\r\n")
                .contains("SUMMARY:Tech\\, Expo\\; 2027\r\n")
                .contains("DESCRIPTION:Line one\\nLine two\r\n")
                .contains("LOCATION:Hall\\, A\\; Main\r\n")
                .contains("END:VCALENDAR\r\n")
                .containsPattern("DTSTAMP:[0-9]{8}T[0-9]{6}Z");
    }

    @Test
    void omitsBlankDescription() {
        var start = LocalDateTime.of(2027, 2, 10, 9, 30);
        var event = new EventResponse(10L, "Meetup", "  ", "Vijayawada",
                start, start.plusHours(1), 40, EventStatus.PUBLISHED, start, start);

        String calendar = EventCalendarExporter.toCalendar(event);

        assertThat(calendar).doesNotContain("DESCRIPTION:");
    }
    @Test
    void escapesBackslashesBeforeCalendarSeparators() {
        var start = LocalDateTime.of(2027, 3, 5, 14, 0);
        var event = new EventResponse(11L, "Room\\West, Annex; B", null, "Hall",
                start, start.plusHours(1), 20, EventStatus.PUBLISHED, start, start);

        String calendar = EventCalendarExporter.toCalendar(event);

        assertThat(calendar).contains("SUMMARY:Room\\\\West\\, Annex\\; B\r\n");
    }

    @Test
    void exportsSeveralEventsInsideOneCalendarEnvelope() {
        var start = LocalDateTime.of(2027, 6, 1, 9, 0);
        var first = new EventResponse(20L, "First Meetup", null, "Guntur",
                start, start.plusHours(1), 50, EventStatus.PUBLISHED, start, start);
        var second = new EventResponse(21L, "Second Meetup", null, "Vijayawada",
                start.plusDays(1), start.plusDays(1).plusHours(1), 60,
                EventStatus.PUBLISHED, start, start);

        String calendar = EventCalendarExporter.toCalendar(java.util.List.of(first, second));

        assertThat(calendar).contains("SUMMARY:First Meetup", "SUMMARY:Second Meetup");
        assertThat(calendar.split("BEGIN:VEVENT", -1)).hasSize(3);
        assertThat(calendar).containsOnlyOnce("BEGIN:VCALENDAR").containsOnlyOnce("END:VCALENDAR");
    }

    @Test
    void foldsLongUnicodeContentLinesWithoutSplittingCodePoints() {
        var start = LocalDateTime.of(2027, 4, 10, 10, 0);
        String title = "界".repeat(30);
        var event = new EventResponse(12L, title, null, "Vijayawada",
                start, start.plusHours(1), 30, EventStatus.PUBLISHED, start, start);

        String calendar = EventCalendarExporter.toCalendar(event);
        String unfolded = calendar.replace("\\r\\n ", "");

        assertThat(unfolded).contains("SUMMARY:" + title + "\\r\\n");
        for (String line : calendar.split("\\r\\n")) {
            assertThat(line.getBytes(java.nio.charset.StandardCharsets.UTF_8).length)
                    .as("iCalendar content line must not exceed 75 UTF-8 octets")
                    .isLessThanOrEqualTo(75);
        }
    }

}
