package com.eventhub.booking.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class OrganizerDashboardSummaryTest {

    @Test
    void calculatesTicketCheckInRateFromCheckedInAndRemainingTickets() {
        var summary = summary(3, 7, 2, 8);

        assertThat(summary.ticketCheckInRatePercentage()).isEqualByComparingTo("30.00");
    }

    @Test
    void calculatesBookingCancellationRate() {
        var summary = summary(0, 0, 2, 8);

        assertThat(summary.bookingCancellationRatePercentage()).isEqualByComparingTo("20.00");
    }

    @Test
    void returnsZeroRatesWhenThereAreNoTicketsOrBookings() {
        var summary = summary(0, 0, 0, 0);

        assertThat(summary.ticketCheckInRatePercentage()).isEqualByComparingTo("0.00");
        assertThat(summary.bookingCancellationRatePercentage()).isEqualByComparingTo("0.00");
    }

    private OrganizerDashboardSummary summary(long checkedIn, long active,
            long cancelled, long confirmed) {
        return new OrganizerDashboardSummary(4, 1, 2, 1, 100, confirmed, cancelled,
                12, active, checkedIn, 88, new BigDecimal("12.00"));
    }
}
