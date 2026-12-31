# Run Artifacts

Every `/run-ticket` run leaves its record here, in a per-run folder named for the
ticket it ran and the clock at run start:

    harness/runs/<ticket-id>-<yyyymmdd-hhmm>/

The timestamp is what keeps a re-run of an already-shipped ticket from landing on
top of the earlier run's record. The five folders named for a bare ticket id
(`BAH-T4` … `BAH-T8`) predate this convention and are not renamed: they are the
shipped record of earlier checkpoints.

Every `/run-plan` invocation also creates one plan-level folder:

    harness/runs/PLAN-<yyyymmdd-hhmmss>/

Its plan log records the selected sequence, each exact ticket folder and
outcome, the Learner artifact, containment and breaker transitions, and the
final ledger. Its heartbeat is the liveness signal for the coordinator itself.
Ticket implementation evidence remains in the normal per-ticket folders rather
than being copied into the plan folder.

The folder is kept thin: just enough to reconstruct the run without scrolling the
conversation. The Orchestrator creates it at **run start** — specifically, once
preflight has exited 0, because preflight refuses to run on a dirty tree and
would otherwise fail on the very artifact meant to record it. Everything in the
folder is written as the run goes and committed at closeout; this README only
documents the convention.

## What a run folder holds

- **The run log** — the Orchestrator's own narrative of the run: which ticket it
  took, what it dispatched, the verdicts it got back, any escalation, and how it
  closed out. Written as the run goes, on disk, not assembled at the end.
- **The heartbeat** — a single-line file the Orchestrator overwrites at each step
  of its loop, carrying a timestamp and the step just completed. It is the
  liveness signal: reading it costs one command and the decision is whether that
  timestamp is old. Nothing in the harness acts on a stale heartbeat — the
  threshold is a rule the operator reads.
- **The handoff notes** — each role's fixed-heading handoff (the Implementor's
  what-was-done / what-was-verified / what's-uncertain note, and the Evaluator's
  reasons on a revise).
- **The verdict** — the Evaluator's final pass or revise.
- **The lessons file** — what the Learner noticed about the run, written after
  closeout by a role that is not part of the run: `lesson-<ticket-id>.md`. The
  caller gives the Learner this exact timestamped folder, so a rerun cannot be
  confused with an older ticket folder.

For `/run-plan`, the Learner runs after every ticket reaches a truthful closeout
boundary. The coordinator commits the proposal with its plan trace before the
next ticket starts. A contained failed attempt keeps its product delta in a
named stash for human reference while restoring only its ticket artifacts for
the Learner and morning review.

## The metrics footer

Every run log ends in one line:

    Metrics: wall time <hh:mm:ss> · estimated tokens <count> · cycles <n> · escalations <n>

This is "count your interruptions" made literal. Cycles and escalations are
counted straight from the log, and wall time is the Orchestrator's own reading of
the clock. The token figure is an estimate, and is labelled as one: the run's real
per-model usage breakdown is written to the launcher's output when the process
exits, after the Orchestrator's last write and outside its session, so nothing
inside the run can read it. That breakdown is the figure to trust when you have
it — the top-level total undercounts once subagents are involved — but it is the
launcher's to record, and the launcher writes nothing today. The footer's value
isn't any single number; it's the trend across runs. For `/run-plan`, the exit
envelope covers the whole plan session. The harness keeps it separate from
labelled per-ticket estimates because it cannot truthfully attribute that
whole-session usage to exact tickets.

**The requirement itself now lives in `harness/roles/orchestrator.md`.** It sat
only here for five runs and one run log shipped without a footer; a rule that
leaks moves up a rung, into the contract of the role that has to satisfy it. This
section stays as the format's documentation.

## Launching a run without a terminal to watch

The entry point does not change. The same `/run-ticket <ticket-id>` a person
types goes into the prompt string of a non-interactive run:

```bash
CLAUDE_CODE_PRINT_BG_WAIT_CEILING_MS=0 \
timeout 2700 claude -p "/run-ticket <ticket-id>" \
  --effort high \
  --output-format stream-json --verbose \
  < /dev/null > ~/bah-runs/<ticket-id>.jsonl 2> ~/bah-runs/<ticket-id>.err
```

Capture stderr, not just stdout. The one line that says a committed permission
list was discarded goes there and nowhere else; on a genuinely detached run an
uncaptured stderr goes nowhere at all.

`CLAUDE_CODE_PRINT_BG_WAIT_CEILING_MS=0` is there for the background agents.
`claude -p` stops them 10 minutes after Claude's latest turn unless told
otherwise, and `0` removes that limit. The wall clock below still ends a run
that hangs.

Nothing executable is committed here. This block is the launcher, and it is the
first thing in this harness that is rewritten per machine rather than copied.

The overnight entry point uses the same launcher shape with `/run-plan` in the
prompt and a timeout sized for the full serial queue. Its stdout and stderr name
the plan run and remain outside the repository. The morning review starts from
the final ledger and per-ticket outcomes; it does not assign a color or summary
status to the plan as a whole.

**No permission flag appears on the command line.** The unattended posture is
`permissions.defaultMode` in `.claude/settings.json`, so an unattended run is
governed by exactly the policy an attended one gets.

**The event stream is redirected outside the repository, and that is not
cosmetic.** `harness/gates/preflight.java` calls `git status --porcelain`, which
counts untracked files, so a JSONL written anywhere inside the working tree makes
the tree dirty and preflight refuses the run on its own launcher's output. Create
the destination directory once before the first run.

**`--bare` is not used.** It skips auto-discovery of skills, subagents, memory
and `CLAUDE.md` — and this harness *is* discovered configuration. Skip discovery
and the entry-point command does not resolve and the role agents are not loaded.

### The wall clock is the one OS-specific piece

There is no run-timeout flag on the CLI, so the bound is an OS-level wrapper
around the launch. On macOS and Linux, GNU coreutils `timeout` signals at the
deadline and exits 124. On Windows the built-in `timeout` is a sleep rather than
a run-limiter and fails outright on redirected stdin, so the wrapper has to hold
the process handle and kill the tree itself:

```powershell
$env:CLAUDE_CODE_PRINT_BG_WAIT_CEILING_MS = '0'
$run = Start-Process claude -PassThru -NoNewWindow `
  -RedirectStandardOutput "$HOME\bah-runs\<ticket-id>.jsonl" `
  -RedirectStandardError  "$HOME\bah-runs\<ticket-id>.err" `
  -ArgumentList '-p','"/run-ticket <ticket-id>"','--effort','high',
                '--output-format','stream-json','--verbose'
if (-not $run.WaitForExit(2700000)) { taskkill /T /F /PID $run.Id }
```

`taskkill /T /F` rather than `$run.Kill($true)`: the tree-killing `Kill(bool)`
overload arrived with .NET Core 3.0 and does not exist on Windows PowerShell 5.1,
which is what a stock Windows box still runs — it would throw at the deadline,
which is the one moment the wrapper exists to work.

The timeout bounds the worst case; it does no work in the good one. Together with
the per-role model and thinking pins it is the whole budget — there is no spend
cap configured here.
