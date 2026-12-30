# Attendee Ticket Status Summary

## Endpoint

`GET /api/v1/tickets/booking/{bookingId}/summary`

Returns ticket counts for the authenticated attendee's booking. The endpoint uses the authenticated account identity and does not accept an attendee email from the request.

## Response

| Field | Meaning |
| --- | --- |
| `bookingId` | Booking identifier |
| `totalTickets` | Total tickets issued for the booking |
| `activeTickets` | Tickets currently available for check-in |
| `usedTickets` | Tickets already checked in |
| `voidTickets` | Tickets invalidated or voided |

Counts are derived from the attendee-owned ticket records returned by the ticket service. A booking belonging to another attendee must not expose its ticket summary.
