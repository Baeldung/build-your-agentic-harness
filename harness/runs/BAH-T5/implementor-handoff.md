# BAH-T5 Implementor Handoff — Cycle 1

Commit `151f9f0` on `module2-lesson1`.


## What was done

Added `jiralite.tasks.title-max-length` (default `255`) as a service-enforced rule
on task create and update, per `harness/tickets/bah-t5.md`.

- `src/main/java/com/baeldung/jiralite/config/JiraLiteProperties.java` — added
  `titleMaxLength` to the `Tasks` record (typed config surface).
- `src/main/resources/application.yml` — added `title-max-length: 255` under
  `jiralite.tasks`.
- `src/main/java/com/baeldung/jiralite/task/TaskService.java` — reads
  `titleMaxLength` from `JiraLiteProperties` in the constructor, and added a private
  `validateTitleLength` check called from both `createTask` and `updateTask`,
  throwing `ValidationException` (→ 400) when the title exceeds the limit.
- `src/test/java/com/baeldung/jiralite/task/TaskIntegrationTest.java` — added three
  tests: title at the 255-char default limit is accepted (create), title over the
  limit is rejected with 400 on create, and title over the limit is rejected with
  400 on update.

No changes to any other field, request/response shape, or existing behavior — the
255 default preserves prior behavior since there was no limit enforced before.

Commit: `151f9f07b83394527ac8ebecd53883f6c0dd32e4` on branch `module2-lesson1`.
Only `src/main/` and `src/test/` files were staged and committed; nothing under
`harness/` was touched.


## What was verified

- `mvn -o test`: BUILD SUCCESS, 51 tests run, 0 failures/errors
  (`TaskIntegrationTest` went from 15 to 18 tests, all green).
- `mvn -o checkstyle:check`: BUILD SUCCESS, no violations, no suppressions added.
- One-time check (ticket-specified, not committed as a durable test): grepped
  `src/main` for `@Size` and the literal `255` — confirmed no `@Size(max=...)` on
  the task title anywhere, and the only `255` in the source tree is the config
  value in `application.yml`; the limit flows from there through
  `JiraLiteProperties.Tasks.titleMaxLength()` into `TaskService`.


## What's uncertain

- The ticket's two named durable tests ("accepted at limit" / "rejected over
  limit") don't specify create vs. update. I added the negative case for both
  create and update since the ticket's Intent explicitly says the rule applies to
  "task create and update," but only added the positive (at-limit-accepted) case
  for create, mirroring the existing test style in this file. If the Evaluator
  wants an explicit positive-at-limit test for update too, that's a one-line
  addition I deliberately left out to stay tight to what was asked.
- I did not add a plain unit test for `TaskService` in isolation (no
  `TaskServiceTest` exists yet in this codebase for any service) — validation is
  covered end-to-end via `TaskIntegrationTest` instead, consistent with how the
  existing config-bound behaviors (`defaultPriority`, `defaultSort`) are tested in
  this file.
