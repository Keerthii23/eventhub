# Booking list pagination limits

Attendee booking lists (`GET /api/v1/bookings`) and organizer event booking
lists (`GET /api/v1/organizer/events/{eventId}/bookings`) accept Spring
Data pagination parameters.

The API now enforces a maximum page size of **100**. Requests at or below
the limit retain their requested page and sort order. Larger requests are
reduced to 100 items per page. This protects list endpoints from unexpectedly
large database reads while keeping the existing response shape and navigation
semantics.

The export endpoints use their own fixed, streaming page size and are not
affected by this policy.
