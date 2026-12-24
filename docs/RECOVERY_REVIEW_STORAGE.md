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

## Cross-store retention invariant — implemented in code SHA a337bb2

- Review repository initializes before snapshot retention policy is used and exposes the complete set of persisted review task IDs once initialization succeeds.
- Snapshot eviction protects every task ID referenced by review metadata, including terminal tasks. If the review store is unavailable/corrupt, the protection callback returns unknown and terminal snapshots are not evicted (fail closed).
- Startup review validation now uses every retained snapshot task ID, not only `NEEDS_ATTENTION`; strict unknown-reference validation remains enabled.
- Added JVM regression tests for terminal-reference retention and unavailable-review-store fail-closed behavior, plus API 35 runtime-restart coverage.
- Exact-SHA fast CI for this change passed: run `51633143468`, commit `a337bb2bf62fbfbbcda362e48b58dd7e38f7d10e`. API 35 instrumentation and physical-device validation for this SHA remain pending.

## Verification and limitations

- JVM tests cover codec/repository invariants, unknown references, bounded capacity, monotonic timestamps, write failures and immutable execution snapshots.
- API 35 instrumentation #33 (run `51624367968`, SHA `ec74b7df90438c347d8b88098beae03d6995f76d`) passed 26 tests including AtomicFile rollback/corruption and TaskRuntime integration. This run predates the latest Accessibility and verifier changes.
- Exact-SHA API 35 instrumentation for current code SHA `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486` remains pending manual execution. OnePlus physical-device storage validation remains pending.
