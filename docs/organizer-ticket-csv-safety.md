# Organizer Ticket CSV Safety

Organizer ticket manifest exports quote CSV cells and escape embedded quotation marks. Text cells are also protected against spreadsheet formula execution.

Formula prefixes are detected after leading whitespace, so values such as `  =SUM(1,1)` are neutralized rather than passed through as formulas. Leading tab, carriage-return, and newline control characters are neutralized as well. The original value is retained after a leading apostrophe so the exported data remains recognizable while spreadsheet applications treat it as text.

This safeguard applies to attendee-controlled values included in the organizer ticket manifest, including attendee names and email addresses.
