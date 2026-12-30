# Batch ticket check-in service behavior

The organizer batch check-in operation processes each submitted ticket code independently and returns one result row for every input code. Active tickets transition to `USED`. Codes not found within the requested event and organizer scope return `NOT_FOUND`; tickets that are no longer active return `CONFLICT`.

The response counters distinguish total requested, successful, and failed codes. An individual failure does not prevent subsequent codes from being processed. The service tests cover successful check-in, scoped not-found results, repeated check-in conflicts, and mixed outcomes.
