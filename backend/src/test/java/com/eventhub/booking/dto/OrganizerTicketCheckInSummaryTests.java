package com.eventhub.booking.dto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class OrganizerTicketCheckInSummaryTests {

    @Test
    void calculatesCheckInPercentageAndRemainingTickets() {
        var summary = new OrganizerTicketCheckInSummary(12L, 25, 70, 5);

        assertThat(summary.totalTickets()).isEqualTo(100);
        assertThat(summary.checkedInPercentage()).isEqualByComparingTo(new BigDecimal("70.00"));
        assertThat(summary.remainingTickets()).isEqualTo(25);
    }

    @Test
    void roundsCheckInPercentageToTwoDecimalPlaces() {
        var summary = new OrganizerTicketCheckInSummary(12L, 1, 1, 1);

        assertThat(summary.checkedInPercentage()).isEqualByComparingTo(new BigDecimal("33.33"));
    }

    @Test
    void returnsZeroPercentageWhenEventHasNoTickets() {
        var summary = new OrganizerTicketCheckInSummary(12L, 0, 0, 0);

        assertThat(summary.totalTickets()).isZero();
        assertThat(summary.checkedInPercentage()).isEqualByComparingTo(new BigDecimal("0.00"));
        assertThat(summary.remainingTickets()).isZero();
    }
}
