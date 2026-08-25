## What was done

Implemented BAH-T7 (Configurable closer roles):

- `src/main/java/com/baeldung/jiralite/config/JiraLiteProperties.java` — added `Set<Role> closeRoles` to the `Workflow` record, bound under `jiralite.workflow.close-roles`.
- `src/main/resources/application.yml` — added `jiralite.workflow.close-roles: MANAGER,ADMIN` (the default) alongside the existing `reopen-enabled`.
- `src/main/java/com/baeldung/jiralite/task/TaskWorkflow.java` — `validate(...)` now takes a `Set<Role> closeRoles` parameter; `validateClose` checks `closeRoles.contains(actorRole)` instead of the old `requireManagerOrAdmin` hardcoded check, throwing the same `ForbiddenException` (403) on rejection. `validateReopen` still calls the untouched `requireManagerOrAdmin` (hardcoded MANAGER/ADMIN), which the ticket said to leave alone.
- `src/main/java/com/baeldung/jiralite/task/TaskService.java` — added a `closeRoles` field bound from `properties.workflow().closeRoles()` in the constructor, passed into `TaskWorkflow.validate(...)`.
- Tests updated/added: `TaskWorkflowTest.java` (updated call signatures, added a unit test for a single-role configured set), `TaskIntegrationTest.java` (added `adminCanCloseTask` covering the ADMIN-at-default case), and a new `TaskCloseRolesIntegrationTest.java` (`@SpringBootTest(properties = "jiralite.workflow.close-roles=ADMIN")`) proving MANAGER is rejected (403) and ADMIN succeeds when the configured set is restricted to a single role.

Commit: `7b14b6e` — "BAH-T7: Configurable closer roles".

## What was verified

- `mvn test`: all 58 tests pass (11 suites), including the new/updated `TaskWorkflowTest`, `TaskIntegrationTest`, and `TaskCloseRolesIntegrationTest` cases, and the unchanged `ArchitectureTest`/`TaskReopenDisabledIntegrationTest`.
- `mvn checkstyle:check`: clean, no violations, no suppressions added.
- Durable-test checks from the ticket, confirmed by name: default lets MANAGER (`fullWorkflowSucceeds`) and ADMIN (`adminCanCloseTask`) close a DONE task; a role outside the default set gets 403 (`developerCannotClose`); with `close-roles=ADMIN`, only ADMIN may close and MANAGER is rejected (`TaskCloseRolesIntegrationTest`).
- One-time verification: read `TaskWorkflow.java` after the change — the close path (`validateClose`) contains no hardcoded `Role.MANAGER`/`Role.ADMIN`; only the untouched reopen path (`requireManagerOrAdmin`, used solely by `validateReopen`) still has that literal, which is intentional and in scope per the ticket's boundary.

## What's uncertain

The forbidden message text for a close rejection now reads `"Only " + closeRoles + " can perform transitioning to CLOSED"`, which renders the `Set<Role>` via its default `toString()` (e.g. `[MANAGER, ADMIN]`) rather than a hand-formatted list — no test asserts on the message body (only the 403 status), so this was a judgment call for a reasonable message, not a scope question. Everything else in the ticket's Intent and boundaries was implemented as stated; nothing else was left ambiguous or deferred.
