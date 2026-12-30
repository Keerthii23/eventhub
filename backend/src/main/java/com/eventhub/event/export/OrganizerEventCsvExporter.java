package com.eventhub.event.export;

import com.eventhub.event.dto.EventResponse;
import java.io.IOException;
import java.io.Writer;
import java.util.List;

/** Writes spreadsheet-safe rows for events owned by one organizer. */
public final class OrganizerEventCsvExporter {
    private static final List<String> HEADERS = List.of(
            "event_id", "title", "description", "venue", "start_at",
            "end_at", "capacity", "status");

    private OrganizerEventCsvExporter() { }

    public static void writeHeader(Writer writer) throws IOException {
        writeRow(writer, HEADERS);
    }

    public static void writeRows(Writer writer, List<EventResponse> events) throws IOException {
        for (EventResponse event : events) {
            writeRow(writer, List.of(
                    event.id().toString(),
                    event.title(),
                    event.description() == null ? "" : event.description(),
                    event.venue(),
                    event.startAt().toString(),
                    event.endAt().toString(),
                    Integer.toString(event.capacity()),
                    event.status().name()));
        }
    }

    private static void writeRow(Writer writer, List<String> values) throws IOException {
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) writer.write(',');
            String value = values.get(index) == null ? "" : values.get(index);
            String meaningful = value.stripLeading();
            if (!meaningful.isEmpty() && "=+-@".indexOf(meaningful.charAt(0)) >= 0) {
                value = "'" + value;
            }
            writer.write('"');
            writer.write(value.replace("\"", "\"\""));
            writer.write('"');
        }
        writer.write("\r\n");
    }
}
