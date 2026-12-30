package com.eventhub.event.mapper;

import com.eventhub.account.domain.Account;
import com.eventhub.account.domain.AccountRole;
import com.eventhub.event.domain.Event;
import com.eventhub.event.domain.EventStatus;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.assertThat;

class EventMapperTests {
    @Test
    void includesOrganizerDisplayNameInEventResponse() {
        Account organizer = new Account("Community Host", "host@example.com",
                "encoded", AccountRole.ORGANIZER);
        LocalDateTime start = LocalDateTime.of(2027, 7, 1, 10, 0);
        Event event = new Event(organizer, "Community Day", "Meet and learn",
                "Vijayawada", start, start.plusHours(2), 80);
        event.setStatus(EventStatus.PUBLISHED);
        assertThat(new EventMapper().toResponse(event).organizerName()).isEqualTo("Community Host");
    }

    @Test
    void supportsEventsWithoutAnOrganizer() {
        LocalDateTime start = LocalDateTime.of(2027, 7, 1, 10, 0);
        Event event = new Event("Legacy Event", null, "Guntur",
                start, start.plusHours(1), 20);
        assertThat(new EventMapper().toResponse(event).organizerName()).isNull();
    }
}
