---
description: Drain every ready plan ticket serially with containment and a three-failure breaker.
model: opus
disable-model-invocation: true
---

Run the plan coordinator below. Require $ARGUMENTS to be empty.

## 1. Establish the plan run

Read harness/plan.md and require every ledger ID to appear exactly once. Select
only rows whose status is exactly `to do`, in document order. Never select
`human`, `done`, `failed`, or `in progress` rows.

Run `jbang harness/gates/preflight.java <expected-branch>`, passing the branch on
the `Branch:` line of `harness/plan.md`, before creating an artifact. Stop if it
fails. Mint a plan run id `PLAN-<yyyymmdd-hhmmss>` and
create `harness/runs/<plan-run-id>/` with `plan-log.md` and `heartbeat`. Record
the selected sequence, the starting branch and commit, a consecutive-failure
count of 0, and a closed breaker. Commit this initial plan record by itself so
the first delegated ticket sees a clean tree.

Write the plan log and heartbeat incrementally. The plan log must retain each
ticket's exact dispatch checkpoint as a full SHA in its closure record,
returned ticket run folder, outcome, Learner artifact, containment evidence
when applicable, counter transition, and the final ledger. Do not assign a
color or aggregate success label to the plan run.

## 2. Dispatch one ticket at a clean boundary

For each ID in the selected sequence:

1. Read that ledger row again. If it is no longer `to do`, record the skip and
   continue without changing its status.
2. Require the expected branch and a clean tree. Update the plan log and
   heartbeat with this ticket's pre-dispatch record, then commit that record.
   Only after the commit succeeds, run `git log -1 --format=%H` and retain the
   resulting full SHA as this ticket's exact dispatch checkpoint.
3. Dispatch `Agent(orchestrator)` with exactly `<ticket-id>` as its supplied
   instruction and wait for it to return. Require the agent to invoke
   `/run-ticket <ticket-id>` and return that command's exact machine-readable
   block with no other result. Do not duplicate the Orchestrator loop inside
   this skill. After every agent return, `/run-plan` must resume in its own
   coordinator context, including when this is the only or final selected
   ticket. Treat the returned block as intermediate; an `Agent(orchestrator)`
   return never completes `/run-plan`.
4. Require the agent's returned block to identify the exact timestamped ticket
   run folder, outcome, ledger status, terminal commit, and tree state. Read the
   ledger and repository state directly to verify that return. Require the
   returned folder to be the exact literal direct child
   `harness/runs/<ticket-id>-<yyyymmdd-hhmm>` for that ticket.
5. In the resumed `/run-plan` context, complete the applicable success or
   containment closure, including the Learner pass and counter transition,
   before opening the next ticket or finishing Section 5.

Never dispatch two tickets concurrently. Never open the next ticket while the
tree is dirty.

## 3. Close a successful ticket boundary

A success requires all of these facts: `Agent(orchestrator)` returned a
`/run-ticket` block whose outcome is `done`, the row is `done`, the exact run
folder exists, the branch is unchanged, and the tree is clean.

Dispatch the Learner in a fresh context with the ticket ID and that exact run
folder. Require it to return the exact proposal path. Append the exact dispatch
checkpoint full SHA, outcome, ticket folder, proposal path, and a counter
transition to 0 to the plan log. Reset the consecutive-failure count to 0,
update the heartbeat, then commit only the Learner artifact and plan-level
artifacts. Require a clean tree before the next ticket.

## 4. Contain a failed ticket boundary

Any returned outcome other than the verified success above is a ticket failure.
Contain it only when the branch is unchanged, the exact dispatch checkpoint is
still an ancestor of the current commit, and an exact ticket run folder was
returned. Otherwise containment is not trustworthy: record the reason if it is
safe to do so, open the breaker as `containment failure`, and stop without
dispatching another ticket.

For a containable failure:

1. Form the stash name
   `run-plan-<plan-run-id>-<ticket-id>-failed-attempt`.
2. Move the branch pointer with
   `git reset --soft <exact-dispatch-checkpoint>`, preserving the complete
   committed and uncommitted delta in the index and worktree. Then run
   `git stash push --include-untracked -m <stash-name>`.
3. Require a new `stash@{0}` with that exact name, HEAD equal to the recorded
   exact dispatch checkpoint, and a clean tree. Do not pop or drop this stash.
4. Restore only the returned ticket run folder with exactly
   `git restore --source=refs/stash -- harness/runs/<exact-folder>`, where
   `<exact-folder>` is the validated literal child name. Do not restore product
   files or the ticket's failed ledger edit.
5. Change that ticket's ledger row to `human`. Record the stash reference and
   name, the exact dispatch checkpoint full SHA as the restored commit,
   clean-tree proof, returned run folder, and outcome in the plan log.
6. Dispatch the Learner in a fresh context with the ticket ID and restored exact
   run folder. Require its exact proposal path.
7. Increment the consecutive-failure count. Record the proposal and counter,
   update the heartbeat, and commit only the restored ticket artifacts,
   `harness/plan.md`, and plan-level artifacts. Require a clean tree.

If the soft reset, stash creation, clean restoration, selective artifact
restore, Learner pass, or contained-boundary commit fails, containment failed.
Stop immediately and do not count it as one of the three ticket failures.

When the consecutive-failure count reaches 3, record the breaker as open and
stop before dispatching another ticket. A later success resets the count, so
only consecutive contained failures open this breaker.

## 5. Finish and return

After the selected sequence finishes or the breaker opens, record the final
ledger, counter, breaker state, ending branch and commit, and exact ticket and
Learner artifact references. Commit the final plan record and require a clean
tree. Return a compact per-ticket summary plus the plan folder and breaker
state. Do not push.

A new `/run-plan` invocation starts with a fresh counter and selects the ledger
again. It skips `done` and `human` rows and can resume any remaining `to do`
work. An external stop such as timeout, machine sleep, OOM, API outage, or
process termination can interrupt before containment; this skill does not
claim automatic repair of that outside-stop state.
