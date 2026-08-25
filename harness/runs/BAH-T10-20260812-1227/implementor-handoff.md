# BAH-T10 Implementor Handoff

## What was done

Added `dueBefore` and `dueAfter` strict-range filters to `GET /api/tasks`:

- `src/main/java/com/baeldung/jiralite/task/TaskFilter.java`: added `dueBefore` and `dueAfter` `LocalDate` fields to the filter record.
- `src/main/java/com/baeldung/jiralite/task/TaskRepository.java`: added two predicates to the existing `findTasks` JPQL query — `t.dueDate < :dueBefore` and `t.dueDate > :dueAfter` — both inside the same bounded query (no post-fetch filtering). Because JPQL/SQL comparisons against a null `dueDate` evaluate to unknown, a task with no due date is automatically excluded whenever either bound is supplied, and still returned when neither is.
- `src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java`: added tests covering dueBefore alone, dueAfter alone, both combined as a range, boundary-date exclusion, and the no-due-date task behavior with/without bounds.

No changes to `TaskController`, `TaskService`, or the response shape — filter binding continues to flow automatically via the existing `TaskFilter` record binding on the `list` endpoint.

Commit: `04f234d` on `module3-lesson2` ("BAH-T10: Due-date range filter"), containing only `src/**` paths.

## What was verified

- `mvn test` — BUILD SUCCESS, 69 tests run, 0 failures/errors (includes the 5 new tests added for this ticket, all passing).
- `mvn checkstyle:check` — BUILD SUCCESS, clean.
- Manually inspected the generated JPQL to confirm both new predicates live in the single `findTasks` query alongside the existing filters, not in post-query filtering.

## What's uncertain

Nothing. The change stayed within the stated boundary: only the bounded list query and its filter record were touched; visibility, sort, the other filters, and the plain-list response shape are unchanged. `harness/plan.md` shows as modified and there's an untracked `harness/runs/BAH-T10-20260812-1227/` directory in the working tree — I did not touch either and excluded them from the commit, per instructions that harness/ is the Orchestrator's area.
