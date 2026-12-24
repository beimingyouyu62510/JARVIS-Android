# Development state

> **Current authoritative checkpoint (2026-12-24):** live `main` HEAD is `c5018e81f2e42ed125367788e6de796d2c2faf28` (`Refine degraded startup status handling`). Exact-SHA Android CI [#51481364111](https://github.com/beimingyouyu62510/JARVIS-Android/actions/runs/51481364111) completed successfully, including lint, JVM tests, Debug APK build, KernelSU ZIP checks and artifact uploads. Always re-fetch HEAD and CI at session start.

## Current runtime status — authoritative over older chronology below

- `JarvisApplication` owns process-scoped `TaskRuntime`; task lifecycle, authorization, verification and the diagnostic worker are no longer Activity-scoped.
- `TaskSnapshotRepository` is integrated with live lifecycle transitions. Durable writes precede in-memory publication; the RUNNING write-ahead record precedes platform side effects.
- Startup recovery never replays potentially side-effecting work. Potentially dispatched work becomes `NEEDS_ATTENTION`.
- Diagnostic work runs in `DiagnosticTaskRunner`; completion is delivered through a process mailbox with weak Activity listeners and acknowledgement after resumed-Activity presentation.
- Snapshot initialization failure degrades the app safely: no empty-history substitution, no overwrite/reset, UI warning, and all capability execution is centrally blocked.
- These behaviors have JVM regression coverage and the exact current HEAD is CI-verified. They are **not** Android instrumentation or physical-device verified.
- Invocation-bound execution evidence is now implemented: authorization issues a route-bound one-shot handle after grant consumption and durable RUNNING; adapters complete it once; verifier checks its private token and permits one verification only. See ADR-0006.
- Remaining P1: add real Android instrumentation for AtomicFile rollback/recovery and Activity recreation/background delivery. Device-level process-death and Root behavior remain unverified.
- Remaining platform validation: actual Android `AtomicFile` rollback/recovery, Activity recreation/background races, process death, Root execution on OnePlus 9 Pro / Android 17 / KernelSU Next.
- Current Android test configuration has JUnit4 JVM tests only; no `androidTest` source set, AndroidX instrumentation runner or emulator workflow.
- The older chronology below contains historical snapshots and may describe work as incomplete at the time it was written. Use this current checkpoint and HANDOFF.md for present status.


This file is the compact handoff record for future development sessions. Always verify the live main HEAD and the CI run for that exact commit before making assumptions.

## Project contract

- Product: a practical Android personal assistant, not a Root command launcher.
- Architecture: hybrid; local deterministic capabilities first, AI provider later.
- Wake word: custom, deferred.
- Autonomous permissions: full long-term ambition, but every capability remains code-defined, risk-checked, authorized and verified.
- Model output is untrusted input; never execute model-generated shell text.
- Keep advanced execution, permission and recovery complexity internal; keep the user experience simple.

## Verified baseline

- Product vision and architecture contract: [PROJECT_VISION.md](PROJECT_VISION.md), now authoritative for goal-driven behavior, Understand/Plan/Act/Verify/Learn, capability extensibility, Hybrid AI boundaries, user-controlled memory, recovery, opt-in proactive behavior, UX, resource/privacy constraints and future multi-device evolution.
- Roadmap authority: [PRODUCT_GAPS.md](PRODUCT_GAPS.md) now follows V0.5.x reliability → V0.6 task closure → V0.7 AI → V0.8 memory → V0.9 cross-app perception/control → V1.0 end-to-end hardening. Voice is a parallel gated workstream, not a dependency that blocks the task engine.

- Branch: main
- Audit source baseline: `53314b69bade6523acfcc96feeb1ac78956465e6`
- Android CI run #210 for the audit baseline: successful; Lint, JVM tests, Debug APK build and KernelSU ZIP checks passed.
- Audit ledger update: `988369a36abf89168d2e3e96e47e43e37ae7fc13`; exact-SHA Android CI #219 completed successfully.
- Product version: V0.5.0 (internal architecture work does not automatically change the app version).

## Implemented foundation

- Typed capability registry, argument validation and execution routing.
- One-shot authorization grants bound to task, step, capability and arguments.
- Fresh Root preflight evidence and explicit sensitive-log confirmation.
- Task lifecycle orchestration and authorized task coordination.
- Root execution with typed results, timeout, bounded output and cancellation.
- Route-bound unified verification: complete successful Root results can verify read-only diagnostics; Android Intent acceptance remains unverified.
- Pure Kotlin process-death recovery policy and strict bounded snapshot codec.
- Android-private AtomicFile storage adapter with whole-file replacement and sync.
- Transactional TaskSnapshotRepository with fake-store unit tests. It is **not yet connected** to TaskLifecycleCoordinator or process startup. The repository/codec enforce PROPOSED-only creation, state/outcome consistency, legal transitions, write-once dispatch evidence and strict UTF-8.

## Current audit status

- Static repository audit Phases 1–4 are complete; see [PROJECT_AUDIT.md](PROJECT_AUDIT.md). Physical OnePlus 9 Pro / crDroid 13 / Android 17 / KernelSU Next validation, AtomicFile process-death behavior, module lifecycle, APK signer continuity and battery/thermal measurements remain unverified release gates.
- Phase 2 static source review is complete. It traced the diagnostic path and reviewed Root concurrency/cancellation/timeout/reader cleanup, authorization expiry/replay/identity/clock behavior, task transitions, snapshot codec/repository/store, logger retention/redaction/export, Android target SDK/edge-to-edge and package visibility.
- Additional findings: RootCommandExecutor uses shared process/cancellation state without invocation isolation; output truncation occurs after `readLine()` allocates a whole line; reader cleanup is not deterministic on exceptional exits; the 500-line logcat capture is discarded when it exceeds the 14,000-character default; snapshot state/outcome/transition invariants are not enforced; UTF-8 decoding is not strict; Android 15+/17 edge-to-edge needs explicit handling; KernelSU status marker may be stale after disable.
- CI #210–#219 passed, including #215–#218 which subsequently completed successfully. Phase 3 inventory: 23 production Kotlin files, 19 JVM test files, 124 declared JUnit test methods; no androidTest/UI/emulator/device tests, no real AtomicFile test, no Root process executor test, and no signed release build or module lifecycle test. A OnePlus 9 Pro / crDroid 13 / Android 17 / KernelSU Next manual test matrix is now recorded in PROJECT_AUDIT.md. Device/resource/thermal checks remain pending. New release risk: CI debug APK signing-key continuity across fresh hosted runners is not established.
- First-pass review confirms no major change to the product's central theme, but the roadmap order has drifted from the previously agreed sequence.
- High-priority issues include planner negation false positives, unused live confidence policy, unintegrated task persistence, Activity-scoped task/worker lifecycle, and verification evidence not bound to task identity.
- Do not begin broad Accessibility, wake-word or skill-learning work until the audit is complete and the task lifecycle/reliability foundation is sound.

## Current limitations

- TaskSnapshotRepository and AtomicFileTaskSnapshotStore are not connected to TaskLifecycleCoordinator or process startup.
- No grants/challenges, arguments, conversations or Root output are stored in snapshots.
- Startup recovery never resumes operations. RUNNING/VERIFYING and uncertain VALIDATING work become NEEDS_ATTENTION.
- Storage corruption/unsupported schema must be surfaced, not silently treated as empty history.
- Android AtomicFile behavior and process-death recovery still need device/instrumentation testing.
- No Android instrumentation/UI tests or target-device CI are present.
- MainActivity remains a large Activity that owns UI, task coordination, Root work and result presentation.

## Next priorities

1. Resolve the live trusted-confidence path: confidence and policy decisions must come from trusted, code-owned evidence, never from planner/model self-assertion.
2. Verification evidence is now bound to immutable task, step, capability and attempt identity; next connect task ownership and snapshots at process scope.
3. Move task and worker ownership to a process-level owner; connect the hardened snapshot repository to live task execution with persist-before-side-effect and safe crash recovery.
4. Add focused tests for Android adapters, Root process behavior, logger, settings and the real AtomicFile store; then add instrumentation and OnePlus 9 Pro / Android 17 device validation.
5. Complete P2 hardening: streamed log capture, WindowInsets/edge-to-edge, stale KernelSU marker handling, APK signer continuity and supply-chain checks.
6. Keep the engineering workflow lightweight and measurable under [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md); review the current bottleneck after each coherent milestone rather than starting unrelated feature work.

## Snapshot contract hardening (2026-12-24)

Repository and codec reject arbitrary initial RUNNING/SUCCEEDED records, inconsistent state/outcome pairs, illegal lifecycle transitions, revision skips, dispatch evidence rewrites and malformed UTF-8. New tasks start as PROPOSED/NONE; dispatch-boundary evidence is write-once and RUNNING/VERIFYING/SUCCEEDED require it. Cancellation now records the CANCELLED outcome consistently. This is a tested contract foundation, not yet live persistence integration. See TASK_RECOVERY.md.

## Product direction recorded (2026-12-24)

The user approved incorporating the complete product vision and continuing implementation under it. The authoritative principles are recorded in PROJECT_VISION.md. The product is goal-driven rather than command-driven; its connected core is Understand → Plan → Act → Verify → Learn. The capability registry is the controlled extension point; Hybrid AI proposes but never authorizes; memory is user-controlled and never grants permissions; failures must be contained/recovered or handed to the user; proactive behavior is opt-in; Android is the first execution surface with independent permissions on future devices. This is a target contract, not a claim these features are already implemented.


## Development discipline

- Batch related source, tests and docs into atomic commits.
- Read latest source and blob SHA before edits; use expected-HEAD protection when updating main.
- Run tests/CI after each coherent batch and track the exact commit SHA.
- A green CI build is not target-device validation.
- Report only milestones, CI outcomes, material risks and actions required from the user.


## Latest verified development commits

- `958a891d447cb96b4e972764cede0b215a613dce`: planner false-positive guard; CI #222 success.
- `15e45699c34fc7bd0915cdfb9fbdfe048a2eed79`: Root invocation isolation and bounded output; CI #223 success.
- Snapshot invariant batch: implementation submitted from the above HEAD; exact-SHA CI result to be recorded after verification.


## Engineering operating system adopted (2026-12-24)

The project has adopted a lightweight, outcome-driven engineering playbook in [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md), with the decision recorded in [ADR-0002](docs/decisions/ADR-0002-lightweight-engineering-operating-system.md). It adapts DORA continuous integration, small batches, trunk-based development, value-stream bottleneck analysis, and Google SRE toil reduction to a solo-owner + AI-assisted project. It explicitly avoids heavyweight ceremonies, vanity metrics and parallel edits to the same mainline.

Operating rules now include: one active code batch at a time; small independently verifiable commits; a Ready/Done contract; stop-the-line on red CI or security regressions; exact-SHA CI verification; risk-tiered test gates; explicit device-validation status; decision records for material architecture changes; and a recurring bottleneck review. Metrics begin with a baseline rather than arbitrary targets.

## Verified engineering milestones (2026-12-24)

- `07ebf6c5e82d35de539100efee0a93988d78d258`: task snapshot invariant hardening; exact-SHA Android CI #224 passed.
- `b9517e742364dd03dc5041c131cbd55fe39b9d59`: audit/state synchronization; exact-SHA Android CI #225 passed.
- Earlier reliability milestones: planner false-positive guard CI #222 passed; Root invocation isolation and bounded streaming output CI #223 passed.
- Snapshot repository/codec invariants are now hardened, but the repository is still not integrated with live task execution or process startup. This is not yet end-to-end durable task recovery.
- No OnePlus 9 Pro physical-device or instrumentation validation is claimed.


## Verification evidence provenance (2026-12-24)

Implemented immutable `TaskExecutionIdentity` with task ID, step ID, capability ID and per-task attempt ID. It is created only when the trusted lifecycle enters RUNNING after authorization, retained through dispatch, attached to adapter evidence, and checked by both verifier and lifecycle coordinator before a result can be recorded. New attempts receive distinct IDs; revalidation clears the previous identity. Current scope remains single-step (`step-1`) and in-memory; explicit multi-step records and persistence are deferred to the process-level task owner milestone.


## Handoff system established (2026-12-24)

A dedicated [HANDOFF.md](HANDOFF.md) is the operational entry point for every development session. It defines the live-HEAD/exact-SHA CI freshness check, product invariants, implemented-vs-incomplete boundary, ordered next-work queue, session-start protocol, Ready/Done criteria, stop-the-line CI failure handling, evidence vocabulary, session-end update protocol and the user's "继续" continuation contract.

The checkpoint recorded when this handoff was authored is `a3e1d52e3a5b559b441f68f0405257f0fb8787a2`; Android CI run #228 completed successfully for that exact SHA. HANDOFF.md requires rechecking live main and exact-SHA CI at the start of every later session. This CI result is not physical-device validation.

For current operational status, HANDOFF.md supersedes older chronology/status bullets in this file when they conflict. This file remains the technical development log and history; PRODUCT_GAPS.md remains the authoritative product roadmap.


## Trusted execution policy connected (2026-12-24)

The deterministic planner now emits code-owned confidence only for exact recognized command forms; compound or ambiguous requests remain UNKNOWN. Explicit UI entry points and explicitly confirmed log capture use separate code-owned confidence values. The dispatcher carries this internal assessment to the authorization coordinator. After one-shot grant consumption and before any platform side effect, the coordinator evaluates ExecutionPolicy using canonical CapabilityRegistry risk, capability availability, consumed permission and explicit approval. Non-EXECUTE decisions do not dispatch; low confidence moves the task to AWAITING_USER without an execution identity. Regression tests cover exact boundaries, confidence propagation, low-confidence handoff and sensitive approval. Design rationale: [ADR-0004](docs/decisions/ADR-0004-live-trusted-execution-policy.md). Exact-SHA CI result is recorded after this commit's workflow completes.


## Trusted execution and planner boundary verified (2026-12-24)

- `921838a0a47241ddd760f2a6f01a231c4cd37fdb` connected code-owned confidence and canonical capability risk to the live authorization decision; its intermediate CI #230 failed.
- Follow-up `21901c20c415a7a0268ac71e5691d32beff07239` tightened compound app-intent rejection and fixed app-name suffix truncation. Exact-SHA Android CI #231 (`51473984147`) completed successfully.
- The failed intermediate run is retained as historical evidence; the current main HEAD is green.
- The snapshot repository/codec contract remains hardened, but is not connected to live task execution or process startup. Process-level ownership and persist-before-side-effect integration remain the next P1 milestone.
- No physical-device or Android instrumentation validation is claimed.


## Process-owned runtime and durable lifecycle integration (2026-12-24)

Implemented a process-level `JarvisApplication` / `TaskRuntime` owner for the task lifecycle coordinator, authorization gate/coordinator, verification coordinator, diagnostic worker, cancellation/busy flags and latest diagnostic result. Activity destruction no longer shuts down the worker. The application initializes the privacy-safe AtomicFile snapshot repository at process startup; startup recovery remains conservative and never replays work.

Connected `TaskLifecycleCoordinator` to `TaskSnapshotRepository`. New tasks and each lifecycle transition are durably committed before the in-memory orchestrator publishes the corresponding transition. In particular, the RUNNING state and write-ahead dispatch marker are saved before the authorized caller can reach a platform side effect. Storage failure therefore prevents RUNNING/dispatch. Dispatch, verification, failure and cancellation outcomes are also persisted. Snapshot records still exclude grants, challenges, raw arguments, conversation text and Root output.

Added `TaskLifecyclePersistenceTest` for durable RUNNING boundary, write failure fail-closed, dispatch/verification persistence, restart recovery to NEEDS_ATTENTION without replay, and failed initial writes.

This milestone is implementation + JVM/CI evidence only. Actual Android Activity recreation, background execution, AtomicFile rollback semantics, Root authorization prompt behavior and OnePlus 9 Pro / Android 17 / KernelSU Next behavior still require instrumentation or physical-device validation. The process-level executor is intentionally process-scoped, not a guarantee of continued execution after OS process death; recovery records uncertainty rather than restarting work.


## Process runtime, failure closure and current verified checkpoint (2026-12-24)

- Current `main` HEAD: `0e26b641ea48d47c1cca49428c8e52515497ec37`; Android CI #236 (`51479464723`) completed successfully for this exact SHA.
- Process runtime and live AtomicFile snapshot integration are implemented: `JarvisApplication` owns `TaskRuntime`; lifecycle transitions persist before in-memory publication; RUNNING is durably recorded before a capability side effect; startup recovery does not replay potentially dispatched work.
- Execution failure is now accepted from both RUNNING and VERIFYING. This closes the previously possible stranded-VERIFYING state when an already-dispatched operation fails before producing verifiable evidence. Regression tests cover both in-memory and repository-backed lifecycle behavior. Commit `6c5b466fa1a260d03de9d74764ae83ba46420923`, CI #235 passed.
- Follow-up commit `0e26b641ea48d47c1cca49428c8e52515497ec37` makes nullable-state checks explicit; CI #236 passed.
- Remaining P1: worker completion closures still originate in MainActivity and can retain/reference an obsolete Activity after recreation. Introduce a process-owned completion event channel and have the currently resumed Activity observe/consume results.
- Remaining platform validation: real Android AtomicFile behavior, Activity recreation/background execution, and OnePlus 9 Pro / Android 17 / KernelSU Next. No physical-device validation is claimed.
- CI #236 verifies configured lint, JVM tests, Debug APK build and KernelSU module packaging only.


## Activity-safe diagnostic completion delivery (2026-12-24)

The process-owned worker no longer performs UI callbacks through a MainActivity-capturing closure. Root diagnostic execution moved into `DiagnosticTaskRunner`, which receives the process runtime and immutable task inputs. It publishes a compact `DiagnosticCompletion` to `DiagnosticCompletionMailbox`.

The mailbox keeps unacknowledged completions across Activity replacement, stores listeners as weak references, and supports explicit acknowledgement after the resumed Activity has handled the result on the UI thread. The process busy flag remains set until that acknowledgement, preventing a second diagnostic from starting while the previous result is still waiting for presentation. MainActivity registers/unregisters with its lifecycle and replays pending events on resume.

Added JVM coverage for pending delivery to a replacement Activity, acknowledgement/no-redelivery, and pending event retention. Initial implementation commit `743c2f4d13f5f4c16ee9e07981fa3dcf9f3c02f9` exposed a Kotlin public/internal visibility error; follow-up `57d0b7b04f85b98893cd8d58fb716a840ce0bbec` fixed it, and `5d0f2987d3057ca31c32f37de5ce7283f631ba49` completed the busy-until-ack behavior. Exact-SHA CI #51480272422 passed for current HEAD.

Remaining: actual Activity recreation/background execution instrumentation and Android AtomicFile tests, then OnePlus 9 Pro / Android 17 / KernelSU Next manual validation. CI is not device validation.


## Fail-closed startup when task history cannot be loaded (2026-12-24)

`TaskRuntime` now captures task snapshot initialization failure instead of allowing a corrupt/unreadable history file to crash Application startup. It exposes explicit `snapshotStorageReady` and a non-sensitive exception class for diagnostics. The repository remains uninitialized on failure, so its existing read/write guards continue to reject mutation; no fallback empty history is written.

MainActivity reports degraded task storage in the system overview and shows a warning that actions are disabled and existing history is not automatically deleted. All capability execution is centrally blocked while durable history is unavailable. Added a repository test proving a load failure does not become an empty store and does not permit writes.

This is a fail-closed startup path, not an automatic repair mechanism. Corrupt bytes remain untouched for diagnosis/recovery. Android AtomicFile crash recovery and device-level behavior remain pending instrumentation/device validation.
