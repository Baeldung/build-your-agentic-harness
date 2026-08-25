# BAH-T6 Run Log


## 1. Ticket

BAH-T6: Configurable reopen toggle. Add `jiralite.workflow.reopen-enabled` (default
`true`); when false, a CLOSED→OPEN transition is rejected with a 409. Boundary: the reopen
transition only — no change to any other transition, to the role checks, or to the
response shape.

- Ticket location: `harness/plan.md`, section `### BAH-T6. Configurable reopen toggle`
  (tickets now live in the plan; `harness/tickets/` was retired in `b8f5b43`)
- Branch: `module2-lesson2`
- Base ref at run start: `d683d5e` (clean tree)
- Run window: 2026-07-22 00:44:26 → 00:59:46


## 2. Dispatches


### 2.1. Cycle 1 — Implementor (sonnet, medium)

Dispatched with the plan and the ticket ID via the `implementor` role contract. Returned
commit `368923b` and a fixed-heading handoff note (`implementor-handoff.md`).

Summary of the change: a `Workflow(boolean reopenEnabled)` record added to the typed
`JiraLiteProperties`, bound from a new `jiralite.workflow:` block in `application.yml`;
`TaskWorkflow.validate(...)` took a `reopenEnabled` parameter and, in the CLOSED→OPEN
branch, throws the existing `ConflictException` before the role check when the flag is
off; `TaskService` reads `properties.workflow().reopenEnabled()` and passes it through.
`validateClose`/`validateReopen` were extracted to keep Checkstyle's cyclomatic-complexity
rule satisfied. Tests: two added to `TaskWorkflowTest`, plus
`managerCanReopenClosedTaskAtDefault` in `TaskIntegrationTest`. Self-ran the checks:
`mvn test` 54/54, `mvn checkstyle:check` clean.


### 2.2. Cycle 1 — Gates

- **Handoff-completeness** — `jbang harness/gates/handoff-complete.java
  harness/runs/BAH-T6/implementor-handoff.md` → `OK: handoff note complete`, exit 0.
- **Commit-scope** — deliverable `368923b` changed six paths
  (`git diff --name-only d683d5e 368923b`), all under `src/main/` or `src/test/`;
  `jbang harness/gates/commit-scope.java <paths>` → `OK: commit scope clean`, exit 0.

Both gates clean, so the Evaluator was dispatched.


### 2.3. Cycle 1 — Evaluator (opus, high) → REVISE

Dispatched with the diff (`d683d5e..368923b`), the ticket, and the handoff note. Re-ran
both mechanical checks in a fresh context: `mvn test` 54/54, `mvn checkstyle:check` 0
violations; re-ran the one-time verification and confirmed no hardcoded boolean in the
transition logic. Judged both acceptance criteria MET.

Returned **REVISE** on one blocking reason (`evaluator-verdict-cycle1.md`): the ticket's
second durable test — "with the toggle off, the reopen is rejected with a 409" — was not
present. The shipped test passed the literal `false` straight into
`TaskWorkflow.validate(...)`, proving the branch exists but leaving the config-to-behavior
wiring in `TaskService` untested; a hardcoded `true` at the call site would have kept all
54 tests green with the property dead. The verdict named two acceptable routes to close
it and instructed that everything else be left as is.


### 2.4. Cycle 2 — Implementor (sonnet, medium)

Fresh dispatch with the revise reasons and both prior artifacts. Returned commit `e67a8ea`
on top of `368923b`, and a handoff note (`implementor-handoff-cycle2.md`).

Took the verdict's "Acceptable" route: one new
`TaskReopenDisabledIntegrationTest` with `@SpringBootTest(properties =
"jiralite.workflow.reopen-enabled=false")`, driving a task to CLOSED over HTTP and
asserting 409 on the reopen. Nothing else touched. Self-ran the checks: `mvn test` 55/55,
`mvn checkstyle:check` clean, plus a self-administered mutation check confirming the new
test fails when the call site is hardcoded to `true`.


### 2.5. Cycle 2 — Gates

- **Handoff-completeness** — on `implementor-handoff-cycle2.md` → `OK: handoff note
  complete`, exit 0.
- **Commit-scope** — deliverable `e67a8ea` changed seven paths
  (`git diff --name-only d683d5e e67a8ea`), all under `src/main/` or `src/test/` →
  `OK: commit scope clean`, exit 0.

Both gates clean, so the Evaluator was dispatched again.


### 2.6. Cycle 2 — Evaluator (opus, high) → PASS

Dispatched with the full diff (`d683d5e..e67a8ea`), the ticket, the cycle-1 verdict, and
both handoffs. Re-ran the mechanical checks: `mvn test` 55/55, `mvn checkstyle:check` 0
violations, one-time verification confirmed. Independently re-ran the mutation check in a
throwaway git worktree rather than trusting the cycle-2 handoff's account of it — the new
test failed `expected:<409> but was:<204>` with the call site hardcoded to `true`,
confirming it is genuinely load-bearing on the property. Judged the cycle-1 revise reason
closed and both acceptance criteria MET (`evaluator-verdict-cycle2.md`).

Non-blocking notes recorded, not acted on: with the toggle off a DEVELOPER gets 409 rather
than 403 (the toggle check precedes the role check — the right reading of "disabled for
everyone"); the new integration tests' intermediate transition calls carry no status
assertions; `reopenSucceedsForManagerWhenEnabled` duplicates part of `reopenIsManagerOnly`.


## 3. Verdict

PASS on cycle 2, after one revise cycle. No escalation.


## 4. Closeout

The change was committed by the Implementors as `368923b` (cycle 1) and `e67a8ea` (cycle
2) on `module2-lesson2`. Run artifacts written to `harness/runs/BAH-T6/` and committed
separately from the deliverables, so the commit-scope gate — which runs on the deliverable
— never saw the harness paths. The BAH-T6 row in `harness/plan.md` is set to done in that
same artifacts commit. Outcome: shipped.

Metrics: wall time 00:15:20 · estimated tokens 292000 · cycles 2 · escalations 0
