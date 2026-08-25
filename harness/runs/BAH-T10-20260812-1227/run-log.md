# BAH-T10 Run Log

Run id: `BAH-T10-20260812-1227`

## 1. Ticket

BAH-T10: Due-date range filter. Add `dueBefore` and `dueAfter` to `GET /api/tasks` as strict
`LocalDate` boundaries — a task matches `dueBefore` only when its due date falls strictly before
that date, and `dueAfter` only when it falls strictly after. A task with no due date is excluded
whenever either bound is present. Boundaries: the existing bounded list query only; visibility,
sort, the other filters, and the plain-list response are unchanged.

Run under `/run-track BAH-T10 BAH-T12` — first of two tickets in an attended, serial track.

## 2. Preflight

`jbang harness/gates/preflight.java module3-lesson2` → `OK: preflight clean` (exit 0). Tree clean,
on the expected branch, mvn present.

Environment note: `jbang` resolves under PowerShell but not under the Bash tool's environment on
this machine (`ClassNotFoundException: dev.jbang.Main`). All gates and Maven invocations in this
run were made through PowerShell.

## 3. Dispatch — Implementor (Sonnet, medium thinking)

Implemented against harness/plan.md § BAH-T10. Deliverable commit `04f234d`
("BAH-T10: Due-date range filter"). Changed paths:

- src/main/java/com/baeldung/jiralite/task/TaskFilter.java
- src/main/java/com/baeldung/jiralite/task/TaskRepository.java
- src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java

Two predicates (`t.dueDate < :dueBefore`, `t.dueDate > :dueAfter`) added to the existing
`findTasks` JPQL query; two `LocalDate` components added to the `TaskFilter` binding record. No
controller, service, or response-shape change. Reported `mvn test` 69 tests green and
`mvn checkstyle:check` clean.

Handoff note: harness/runs/BAH-T10-20260812-1227/implementor-handoff.md.

## 4. Gates

- Handoff-completeness: `jbang harness/gates/handoff-complete.java harness/runs/BAH-T10-20260812-1227/implementor-handoff.md`
  → `OK: handoff note complete` (exit 0).
- Commit-scope: `jbang harness/gates/commit-scope.java harness/runs/BAH-T10-20260812-1227/changed-paths.txt`
  → `OK: commit scope clean` (exit 0). All three deliverable paths are under the source tree.

The scope gate failed once on its first invocation, reporting an out-of-scope path
`?src/main/.../TaskFilter.java`. That leading `?` was a UTF-8 BOM: PowerShell 5.1's
`Out-File -Encoding utf8` writes one, and the gate reads the first path with the BOM still
attached. The list was rewritten BOM-free via `[System.IO.File]::WriteAllLines` and the gate
passed. This was an artifact of how the Orchestrator produced the path list, not a property of
the commit — the deliverable was never out of scope.

Both gates clean → Evaluator dispatched.

## 5. Dispatch — Evaluator (Opus, high thinking)

Re-ran the mechanical checks from a clean state: `mvn test` → 69 tests, 0 failures/errors/skipped
(aggregated across 13 surefire reports); `mvn checkstyle:check` → exit 0, clean.

Rather than judging the new tests by reading them, the Evaluator built an isolated copy of the
tree outside the repository and ran three mutations against them:

- Feature reverted → all four new tests fail. No vacuous passes.
- `<`/`>` weakened to `<=`/`>=` → both range tests fail, proving the strict-boundary requirement
  is genuinely covered even though no test is named for it (each range test seeds a task due
  exactly on the boundary).
- Null handling made lenient (`or t.dueDate is null`) → the no-due-date test fails, pinning the
  exclusion empirically instead of resting on the handoff's three-valued-logic argument.

One-time verification confirmed: both predicates sit in the single existing `findTasks` query, and
the read path (`TaskPersistence.findAndMapTasks`, `TaskService.listTasks`) does mapping only, with
no post-query row filtering. Acceptance criteria both met; boundaries held. The Evaluator also
confirmed `TaskFilter` is never constructed positionally anywhere in `src/`, so inserting the two
new components is safe.

One inaccuracy found in the handoff, non-blocking: it claims five new tests where the diff adds
four `@Test` methods plus a helper — the ticket's five scenario bullets map onto four methods.

Verdict: **PASS (cycle 1)**. Full verdict: harness/runs/BAH-T10-20260812-1227/evaluator-verdict.md.

## 6. Outcome

PASS on cycle 1, no revise cycles, no escalations. Ledger row for BAH-T10 set to `done`. Run
artifacts committed under harness/runs/BAH-T10-20260812-1227/ separately from the deliverable
commit. The working `changed-paths.txt` was consumed by the scope gate and removed before
closeout; it is not part of the committed record.

Metrics: wall time 00:09:00 · estimated tokens 170000 · cycles 1 · escalations 0

The token figure is the Orchestrator's own estimate — roughly 61k for the Implementor seat and 62k
for the Evaluator seat as reported to this session, plus this seat's own consumption. The run's
real per-model usage is written to the launcher's output when the process exits, which nothing
inside the run can read.
