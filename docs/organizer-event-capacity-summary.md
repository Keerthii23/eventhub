# Organizer Event Capacity Summary

## Endpoint

`GET /api/v1/events/{eventId}/capacity`

Returns the capacity snapshot for an event owned by the authenticated organizer.

## Response fields

| Field | Description |
| --- | --- |
| `eventId` | Event identifier |
| `capacity` | Configured maximum attendee capacity |
| `confirmedAttendees` | Total ticket quantity in confirmed bookings |
| `remainingCapacity` | Capacity remaining after confirmed bookings |
| `utilizationPercentage` | Confirmed attendee count divided by capacity, expressed as a percentage with two decimal places |

## Access and behavior

The endpoint uses the authenticated organizer identity; callers cannot supply an organizer email or inspect another organizer's event. An event that does not belong to the authenticated organizer is reported as not found, consistent with the existing organizer-owned event operations.

The summary is calculated from the event's configured capacity and confirmed booking quantities. Pending and cancelled bookings are not counted as occupied capacity.
