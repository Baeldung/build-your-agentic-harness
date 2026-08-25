# Run Artifacts

Every `/run-ticket` run leaves its record here, in a per-run folder named for the
ticket it ran:

    harness/runs/<ticket-id>/

The folder is kept thin: just enough to reconstruct the run without scrolling the
conversation. The Orchestrator creates it as part of closeout; this README only
documents the convention.

## What a run folder holds

- **The run log** — the Orchestrator's own narrative of the run: which ticket it
  took, what it dispatched, the verdicts it got back, any escalation, and how it
  closed out. Written as the run goes, in order.
- **The handoff notes** — each role's fixed-heading handoff (the Implementor's
  what-was-done / what-was-verified / what's-uncertain note, and the Evaluator's
  reasons on a revise).
- **The verdict** — the Evaluator's final pass or revise.
- **The lessons file** — what the Learner noticed about the run, written after
  closeout by a role that is not part of the run: `lesson-<ticket-id>.md`.

## The metrics footer

Every run log ends in one line:

    Metrics: wall time <hh:mm:ss> · estimated tokens <count> · cycles <n> · escalations <n>

This is "count your interruptions" made literal. Wall time, cycles, and
escalations are counted straight from the log. Estimated tokens is a coarse,
consistently-derived figure — taken from a headless run's cost data where we have
it, and an order-of-magnitude proxy where we don't — and it says *estimated*
because it is. The footer's value isn't any single number; it's the trend across
runs.

To total that estimate across every run folder here without opening each log by
hand, run `jbang harness/tools/token-total.java` from the repo root; it reads
these logs and prints, and stores nothing.
