# Recovery review storage contract

## Purpose

Persist user review state separately from the durable execution lifecycle record. This layer is deliberately not connected to task dispatch, verification, authorization or retry.

## Persisted schema

Version 1 stores only:
- task ID
- one of `NOT_REVIEWED`, `REVIEWED_UNRESOLVED`, `USER_REPORTED_COMPLETED`, `USER_REPORTED_NOT_COMPLETED`
- update timestamp

It does not store arguments, conversation text, capability output, Root output, credentials, grants or authorization challenges.

## Safety and storage guarantees

- Review records are independent of `TaskRecoverySnapshot`; user reports cannot rewrite execution outcome.
- Codec is versioned, strict UTF-8, duplicate-ID rejecting and bounded to 100 records / 16 KiB.
- Android persistence uses `AtomicFile`, fsync and failed-write rollback.
- Corruption and unknown task references fail closed; neither is interpreted as an empty history.
- Repository writes are durable before in-memory publication.
- Capacity is fail-closed. Existing review records are never silently evicted.
- Review timestamps cannot move backwards.

## Integration gate

The current implementation is a standalone storage/model layer. It is not wired into `TaskRuntime` or the UI. Integration must provide a durable authoritative task-history ID set and solve cross-store retention: a reviewed record must not become orphaned merely because an execution snapshot is pruned. Do not weaken unknown-reference validation or silently discard review history to make integration pass.

## Verification

JVM tests cover codec and repository invariants. Android instrumentation tests cover AtomicFile round-trip, interrupted-write rollback and corruption preservation. CI and emulator/device status must be reported separately from these test definitions.


## Task-history retention binding

At runtime integration, initialize the review repository with the complete set of retained `NEEDS_ATTENTION` task IDs, not all historical task IDs. The current `TaskSnapshotRepository` policy does not evict `NEEDS_ATTENTION` snapshots, so review records remain attached to durable task history. Do not pass evictable terminal or pre-dispatch records as reviewable IDs. Any future change to snapshot retention must revisit this invariant before changing review-store behavior.


## Runtime integration failure policy

- The review store is secondary to the primary execution snapshot store. Review-store corruption/unavailability must not make `snapshotStorageReady` false when the primary task snapshot repository is healthy.
- Preserve the recovery entries and show review status as unavailable; do not mislabel them `NOT_REVIEWED`. Disable review writes until the review store is healthy. Do not clear/replace corrupt bytes.
- Review failure must not rewrite execution snapshots, change outcomes, disable otherwise healthy task execution or initiate recovery/retry.
- The history UI must keep reviewed items accessible and clearly label user reports as self-reported.
