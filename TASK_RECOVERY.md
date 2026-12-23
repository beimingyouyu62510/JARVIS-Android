# Safe task recovery

## Scope

The pure-Kotlin recovery policy and a bounded snapshot codec are implemented. An Android-private AtomicFile store now provides crash-safe whole-file replacement. **The store is not yet connected to task lifecycle changes or application startup**, so the app does not yet claim durable task history or automatic startup recovery.

## Snapshot contract

A versioned TaskRecoverySnapshot contains only task identity, capability ID, lifecycle state, outcome, revision and timestamps (including optional dispatch-start time). It deliberately excludes capability arguments, conversation text, raw Root output, authorization challenges and grants.

The on-disk codec is strict and bounded: schema version 1, at most 100 records and 64 KiB total. Invalid headers, versions, enum values, duplicate task IDs, malformed rows, invalid timestamps and oversized data are rejected. Corrupt or unsupported data must be surfaced as a recovery problem; it must never be silently treated as an empty history.

AtomicFileTaskSnapshotStore writes a complete replacement through Android AtomicFile, flushes and syncs the file descriptor, and calls finishWrite only after the bytes are durable. On failure it calls failWrite. The store is app-private and synchronized within the process.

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

TaskRecoveryPolicy is pure Kotlin and deterministic for a supplied recovery timestamp. TaskSnapshotCodec is also pure Kotlin and covered by unit tests. The Android AtomicFile adapter is implemented but is not yet lifecycle-integrated.

Still pending: durable lifecycle write ordering, startup scanning/restoration, persisted-history retention/eviction, schema migration beyond version 1, storage corruption UX and process-level initialization. No capability may be dispatched unless its pre-dispatch state has been durably committed; an Activity recreation must not be treated as process death.
