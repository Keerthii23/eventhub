package com.eventhub.booking.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class BatchTicketCheckInRequestValidationTests {
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validator = null;
    }

    @Test
    void acceptsNonEmptyBatchWithinLimit() {
        assertThat(validator.validate(new BatchTicketCheckInRequest(List.of("ticket-a", "ticket-b"))))
                .isEmpty();
    }

    @Test
    void rejectsMissingOrEmptyTicketCodeList() {
        assertThat(validator.validate(new BatchTicketCheckInRequest(null))).isNotEmpty();
        assertThat(validator.validate(new BatchTicketCheckInRequest(List.of()))).isNotEmpty();
    }

    @Test
    void rejectsBlankTicketCodes() {
        assertThat(validator.validate(new BatchTicketCheckInRequest(List.of("ticket-a", "  "))))
                .isNotEmpty();
    }

    @Test
    void rejectsBatchesAboveTwoHundredCodes() {
        var codes = java.util.stream.IntStream.range(0, 201)
                .mapToObj(index -> "ticket-" + index).toList();
        assertThat(validator.validate(new BatchTicketCheckInRequest(codes))).isNotEmpty();
    }

    @Test
    void rejectsTicketCodesLongerThanSixtyFourCharacters() {
        assertThat(validator.validate(new BatchTicketCheckInRequest(List.of("x".repeat(65)))))
                .isNotEmpty();
    }
}