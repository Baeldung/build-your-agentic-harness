# BAH-T12 Evaluator Verdict — PASS (cycle 2)

## 1. Mechanical checks, re-run by me

Everything below is from my own runs, in a throwaway copy of `93b318a` outside the repository (`git archive 93b318a | tar -x` into the scratchpad), not from either handoff.

| Check | Result |
|---|---|
| `mvn -B test` | **BUILD SUCCESS**, exit 0 — `Tests run: 73, Failures: 0, Errors: 0, Skipped: 0` (total time 21.4 s) |
| `mvn -B checkstyle:check` | **BUILD SUCCESS**, exit 0 — "You have 0 Checkstyle violations." |
| `TaskIntegrationTest` size | **28** `@Test` methods |
| Suite arithmetic | 28 + 11 + 6 + 5 + 5 + 5 + 4 + 2 + 2 + 2 + 1 + 1 + 1 (ArchUnit) = **73** — the per-class surefire lines add up to the reported total, so 73 is real, not a stale number |

The cycle-2 handoff's numbers are correct this time: 73 total, 28 in `TaskIntegrationTest`, unchanged from cycle 1 because the fix is an added assertion inside an existing `@Test`, not a new method. That matches my count independently.

Cycle 2 is test-only, confirmed by `git show 93b318a`: one file, `src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java`, +4 lines (one import, three assertion lines). No production file is in the commit.

Repo state is unchanged by me. `git status --porcelain` still shows only the pre-existing ` M harness/plan.md` and untracked `harness/runs/BAH-T12-20260812-1236/`. All builds and mutations ran in `scratchpad/{base,mutA,mutB,mutC,probeD}`, now deleted; the scratchpad is empty.

## 2. The revise reason is closed — mutation-verified

**Mutant A (the cycle-1 killer): bypass `normalizeQuery` in `TaskService.listTasks`** — `TaskFilter effectiveFilter = filter;`.

- Cycle 1: full suite **green**, 73/73. The service-side change was provably deletable.
- Cycle 2: **BUILD FAILURE**, exit 1 — `Tests run: 73, Failures: 1`, and the single failure is
  `TaskIntegrationTest.missingAndBlankQLeaveTheListUnfiltered:573 JSON path "$.length()" expected:<2> but was:<0>`.

Line 573 is the `jsonPath` matcher of the **third** request in that method — the whitespace-only one (`src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java` lines 571–573). Lines 567 (missing `q`) and 570 (empty-string `q`) do not fail under the mutant, exactly as expected, since neither can. So the new assertion is precisely what bites, and it bites for the right reason: without normalization, three spaces reach `lower(t.title) like '%   %'` and match nothing.

## 3. The URI-template re-encoding trap is genuinely avoided

The assertion is written as `authed(get("/api/tasks").param("q", "   "), mgrToken)` — MockMvc's `.param()` builder form, not a `?q=%20%20%20` URI-template string, so there is no re-encoding.

I did not judge this by reading. I ran a fourth isolated copy with a probe printing the received value at the top of `normalizeQuery`. The three requests in the method deliver, in order:

```
Q_PROBE=[null] isNull=true  len=-1     <- missing q
Q_PROBE=[]     isNull=false len=0      <- ?q=
Q_PROBE=[   ]  isNull=false len=3      <- .param("q", "   ")
```

Three literal spaces, length 3, arriving intact at the service. The test is not silently asserting on a non-blank literal.

A second, independent argument reaches the same conclusion: had the value been re-encoded to a literal `%20%20%20`, `isBlank()` would be false, the value would pass through to the `LIKE` pattern, and no seeded title (`"Fix login bug"`, `"Update docs"`) contains `20` — so the unmutated baseline would have returned 0 and failed. The baseline is green *and* the mutant returns 0. Only a genuinely blank value produces that pair.

## 4. No regression in the cycle-1 findings

I re-ran both cycle-1 mutants against the cycle-2 tree; both still discriminate identically.

| Mutation | Cycle-2 suite result | Same as cycle 1? |
|---|---|---|
| **B** — drop both `lower()` from the `q` predicate | 2 failures: `qMatchesTitleSubstringRegardlessOfCase:539`, `qComposesWithExistingFilters:602` | Yes |
| **C** — remove the `q` predicate entirely | 3 failures: `qMatchesTitleSubstringRegardlessOfCase:539`, `nonMatchingQReturnsNoRows:553`, `qComposesWithExistingFilters:602` | Yes |
| **A** — bypass `normalizeQuery` | 1 failure: `missingAndBlankQLeaveTheListUnfiltered:573` | **No — this is the fix** (was green) |

