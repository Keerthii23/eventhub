package com.eventhub.event.export;

import com.eventhub.event.dto.EventResponse;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/** Produces an RFC 5545 iCalendar representation for an event. */
public final class EventCalendarExporter {
    private static final DateTimeFormatter LOCAL_DATE_TIME =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");
    private static final DateTimeFormatter UTC_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    private EventCalendarExporter() {
    }

    public static String toCalendar(EventResponse event) {
        StringBuilder calendar = new StringBuilder();
        calendar.append("BEGIN:VCALENDAR\r\n")
                .append("VERSION:2.0\r\n")
                .append("PRODID:-//EventHub//Event Calendar//EN\r\n")
                .append("CALSCALE:GREGORIAN\r\n")
                .append("BEGIN:VEVENT\r\n")
                .append("UID:eventhub-event-").append(event.id()).append("@eventhub\r\n")
                .append("DTSTAMP:").append(UTC_TIMESTAMP.format(Instant.now())).append("\r\n")
                .append("DTSTART:").append(LOCAL_DATE_TIME.format(event.startAt())).append("\r\n")
                .append("DTEND:").append(LOCAL_DATE_TIME.format(event.endAt())).append("\r\n")
                .append("SUMMARY:").append(escape(event.title())).append("\r\n")
                .append("LOCATION:").append(escape(event.venue())).append("\r\n");
        if (event.description() != null && !event.description().isBlank()) {
            calendar.append("DESCRIPTION:").append(escape(event.description())).append("\r\n");
        }
        calendar.append("END:VEVENT\r\n")
                .append("END:VCALENDAR\r\n");
        return foldContentLines(calendar.toString());
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\")
                .replace("\r", "")
                .replace("\n", "\\n")
                .replace(",", "\\,")
                .replace(";", "\\;");
    }
    /**
     * Folds iCalendar content lines at 75 UTF-8 octets without splitting a
     * Unicode code point. Continuation lines begin with one space as required
     * by RFC 5545.
     */
    private static String foldContentLines(String calendar) {
        StringBuilder folded = new StringBuilder(calendar.length());
        for (String line : calendar.split("\r\n")) {
            int octets = 0;
            for (int offset = 0; offset < line.length();) {
                int codePoint = line.codePointAt(offset);
                String character = new String(Character.toChars(codePoint));
                int size = character.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
                if (octets + size > 75) {
                    folded.append("\r\n ");
                    octets = 1;
                }
                folded.append(character);
                octets += size;
                offset += Character.charCount(codePoint);
            }
            folded.append("\r\n");
        }
        return folded.toString();
    }
    /** Builds a single iCalendar document containing the supplied events. */
    public static String toCalendar(java.util.List<EventResponse> events) {
        StringBuilder result = new StringBuilder()
                .append("BEGIN:VCALENDAR\r\n")
                .append("VERSION:2.0\r\n")
                .append("PRODID:-//EventHub//Event Calendar//EN\r\n")
                .append("CALSCALE:GREGORIAN\r\n");
        for (EventResponse event : events) {
            String single = toCalendar(event);
            int start = single.indexOf("BEGIN:VEVENT\r\n");
            int end = single.indexOf("END:VEVENT\r\n", start);
            if (start >= 0 && end >= 0) {
                result.append(single, start, end + "END:VEVENT\r\n".length());
            }
        }
        return result.append("END:VCALENDAR\r\n").toString();
    }

}