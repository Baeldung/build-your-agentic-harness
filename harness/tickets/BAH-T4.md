# BAH-T4: Configurable default task-list sort

## Intent
Add jiralite.tasks.default-sort (default id) for the task list, and honor an
optional sort parameter when one is supplied.
Boundaries: sort order only; the existing filters are unchanged, and the endpoint
stays a plain list (no Page<T> — the response shape must not change).

## Mechanical checks (the Evaluator re-runs)
- The existing suite passes unchanged: mvn test green, mvn checkstyle:check clean.

## Acceptance criteria (the Evaluator judges)
- With no sort parameter, the list uses the configured default, and a valid sort
  parameter overrides it.
- The default binds from the typed configuration surface (jiralite.tasks.default-sort,
  default id).
- An unknown sort value is rejected rather than silently ignored.
- The change stays in scope: the single bounded list query only, the sort applied
  in place, the existing filters unchanged, and the endpoint stays a List (no
  Page<T>).
