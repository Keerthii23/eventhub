package com.eventhub.booking.service;

import com.eventhub.booking.dto.OrganizerEventAnalytics;

/** Read-only analytics for events owned by the authenticated organizer. */
public interface OrganizerAnalyticsService {
    OrganizerEventAnalytics getEventAnalytics(Long eventId, String organizerEmail);
}
