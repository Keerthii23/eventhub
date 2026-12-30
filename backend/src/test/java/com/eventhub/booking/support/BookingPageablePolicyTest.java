package com.eventhub.booking.support;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookingPageablePolicyTest {

    @Test
    void keepsRequestedPageAndSortWhenSizeIsWithinLimit() {
        var requested = PageRequest.of(3, 25, Sort.by(Sort.Direction.DESC, "bookedAt"));

        var result = BookingPageablePolicy.limit(requested);

        assertEquals(3, result.getPageNumber());
        assertEquals(25, result.getPageSize());
        assertEquals(requested.getSort(), result.getSort());
    }

    @Test
    void capsOversizedRequestsAtMaximumPageSize() {
        var requested = PageRequest.of(2, 500, Sort.by("bookedAt"));

        var result = BookingPageablePolicy.limit(requested);

        assertEquals(2, result.getPageNumber());
        assertEquals(BookingPageablePolicy.MAX_PAGE_SIZE, result.getPageSize());
        assertEquals(requested.getSort(), result.getSort());
    }

    @Test
    void suppliesSafeDefaultForUnpagedRequests() {
        var result = BookingPageablePolicy.limit(org.springframework.data.domain.Pageable.unpaged());

        assertEquals(0, result.getPageNumber());
        assertEquals(BookingPageablePolicy.MAX_PAGE_SIZE, result.getPageSize());
    }
    @Test
    void suppliesSafeDefaultForNullPageable() {
        var result = BookingPageablePolicy.limit(null);

        assertEquals(0, result.getPageNumber());
        assertEquals(BookingPageablePolicy.MAX_PAGE_SIZE, result.getPageSize());
    }

}
