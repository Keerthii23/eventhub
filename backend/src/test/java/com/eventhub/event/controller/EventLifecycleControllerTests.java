package com.eventhub.event.controller;

import com.eventhub.event.dto.EventResponse;
import com.eventhub.event.domain.EventStatus;
import com.eventhub.event.service.EventService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EventLifecycleControllerTests {

    private final EventService eventService = mock(EventService.class);
    private final EventController controller = new EventController(eventService);

    @Test
    void delegatesPublishCommand() {
        EventResponse expected = response(EventStatus.PUBLISHED);
        when(eventService.publishEvent(12L)).thenReturn(expected);

        EventResponse actual = controller.publishEvent(12L);

        assertThat(actual.status()).isEqualTo(EventStatus.PUBLISHED);
        verify(eventService).publishEvent(12L);
    }

    @Test
    void delegatesCancelCommand() {
        EventResponse expected = response(EventStatus.CANCELLED);
        when(eventService.cancelEvent(12L)).thenReturn(expected);

        EventResponse actual = controller.cancelEvent(12L);

        assertThat(actual.status()).isEqualTo(EventStatus.CANCELLED);
        verify(eventService).cancelEvent(12L);
    }

    private EventResponse response(EventStatus status) {
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        return new EventResponse(12L, "Community Meetup", null, "Guntur",
                start, start.plusHours(2), 100, status, start.minusDays(1), start.minusDays(1));
    }
}
