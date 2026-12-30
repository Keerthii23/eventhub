# Check-in history date filter coverage

Organizer check-in history accepts optional inclusive calendar-date boundaries. The controller converts the start date to midnight and the end date to midnight on the following day, allowing the repository query to use an exclusive upper timestamp while including all check-ins on the selected end date.

A reversed date range is rejected before the service is called. Controller tests cover both this rejection and the end-date conversion used for valid ranges.
