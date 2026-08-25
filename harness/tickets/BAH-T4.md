# BAH-T4: Configurable default task-list sort

## Intent
Add jiralite.tasks.default-sort (default id) for the task list, and honor an
optional sort parameter when one is supplied.
Boundaries: sort order only; the existing filters are unchanged.

## Completion checks
- With no sort parameter, the list uses the configured default.
- A valid sort parameter overrides the default.
- An unknown sort value is rejected rather than silently ignored.
- The existing suite passes unchanged.
