# Batch ticket check-in request validation

The organizer batch check-in endpoint validates its request before calling the service.

| Constraint | Expected behavior |
| --- | --- |
| Ticket-code list is required | Reject null and empty lists |
| Maximum batch size is 200 | Reject larger submissions |
| Each code is non-blank | Reject empty or whitespace-only values |
| Maximum code length is 64 | Reject oversized codes |

The validation test suite covers valid batches and each boundary failure. The controller applies Jakarta Bean Validation with `@Valid` on the request body.
