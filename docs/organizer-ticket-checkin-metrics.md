# Organizer Ticket Check-in Metrics

The organizer ticket summary endpoint is:

`GET /api/v1/organizer/events/{eventId}/tickets/check-in-summary`

The response includes the existing lifecycle counts and two derived metrics:

| Field | Meaning |
| --- | --- |
| `totalTickets` | Active + checked-in + void tickets |
| `activeTickets` | Tickets still available for admission |
| `checkedInTickets` | Tickets successfully checked in |
| `voidTickets` | Tickets invalidated or voided |
| `checkedInPercentage` | Checked-in tickets divided by total tickets, multiplied by 100 and rounded to two decimal places |
| `remainingTickets` | Number of active tickets still available for admission |

When an event has no tickets, `checkedInPercentage` is `0.00`. These values are derived from the counts already returned by the organizer-scoped summary service; no additional ticket query is required.
