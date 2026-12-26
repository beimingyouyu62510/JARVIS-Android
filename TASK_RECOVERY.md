# Safe task recovery

> **Document boundary:** The first four sections define the current recovery contract. The dated sections below are historical implementation and validation checkpoints; statements such as “not yet integrated” apply only to the checkpoint date and must not override the current contract above or the active [HANDOFF](HANDOFF.md). Current exact-SHA validation belongs in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).

## Scope

The pure-Kotlin recovery policy, bounded snapshot codec, Android-private AtomicFile adapter and transactional metadata repository are integrated into the process-owned TaskRuntime and TaskLifecycleCoordinator. Application startup initializes recovery once per process; Activity recreation reuses the same runtime. The app therefore has durable task lifecycle metadata and conservative startup recovery, subject to the validation limits below.

## Snapshot contract

A versioned TaskRecoverySnapshot contains only task identity, capability ID, lifecycle state, outcome, revision and timestamps (including optional dispatch-start time). It deliberately excludes capability arguments, conversation text, raw Root output, authorization challenges and grants.

The on-disk codec is strict and bounded: schema version 1, at most 100 records and 64 KiB total. Invalid headers, versions, enum values, duplicate task IDs, malformed rows, invalid timestamps and oversized data are rejected. Corrupt or unsupported data must be surfaced; it must never be silently treated as an empty history.

AtomicFileTaskSnapshotStore writes a complete replacement through Android AtomicFile, flushes and syncs the file descriptor, and calls finishWrite only after the bytes are durable. On failure it calls failWrite. The store is app-private and synchronized within the process.

TaskSnapshotRepository recovers snapshots once at initialization. It persists the recovered replacement before making it visible to callers. Later inserts/updates are also saved before the repository publishes the new in-memory state. Failed writes leave the prior in-memory state intact. History is bounded. The oldest terminal entry may be evicted; an unstarted PROPOSED record may also be evicted because it has no dispatch evidence and cannot represent a side effect. Active, dispatched, verification-pending or user-attention tasks are never evicted.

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

TaskSnapshotRepository and AtomicFileTaskSnapshotStore are integrated with live task lifecycle changes and Application startup. JVM tests cover repository transaction/failure behavior; Android instrumentation source covers AtomicFile round-trip, interrupted-write rollback, corruption preservation, fresh-repository recovery and fail-closed TaskRuntime initialization.

The integration persists RUNNING before adapter side effects, persists lifecycle transitions before publishing in-memory state, and initializes once per process. A storage initialization/write failure prevents normal task creation/dispatch; corrupt history is preserved and surfaced rather than silently reset. Grants and challenges remain ephemeral and are never restored.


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

The persisted RUNNING/dispatch boundary is a write-ahead record, not proof that Android accepted or completed the operation. Recovery never replays work. Android instrumentation source exercises AtomicFile and fresh-repository recovery, but an OS-level process kill/relaunch test and physical-device validation remain outstanding.


## Live integration and validation boundary — 2026-12-24

- `TaskRuntime` constructs `TaskSnapshotRepository` over the app-private `AtomicFileTaskSnapshotStore` and initializes it once from `JarvisApplication.onCreate`.
- `TaskLifecycleCoordinator` persists task creation and every lifecycle transition before publishing the corresponding in-memory transition. The durable RUNNING/dispatch timestamp is committed before the adapter is allowed to cause side effects.
- `TaskRuntimeLifecycleInstrumentedTest` verifies that Activity recreation retains the same process-owned runtime. `AtomicFileTaskSnapshotStoreInstrumentedTest` covers Android AtomicFile round-trip, interrupted-write rollback, corruption preservation, fresh-repository recovery and fail-closed startup with corrupt history.
- Recovery is conservative: pre-dispatch PROPOSED/VALIDATING work is cancelled; uncertain or possibly dispatched work becomes NEEDS_ATTENTION; no adapter, Root command or grant is replayed.
- Recovered snapshots are currently retained in the durable repository and exposed through `TaskRuntime.recoveryResults`; they are not yet hydrated into `TaskOrchestrator` or presented in a dedicated user-facing task-history/recovery screen. Durable recovery metadata exists, but a complete user-visible recovery workflow is still a product gap.
- These instrumentation cases are source-level coverage until a matching exact-SHA API 35 workflow passes. A fresh repository instance over the same file models a restarted runtime but is not an OS process kill/relaunch test. No physical OnePlus device result is implied.
- If initialization or persistence fails, the repository remains unavailable or retains the last committed snapshot; task execution must fail closed. The UI/runtime must not report an unpersisted terminal state as durable history.


## User-visible recovery contract — ADR-0013 (implemented read-only surface; fresh-task flow pending)

The repository retains recovered metadata in `TaskRuntime.recoveryResults`. The read-only projection and compact Home inspection surface described below are implemented at code SHA `34d0557d35ae36b164537e9c5720b0f1ccfb4579`. The remaining work is safe acknowledgement/resolution and fresh-task revalidation:

