# BAH-T10 Evaluator Verdict — PASS (cycle 1)

Ticket: `BAH-T10. Due-date range filter` (harness/plan.md §BAH-T10)
Diff under judgment: commit `04f234d` — 3 files, +85/-1 (`TaskFilter.java`, `TaskRepository.java`, `TaskIntegrationTest.java`)

---

## 1. Mechanical checks (re-run, not trusted)

### 1.1. Build and suite

| Check | Command | Result |
|---|---|---|
| Suite green | `mvn test` | exit 0 — **69 tests, 0 failures, 0 errors, 0 skipped** (aggregated from all 13 surefire reports) |
| Style clean | `mvn checkstyle:check` | exit 0, no violations |

The handoff's "69 tests, 0 failures/errors" is confirmed exactly. The handoff's claim of "5 new tests" is off by one — the diff adds **4** `@Test` methods plus one private helper (`createTaskWithDueDate`). The five scenario bullets in the ticket map onto four test methods because the no-due-date bullet's three assertions are bundled into a single method. Non-blocking bookkeeping error, but the note is inaccurate as written.

### 1.2. Required durable tests — existence and falsifiability

All four tests live in `src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java`:

- L450 `dueBeforeExcludesTasksDueOnOrAfterThatDate`
- L466 `dueAfterExcludesTasksDueOnOrBeforeThatDate`
- L482 `dueBeforeAndDueAfterCombineAsARange`
- L498 `taskWithNoDueDateIsExcludedWhenEitherBoundIsPresentButIncludedOtherwise`

I did not take "these tests prove the behavior" on trust. I built an isolated copy of the tree at `04f234d` outside the repo (repo working tree untouched — `git status` shows only the Orchestrator's own `harness/` paths) and ran three mutations against the new tests:

**Mutation A — feature absent** (`TaskRepository.java` reverted to the parent version, tests kept):
```
Tests run: 24, Failures: 4
  dueBeforeExcludesTasksDueOnOrAfterThatDate:461   $.length() expected:<1> but was:<3>
  dueAfterExcludesTasksDueOnOrBeforeThatDate:477   $.length() expected:<1> but was:<3>
  dueBeforeAndDueAfterCombineAsARange:493          $.length() expected:<1> but was:<3>
  taskWithNoDueDate...:507                         $.length() expected:<0> but was:<1>
```
All four fail. No test passes vacuously.

**Mutation B — non-strict boundaries** (`<` → `<=`, `>` → `>=`):
```
Tests run: 24, Failures: 2
  dueAfterExcludesTasksDueOnOrBeforeThatDate:477   $.length() expected:<1> but was:<2>
  dueBeforeExcludesTasksDueOnOrAfterThatDate:461   $.length() expected:<1> but was:<2>
```
This is the check the ticket's boundary-exclusion bullet demands. There is no separately named boundary test, but the boundary case is genuinely load-bearing: both range tests seed a task due exactly on the boundary date (`OnBoundary`, 2026-01-10) and assert a result count of 1, so a non-strict comparison is caught. Requirement satisfied in substance.

**Mutation C — lenient null handling** (`or t.dueDate is null or t.dueDate < :bound`):
```
Tests run: 24, Failures: 1
  taskWithNoDueDate...:507   $.length() expected:<0> but was:<1>
```
This is the one I most wanted to see, because the handoff justifies null exclusion by an *argument* (SQL three-valued logic makes `null < date` unknown) rather than by construction. The argument is correct, and it is now empirically pinned: the test fails the moment null-bearing rows are let through. The test is also self-guarding against the trivial-pass failure mode — it asserts the same task **is** returned (`length == 1`) when neither bound is supplied, so a count of 0 under a bound cannot be explained by the task being invisible or uncreated.

Scratch copy deleted after the runs.

## 2. One-time verification

**"Both predicates live in the existing bounded query rather than in filtering applied after the query returns."** — Confirmed by reading the whole read path, not just the diff:

- `src/main/java/com/baeldung/jiralite/task/TaskRepository.java` L19-20 appends both predicates to the single existing `findTasks` `@Query`, alongside the status/priority/assignee/sprint/backlog predicates. No second query, no `Specification`, no `@EntityGraph` change.
- `TaskPersistence.findAndMapTasks` is `repository.findTasks(...).stream().map(mapper::toResponse).toList()` — mapping only, no `filter(...)`.
- `TaskService.listTasks` is unchanged by this commit and does no post-query row filtering (only visibility resolution before the call and sort resolution).

Verified.

## 3. Acceptance criteria

**"The parameter names match strict before/after behavior."** — Met. `dueBefore` compiles to `t.dueDate < :dueBefore` and `dueAfter` to `t.dueDate > :dueAfter`; the names read as strict and the implementation is strict, confirmed by Mutation B. No off-by-one between name and semantics.

**"No alternate endpoint or response shape is introduced."** — Met. `TaskController` is not in the diff; `list` is still `@GetMapping public List<TaskResponse> list(TaskFilter filter)`. `TaskResponse` untouched. The only main-source additions are two `LocalDate` components on the request-binding record `TaskFilter` and two clauses in the existing query. No `Page<T>`, no new route.

**Stated boundaries** ("the existing bounded list query only; visibility, sort, the other filters, and the plain-list response are unchanged") — held. No changes to `TaskService`, `TaskController`, `TaskMapper`, or configuration. `TaskFilter`'s two new components are inserted before `sort`, which is safe: I grepped for `new TaskFilter(` across `src/` and there is no positional construction anywhere — binding is by parameter name only.

## 4. Test-quality judgment

Solid. The tests exercise the real HTTP surface (`GET /api/tasks?dueBefore=...`) rather than the repository, matching the project's test-through-the-public-surface convention, and each seeds its own manager, project, and task set so the count assertions are isolated. The three-task fixture (before / on / after the boundary) is the right shape: it makes a single `length == 1` assertion carry both the exclusion and the strictness claim. Assertions check identity (`$[0].title`) and not just counts, so a right-sized-but-wrong-rows result would be caught.

Two non-blocking observations for future tickets, neither of which changes the verdict:

- `taskWithNoDueDateIsExcludedWhenEitherBoundIsPresentButIncludedOtherwise` bundles three scenarios (dueBefore bound, dueAfter bound, no bound) into one method, so the first failing assertion masks the other two. The ticket phrased it as one bullet, so this is faithful to the ticket rather than a defect.
- Nothing covers a malformed date value (`dueBefore=notadate`). Out of scope for this ticket — the ticket says nothing about rejection behavior — so I am not holding it against the change.

## Verdict: PASS
