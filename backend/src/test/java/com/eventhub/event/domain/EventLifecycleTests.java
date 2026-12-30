package com.eventhub.event.domain;

import com.eventhub.event.exception.EventStateConflictException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventLifecycleTests {

    private Event newDraftEvent() {
        LocalDateTime start = LocalDateTime.now().plusDays(3);
        return new Event("Community Meetup", "Local tech event", "Guntur",
                start, start.plusHours(2), 100);
    }

    @Test
    void draftEventCanBePublished() {
        Event event = newDraftEvent();

        event.publish();

        assertThat(event.getStatus()).isEqualTo(EventStatus.PUBLISHED);
    }

    @Test
    void publishedEventCanBeCancelled() {
        Event event = newDraftEvent();
        event.publish();

        event.cancel();

        assertThat(event.getStatus()).isEqualTo(EventStatus.CANCELLED);
    }

    @Test
    void publishedEventCannotBePublishedAgain() {
        Event event = newDraftEvent();
        event.publish();

        assertThatThrownBy(event::publish)
                .isInstanceOf(EventStateConflictException.class)
                .hasMessageContaining("Only draft events");
    }

    @Test
    void draftEventCannotBeCancelled() {
        Event event = newDraftEvent();

        assertThatThrownBy(event::cancel)
                .isInstanceOf(EventStateConflictException.class)
                .hasMessageContaining("Only published events");
    }

    @Test
    void cancelledEventCannotBePublishedOrCancelledAgain() {
        Event event = newDraftEvent();
        event.publish();
        event.cancel();

        assertThatThrownBy(event::publish).isInstanceOf(EventStateConflictException.class);
        assertThatThrownBy(event::cancel).isInstanceOf(EventStateConflictException.class);
        assertThat(event.getStatus()).isEqualTo(EventStatus.CANCELLED);
    }
}
