# Development state

This file is the compact handoff record for future development sessions. Always verify the live main HEAD and the CI run for that exact commit before making assumptions.

## Project contract

- Product: a practical Android personal assistant, not a Root command launcher.
- Architecture: hybrid; local deterministic capabilities first, AI provider later.
- Wake word: custom, deferred.
- Autonomous permissions: full long-term ambition, but every capability remains code-defined, risk-checked, authorized and verified.
- Model output is untrusted input; never execute model-generated shell text.
- Keep advanced execution, permission and recovery complexity internal; keep the user experience simple.

## Verified baseline

- Branch: main
- Audit source baseline: `53314b69bade6523acfcc96feeb1ac78956465e6`
- Android CI run #210 for the audit baseline: successful; Lint, JVM tests, Debug APK build and KernelSU ZIP checks passed.
- Audit ledger update: `6106410974e2c62ef14bd281f50c6ae5c00f3989` (latest audit update; CI #218 is still running at handoff).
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
- Transactional TaskSnapshotRepository with fake-store unit tests. It is **not yet connected** to TaskLifecycleCoordinator or process startup.

## Current audit status

- Static repository audit Phases 1–4 are complete; see [PROJECT_AUDIT.md](PROJECT_AUDIT.md). Physical OnePlus 9 Pro / crDroid 13 / Android 17 / KernelSU Next validation, AtomicFile process-death behavior, module lifecycle, APK signer continuity and battery/thermal measurements remain unverified release gates.
- Phase 2 static source review is complete. It traced the diagnostic path and reviewed Root concurrency/cancellation/timeout/reader cleanup, authorization expiry/replay/identity/clock behavior, task transitions, snapshot codec/repository/store, logger retention/redaction/export, Android target SDK/edge-to-edge and package visibility.
- Additional findings: RootCommandExecutor uses shared process/cancellation state without invocation isolation; output truncation occurs after `readLine()` allocates a whole line; reader cleanup is not deterministic on exceptional exits; the 500-line logcat capture is discarded when it exceeds the 14,000-character default; snapshot state/outcome/transition invariants are not enforced; UTF-8 decoding is not strict; Android 15+/17 edge-to-edge needs explicit handling; KernelSU status marker may be stale after disable.
- CI #210–#214 passed. CI #215–#218 were still in progress at handoff. Phase 3 inventory: 23 production Kotlin files, 19 JVM test files, 124 declared JUnit test methods; no androidTest/UI/emulator/device tests, no real AtomicFile test, no Root process executor test, and no signed release build or module lifecycle test. A OnePlus 9 Pro / crDroid 13 / Android 17 / KernelSU Next manual test matrix is now recorded in PROJECT_AUDIT.md. Device/resource/thermal checks remain pending. New release risk: CI debug APK signing-key continuity across fresh hosted runners is not established.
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

1. Complete the multi-pass project audit recorded in PROJECT_AUDIT.md before expanding features.
2. Fix planner negation/intent ambiguity and add regression tests.
3. Wire ExecutionPolicy into a clearly defined trusted decision path, or remove misleading unused policy scaffolding until it is ready.
4. Strengthen task snapshot invariants, then integrate persist-before-dispatch and process-level initialization.
5. Bind verifier evidence to task ID, capability ID and execution attempt.
6. Extract process/task ownership from MainActivity and test Activity recreation/cancellation.
7. Add Android instrumentation and target OnePlus 9 Pro / Android 17 validation.
8. Reconcile the roadmap with the previously agreed V0.5–V1.0 sequence.
9. Keep README, ARCHITECTURE, SECURITY, PRODUCT_GAPS and this state file aligned with actual implementation.

## Development discipline

- Batch related source, tests and docs into atomic commits.
- Read latest source and blob SHA before edits; use expected-HEAD protection when updating main.
- Run tests/CI after each coherent batch and track the exact commit SHA.
- A green CI build is not target-device validation.
- Report only milestones, CI outcomes, material risks and actions required from the user.
