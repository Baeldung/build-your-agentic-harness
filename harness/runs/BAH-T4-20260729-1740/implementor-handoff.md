# Implementor Handoff — BAH-T4 (cycle 1)

Deliverable commit: `dad5f0c` on `module3-lesson1`, touching only `src/main/` and
`src/test/` paths. `harness/plan.md` was left untouched.

## What was done

Added `jiralite.tasks.default-sort` (default `id`) to the typed configuration surface and honored an optional `sort` query parameter on `GET /api/tasks`.

- `src/main/java/com/baeldung/jiralite/task/TaskSortField.java` (new): enum of the sortable fields (`ID`, `TITLE`, `STATUS`, `PRIORITY`, `DUE_DATE`), each mapped to its Task entity property name, with a `fromQueryValue(String)` lookup for the request parameter.
- `src/main/java/com/baeldung/jiralite/config/JiraLiteProperties.java`: added `TaskSortField defaultSort` to the `Tasks` record.
- `src/main/java/com/baeldung/jiralite/task/TaskFilter.java`: added a `sort` (raw `String`) query-param component, bound the same way as the existing filter fields.
- `src/main/java/com/baeldung/jiralite/task/TaskService.java`: added `defaultTaskSort` field wired from config; `listTasks` resolves the effective `TaskSortField` (configured default when no param, or the requested value) and throws `ValidationException` (→ 400, reusing the existing validation path) for anything not in `TaskSortField`.
- `src/main/java/com/baeldung/jiralite/task/TaskRepository.java` / `TaskPersistence.java`: repository query now takes a `Sort` parameter instead of a hardcoded `order by t.id`; `TaskPersistence.findAndMapTasks` threads it through. Existing filter predicates and the `List<TaskResponse>` return shape are untouched.
- `src/main/resources/application.yml`: added `jiralite.tasks.default-sort: id`.
- Tests: extended `src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java` with three cases (default id-order with no param, `sort=title` overriding the default, `sort=bogus` rejected with 400), and added `src/test/java/com/baeldung/jiralite/task/TaskDefaultSortConfiguredIntegrationTest.java` (`@SpringBootTest(properties = "jiralite.tasks.default-sort=title")`) proving the default genuinely comes from the typed config, not a hardcoded value.

## What was verified

- `mvn test`: all 63 tests pass, including the new sort tests and the pre-existing `ArchitectureTest` (layering unaffected).
- `mvn checkstyle:check`: clean, no violations.
- Confirmed via the surefire report that `TaskIntegrationTest` (20 tests) and `TaskDefaultSortConfiguredIntegrationTest` (1 test) both passed, covering: default sort with no parameter, an explicit valid sort overriding it, an unknown sort value rejected, and the default binding from `jiralite.tasks.default-sort` rather than a literal.

## What's uncertain

- The ticket doesn't enumerate which fields must be sortable; I picked `id, title, status, priority, dueDate` as the reasonable bounded set matching Task's plain columns (no association traversal). If a different/narrower set was intended, that's a one-line change to `TaskSortField`.
- I chose to validate the `sort` parameter explicitly in the service (throwing `ValidationException`) rather than relying on Spring's default enum-conversion-failure handling, to keep the error shape consistent with the rest of the API (`{"message": ...}`) per the project's error-handling convention — this is a small design decision beyond the literal ticket text but stays within its "rejected rather than silently ignored" requirement.
- I noticed an untracked `harness/runs/BAH-T4-20260729-1740/` directory appear in git status during this run; I did not touch or stage it, consistent with the scope constraint.
