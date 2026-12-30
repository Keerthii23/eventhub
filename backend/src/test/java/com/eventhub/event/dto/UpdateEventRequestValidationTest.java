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

class UpdateEventRequestValidationTest {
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
    void acceptsValidUpdatedEvent() {
        var request = new UpdateEventRequest("Updated Meetup", "Updated details", "Auditorium",
                LocalDateTime.of(2027, 3, 1, 9, 0),
                LocalDateTime.of(2027, 3, 1, 11, 0), 120);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsBlankTitleAndVenue() {
        var request = new UpdateEventRequest(" ", null, "",
                LocalDateTime.of(2027, 3, 1, 9, 0),
                LocalDateTime.of(2027, 3, 1, 11, 0), 120);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsInvalidScheduleAndCapacity() {
        var start = LocalDateTime.of(2027, 3, 1, 11, 0);
        var request = new UpdateEventRequest("Updated Meetup", null, "Auditorium",
                start, start.minusHours(1), -1);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsTitleLongerThanConfiguredMaximum() {
        var request = new UpdateEventRequest("T".repeat(151), null, "Auditorium",
                LocalDateTime.of(2027, 3, 1, 9, 0),
                LocalDateTime.of(2027, 3, 1, 11, 0), 120);

        assertFalse(validator.validate(request).isEmpty());
    }
}
