package com.eventhub.booking.support;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingDateRangeValidatorTest {

    @Test
    void acceptsAscendingAndSameDayRanges() {
        assertDoesNotThrow(() -> BookingDateRangeValidator.validate(
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31)));
        var sameDay = LocalDate.of(2027, 1, 15);
        assertDoesNotThrow(() -> BookingDateRangeValidator.validate(sameDay, sameDay));
    }

    @Test
    void acceptsMissingDateBoundaries() {
        assertDoesNotThrow(() -> BookingDateRangeValidator.validate(
                LocalDate.of(2027, 1, 1), null));
        assertDoesNotThrow(() -> BookingDateRangeValidator.validate(null,
                LocalDate.of(2027, 1, 31)));
        assertDoesNotThrow(() -> BookingDateRangeValidator.validate(null, null));
    }

    @Test
    void rejectsReversedDateRange() {
        assertThrows(IllegalArgumentException.class, () -> BookingDateRangeValidator.validate(
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 1, 1)));
    }
}
