# Ticket lifecycle state transitions

Tickets begin in the `ACTIVE` state. An active ticket may transition to `USED` through organizer check-in or to `VOID` through the voiding workflow. A ticket that is already `USED` or `VOID` cannot be checked in or voided again.

The lifecycle regression tests verify that a void ticket cannot be checked in, a used ticket cannot be voided, and repeated voiding is rejected. Failed transitions preserve the existing ticket status and do not fabricate a check-in timestamp.
