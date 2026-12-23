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
- Commit: 4c84fbb87fff60bd0e2153f04dd9fc908c09cf6a
- Android CI run #207: successful.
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
- Transactional TaskSnapshotRepository: startup recovery is persisted before publication; task updates save before in-memory publication; failed writes leave repository state unchanged.

## Current limitations

- TaskSnapshotRepository and AtomicFileTaskSnapshotStore are not yet connected to TaskLifecycleCoordinator or process startup.
- No grants/challenges, arguments, conversations or Root output are stored in snapshots.
- Startup recovery never resumes operations. RUNNING/VERIFYING and uncertain VALIDATING work become NEEDS_ATTENTION.
- The next integration must durably persist RUNNING before any platform side effect and initialize once per process, not once per Activity recreation.
- Storage corruption/unsupported schema must be surfaced, not silently treated as empty history.
- Android AtomicFile behavior and process-death recovery still need device/instrumentation testing.

## Next priorities

1. Integrate the repository with TaskLifecycleCoordinator using persist-before-dispatch ordering.
2. Initialize recovery once per process and share the coordinator across Activity recreation.
3. Ensure storage write failure blocks execution and never replays grants/challenges.
4. Add Android storage instrumentation/process-death tests.
5. Continue extracting MainActivity responsibilities and add target-device tests.
6. Keep README, ARCHITECTURE, SECURITY and PRODUCT_GAPS aligned with actual implementation.

## Development discipline

- Batch related source, tests and docs into atomic commits.
- Read latest source and blob SHA before edits; use expected-HEAD protection when updating main.
- Run tests/CI after each coherent batch and track the exact commit SHA.
- A green CI run is not target-device validation.
- Report only milestones, CI outcomes, material risks and actions required from the user.
