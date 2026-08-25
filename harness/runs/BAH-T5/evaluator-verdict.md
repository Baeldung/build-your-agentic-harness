# BAH-T5 Evaluator Verdict — Cycle 1

## Verdict: PASS

Ship it. The change adds `jiralite.tasks.title-max-length` (default 255), binds it
through the typed config record, enforces it service-side on both create and
update, and ships durable tests that prove the new behavior. All mechanical checks
re-run clean.


## Mechanical checks (re-run, not trusted from the handoff)

- `mvn -o test` — BUILD SUCCESS, 51 run, 0 failures, 0 errors. `TaskIntegrationTest`
  = 18 tests (was 15), all green.
- `mvn -o checkstyle:check` — BUILD SUCCESS, 0 violations, no suppressions added.
- One-time — no `@Size(max=...)` on task title: confirmed. The task title fields
  (`CreateTaskRequest`, `UpdateTaskRequest`) carry only `@NotBlank`. The `@Size`
  occurrences in the tree are on unrelated DTOs (register username/password,
  comment body, project name/description).
- One-time — no hardcoded length literal in Java: confirmed. `grep 255 src/main/java`
  returns nothing; the only `255` in the source tree is `application.yml:24`.
- One-time — limit read from `jiralite.tasks.title-max-length`: confirmed.
  `application.yml` → `JiraLiteProperties.Tasks.titleMaxLength()` → injected into the
  `TaskService` constructor → used in `validateTitleLength`.

HEAD verified at deliverable commit `151f9f07b83394527ac8ebecd53883f6c0dd32e4`,
working tree clean.


## Durable tests (required by the ticket)

All three required behaviors have committed, passing tests in `TaskIntegrationTest`:

- **Title at the limit is accepted** — `titleAtConfiguredMaxLengthIsAccepted`:
  255-char title → 201, and asserts `$.title` echoes the full 255-char string
  (proves genuine acceptance, not truncation).
- **Title over the limit is rejected with 400** —
  `titleOverConfiguredMaxLengthIsRejectedOnCreate` (256 → 400) and
  `titleOverConfiguredMaxLengthIsRejectedOnUpdate` (256 → 400).

The update path's positive at-limit case is not separately tested, but the ticket
does not require it (its durable-test list is create-or-update-agnostic), the
negative update test proves the check is wired into `updateTask`, and both paths
call the identical private `validateTitleLength`. Not a gap that blocks.


## Acceptance criteria (judged against diff + ticket)

1. **The default of 255 preserves current create and update behavior** — MET. The
   `title` column is `@Column(nullable = false)` with no explicit length and there
   is no `schema.sql`; with `ddl-auto: create-drop`, Hibernate generates
   `VARCHAR(255)`. So the config default of 255 exactly matches the DB's
   pre-existing implicit bound. Every title that previously persisted (≤255) still
   succeeds identically; titles >255 — which previously failed at the DB layer
   anyway — now return a clean 400. No previously-successful request is newly
   rejected.
2. **The limit binds from the typed configuration surface and is applied in the
   service** — MET. `titleMaxLength` was added to the typed `JiraLiteProperties.Tasks`
   record, read once in the `TaskService` constructor, and enforced via
   `validateTitleLength` at the top of both `createTask` and `updateTask`, throwing
   `ValidationException` (→ 400). Verified end-to-end by the passing integration
   tests.


## Notes (non-blocking)

- `validateTitleLength` dereferences `title.length()` without a null guard, but the
  title is unreachable-as-null through the public surface: both request records carry
  `@NotBlank` and both controller methods use `@Valid`, so null/blank titles are
  rejected with 400 before the service runs. No NPE is reachable via the API, and
  the scope stays within the ticket (title length only). Fine as-is.

Ship it.
