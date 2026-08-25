# BAH-T3: Configurable default task priority

## Intent
Add jiralite.tasks.default-priority (default MEDIUM) and apply it when a task is
created without an explicit priority.
Boundaries: the create path only; existing tasks and other fields are untouched.

## Mechanical checks (the Evaluator re-runs)
- The existing suite passes unchanged: mvn test green, mvn checkstyle:check clean.

## Acceptance criteria (the Evaluator judges)
- A task created with no priority yields the configured default, and an explicit
  priority still overrides it.
- The default binds from the typed configuration surface (jiralite.tasks.default-priority).
- MEDIUM is a sensible default that preserves existing create behavior, and the
  change stays in scope: the create path only, other fields untouched.
