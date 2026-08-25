# BAH-T12 Evaluator Verdict — REVISE (cycle 1)

## 1. Mechanical checks, re-run

| Check | Result |
|---|---|
| `mvn test` | **BUILD SUCCESS**, exit 0 — `Tests run: 73, Failures: 0, Errors: 0, Skipped: 0` (total time 16.1 s) |
| `mvn checkstyle:check` | **BUILD SUCCESS** — "You have 0 Checkstyle violations." |
| `TaskIntegrationTest` size | 28 tests (was 24 before `76db354`) |

Handoff correction: the note claims "added five tests". The commit adds **four** `@Test` methods (five scenarios — `missingAndBlankQLeaveTheListUnfiltered` performs two requests). Numbers above are mine, not the handoff's.

Repo state is unchanged by me: only the pre-existing ` M harness/plan.md` and untracked `harness/runs/BAH-T12-20260812-1236/`. All experiments ran in throwaway copies under the scratchpad, now deleted.

## 2. Durable-test checks — mutation-verified, not read-verified

I built isolated copies of the tree outside the repo and mutated the shipped code to confirm each required test actually bites.

| Mutation | Suite result | Reading |
|---|---|---|
| **B** — drop both `lower()` from the `q` predicate | 2 failures: `qMatchesTitleSubstringRegardlessOfCase`, `qComposesWithExistingFilters` | Case-insensitivity is genuinely proven (H2 `like` is case-sensitive; the test would pass on a case-folding DB, but not here) |
| **C** — remove the `q` predicate entirely | 3 failures: `qMatchesTitleSubstringRegardlessOfCase`, `nonMatchingQReturnsNoRows`, `qComposesWithExistingFilters` | Substring match, non-match, and composition with `backlog` all bite |
| **A** — bypass `normalizeQuery` (pass `filter` straight through) | **Full suite green, exit 0, 73/73** | The entire service-side change is untested |

- q matches a title substring regardless of case — **covered and discriminating**.
- A non-matching q returns no rows — **covered and discriminating**.
- q composes with the existing filters — **covered and discriminating** (`q=fix&backlog=true` returns only the backlog "Fix crash").
- A missing q and a blank q both leave the list unfiltered — **covered only in the half that cannot fail**. See §3.

## 3. The blank-q gap (the revise reason)

`missingAndBlankQLeaveTheListUnfiltered` asserts `GET /api/tasks` and `GET /api/tasks?q=` both return 2. Empty-string `q` binds as `""`, and `lower(t.title) like '%%'` matches every row — so this assertion passes with the feature present, with the feature absent (mutant C), and with the normalization removed (mutant A). It asserts a true thing, but it cannot fail for any implementation of this ticket.

