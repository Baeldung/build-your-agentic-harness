# BAH-T5: Configurable task title max length

## Intent
Add jiralite.tasks.title-max-length (default 255), enforced as a service-side rule
on task create and update. Boundaries: title length only; no change to any other
field or to the response shape.

## Mechanical checks (the Evaluator re-runs)

Durable automated tests (join the build):
- A title at the configured limit is accepted.
- A title over the limit is rejected with a 400.
- The existing suite still passes: mvn test green, mvn checkstyle:check clean.

One-time verification (run once, then discarded):
- No @Size(max=...) on the title, and no hardcoded length literal in Java; the
  limit is read from jiralite.tasks.title-max-length.

## Acceptance criteria (the Evaluator judges)
- The default of 255 preserves current create and update behavior.
- The limit binds from the typed configuration surface and is applied in the service.
