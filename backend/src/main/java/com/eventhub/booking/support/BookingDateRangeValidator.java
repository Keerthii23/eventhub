package com.eventhub.booking.support;

import java.time.LocalDate;

/** Validates optional inclusive booking search date ranges. */
public final class BookingDateRangeValidator {

    private BookingDateRangeValidator() {
    }

    public static void validate(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("The start date must be on or before the end date.");
        }
    }
}
