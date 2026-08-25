# BAH-T6 Implementor Handoff — Cycle 1

Commit `368923b` on `module2-lesson2`.


## What was done

Added `jiralite.workflow.reopen-enabled` (default `true`) to the typed configuration
surface: `src/main/java/com/baeldung/jiralite/config/JiraLiteProperties.java` gained a
`Workflow(boolean reopenEnabled)` record and a `workflow` field, bound in
`src/main/resources/application.yml` under a new `jiralite.workflow:` block.

`src/main/java/com/baeldung/jiralite/task/TaskWorkflow.java`'s `validate(...)` now takes
a `reopenEnabled` boolean parameter. In the CLOSED→OPEN branch, when `reopenEnabled` is
false it throws the existing `ConflictException` (same 409 path used elsewhere in this
class) before the role check, so the toggle applies regardless of actor role. I also
extracted `validateClose`/`validateReopen` helper methods to keep Checkstyle's
cyclomatic-complexity rule satisfied after adding the new branch — this was a mechanical
split, not a behavior change.

`src/main/java/com/baeldung/jiralite/task/TaskService.java` reads
`properties.workflow().reopenEnabled()` into a field and passes it through on every
`TaskWorkflow.validate` call.

Test changes: `src/test/java/com/baeldung/jiralite/task/TaskWorkflowTest.java` was
updated for the new method signature (all existing calls pass `true`) and gained two
tests — `reopenSucceedsForManagerWhenEnabled` and
`reopenRejectedWithConflictWhenDisabledEvenForManager` (asserts `ConflictException` for
both MANAGER and ADMIN when the toggle is off).
`src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java` gained
`managerCanReopenClosedTaskAtDefault`, an end-to-end HTTP test that drives a task through
the full workflow to CLOSED and back to OPEN, expecting 204.

Commit: `368923babc5bfaab0a7e506db3542134cb53c976` on branch `module2-lesson2`. Only
`src/main/` and `src/test/` files were staged and committed; nothing under `harness/`
was touched.


## What was verified

- `mvn test`: 54 tests, 0 failures/errors, BUILD SUCCESS (run twice — once before, once
  after the Checkstyle-driven refactor).
- `mvn checkstyle:check`: 0 violations, BUILD SUCCESS.
- One-time verification (no hardcoded boolean in the transition logic): grepped
  `src/main` for `reopenEnabled`/`Workflow` — the flag is a constructor/method parameter
  throughout, sourced only from `properties.workflow().reopenEnabled()`, which in turn
  binds from `jiralite.workflow.reopen-enabled` in `application.yml`. No literal
  `true`/`false` appears in `TaskWorkflow`'s transition logic itself.
- Acceptance criteria: default `true` preserves prior reopen behavior (unit test
  `reopenIsManagerOnly` plus new `managerCanReopenClosedTaskAtDefault` integration test
  both pass unchanged); the rejection reuses `ConflictException` → existing
  `GlobalExceptionHandler.handleConflict` → 409, no new exception type or error shape
  introduced.


## What's uncertain

The ticket's mechanical-checks section lists both the default-true success and the
toggle-off 409 rejection as things to test. I tested the toggle-off case as a unit test
directly against `TaskWorkflow.validate(..., false)` rather than as a second
`@SpringBootTest` integration test with a property override, since the existing suite has
no precedent for per-test property overrides (prior config tickets T3–T5 only exercised
the shipped default via HTTP) and DEV-GUIDELINES §7.1 favors testing a business-rule
branch at the smallest scope it lives in. If the Evaluator expects an HTTP-level 409 for
the disabled case specifically, that would need a new test class with
`@TestPropertySource(properties = "jiralite.workflow.reopen-enabled=false")`, which I
deliberately left alone as it wasn't clearly required and would add a second Spring
context just for this one scenario.
