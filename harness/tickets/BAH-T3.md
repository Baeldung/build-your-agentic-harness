# BAH-T3: Configurable default task priority

## Intent
Add jiralite.tasks.default-priority (default MEDIUM) and apply it when a task is
created without an explicit priority.
Boundaries: the create path only; existing tasks and other fields are untouched.

## Completion checks
- Creating a task with no priority yields the configured default.
- An explicit priority still overrides the default.
- The default is read from the typed configuration surface.
- The existing suite passes unchanged.
