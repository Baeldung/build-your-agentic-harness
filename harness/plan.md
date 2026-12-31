# Plan

Branch: module2-lesson5

| Ticket | Status |
|--------|--------|
| BAH-T1 | done   |
| BAH-T2 | done   |
| BAH-T3 | done   |
| BAH-T4 | done   |
| BAH-T5 | done   |
| BAH-T6 | done   |
| BAH-T7 | done   |
| BAH-T8 | done   |

The tickets live in this file now, one section each, in the order above.

### BAH-T1. Backlog task filter

Intent: add a `backlog=true` filter to `GET /api/tasks` that returns only tasks with no sprint.

Done when: `GET /api/tasks?backlog=true` returns only tasks whose sprint is null.

### BAH-T2. Type the JiraLite configuration surface

#### Intent
Introduce a typed @ConfigurationProperties class for the jiralite.* settings and
migrate the existing JWT bindings (secret and expiration) onto it, so
configuration is bound in one place instead of scattered @Value injections.

Boundaries:
- Migrate only the JWT keys already bound today. Add no new configuration knobs.
- Keep the jiralite.* names and namespace unchanged.
- Preserve behavior exactly: this is a structural change, not a behavioral one.

#### Completion checks
- JWT secret and expiration are read from a typed @ConfigurationProperties class.
- No @Value bindings remain for the migrated JWT keys.
- The existing test suite passes unchanged.
- Tokens issued and parsed after the change behave exactly as before.

### BAH-T3. Configurable default task priority

#### Intent
Add jiralite.tasks.default-priority (default MEDIUM) and apply it when a task is
created without an explicit priority.
Boundaries: the create path only; existing tasks and other fields are untouched.

#### Mechanical checks (the Evaluator re-runs)
- The existing suite passes unchanged: mvn test green, mvn checkstyle:check clean.

#### Acceptance criteria (the Evaluator judges)
- A task created with no priority yields the configured default, and an explicit
  priority still overrides it.
- The default binds from the typed configuration surface (jiralite.tasks.default-priority).
- MEDIUM is a sensible default that preserves existing create behavior, and the
  change stays in scope: the create path only, other fields untouched.

### BAH-T4. Configurable default task-list sort

#### Intent
Add jiralite.tasks.default-sort (default id) for the task list, and honor an
optional sort parameter when one is supplied.
Boundaries: sort order only; the existing filters are unchanged, and the endpoint
stays a plain list (no Page<T> — the response shape must not change).

#### Mechanical checks (the Evaluator re-runs)
- The existing suite passes unchanged: mvn test green, mvn checkstyle:check clean.

#### Acceptance criteria (the Evaluator judges)
- With no sort parameter, the list uses the configured default, and a valid sort
  parameter overrides it.
- The default binds from the typed configuration surface (jiralite.tasks.default-sort,
  default id).
- An unknown sort value is rejected rather than silently ignored.
- The change stays in scope: the single bounded list query only, the sort applied
  in place, the existing filters unchanged, and the endpoint stays a List (no
  Page<T>).

### BAH-T5. Configurable task title max length

#### Intent
Add jiralite.tasks.title-max-length (default 255), enforced as a service-side rule
on task create and update. Boundaries: title length only; no change to any other
field or to the response shape.

#### Mechanical checks (the Evaluator re-runs)

Durable automated tests (join the build):
- A title at the configured limit is accepted.
- A title over the limit is rejected with a 400.
- The existing suite still passes: mvn test green, mvn checkstyle:check clean.

One-time verification (run once, then discarded):
- No @Size(max=...) on the title, and no hardcoded length literal in Java; the
  limit is read from jiralite.tasks.title-max-length.

#### Acceptance criteria (the Evaluator judges)
- The default of 255 preserves current create and update behavior.
- The limit binds from the typed configuration surface and is applied in the service.

### BAH-T6. Configurable reopen toggle

#### Intent
Add jiralite.workflow.reopen-enabled (default true). When false, a CLOSED to OPEN
transition is rejected with a 409. Boundaries: the reopen transition only; no
change to any other transition, to the role checks, or to the response shape.

#### Mechanical checks (the Evaluator re-runs)

Durable automated tests (join the build):
- At the default, a MANAGER reopening a CLOSED task still succeeds.
- With the toggle off, the same reopen is rejected with a 409.
- The existing suite still passes: mvn test green, mvn checkstyle:check clean.

One-time verification (run once, then discarded):
- No hardcoded boolean in the transition logic; the flag binds from the typed
  configuration surface under jiralite.workflow.

#### Acceptance criteria (the Evaluator judges)
- The true default preserves current reopen behavior exactly.
- The rejection reuses the existing conflict path rather than a new error shape.

### BAH-T7. Configurable closer roles

#### Intent
Add jiralite.workflow.close-roles (default MANAGER,ADMIN): the set of roles
allowed to transition a task to CLOSED. Replace the hardcoded MANAGER/ADMIN check
on the close path with a check against the configured set. Boundaries: the CLOSE
transition's role gate only; the reopen role check, every other transition, and
the response shape are unchanged.

#### Mechanical checks (the Evaluator re-runs)

Durable automated tests (join the build):
- At the default, a MANAGER and an ADMIN can still close a DONE task.
- A role outside the configured set is rejected with a 403 on close.
- With close-roles set to a single role, only that role may close.
- The existing suite still passes: mvn test green, mvn checkstyle:check clean.

One-time verification (run once, then discarded):
- No hardcoded Role.MANAGER / Role.ADMIN in the close path; the allowed set
  binds from the typed configuration surface under jiralite.workflow.

#### Acceptance criteria (the Evaluator judges)
- The MANAGER,ADMIN default preserves current close behavior exactly.
- The reopen role check is left untouched.
- The rejection reuses the existing forbidden path rather than a new error shape.

### BAH-T8. Require a due date for critical tasks

#### Intent
Add jiralite.tasks.require-due-date-for-critical (default false): when true, a
task whose effective priority is CRITICAL must carry a due date, on create and on
update, and a task that does not is rejected with a 400 through the existing
validation path. Boundaries: this one flag only; no per-priority required-field
rules, no other field, and no change to the response shape. On create the
priority may come from the configured default, so the check runs against the
priority the task ends up with, not only an explicitly supplied one.

#### Mechanical checks (the Evaluator re-runs)

Durable automated tests (join the build):
- With the flag on, creating a CRITICAL task with no due date is rejected with a 400.
- With the flag on, a CRITICAL task carrying a due date is accepted.
- With the flag on, the same rule holds on update.
- At the default of false, create and update behave exactly as they do today.
- The existing suite still passes: mvn test green, mvn checkstyle:check clean.

One-time verification (run once, then discarded):
- The flag binds from the typed configuration surface under jiralite.tasks, and
  the check reads the effective priority rather than the request field.

#### Acceptance criteria (the Evaluator judges)
- The false default preserves current create and update behavior exactly.
- A task created with no explicit priority under a CRITICAL configured default is
  still checked.
- The rejection reuses the existing validation path rather than a new error shape.
