# Organizer dashboard conversion rates

The organizer dashboard summary exposes aggregate event, booking, and ticket counts. The DTO also provides two derived percentages so clients can display operational rates without duplicating arithmetic:

- **Ticket check-in rate** = checked-in tickets / (checked-in tickets + active tickets) × 100.
- **Booking cancellation rate** = cancelled bookings / (confirmed bookings + cancelled bookings) × 100.

Both rates are rounded to two decimal places using HALF_UP rounding. A zero or negative denominator returns `0.00` to avoid division-by-zero errors. These are derived values and do not change the persisted booking or ticket state.
