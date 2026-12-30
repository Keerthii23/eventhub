# Event date filter validation

Event discovery, organizer event lists, organizer CSV export, and organizer
calendar downloads validate optional date filters before querying event data.
A supplied start date must be on or before the supplied end date.

Either boundary may be omitted, and a same-day range is valid. Reversed ranges
are rejected with an `IllegalArgumentException` and a clear validation message.
