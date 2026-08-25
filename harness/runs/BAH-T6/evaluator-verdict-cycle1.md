# BAH-T6 Evaluator Verdict — Cycle 1

## Verdict: REVISE

Judged against the ticket, the diff `d683d5e..368923b`, and the cycle-1 handoff note.


## Mechanical checks (re-run, not trusted from the handoff)

- `mvn test` — BUILD SUCCESS, 54 tests, 0 failures, 0 errors, 0 skipped
  (`TaskIntegrationTest` 19, `TaskWorkflowTest` 10). Matches the handoff.
- `mvn checkstyle:check` — BUILD SUCCESS, 0 violations. Matches the handoff.
- One-time verification (no hardcoded boolean in the transition logic; flag binds from
  the typed config surface under `jiralite.workflow`) — PASS. The flag exists only as a
  record component (`JiraLiteProperties.Workflow(boolean reopenEnabled)`), a
  `TaskService` field assigned from `properties.workflow().reopenEnabled()`, and a
  `validate`/`validateReopen` parameter. The only literal is `reopen-enabled: true` in
  `application.yml`.

Ticket's durable-test list against the built suite:

- "At the default, a MANAGER reopening a CLOSED task still succeeds" — present and green
  (`TaskIntegrationTest.managerCanReopenClosedTaskAtDefault`, HTTP, 204).
- "With the toggle off, the same reopen is rejected with a 409" — **not present**.


## Acceptance criteria

1. **The true default preserves current reopen behavior exactly** — MET. `validateReopen`
   keeps the original order (`to != OPEN` conflict first, then role check) and inserts the
   toggle check between them; with `reopenEnabled == true` the branch is inert.
   `validateClose` is a pure extraction. Unchanged `reopenIsManagerOnly` /
   `reopenMustGoToOpen` plus the new HTTP default test corroborate.
2. **The rejection reuses the existing conflict path rather than a new error shape** —
   MET. `validateReopen` throws the existing `ConflictException`; no new exception type,
   no handler change, no DTO change.

Scope/boundaries — MET. Six files, all `src/main` + `src/test`; no other transition, no
response-shape change. One ordering consequence recorded, not a defect: with the toggle
off, a DEVELOPER attempting reopen gets 409 rather than 403, because the toggle check
precedes the role check — the right reading of "reopen is disabled for everyone."

**Durable test for the toggle-off behavior — NOT MET. This is the revise.**


## Why this is a revise

The new behavior is not "the CLOSED→OPEN branch rejects when a boolean argument is false"
— it is "`jiralite.workflow.reopen-enabled=false` disables reopen, and the caller gets a
409." `TaskWorkflowTest.reopenRejectedWithConflictWhenDisabledEvenForManager` passes the
literal `false` straight into `TaskWorkflow.validate(...)`. It proves the branch exists;
it proves nothing about the toggle.

Concretely: delete the `TaskService` field and pass a literal `true` at the call site, and
the property becomes dead config — reopen can never be disabled — and the whole 54-test
suite still passes green. That is the one link the default-true integration test cannot
cover, since a hardcoded `true` is indistinguishable from correct wiring when the default
is `true`.

The handoff's framing of the alternative is rejected: the only option is not a second
`@SpringBootTest` with `@TestPropertySource`. `TaskService` takes `JiraLiteProperties` by
constructor and Mockito is already on the test classpath, so a plain unit test proves
property→behavior at the smallest scope with zero Spring context — more aligned with
DEV-GUIDELINES §7.1, not less.


## What a fresh pass should do

Add **one** durable test closing the property→rejection link. Either route is acceptable:

- **Preferred (cheap, no new context):** a `TaskServiceTest` unit test that builds
  `JiraLiteProperties` with `new Workflow(false)`, stubs the collaborators (a CLOSED task,
  a MANAGER role), calls `transition(id, TaskStatus.OPEN)`, and asserts
  `ConflictException`. Name it for the claim, e.g.
  `reopenRejectedWhenToggleDisabledInConfiguration`.
- **Acceptable:** `@SpringBootTest(properties = "jiralite.workflow.reopen-enabled=false")`
  driving a task to CLOSED and asserting `status().isConflict()` on the reopen. This
  additionally pins the literal 409 the ticket names.

Everything else in the change is sound and should be left as is — production code, the
`application.yml` binding, the helper extraction, and the default-path integration test
all stand.
