package com.eventhub.event.support;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventPageablePolicyTest {

    @Test
    void capsLargePageAndPreservesPageNumberAndSort() {
        var requested = PageRequest.of(4, 250, Sort.by(Sort.Direction.ASC, "startAt"));

        var result = EventPageablePolicy.limit(requested);

        assertEquals(4, result.getPageNumber());
        assertEquals(100, result.getPageSize());
        assertEquals(requested.getSort(), result.getSort());
    }

    @Test
    void leavesValidPageSizeUnchanged() {
        var result = EventPageablePolicy.limit(PageRequest.of(1, 20));

        assertEquals(1, result.getPageNumber());
        assertEquals(20, result.getPageSize());
    }

    @Test
    void convertsUnpagedRequestToBoundedPage() {
        var result = EventPageablePolicy.limit(org.springframework.data.domain.Pageable.unpaged());

        assertEquals(0, result.getPageNumber());
        assertEquals(EventPageablePolicy.MAX_PAGE_SIZE, result.getPageSize());
    }
    @Test
    void suppliesSafeDefaultForNullPageable() {
        var result = EventPageablePolicy.limit(null);

        assertEquals(0, result.getPageNumber());
        assertEquals(EventPageablePolicy.MAX_PAGE_SIZE, result.getPageSize());
    }

}
