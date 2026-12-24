# Recovery review storage contract

## Purpose

Persist user review state separately from the authoritative task execution lifecycle record. Review metadata is descriptive only: it does not authorize dispatch, alter verification, resume a task or trigger retry.

## Persisted schema

Version 1 stores only task ID, one of `NOT_REVIEWED`, `REVIEWED_UNRESOLVED`, `USER_REPORTED_COMPLETED`, `USER_REPORTED_NOT_COMPLETED`, and an update timestamp. It does not store arguments, conversation text, capability output, Root output, credentials, grants or authorization challenges.

## Runtime integration — implemented

- `TaskRuntime` owns a separate app-private `AtomicFileRecoveryReviewStore` at `task-recovery/review.v1`.
- Review initialization occurs only after primary task-snapshot initialization succeeds.
- Review readiness/failure is independent of `snapshotStorageReady`. A corrupt or unavailable secondary review store does not hide healthy primary recovery history or disable otherwise healthy task execution.
- The initial known-task set contains every retained `NEEDS_ATTENTION` snapshot, not only the Home screen's first three displayed items.
- A review mutation is accepted only for a currently persisted `NEEDS_ATTENTION` task. User reports remain separate from the immutable execution outcome.
- The Home recovery card and full recovery-history view expose review state and user-feedback actions. Review-store failure displays unavailable and disables mutations; it does not reset corrupt bytes.
- The repository is strict UTF-8, duplicate/unknown-reference rejecting and bounded to 100 records / 16 KiB. Writes are durable before in-memory publication, timestamps cannot move backwards, and capacity fails closed.

## Cross-store retention invariant — open audit item

The current design relies on retained `NEEDS_ATTENTION` snapshots not being evicted. However, the task state machine also permits `NEEDS_ATTENTION -> CANCELLED` and `NEEDS_ATTENTION -> FAILED`, while review-store initialization derives known IDs only from snapshots still in `NEEDS_ATTENTION`. If a reviewed task becomes terminal, its review record remains in the secondary store but is no longer in the startup known-ID set; the review store can fail closed as containing an unknown reference.

There is currently no user-facing action that performs this transition, so this is a latent contract gap rather than a demonstrated user-flow failure. Before adding cancel/dismiss actions for recovered tasks or changing snapshot retention, choose and test a coordinated policy: retain referenced execution history, archive/delete review metadata atomically with snapshot pruning, or ensure review records cannot outlive their authoritative task identity. Do not weaken unknown-reference validation or silently discard review history.

## Verification and limitations

- JVM tests cover codec/repository invariants, unknown references, bounded capacity, monotonic timestamps, write failures and immutable execution snapshots.
- API 35 instrumentation #33 (run `51624367968`, SHA `ec74b7df90438c347d8b88098beae03d6995f76d`) passed 26 tests including AtomicFile rollback/corruption and TaskRuntime integration. This run predates the latest Accessibility and verifier changes.
- Exact-SHA API 35 instrumentation for current code SHA `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486` remains pending manual execution. OnePlus physical-device storage validation remains pending.