- Project a safe summary from the durable recovery snapshot: capability label (or generic unknown-capability label), recovery disposition/state and timestamps.
- Do not hydrate recovered entries into `TaskOrchestrator`, assign execution identities, or treat them as pending executable work.
- Show `NEEDS_ATTENTION` as “the previous operation could not be confirmed; inspect the device”. Dispatch evidence is not completion evidence.
- Inspection must not invoke an adapter, Root command or side-effecting verifier.
- A user-requested recheck/continuation creates a new task ID and reconstructs arguments from fresh user input. It must pass current capability validation, current policy and fresh authorization.
- Never replay the old task, restore grants/challenges, infer omitted arguments or reuse stale execution evidence.
- Keep the initial UI compact: a Home summary and focused detail rather than a task-management console.

These rules govern the implemented read-only surface and the still-pending fresh-task flow. See [ADR-0013](docs/decisions/ADR-0013-read-only-recovered-task-history.md).

### Read-only recovered-task Home summary — implementation (2026-12-24)

- Added `TaskRecoveryPresentation`, a pure Kotlin projection that exposes only task ID, safe capability display labels and update timestamp for unresolved `NEEDS_ATTENTION` records.
- Removed/unknown capability IDs remain visible under a generic label. Pre-dispatch cancellations and preserved terminal records are not misrepresented as pending attention.
- Home now shows a compact “待确认操作 / ACTIONS NEEDING ATTENTION” card for unresolved records. The detail dialog explicitly states that the prior operation is unconfirmed and inspection does not execute or retry anything.
- No recovered task is hydrated into `TaskOrchestrator`; no adapter, Root command, verifier, grant restoration or continuation action is introduced.
- JVM tests cover projection filtering, unknown capability labels, safe metadata-only shape and empty states.
- Fresh revalidation is intentionally not wired yet. It must create a new task from fresh user input and pass current validation/authorization.

### Recovery UI localization and wording correction — 2026-12-24

- Home recovery labels now follow the resolved system locale via `SettingsStore.isChinese()`, including when the preference is set to “follow system”.
- The detail dialog uses an actual paragraph break and clearly directs users to submit a fresh request in the conversation; it does not imply a resume button or replay.

## 28. Read-only recovered-task Home UI and validation handoff — 2026-12-24

- Implementation code SHA: `34d0557d35ae36b164537e9c5720b0f1ccfb4579` (recovered-task Home summary, read-only detail and paragraph formatting).
- Added `TaskRecoveryPresentation` and four JVM tests. Home shows up to three unresolved `NEEDS_ATTENTION` entries, plus a remaining count. The detail dialog is explicitly read-only and asks for fresh intent in the conversation for any new action.
- Localization follows `SettingsStore.isChinese()`, so “follow system” works. Unknown capability IDs use a generic label.
- Exact-SHA fast Android CI #51563314420 is queued for the implementation SHA above. The preceding runs #51560400042 and #51563233864 were cancelled by same-ref concurrency when newer commits superseded them; neither is a source failure nor a successful validation. Do not report the current SHA as CI-green until #51563314420 completes.
- The current latest `main` may advance with this documentation-only handoff update; CI is tied to the code SHA above. No API 35 emulator or physical-device validation has been run for this batch.
- Next: poll #51563314420. If green, move to the next safe gap: define a user-confirmed resolution/acknowledgement for recovered attention items and then a fresh-task revalidation flow. Do not add a replay/resume path or stale grant restoration.


### Separate recovery review state — accepted design (ADR-0014)

- Keep the original execution snapshot immutable. User acknowledgement must not rewrite `NEEDS_ATTENTION` as `SUCCEEDED` or `FAILED`.
- Persist review state separately from execution state. Distinguish not reviewed, reviewed but unresolved, user-reported completed and user-reported not completed.
- User-reported outcomes are self-reports, never system verification and never automatic retry authorization.
- Reviewed items remain accessible in history; no silent deletion or hiding that could erase unresolved execution uncertainty.
- Review storage requires its own schema version, bounded retention, atomic writes and fail-closed corruption handling. Do not expand the execution snapshot schema just for presentation state.
- See [ADR-0014](docs/decisions/ADR-0014-separate-recovery-review-state.md). The separate model/store and tests are implemented; runtime integration and UI remain pending.


### Separate review-state storage — implementation checkpoint (2026-12-24)

- Implemented a separate `RecoveryReviewRecord` model and four-state enum. Review records never modify task snapshots or trusted execution outcomes.
- `RecoveryReviewRepository` requires the authoritative task-history ID set at initialization; unknown references fail closed. A write is persisted before it is published in memory.
- The versioned codec is strict and bounded (100 records, 16 KiB), rejects duplicate IDs, malformed UTF-8 and unsupported versions. The Android AtomicFile store uses fsync and rollback semantics.
- JVM coverage includes codec, unknown references, write failure, monotonic timestamps, immutable execution snapshot behavior and non-evicting bounded retention. Android instrumentation covers round-trip, interrupted-write rollback and corruption preservation.
- This layer is not yet connected to `TaskRuntime` or the UI. Before integration, ensure review records remain attached to a durable retained task-history source when task snapshots are pruned. Do not treat a transient in-memory list as authoritative.


