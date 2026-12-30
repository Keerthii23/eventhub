package com.eventhub.event.support;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EventDateRangeValidatorTest {

    @Test
    void acceptsAscendingDateRange() {
        assertDoesNotThrow(() -> EventDateRangeValidator.validate(
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31)));
    }

    @Test
    void acceptsOpenEndedDateRanges() {
        assertDoesNotThrow(() -> EventDateRangeValidator.validate(
                LocalDate.of(2027, 1, 1), null));
        assertDoesNotThrow(() -> EventDateRangeValidator.validate(null,
                LocalDate.of(2027, 1, 31)));
        assertDoesNotThrow(() -> EventDateRangeValidator.validate(null, null));
    }

    @Test
    void acceptsSameDayRange() {
        var date = LocalDate.of(2027, 1, 15);
        assertDoesNotThrow(() -> EventDateRangeValidator.validate(date, date));
    }

    @Test
    void rejectsReversedDateRange() {
        assertThrows(IllegalArgumentException.class, () -> EventDateRangeValidator.validate(
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 1, 1)));
    }
}
