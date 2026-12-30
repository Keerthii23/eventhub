package com.eventhub.booking.service;

import com.eventhub.booking.dto.OrganizerEventAnalytics;
import com.eventhub.booking.dto.OrganizerDashboardSummary;

/** Read-only analytics for events owned by the authenticated organizer. */
public interface OrganizerAnalyticsService {
    OrganizerEventAnalytics getEventAnalytics(Long eventId, String organizerEmail);
    OrganizerDashboardSummary getDashboardSummary(String organizerEmail);
}
