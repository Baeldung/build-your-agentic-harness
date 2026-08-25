# Run Log — BAH-T4 (run BAH-T4-20260729-1740)

Ticket: **BAH-T4. Configurable default task-list sort**
Branch: `module3-lesson1`
Run started: 2026-07-29 17:40

## Preflight

`jbang harness/gates/preflight.java module3-lesson1` → exit 0, `OK: preflight clean`.
Run folder created and this log opened.

## Ledger

Set the BAH-T4 row in `harness/plan.md` to `in progress` before dispatching the
Implementor.

## Cycle 1

**Implementor dispatched** (mid tier, medium thinking) with the plan and the ID
`BAH-T4`. Deliverable commit `dad5f0c` "BAH-T4: configurable default task-list
sort". Handoff note filed as `implementor-handoff.md`.

The note carried the three required headings, prefixed by one line naming the
commit — a minor deviation from "nothing more" in the Implementor contract, not a
gate failure.

**Gates**

- `handoff-complete.java implementor-handoff.md` → exit 0, `OK: handoff note complete`.
- `commit-scope.java <changed paths of dad5f0c>` → exit 0, `OK: commit scope clean`.
  Nine paths, all under `src/main/` or `src/test/`.

**Evaluator dispatched** (top tier, high thinking) with the diff, the ticket, and
the handoff note. Verdict: **pass**, filed as `evaluator-verdict.md`. It re-ran
both mechanical checks itself — `mvn test` 65 tests green, `mvn checkstyle:check`
0 violations — and confirmed each acceptance criterion against the diff, including
the one that matters most here: a separate `@SpringBootTest(properties =
"jiralite.tasks.default-sort=title")` test proving the default genuinely binds
from configuration rather than a literal.

The verdict carries one non-blocking observation for a later ticket: `resolveSort`
runs after the empty-visible-projects short-circuit, so a bad `sort` value on a
query that returns nothing yields `200 []` instead of `400`. No ordering is
observable in that case, so it does not touch the criterion.

## Escalations

None. One cycle, no revise, no stop.

## Closeout

Verdict was a pass on cycle 1. Run artifacts under
`harness/runs/BAH-T4-20260729-1740/` committed separately from the deliverable
`dad5f0c`, so the commit-scope gate never saw a harness path. The BAH-T4 row in
`harness/plan.md` set to `done` and rides in that same run-artifacts commit.

Metrics: wall time 00:14:00 · estimated tokens 250000 · cycles 1 · escalations 0
