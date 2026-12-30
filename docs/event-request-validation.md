# Event request validation

Event creation and update requests validate required title, venue, start and
end timestamps, title/venue/description length limits, and a positive capacity.
The schedule constraint requires the end timestamp to be strictly later than
the start timestamp; equal timestamps are invalid as well.

The validation annotations are applied by the controller's `@Valid` request
body handling. The DTO validation tests cover valid input, equal and reversed
timestamps, and zero capacity.
