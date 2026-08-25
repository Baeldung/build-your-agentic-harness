# BAH-T8 Evaluator Verdict — PASS (cycle 1)

Ship it. The change implements BAH-T8 as specified, both mechanical checks are green in a
fresh run, and the create+update wiring is backed by tests that would break if the flag were
ignored. The one coverage gap is confined to a property the ticket assigns to one-time
inspection, which the code satisfies.

## Mechanical checks (re-run from clean state)

- **`mvn test`: BUILD SUCCESS — Tests run: 64, Failures: 0, Errors: 0, Skipped: 0**, verified
  by summing all 12 surefire reports (1+2+5+2+6+4+2+20+1+5+11+5 = 64), including the 5 new
  `TaskRequireDueDateForCriticalIntegrationTest` tests. Matches the handoff.
- **`mvn checkstyle:check`: exit 0, clean.** `checkstyle.xml` untouched, no suppressions.

## Acceptance criteria judged

- **False default preserves create AND update behavior exactly.** `validateDueDateForCritical`
  short-circuits when `requireDueDateForCritical` is false, so the path is inert by default.
  No existing test changed; all 20 `TaskIntegrationTest` cases pass under the default config.
- **No-explicit-priority under a CRITICAL default is still checked (effective, not request
  field).** `createTask` resolves `priority = request.priority() != null ? request.priority()
  : defaultTaskPriority` and passes that effective value into the check. The check reads the
  resolved priority, not `request.priority()`.
- **Rejection reuses existing validation path (400), no new error shape.** Throws the existing
  `ValidationException`, which `GlobalExceptionHandler` maps to `BAD_REQUEST` with the standard
  `ErrorResponse`. No new exception type or handler.
- **Rule holds on both create and update; create effective priority may come from default.**
  Create uses the effective priority; update uses `request.priority()`, which is `@NotNull` on
  `UpdateTaskRequest` and is therefore the effective priority.
- **Scope contained.** Diff adds exactly one flag to the `Tasks` record, one `application.yml`
  key, one boolean field and one guard helper in `TaskService`. No per-priority rules, no other
  field, no response-shape change.

## One-time verification

- **Flag binds from the typed surface under jiralite.tasks.** Added to `JiraLiteProperties.Tasks`,
  bound via `properties.tasks().requireDueDateForCritical()`, keyed `require-due-date-for-critical`
  under `jiralite.tasks` in application.yml.
- **Check reads effective priority, not the request field.** Confirmed by inspection (create
  resolves the default before the check; the update request field is itself the effective
  priority).

## Test-quality judgment

Genuine wiring coverage exists. `criticalTaskWithNoDueDateIsRejectedOnCreate` (expects 400) and
`criticalTaskWithNoDueDateIsRejectedOnUpdate` (expects 400) would both **fail** if the flag were
ignored — a CRITICAL task with no due date would return 201/200 instead. Both create and update
config-to-behavior paths are truly exercised.

The weak test is `criticalTaskWithoutExplicitPriorityUsesConfiguredDefaultAndIsChecked`: because
the test config's `default-priority` is MEDIUM, it only asserts a non-CRITICAL default yields
201/MEDIUM. It would pass even if create read the raw request field — so despite its name it does
not prove the effective-priority requirement. That property is proven only by code inspection.

## On the handoff's flagged gap (non-blocking)

The absence of a dedicated `default-priority=CRITICAL` + flag-on rejection test is a real but
non-blocking gap: the ticket's five required durable tests are all present and passing, and the
effective-priority property is explicitly a **one-time verification** item, satisfiable by
inspection — which the code plainly satisfies. It does not warrant a revise.

Optional (not required for PASS): a `@SpringBootTest` with both `jiralite.tasks.default-priority=CRITICAL`
and the flag on, asserting a no-due-date/no-explicit-priority create is rejected, would convert
the effective-priority guarantee from inspection-only into durable coverage.

## Verdict: PASS
