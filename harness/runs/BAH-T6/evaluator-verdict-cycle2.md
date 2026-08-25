# BAH-T6 Evaluator Verdict — Cycle 2

## Verdict: PASS

Ship it. Judged against the ticket, the full diff `d683d5e..e67a8ea`, the cycle-1 revise,
and both handoffs.


## Mechanical checks (re-run, not trusted from the handoffs)

- `mvn test` — BUILD SUCCESS, 55 tests, 0 failures, 0 errors, 0 skipped
  (`TaskIntegrationTest` 19, `TaskWorkflowTest` 10, `TaskReopenDisabledIntegrationTest` 1,
  rest unchanged).
- `mvn checkstyle:check` — BUILD SUCCESS, 0 violations.
- One-time verification (no hardcoded boolean in the transition logic; flag binds from the
  typed surface under `jiralite.workflow`) — PASS. Every occurrence of the flag in
  `src/main` is a record component, a field assigned from
  `properties.workflow().reopenEnabled()`, or a parameter. The only literal is
  `reopen-enabled: true` in `application.yml`; `src/test/resources/application-test.yml`
  does not override it, so the test profile exercises the shipped default.

Ticket's durable-test list against the built suite:

- "At the default, a MANAGER reopening a CLOSED task still succeeds" — present, green
  (`TaskIntegrationTest.managerCanReopenClosedTaskAtDefault`, HTTP 204).
- "With the toggle off, the same reopen is rejected with a 409" — now present, green
  (`TaskReopenDisabledIntegrationTest.managerReopenIsRejectedWhenToggleDisabledInConfiguration`,
  `@SpringBootTest(properties = "jiralite.workflow.reopen-enabled=false")`, HTTP 409).


## The cycle-1 revise reason is closed

Cycle 1 failed because no test linked the *property* to the *behavior*. I re-ran that
falsification independently rather than trusting the handoff's account: in a throwaway git
worktree at `e67a8ea`, I changed the call site to
`TaskWorkflow.validate(from, to, audit.currentRole(), true)` and ran the new class:

    TaskReopenDisabledIntegrationTest.managerReopenIsRejectedWhenToggleDisabledInConfiguration:43
      Status expected:<409> but was:<204>

The test fails on a broken wire, so it is genuinely load-bearing on
`jiralite.workflow.reopen-enabled` → 409. The `204` in that failure also confirms the setup
chain really drives the task to CLOSED, so the assertion is not passing for an incidental
reason. Worktree removed; the project tree is untouched.


## Acceptance criteria

1. **The `true` default preserves current reopen behavior exactly** — MET. `validateReopen`
   keeps the original order (`to != OPEN` conflict, then role check) and inserts the toggle
   check between them, so with `reopenEnabled == true` the branch is inert. `validateClose`
   is a pure extraction. Unchanged `reopenIsManagerOnly` / `reopenMustGoToOpen` plus the new
   default-path HTTP test corroborate.
2. **The rejection reuses the existing conflict path rather than a new error shape** — MET.
   The new throw is the existing `ConflictException("Reopening tasks is disabled")`; no new
   exception type, no handler change, no DTO change — `GlobalExceptionHandler` is not in the
   diff, and the disabled-path test asserts the literal 409 end to end.

Scope/boundaries — MET. Seven files, all under `src/main` and `src/test`; nothing under
`harness/` committed. No other transition, no role-check change, no response-shape change.


## Non-blocking notes (recorded, not acted on)

- With the toggle off, a DEVELOPER attempting reopen gets 409, not 403, because the toggle
  check precedes the role check. The right reading of "reopen is disabled for everyone";
  already accepted in cycle 1.
- The intermediate `mvc.perform(...)` transition calls in both new integration tests carry
  no status assertions, so a future setup regression would surface as a confusing
  final-assertion failure rather than at its cause. The mutation check shows the final
  assertion is still meaningful today.
- `TaskWorkflowTest.reopenSucceedsForManagerWhenEnabled` duplicates the first assertion of
  `reopenIsManagerOnly`. Harmless redundancy.
- `properties.workflow().reopenEnabled()` assumes the `jiralite.workflow` block is present,
  exactly as `properties.tasks()` already assumes `jiralite.tasks`. Consistent with the
  T3–T5 precedent of shipping defaults in `application.yml`.

Ship it.
