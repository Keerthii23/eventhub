package com.eventhub.event.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreateEventRequestValidationTest {
    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void acceptsValidEventDetails() {
        var request = new CreateEventRequest(
                "Community Meetup", "A local meetup", "Main Hall",
                LocalDateTime.of(2027, 2, 1, 10, 0),
                LocalDateTime.of(2027, 2, 1, 12, 0), 80);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsEndTimeEqualToStartTime() {
        var start = LocalDateTime.of(2027, 2, 1, 10, 0);
        var request = new CreateEventRequest("Community Meetup", null, "Main Hall",
                start, start, 80);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsEndTimeBeforeStartTime() {
        var request = new CreateEventRequest("Community Meetup", null, "Main Hall",
                LocalDateTime.of(2027, 2, 1, 12, 0),
                LocalDateTime.of(2027, 2, 1, 10, 0), 80);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsZeroCapacity() {
        var request = new CreateEventRequest("Community Meetup", null, "Main Hall",
                LocalDateTime.of(2027, 2, 1, 10, 0),
                LocalDateTime.of(2027, 2, 1, 12, 0), 0);

        assertFalse(validator.validate(request).isEmpty());
    }
}