- Runtime integration should bind review records to the full retained `NEEDS_ATTENTION` snapshot set. Those snapshots are currently non-evictable; this preserves review history without merging review metadata into execution snapshots. If that retention rule changes, update both stores' retention contract before shipping.


## Current review-state implementation checkpoint (2026-12-24)

- Separate review metadata model, versioned codec, bounded repository and Android AtomicFile store are implemented. See `docs/RECOVERY_REVIEW_STORAGE.md`.
- Runtime/Home integration is the next batch. Initialize only from all retained `NEEDS_ATTENTION` snapshots; current snapshot eviction does not remove these records.
- If review storage is corrupt/unavailable, keep the original recovery history intact and visible with an explicit "review history unavailable" state; disable acknowledgement mutations. Do not silently default to NOT_REVIEWED, reset the store, rewrite task snapshots or mark the whole task runtime unavailable solely because this secondary store failed.
- Reviewed entries must remain accessible in history. User reports are never trusted verification and never initiate retry.
- CI #51565383460 for code SHA `5609112d1987a33137ad6e76e2485f7bc62bb772` was in progress at Gradle validation at last check; no result/artifacts. No emulator or physical-device validation has been run.



## Independent review history UI and runtime failure isolation — 2026-12-24

- Recovery review metadata is now connected to the process-owned TaskRuntime and presented through an all-items history view. Users can record reviewed-unresolved or a clearly labelled self-reported outcome. These labels do not alter TaskRecoverySnapshot, trusted execution outcomes, authorization, or retry behavior.
- Review storage is secondary to authoritative task history. If review metadata is corrupt/unavailable, the UI retains the read-only recovery records and disables review mutations; it must not silently display NOT_REVIEWED or reset corrupt bytes.
- Exact-SHA fast CI #51581477424 for UI code SHA `2fafb6072dbf3ed8e242025344e6464ccf008ac7` passed. This was fast CI, not emulator execution.
- Runtime-level Android instrumentation is being added for three boundaries: secondary-store corruption isolation, primary-history failure gating, and failed review-write non-publication. Run the manual API 35 instrumentation workflow before calling these runtime cases verified.


## Current checkpoint — review-store write failure injection (2026-12-24)

- Main HEAD before this batch: `04824e9635478d1d5d0c872a5433d07dc3c26a9c`; exact-SHA Android CI #51582016474 completed successfully.
- `TaskRuntime` now accepts an internal `RecoveryReviewStore` dependency, defaulting to the same app-private AtomicFile store. Production construction remains unchanged; tests can inject deterministic storage failures.
- Replaced filesystem-directory manipulation in `failedReviewWriteLeavesAuthoritativeRecoverySnapshotUnchanged` with a store that loads from the real AtomicFile store and throws `IOException` on save. The test asserts review storage initializes, the write fails, the authoritative snapshot remains identical, and in-memory review state remains `NOT_REVIEWED`.
- The primary-history parent directory is created before the secondary review bytes are written in `unavailablePrimaryHistoryDoesNotRewriteSecondaryReviewFile`; no directory-creation defect was found there.
- The three runtime-level Android instrumentation cases are source changes only until a manual API 35 instrumentation workflow completes. No emulator or physical-device result is claimed.
- Next: exact-SHA fast CI, then run the manual API 35 instrumentation suite. Do not expand recovery behavior until these failure boundaries pass.


## API 35 emulator validation — recovery review runtime isolation (2026-12-24)

- Exact code checkpoint: `08b01a574e80db3771032f0938fa5a598ff7373e`.
- Fast Android CI #51583876330 passed; manual API 35 AOSP ATD instrumentation #51584776058 passed `connectedDebugAndroidTest`.
- The downloaded XML report confirms 17 tests, 0 failures, 0 errors and 0 skipped.
- Passed cases include review-store AtomicFile round-trip, interrupted-write rollback and corruption preservation; task-snapshot AtomicFile round-trip/rollback/corruption/fail-closed recovery; and TaskRuntime isolation for corrupt secondary storage, unavailable primary storage and injected review-write failure.
- The authoritative execution snapshot remains immutable when review persistence fails. Secondary metadata failure does not suppress healthy primary recovery history. No task replay, adapter invocation, Root command or grant restoration is introduced.
- Validation scope: API 35 emulator only. It does not represent an OS process kill/relaunch or physical OnePlus test. Fresh-task revalidation remains a separate future flow and must use fresh user intent, a new task ID, current validation/policy and fresh authorization.
