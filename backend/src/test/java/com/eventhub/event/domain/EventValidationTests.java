package com.eventhub.event.domain;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class EventValidationTests {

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
    void rejectsBlankTitleAndNonPositiveCapacity() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        Event event = new Event(" ", null, "Guntur",
                start, start.plusHours(2), 0);

        Set<String> invalidFields = validator.validate(event).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(java.util.stream.Collectors.toSet());

        assertThat(invalidFields).contains("title", "capacity");
    }

    @Test
    void rejectsAnEndTimeThatDoesNotFollowStartTime() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        Event event = new Event("Community Meetup", null, "Guntur",
                start, start.minusMinutes(30), 50);

        assertThat(validator.validate(event))
                .anySatisfy(violation -> assertThat(
                        violation.getPropertyPath().toString()).isEqualTo("scheduleValid"));
    }
}
