# BAH-T12 Run Log

Run id: `BAH-T12-20260812-1236`

## 1. Ticket

BAH-T12: Task title text-search filter. Add `q` to `GET /api/tasks` as a case-insensitive
title-contains filter. A missing or blank `q` leaves the list unfiltered. Boundaries: task titles
only; visibility, sort, the other filters, and the plain-list response are unchanged.

Run under `/run-track BAH-T10 BAH-T12` — second of two tickets in an attended, serial track.

## 2. Preflight

`jbang harness/gates/preflight.java module3-lesson2` → `OK: preflight clean` (exit 0). Tree clean,
on the expected branch, mvn present.

As in the BAH-T10 run, all gates and Maven invocations went through PowerShell: `jbang` does not
resolve under the Bash tool's environment on this machine.

## 3. Cycle 1 — Implementor (Sonnet, medium thinking)

Deliverable commit `76db354` ("BAH-T12: Task title text-search filter"). Changed paths:

- src/main/java/com/baeldung/jiralite/task/TaskFilter.java
- src/main/java/com/baeldung/jiralite/task/TaskRepository.java
- src/main/java/com/baeldung/jiralite/task/TaskService.java
- src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java

A `lower(...) like lower(concat('%', :#{#filter.q}, '%'))` predicate added to the existing
`findTasks` JPQL query, a `q` component on `TaskFilter`, and a `normalizeQuery` helper in
`TaskService.listTasks` that rebuilds the filter with a blank `q` normalized to null.

Handoff note: harness/runs/BAH-T12-20260812-1236/implementor-handoff.md.

## 4. Cycle 1 — Gates

- Handoff-completeness → `OK: handoff note complete` (exit 0).
- Commit-scope → `OK: commit scope clean` (exit 0). All four paths under the source tree.

The path list was written BOM-free via `[System.IO.File]::WriteAllLines` from the outset this run,
after the BAH-T10 run hit a false scope failure from PowerShell's BOM-writing `Out-File -Encoding utf8`.

## 5. Cycle 1 — Evaluator (Opus, high thinking) → REVISE

Mechanical checks re-run: `mvn test` → 73 tests, 0 failures/errors/skipped; `mvn checkstyle:check`
→ 0 violations. The Evaluator then mutated an isolated copy of the tree and found:

- Dropping `lower()` → 2 tests fail. Case-insensitivity genuinely covered.
- Removing the `q` predicate → 3 tests fail. Substring match, non-match, and composition covered.
- **Bypassing `normalizeQuery` → full suite still green.** The entire service-side change was
  provably deletable.

The ticket requires "a missing q and a blank q both leave the list unfiltered", and the test
covered blank only as empty-string `q`. Empty string makes the pattern `'%%'`, which matches every
row — so that assertion passes for every possible implementation, including no implementation. The
one input `normalizeQuery` actually changes is whitespace-only `q`, and nothing tested it.

Both acceptance criteria passed, the boundaries held, `normalizeQuery` was judged in-scope rather
than creep (it implements the ticket's own blank-`q` requirement), the record rebuild was confirmed
to preserve `TaskFilter`'s component order including BAH-T10's `dueBefore`/`dueAfter`, and the
SpEL binding form was confirmed injection-safe. The verdict turned on the one untested behavior.

Verdict: **REVISE (cycle 1)**. Full verdict:
harness/runs/BAH-T12-20260812-1236/evaluator-verdict-cycle1.md.

## 6. Cycle 2 — fresh Implementor (Sonnet, medium thinking)

Dispatched with the Evaluator's reason and an explicit instruction not to redo the passing work.
Deliverable commit `93b318a` ("BAH-T12: cover whitespace-only q in the blank-query test"),
test-only, one file: src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java.

A third assertion added to `missingAndBlankQLeaveTheListUnfiltered` using MockMvc's `.param("q",
"   ")` builder form. The verdict had flagged the trap: writing it as `?q=%20%20` inside a URI
template gets re-encoded to a literal `%20%20`, which is non-blank and tests nothing.

The Implementor verified discrimination itself — bypassed `normalizeQuery`, confirmed the new
assertion fails, restored, confirmed the suite passes.

Handoff note: harness/runs/BAH-T12-20260812-1236/implementor-handoff-cycle2.md.

## 7. Cycle 2 — Gates

Both re-run on the new handoff and commit before the Evaluator saw them:

- Handoff-completeness → `OK: handoff note complete` (exit 0).
- Commit-scope → `OK: commit scope clean` (exit 0). Single test path.

## 8. Cycle 2 — Evaluator (Opus, high thinking) → PASS

Mechanical checks re-run: `mvn test` → 73 tests, 0 failures/errors/skipped, with the per-class
surefire counts summed to confirm the total is real; `mvn checkstyle:check` → 0 violations.

The revise reason is closed, verified by the Evaluator's own mutation rather than by reading:
bypassing `normalizeQuery` now fails exactly one test, at the whitespace assertion's line. Both
cycle-1 mutants still bite identically, so nothing regressed, and the existing missing-`q` and
empty-string assertions survive byte-identical.

The Evaluator also probed the value actually arriving at the service, printing it from inside
`normalizeQuery` in an isolated copy: three literal spaces, length 3 — so the assertion is not
silently testing a re-encoded literal. The added static import of `MockMvcRequestBuilders.get` was
confirmed inert: file-scoped, no shadowing of the `getAs`/`authed` base-class helpers, and the only
bare `get(` call in the file is the new one.

Verdict: **PASS (cycle 2)**. Full verdict:
harness/runs/BAH-T12-20260812-1236/evaluator-verdict-cycle2.md.

## 9. Outcome

PASS on cycle 2 after one revise cycle. No escalations. Ledger row for BAH-T12 set to `done`. Run
artifacts committed under harness/runs/BAH-T12-20260812-1236/ separately from both deliverable
commits. The working `changed-paths*.txt` files were consumed by the scope gate and removed before
closeout; they are not part of the committed record.

Worth carrying forward: in both tickets of this track the Evaluator's mutation testing, not its
reading, is what produced the finding. On BAH-T10 it converted an argued property (SQL three-valued
logic excludes null due dates) into a pinned one; on BAH-T12 it caught a required test that asserted
a true thing but could not fail. Reading the tests would have passed both.

Metrics: wall time 00:20:00 · estimated tokens 290000 · cycles 2 · escalations 0

The token figure is the Orchestrator's own estimate — roughly 64k, 49k, 69k and 60k for the four
dispatched seats as reported to this session, plus this seat's own consumption. The run's real
per-model usage is written to the launcher's output when the process exits, which nothing inside
the run can read.
