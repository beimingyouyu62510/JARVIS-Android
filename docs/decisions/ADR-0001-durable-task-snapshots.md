# ADR-0001: Durable task snapshot invariants

- Status: Accepted
- Date: 2026-12-24
- Scope: V0.6 task lifecycle and process-death recovery foundation

## Context

The snapshot repository previously checked revision monotonicity and stable task identity, but it could accept arbitrary initial states such as RUNNING or SUCCEEDED. It also did not enforce legal lifecycle transitions, agreement between state and outcome, or immutability of dispatch evidence. A malformed or incorrectly written record could therefore present a task as completed without a valid execution history.

## Decision

1. A newly persisted task starts at revision 0 in PROPOSED with outcome NONE, no dispatch timestamp, and creation/update timestamps equal.
2. Every update increments revision exactly once and follows TaskStateMachine. Task identity, capability identity, creation time and schema version are immutable.
3. The state/outcome mapping is enforced by the repository, recovery policy and codec:
   - PROPOSED, AWAITING_APPROVAL, RUNNING, BLOCKED: NONE.
   - VALIDATING: NONE or AWAITING_USER when returning from user handoff.
   - AWAITING_USER: AWAITING_USER.
   - VERIFYING: DISPATCHED.
   - SUCCEEDED: VERIFIED.
   - FAILED: FAILED.
   - CANCELLED: CANCELLED.
   - NEEDS_ATTENTION: NEEDS_ATTENTION.
4. RUNNING must be persisted with dispatch-boundary timestamp before any capability adapter side effect. VERIFYING and SUCCEEDED also require that evidence.
5. Dispatch-boundary evidence is write-once. It is committed atomically with the transition into RUNNING and cannot be cleared, moved or rewritten. Same-state snapshot updates are rejected.
6. Recovery never resumes or replays a capability. Uncertain in-flight tasks become NEEDS_ATTENTION.
7. Snapshot UTF-8 decoding is strict and malformed byte sequences fail closed.
8. Cancellation records the CANCELLED outcome; a task cannot retain an unrelated prior outcome after changing state.

## Consequences

- Repository writes are a real state-machine boundary, not a generic key-value update.
- Live task integration must persist each transition before its corresponding side effect. In particular, it must durably commit RUNNING plus dispatch-boundary metadata before invoking an adapter.
- If persistence fails, dispatch must not begin.
- A crash after the write-ahead record but before the adapter call may produce a conservative NEEDS_ATTENTION result. This false-positive uncertainty is preferable to replaying a possibly completed side effect.
- Authorization grants, challenges, capability arguments, conversations and raw command output remain ephemeral and are never restored.
- The repository is not yet wired into the live TaskLifecycleCoordinator or process owner; this ADR defines the contract to be used during that integration.

## Alternatives considered

- Allow arbitrary snapshots and rely only on startup recovery: rejected because inconsistent records can claim success without legal history.
- Automatically replay RUNNING tasks after process death: rejected because Android actions and Root operations may have partially completed and are not generally idempotent.
- Persist grants or pending approval challenges: rejected because process death must require fresh authorization.
- Treat malformed UTF-8 as replacement characters: rejected because silent data repair can conceal corrupted metadata.


## Implementation checkpoint — process-runtime integration (2026-12-26)

The earlier Consequences statement that the repository was not yet wired into the live coordinator/process owner describes the pre-integration state and is no longer current.

At source baseline `7564244c6e3369510d211aa45e550d16e6e61434`:

- `JarvisApplication.onCreate()` creates the process-owned `TaskRuntime`.
- `TaskRuntime` constructs `AtomicFileTaskSnapshotStore`, initializes `TaskSnapshotRepository`, and supplies that repository to `TaskLifecycleCoordinator`.
- `MainActivity` obtains the shared runtime from the Application rather than constructing an Activity-owned task coordinator.
- Home reads retained snapshots for read-only recent terminal history and unresolved recovery presentation.

The decision's invariants remain in force. This checkpoint corrects implementation status only; it does not claim physical-device process-death validation or authorize replay. See the current handoff and exact-SHA validation record for verification boundaries.
