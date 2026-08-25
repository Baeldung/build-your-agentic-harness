# BAH-T12 Implementor Handoff — cycle 2 (revise)

## What was done

Extended `missingAndBlankQLeaveTheListUnfiltered` in `src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java` with a third assertion for whitespace-only `q`: `mvc.perform(authed(get("/api/tasks").param("q", "   "), mgrToken))`, expecting the full 2-row list. Used MockMvc's `.param()` form as the verdict directed, not a URI-template string, so the whitespace isn't re-encoded into a non-blank literal. Added the needed static import `org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get` to the same file (it wasn't previously imported there — `getAs`/`authed` live in the base class and didn't expose the builder for chaining `.param`). No production code was touched; the fix is test-only, per the ticket's narrow revise scope. Commit `93b318a` on `module3-lesson2`, touching only `src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java`.

## What was verified

Discrimination check: temporarily changed `TaskService.listTasks` to bypass `normalizeQuery` (`TaskFilter effectiveFilter = filter;`) and ran `mvn -Dtest=TaskIntegrationTest#missingAndBlankQLeaveTheListUnfiltered test` — it failed as expected (`JSON path "$.length()" expected:<2> but was:<0>` at the new assertion's line). Restored the production line and confirmed the test now discriminates correctly.

Full suite: `mvn test` — BUILD SUCCESS, 73/73, 0 failures/errors (same total as before, since this was an added assertion inside an existing `@Test`, not a new method — `TaskIntegrationTest` stays at 28 methods). `mvn checkstyle:check` — BUILD SUCCESS, 0 violations. Git status confirmed only the test file was staged/committed; `harness/plan.md` and `harness/runs/BAH-T12-20260812-1236/` were left untouched and unstaged.

## What's uncertain

Nothing about the fix itself — the mutation test directly confirms the new assertion catches the exact gap the Evaluator identified. One minor judgment call: I added the case as a third assertion inside the existing `missingAndBlankQLeaveTheListUnfiltered` method (sibling assertion) rather than a new sibling `@Test` method, since the verdict offered either option and the existing method already groups "leaves list unfiltered" scenarios together. This does not change the test count (73 total, 28 in `TaskIntegrationTest`), which I verified directly rather than assuming.
