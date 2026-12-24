# Safe task recovery

## Scope

The pure-Kotlin recovery policy, bounded snapshot codec, Android-private AtomicFile adapter and transactional metadata repository are implemented. The repository is not yet connected to TaskLifecycleCoordinator or application startup, so the app does not yet claim durable task history or automatic startup recovery.

## Snapshot contract

A versioned TaskRecoverySnapshot contains only task identity, capability ID, lifecycle state, outcome, revision and timestamps (including optional dispatch-start time). It deliberately excludes capability arguments, conversation text, raw Root output, authorization challenges and grants.

The on-disk codec is strict and bounded: schema version 1, at most 100 records and 64 KiB total. Invalid headers, versions, enum values, duplicate task IDs, malformed rows, invalid timestamps and oversized data are rejected. Corrupt or unsupported data must be surfaced; it must never be silently treated as an empty history.

AtomicFileTaskSnapshotStore writes a complete replacement through Android AtomicFile, flushes and syncs the file descriptor, and calls finishWrite only after the bytes are durable. On failure it calls failWrite. The store is app-private and synchronized within the process.

TaskSnapshotRepository recovers snapshots once at initialization. It persists the recovered replacement before making it visible to callers. Later inserts/updates are also saved before the repository publishes the new in-memory state. Failed writes leave the prior in-memory state intact. History is bounded and only the oldest terminal entry may be evicted; active tasks are never evicted.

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

A task in NEEDS_ATTENTION may only continue through fresh validation and a new authorization flow. This policy does not itself resume it.

## Integration boundary

TaskSnapshotRepository and AtomicFileTaskSnapshotStore are implemented and unit-tested at the repository contract level using a fake store. The Android AtomicFile adapter itself still requires instrumentation testing. The repository is not yet integrated with task lifecycle changes or process startup.

The next integration must save RUNNING durably before any side effect, persist each lifecycle update, and initialize once per process so Activity recreation cannot reset task history. A storage error must prevent dispatch. No grant or challenge may survive process death.


## Enforced state and outcome invariants (2026-12-24)

Snapshots are not arbitrary status labels. Repository, recovery policy and codec enforce a state/outcome matrix:
- PROPOSED, AWAITING_APPROVAL, RUNNING and BLOCKED carry NONE.
- VALIDATING may carry NONE or AWAITING_USER when returning from a user handoff.
- AWAITING_USER carries AWAITING_USER; VERIFYING carries DISPATCHED.
- SUCCEEDED, FAILED, CANCELLED and NEEDS_ATTENTION carry their corresponding outcome.
- New records must start at revision 0 as PROPOSED/NONE, with no dispatch evidence and createdAt equal to updatedAt.
- Updates require a legal TaskStateMachine transition and exactly one revision increment.
- Dispatch-boundary evidence is write-once. It is committed while entering or remaining RUNNING before adapter side effects; it cannot be cleared or rewritten later.
- RUNNING, VERIFYING and SUCCEEDED require persisted dispatch-boundary evidence.
- Same-state updates are rejected. Dispatch evidence is committed atomically with the transition into RUNNING.
- Snapshot UTF-8 decoding is strict; malformed byte sequences are rejected rather than silently replaced.

The persisted RUNNING/dispatch boundary is a write-ahead record, not proof that Android accepted or completed the operation. Recovery still never replays work. Live integration and Android AtomicFile/process-death tests remain outstanding.
