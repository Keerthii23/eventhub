package com.eventhub.event.support;

import java.time.LocalDate;

/** Validates optional inclusive date ranges used by event list filters. */
public final class EventDateRangeValidator {

    private EventDateRangeValidator() {
    }

    public static void validate(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("The start date must be on or before the end date.");
        }
    }
}
