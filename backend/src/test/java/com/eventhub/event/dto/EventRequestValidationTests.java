package com.eventhub.event.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class EventRequestValidationTests {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    @Test
    void rejectsCreateRequestWithEndBeforeStart() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        CreateEventRequest request = new CreateEventRequest(
                "Meetup", null, "Guntur", start, start.minusMinutes(10), 30);

        assertThat(validator.validate(request))
                .anySatisfy(violation -> assertThat(violation.getPropertyPath().toString())
                        .isEqualTo("scheduleValid"));
    }

    @Test
    void acceptsValidUpdateRequest() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        UpdateEventRequest request = new UpdateEventRequest(
                "Updated Meetup", "Updated details", "Vijayawada",
                start, start.plusHours(2), 75);

        assertThat(validator.validate(request)).isEmpty();
    }
}
