# Event list pagination limits

The public event discovery and upcoming-event endpoints, organizer event list,
and organizer calendar list now apply a maximum page size of 100.

Requests with a page size of 100 or less retain their requested size. Larger
requests are capped at 100 while preserving the requested page number and sort
order. This keeps event list reads bounded and makes pagination behavior
consistent across these endpoints.

The organizer CSV export continues to use its own fixed streaming page size.
