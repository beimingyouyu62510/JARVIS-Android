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
- Commit: 914bcd0bab22ec10cbd8aa1e4bab594406d30623
- Android CI run #204: successful.
- Product version: V0.5.0 (internal architecture work does not automatically change the app version).

## Implemented foundation

- Typed capability registry, argument validation and execution routing.
- One-shot authorization grants bound to task, step, capability and arguments.
- Fresh Root preflight evidence and explicit sensitive-log confirmation.
- Task lifecycle orchestration and authorized task coordination.
- Root execution with typed results, timeout, bounded output and cancellation.
- Route-bound unified verification: complete successful Root results can verify read-only diagnostics; Android Intent acceptance remains unverified.
- Pure Kotlin process-death recovery policy and tests.
- Strict bounded task snapshot codec and Android-private AtomicFile storage adapter; codec has JVM unit tests.

## Current limitations

- AtomicFile storage is not yet wired to task lifecycle changes or process startup.
- No grants/challenges, arguments, conversations or Root output are stored in snapshots.
- Startup recovery must never replay operations. RUNNING/VERIFYING and uncertain VALIDATING work become NEEDS_ATTENTION.
- Storage write failure must block dispatch; a capability must not execute before its pre-dispatch state has been durably committed.
- Activity recreation must not be mistaken for process death.
- Storage corruption/unsupported schema must be surfaced, not silently treated as empty history.

## Next priorities

1. Verify CI for the latest exact commit; repair failures before adding more work.
2. Design and implement a serialized task repository that commits snapshots before side effects and after every lifecycle transition.
3. Initialize recovery once per process, not once per Activity recreation; recover metadata only and require fresh validation/authorization.
4. Add storage adapter tests (instrumented or Robolectric) and process-death integration tests.
5. Continue extracting MainActivity responsibilities and add target-device tests.
6. Keep README, ARCHITECTURE, SECURITY and PRODUCT_GAPS aligned with actual implementation.

## Development discipline

- Batch related source, tests and docs into atomic commits.
- Read latest source and blob SHA before edits; use expected-HEAD protection when updating main.
- Run tests/CI after each coherent batch and track the exact commit SHA.
- A green CI run is not target-device validation.
- Report only milestones, CI outcomes, material risks and actions required from the user.
