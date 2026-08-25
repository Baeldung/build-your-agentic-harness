# BAH-T4 Run Log


## 1. Ticket

BAH-T4: Configurable default task-list sort. Add `jiralite.tasks.default-sort`
(default `id`) for the task list and honor an optional `sort` parameter when
supplied. Scope is sort order only: existing filters unchanged, endpoint stays a
plain `List` (no `Page<T>`).

- Ticket path: `harness/tickets/BAH-T4.md`
- Branch: `module1-lesson5`
- Base ref at run start: `1ac2925` (clean tree)
- Run window: 2026-07-14 11:05:55 → 11:15:58


## 2. Dispatches


### 2.1. Cycle 1 — Implementor (sonnet, medium)

Dispatched against `harness/tickets/BAH-T4.md` with only the ticket path, per the
Implementor contract. Returned commit `c954e31` and a fixed-heading handoff note
(`implementor-handoff.md`).

Summary of the change: new `TaskSort` enum of scalar sortable fields with a
case-insensitive `from(String)` parser; `defaultSort` added to
`JiraLiteProperties.Tasks`; `jiralite.tasks.default-sort: id` in `application.yml`;
optional `sort` param threaded controller → service → repository as a Spring Data
`Sort`; unknown value → `ValidationException` (400). Self-ran the ticket's checks:
`mvn test` 48/48, `mvn checkstyle:check` clean.


### 2.2. Cycle 1 — Evaluator (opus, high)

Dispatched with the diff (`1ac2925..c954e31`), the ticket, and the handoff note.
Re-ran both mechanical checks in a fresh context rather than trusting the note:
`mvn test` 48/48, `mvn checkstyle:check` 0 violations. Judged all four acceptance
criteria PASS (`evaluator-verdict.md`).

Non-blocking notes, not reasons to revise: the handoff said "four new tests" but
the diff adds three `@Test` methods (all three required behaviors covered);
`TaskSort.from` matches on enum `name()`, so `due_date` resolves but camelCase
`dueDate` would not — acceptable, the ticket never enumerated field spellings.


## 3. Verdict

PASS on cycle 1. No revise cycles, no escalation.


## 4. Closeout

The change was committed by the Implementor as `c954e31` on `module1-lesson5`.
Run artifacts written to `harness/runs/BAH-T4/` and committed. Outcome: shipped.

Metrics: wall time 00:10:03 · estimated tokens 180000 · cycles 1 · escalations 0
