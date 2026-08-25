# BAH-T8 Run Log

## 1. Ticket

BAH-T8: Require a due date for critical tasks. Add `jiralite.tasks.require-due-date-for-critical`
(default false): when true, a task whose effective priority is CRITICAL must carry a due date, on
create and on update, and one that does not is rejected with a 400 through the existing validation
path. On create the priority may come from the configured default, so the check runs against the
effective priority.

## 2. Preflight

`jbang harness/gates/preflight.java module2-lesson4` → `OK: preflight clean` (exit 0). Tree clean,
on the expected branch, mvn present.

## 3. Dispatch — Implementor (Sonnet)

Implemented against harness/plan.md § BAH-T8. Deliverable commit `0635e38`
("BAH-T8: Require a due date for critical tasks"). Changed paths:
- src/main/java/com/baeldung/jiralite/config/JiraLiteProperties.java
- src/main/java/com/baeldung/jiralite/task/TaskService.java
- src/main/resources/application.yml
- src/test/java/com/baeldung/jiralite/task/TaskRequireDueDateForCriticalIntegrationTest.java

Handoff note: harness/runs/BAH-T8/implementor-handoff.md.

## 4. Gates

- Handoff-completeness: `jbang harness/gates/handoff-complete.java harness/runs/BAH-T8/implementor-handoff.md`
  → `OK: handoff note complete` (exit 0).
- Commit-scope: `jbang harness/gates/commit-scope.java harness/runs/BAH-T8/changed-paths.txt`
  → `OK: commit scope clean` (exit 0). All four deliverable paths are under the source tree.

Both gates clean → Evaluator dispatched.

## 5. Dispatch — Evaluator (Opus)

Re-ran mechanical checks from clean state: `mvn test` → 64 tests, 0 failures/errors/skipped;
`mvn checkstyle:check` → clean, exit 0. Judged all acceptance criteria PASS, confirmed the
one-time verification (typed binding under jiralite.tasks, check reads effective priority), and
confirmed create+update wiring is backed by tests that fail if the flag is ignored. The single
coverage gap (no dedicated CRITICAL-configured-default rejection test) is confined to a
one-time-inspection property and does not warrant a revise.

Verdict: **PASS (cycle 1)**. Full verdict: harness/runs/BAH-T8/evaluator-verdict.md.

## 6. Outcome

PASS on cycle 1, no revise cycles. Ledger row for BAH-T8 set to `done`. Run artifacts committed
under harness/runs/BAH-T8/ separately from the deliverable commit.
