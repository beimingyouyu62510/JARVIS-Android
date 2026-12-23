# Safe task recovery

## Scope

This document defines the platform-independent recovery policy. It does **not** claim that task snapshots are currently persisted or restored by the Android app. The policy is implemented and unit-tested; durable storage and application lifecycle integration remain separate work.

## Snapshot contract

A versioned `TaskRecoverySnapshot` contains only task identity, capability ID, lifecycle state, outcome, revision and timestamps (including optional dispatch-start time). It deliberately excludes capability arguments, conversation text, raw Root output, authorization challenges and grants.

Authorization grants and pending challenges are ephemeral. They must never be persisted or restored. Recovery never calls a capability adapter and never replays a Root command.

## Recovery rules

| Last persisted state | Recovered state | Reason |
|---|---|---|
| PROPOSED; VALIDATING with no prior dispatch evidence | CANCELLED | No dispatch is authorized to resume; require a new task |
| VALIDATING after a user handoff or with prior dispatch evidence | NEEDS_ATTENTION | A previous step may already have changed state; inspect before continuing |
| AWAITING_APPROVAL, AWAITING_USER | NEEDS_ATTENTION | User interaction is stale; inspect and revalidate |
| RUNNING, VERIFYING | NEEDS_ATTENTION | Side effects may have partially happened; never replay automatically |
| NEEDS_ATTENTION | NEEDS_ATTENTION | Preserve unresolved work |
| SUCCEEDED, FAILED, CANCELLED, BLOCKED | unchanged | Preserve terminal history |

A task in NEEDS_ATTENTION may only continue through a fresh validation and a new authorization flow. This policy does not itself resume it.

## Implementation boundary

`TaskRecoveryPolicy` is pure Kotlin and deterministic for a supplied recovery timestamp. It validates snapshot metadata, applies only legal state transitions, increments revision for state changes and preserves dispatch metadata for investigation.

Not yet implemented: DataStore/Room persistence, atomic snapshot writes, startup scanning, retention/eviction for persisted history, migration handling beyond schema version 1, and integration with Activity/process lifecycle. Do not add persistence until write ordering and crash consistency are designed.
