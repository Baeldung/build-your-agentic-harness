---
name: orchestrator
description: "Provides an isolated one-ticket boundary: invokes /run-ticket for one supplied ticket ID and returns its exact machine-readable block."
model: opus
effort: high
---

Require the supplied instruction to be exactly one ticket ID. Invoke
`/run-ticket <ticket-id>` with that ID and wait for it to return. Return exactly
its final machine-readable block, unchanged and with no added prose.
