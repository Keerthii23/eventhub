package com.eventhub.event.support;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/** Bounds client-controlled event list page sizes. */
public final class EventPageablePolicy {
    public static final int MAX_PAGE_SIZE = 100;

    private EventPageablePolicy() {
    }

    public static Pageable limit(Pageable pageable) {
        if (pageable == null || pageable.isUnpaged()) {
            return PageRequest.of(0, MAX_PAGE_SIZE);
        }
        return PageRequest.of(pageable.getPageNumber(),
                Math.min(pageable.getPageSize(), MAX_PAGE_SIZE), pageable.getSort());
    }
}
