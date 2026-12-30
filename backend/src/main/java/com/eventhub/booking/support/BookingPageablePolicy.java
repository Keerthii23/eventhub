package com.eventhub.booking.support;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/** Applies a predictable upper bound to client-controlled booking page sizes. */
public final class BookingPageablePolicy {
    public static final int MAX_PAGE_SIZE = 100;

    private BookingPageablePolicy() {
    }

    public static Pageable limit(Pageable pageable) {
        if (pageable == null || pageable.isUnpaged()) {
            return PageRequest.of(0, MAX_PAGE_SIZE);
        }
        int pageSize = Math.min(pageable.getPageSize(), MAX_PAGE_SIZE);
        return PageRequest.of(pageable.getPageNumber(), pageSize, pageable.getSort());
    }
}
