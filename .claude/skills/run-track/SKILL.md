---
description: Run an explicit track of plan tickets serially and attended.
argument-hint: <ticket-id>...
model: opus
disable-model-invocation: true
---

Parse the whitespace-separated ticket IDs from $ARGUMENTS and require at least
one. Read harness/plan.md before any dispatch. Reject duplicate IDs, an ID
without exactly one ledger row, or a row whose status is not to do.

Treat the supplied IDs as membership in the track, not as a second ordering
mechanism. Scan the plan in document order and resolve the selected rows into
that relative order. Confirm that every supplied ID appears exactly once in the
resolved sequence before continuing.

Run the resolved sequence attended and serially. For each ID, invoke the
existing /run-ticket entry point and wait for it to return. After it returns,
read harness/plan.md again and require that ID's row to be done before opening
the next ticket.

If a delegated run fails, stops, or leaves any non-done status, stop the track
immediately and report which ID did not close. Do not dispatch a later ID.
