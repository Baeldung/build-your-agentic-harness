# Lesson — BAH-T8

The Learner reads one finished run and judges the system that produced it, not the
change. BAH-T8 passed on cycle 1 with clean preflight and gates, so nothing in the
loop broke. But one thing in the ticket made both downstream roles stop and reason
at length about the same question, and that is worth a proposal.

## Proposal 1 — The ticket splits its central behavioral property across the wrong subsections

**What in the run prompted it.** The ticket's most subtle requirement is the
"effective priority" rule: a task whose priority comes from the configured default
(not an explicit request field) must still be checked. In the ticket this property
appears in two of the three subsections — as an acceptance criterion the Evaluator
judges ("A task created with no explicit priority under a CRITICAL configured
default is still checked") and as a one-time verification item ("the check reads
the effective priority rather than the request field") — but it is absent from the
durable automated tests list, whose five bullets only ever exercise an *explicit*
CRITICAL priority.

That gap cost both roles real effort. The Implementor spent its entire "What's
uncertain" block deciding whether to add a `default-priority=CRITICAL` + flag-on
test and ultimately declined, calling it "verification of an already-covered code
path." The Evaluator then spent its whole "Test-quality judgment" section
establishing that the one test named for this property
(`criticalTaskWithoutExplicitPriorityUsesConfiguredDefaultAndIsChecked`) does *not*
actually prove it — because the test config's default is MEDIUM, "it would pass
even if create read the raw request field" — so the property ships "proven only by
code inspection." The single most important subtlety in the ticket is the one
property with no durable test, and that is a direct consequence of where the ticket
filed it.

**The concrete edit.** In the BAH-T8 section of `harness/plan.md`, move the
behavioral half of the one-time-verification bullet into the durable automated
tests list. Add a durable-test bullet: "With the flag on and the configured default
priority set to CRITICAL, creating a task with no explicit priority and no due date
is rejected with a 400 (the check reads the effective priority, not the request
field)." Reduce the one-time-verification bullet to its structural half only: "The
flag binds from the typed configuration surface under jiralite.tasks." A property
that is genuinely behavioral, and that the acceptance criteria already commit the
Evaluator to judging, should carry a required durable test rather than be filed as
inspect-once-and-discard.

**The document that owns it.** `harness/plan.md`, the BAH-T8 ticket section. (BAH-T8
is already `done`, so this stands as a ticket-authoring lesson for future tickets of
this shape as much as an edit to T8 itself.)

## Proposal 2 — The Evaluator contract does not say how its "behavioral change needs a test" rule interacts with a ticket's one-time-verification designation

**What in the run prompted it.** The Evaluator contract states, flatly, that "a
behavioral change that ships without an automated test proving the new behavior is
not done, however green the existing suite is." The effective-priority rule is a
behavioral property that shipped proven only by inspection — a direct instance of
what that sentence warns against — yet the ticket explicitly designated it
one-time verification. The Evaluator had to reconcile the two on its own, and did
so soundly (the ticket's explicit designation wins, so inspection suffices), but
the reconciliation is visible as work the contract left to the seat: a full
"On the handoff's flagged gap" section plus an appended "Optional (not required
for PASS)" upgrade recommendation. The contract gives no rule for the collision, so
a future Evaluator could land on the opposite reading and issue a revise on
identical facts.

**The concrete edit.** In `harness/roles/evaluator.md`, after the sentence about a
behavioral change without a test not being done, add a precedence clause: "When a
ticket explicitly assigns a behavioral property to one-time verification or
inspection, that designation governs and inspection satisfies that property — but
note the mismatch in the verdict so the ticket can be tightened to require a durable
test." This codifies the good judgment the Evaluator already exercised so it holds
across future seats rather than depending on the seat.

**The document that owns it.** `harness/roles/evaluator.md`.

## Note

Proposal 1 is the higher-leverage of the two: had the ticket filed the
effective-priority rule as a durable test, neither the Implementor's uncertainty nor
the Evaluator's reconciliation would have arisen. Proposal 2 is the durable,
contract-level backstop for the same class of collision on tickets not yet written.
The Implementor's Checkstyle `ClassFanOutComplexity` workaround (passing a `boolean`
rather than a `LocalDate` to stay at the fan-out ceiling of 20) is a code-design
choice, not a contract, ticket, or loop defect, and is out of the Learner's scope.
