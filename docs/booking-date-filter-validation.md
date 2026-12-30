# Booking date filter validation

Attendee booking search and organizer event booking search validate optional
date filters before invoking the booking service. The start date must not be
later than the end date.

Open-ended ranges and same-day ranges remain valid. Reversed ranges return a
clear validation error instead of executing a confusing search.