All four required durable checks now hold as discriminating tests:

- q matches a title substring regardless of case — **covered and discriminating** (mutants B, C).
- A non-matching q returns no rows — **covered and discriminating** (mutant C).
- A missing q and a blank q both leave the list unfiltered — **now covered and discriminating** (mutant A).
- q composes with the existing filters — **covered and discriminating** (mutants B, C).

Nothing was weakened or removed. The diff is purely additive: lines 565–567 (missing `q` via `getAs("/api/tasks")`) and 568–570 (empty-string `q` via `getAs("/api/tasks?q=")`) are byte-identical to `76db354`. No other test in the file or the suite changed.

## 5. The added static import is inert

`import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;` in `TaskIntegrationTest`.

- **No shadowing of the helpers.** `getAs` and `authed` are inherited *instance* methods on `IntegrationTestBase` with different names; a single-static-import of `get` cannot collide with either. `getAs` itself is defined in the base class and resolves against that file's own static import — static imports are file-scoped in Java and do not leak across the class hierarchy in either direction, so the subclass import cannot alter what `getAs` builds for the other 27 tests.
- **No accidental capture of existing calls.** Exactly one bare `get(` call exists in the file — line 571, the new one. The other 11 `.get(` occurrences are all qualified `JsonNode.get("id")`-style instance calls, unaffected by a static import.
- **Consistent with the codebase.** `IntegrationTestBase` already carries the same import; the only two files that reference `MockMvcRequestBuilders.get` are these two.

## 6. Acceptance criteria (judged, whole ticket `04f234d..93b318a`)

- **Search applies to titles only, no other field matched — PASS.** The predicate references `t.title` alone; `Task` also carries `description`, so the criterion is non-vacuous and is satisfied by construction of the JPQL. Unchanged from cycle 1.
- **No new endpoint or response shape — PASS.** Verified against the diff: `TaskController.java` and `TaskResponse.java` are untouched across the whole range (`git diff --stat 04f234d..93b318a` on those paths is empty). `q` binds through the existing `TaskFilter` record (+1 component) already used by `GET /api/tasks`; the response stays the plain list.

Product-code footprint for the ticket is three files: `TaskFilter.java` (+1), `TaskRepository.java` (+3/-1), `TaskService.java` (+20/-1). The other entries in the range diffstat are the BAH-T10 run artifacts carried in by `9f0723b`, not part of this change.

## 7. Carry-forward from cycle 1, still standing

- **One-time verification — predicate is inside the bounded query.** Confirmed again by mutant C: removing the JPQL clause changes returned rows, so the filtering happens in the query, not after it. No post-query filtering in `TaskService.listTasks`.
- **`normalizeQuery` is in scope, not creep.** It implements the ticket's stated blank-`q` requirement for the one input the JPQL alone gets wrong, and it is now the only production code in this ticket guarded by a test that fails when it is removed.
- **Non-blocking observations, unchanged:** `%` and `_` in `q` pass through as SQL `LIKE` wildcards (ticket is silent on escaping — worth a follow-up ticket if the search ever goes user-facing); and `q`/`sort` are adjacent same-typed `String` components in `TaskFilter`, so a future transposition there would compile silently. Neither blocks this ticket.

## 8. Summary

The single cycle-1 gap is closed by the smallest correct change: one assertion, written in the form that actually transmits whitespace, verified by my own mutation to flip the suite from green to a one-failure red, and verified by direct probe to deliver a three-space value rather than a re-encoded literal. Both cycle-1 mutants still bite unchanged, the existing missing-`q` and empty-string assertions survive byte-identical, the static import touches nothing else, and both acceptance criteria hold. `mvn test` 73/73 green and `mvn checkstyle:check` clean, both re-run by me.

Files: `src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java` (lines 557–574, import at line 7), `src/main/java/com/baeldung/jiralite/task/TaskService.java` (`normalizeQuery`, lines 119–138), `src/main/java/com/baeldung/jiralite/task/TaskRepository.java` (line 21).

## Verdict: PASS