Meanwhile `normalizeQuery` is not dead code — I probed the running app in an isolated copy, sending the parameter directly (a raw `?q=%20%20` through MockMvc's URI template is double-encoded and silently probes the wrong thing):

| `q` value | As shipped | With `normalizeQuery` bypassed |
|---|---|---|
| absent | 2 rows | 2 rows |
| `""` | 2 rows | 2 rows |
| `"  "` (two spaces) | **2 rows** | **0 rows** |
| `"\t"` | **2 rows** | **0 rows** |

Whitespace-only `q` is the only behavior `normalizeQuery` produces, and it is exactly the behavior the ticket's "blank q leaves the list unfiltered" asks for — so the helper is in-scope and correct. It just ships with nothing guarding it. Per the Evaluator contract, a behavioral change without an automated test proving the new behavior is not done, however green the suite is.

**Actionable fix (small):** extend `missingAndBlankQLeaveTheListUnfiltered` (or add a sibling) with a whitespace-only case that fails when `normalizeQuery` is removed — e.g. `mvc.perform(authed(get("/api/tasks").param("q", "   "), mgrToken))` expecting the full list. Do not write it as `?q=%20%20` inside the URI-template string: MockMvc re-encodes it to a literal `%20%20`, which is a non-blank query and tests nothing. Keep the existing empty-string and missing-`q` assertions.

## 4. Acceptance criteria (judged)

- **Search applies to titles only, no other field matched — PASS.** The predicate references `t.title` and nothing else. `Task` does carry a `description` field, so the criterion is non-vacuous; it is satisfied by construction of the JPQL. No test pins it (a task matching only on description would be the direct proof), but the criterion is Evaluator-judged, and inspection is conclusive here. Worth adding opportunistically, not a blocker.
- **No new endpoint or response shape — PASS.** `TaskController` and `TaskResponse` are untouched by the diff; `q` binds through the existing `TaskFilter` record already used for `GET /api/tasks`, and the response stays the plain list.

## 5. One-time verification: predicate is inside the bounded query

**Confirmed, and independently.** The clause is appended to the single `@Query` JPQL in `TaskRepository.findTasks` alongside status/priority/assignee/sprint/backlog/dueBefore/dueAfter, and `TaskService` performs no post-query filtering — `listTasks` returns `persistence.findAndMapTasks(...)` directly. Mutant C is the proof that matters: removing the JPQL clause changes the returned rows, so the filtering is demonstrably happening in the query, not after it. Row counts under a non-matching `q` are 0, not "filtered down after fetching".

## 6. Boundary and scope judgment

- **`normalizeQuery` is within boundaries, not scope creep.** The ticket explicitly requires blank `q` to leave the list unfiltered; whitespace-only input is the case the JPQL alone gets wrong. The helper is the implementation of a stated requirement, and it touches nothing the boundaries fence off.
- **Visibility, sort, other filters, response shape all unchanged.** `resolveProjectIdFilter` / `requireVisible` / `resolveSort` are untouched; the diff adds lines only.
- **Record rebuild is correctly ordered.** The `new TaskFilter(...)` call reproduces the declaration order exactly — `status, priority, assignee, sprint, backlog, projectId, dueBefore, dueAfter, q=null, sort` — including the `dueBefore`/`dueAfter` pair added in `04f234d`. Nothing dropped, nothing transposed. The residual fragility is that `q` and `sort` are adjacent same-typed `String` components, so a future transposition there compiles silently; an arity change would at least be a compile error. Acceptable as-is, worth remembering when `TaskFilter` next grows.

## 7. Query-form, injection, and NPE risk

- **Binding form is consistent.** `:#{#filter.q}` matches the `:#{#filter.x}` SpEL form every other predicate in `findTasks` uses. No new binding style introduced.
- **No injection.** `q` is a bound JPA parameter, never concatenated into JPQL; `concat('%', :q, '%')` builds the pattern in the database. Probed with `q = "' or 1=1 --"`: HTTP 200, 0 rows, no error — the value is treated as literal text.
- **No new NPE risk.** `filter` is constructed by Spring's data binder for every request and is never null, the same precondition the seven pre-existing `:#{#filter.*}` predicates already rely on. `normalizeQuery` null-guards `filter.q()` before calling `isBlank()`.
- **Observation, not a defect:** `%` and `_` in `q` pass through as SQL `LIKE` wildcards (probed: `q=%` and `q=_` both return every row). The ticket says nothing about escaping user wildcards, so this is out of scope — but it is the kind of thing worth a follow-up ticket if the search is ever user-facing.

## 8. Summary

Three of the four required durable checks are real, discriminating tests, the query-level implementation is right, the boundaries are respected, and both acceptance criteria hold. The one gap is that the required blank-`q` check is asserted only in the form that cannot fail, leaving the whole service-side change — the only code that makes whitespace-only `q` behave as the ticket specifies — provably deletable with the suite still green. That is a single test assertion away from a pass.

Files: `src/main/java/com/baeldung/jiralite/task/TaskService.java` (`normalizeQuery`, lines 119–138), `src/main/java/com/baeldung/jiralite/task/TaskRepository.java` (line 21), `src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java` (`missingAndBlankQLeaveTheListUnfiltered`, lines 555–571).

## Verdict: REVISE
