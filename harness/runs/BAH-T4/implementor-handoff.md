# BAH-T4 Implementor Handoff — Cycle 1

Commit `c954e31` on `module1-lesson5`.


## What was done

Added `jiralite.tasks.default-sort` (default `id`) bound through the typed
`JiraLiteProperties` surface, and an optional `sort` request parameter on
`GET /api/tasks` that overrides the configured default when supplied.

- `src/main/java/com/baeldung/jiralite/task/TaskSort.java` (new): enum of sortable
  fields (`ID`, `TITLE`, `STATUS`, `PRIORITY`, `DUE_DATE`) with a case-insensitive
  `from(String)` parser returning `Optional`.
- `src/main/java/com/baeldung/jiralite/config/JiraLiteProperties.java`: `Tasks`
  record gains `defaultSort`.
- `src/main/resources/application.yml`: `jiralite.tasks.default-sort: id`.
- `src/main/java/com/baeldung/jiralite/task/TaskController.java`: `list` now takes
  `filter` plus an optional `sort` String, passed through to the service
  (controller does no parsing/validation, per the layering convention).
- `src/main/java/com/baeldung/jiralite/task/TaskService.java`: resolves the sort —
  blank/absent falls back to the configured default; an unresolvable value throws
  `ValidationException` (400), consistent with the "domain-rule violation beyond
  bean validation" convention in `DEV-GUIDELINES.md` §6.1.
- `src/main/java/com/baeldung/jiralite/task/TaskPersistence.java` /
  `TaskRepository.java`: the fixed `order by t.id` was dropped from the `@Query`
  and replaced with a `Sort` parameter (Spring Data appends it to the existing
  filter query in place); the filter predicates and the `List<Task>` return type
  are untouched.
- `src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java`: new tests —
  default order by id, `sort=title` overriding the default, and an unknown sort
  value returning 400.


## What was verified

Ran the ticket's mechanical checks: `mvn test` — 48/48 passing
(TaskIntegrationTest went from 11 to 15 tests, all green), and
`mvn checkstyle:check` — clean, no violations, no suppressions added.


## What's uncertain

The ticket didn't enumerate which fields should be sortable, so I picked a small
set of direct (non-association) scalar `Task` fields — `id`, `title`, `status`,
`priority`, `dueDate` — to stay inside "the single bounded list query" boundary
without introducing joins. If the intended surface was narrower (e.g., just
`id`/`title`) or wider, that's a judgment call worth confirming. I also kept
`sort` as a separate request parameter rather than folding it into `TaskFilter`,
since the ticket explicitly says "the existing filters are unchanged" —
`TaskFilter` itself was not touched.
