# Development state

This file is the compact handoff record for future development sessions. Always verify the live `main` HEAD and the CI run for that exact commit before making assumptions.

## Project contract

- Product: a practical Android personal assistant, not a Root command launcher.
- Architecture: hybrid; local deterministic capabilities first, AI provider later.
- Wake word: custom, deferred.
- Autonomous permissions: full long-term ambition, but every capability remains code-defined, risk-checked, authorized and verified.
- Model output is untrusted input; never execute model-generated shell text.
- Keep advanced execution, permission and recovery complexity internal; keep the user experience simple.

## Baseline at start of this development batch

- Branch: `main`
- Verified baseline HEAD: `223a5f98c8513167541927d4e2963a6d008e2be1`
- CI runs #195–#200: all successful.
- Product version: V0.5.0 (internal architecture work does not automatically change the app version).

## Implemented foundation

- Typed capability registry, argument validation and execution routing.
- One-shot authorization grants bound to task, step, capability and arguments.
- Fresh Root preflight evidence and explicit sensitive-log confirmation.
- Task lifecycle orchestration and authorized task coordination.
- Root execution with typed results, timeout, bounded output and cancellation.
- Android Intent dispatch is not misreported as verified completion.
- README and architecture/security/roadmap documentation are maintained bilingually where applicable.

## Current work

- Process-death recovery policy: implemented as a pure Kotlin policy and tests.
- Persistent task storage and startup restoration: not implemented.
- Recovery must never persist or restore grants/challenges, must never auto-replay RUNNING/VERIFYING tasks, and must require fresh validation and authorization before any continuation.

## Next priorities

1. Verify CI for the latest exact commit; repair failures before adding more work.
2. Design crash-consistent persistence (likely DataStore initially, or Room if indexed task history justifies it) without storing sensitive arguments or authorization material.
3. Integrate startup recovery without tying task lifetime to Activity recreation.
4. Add a unified capability verifier; distinguish dispatch evidence from verified user outcomes.
5. Continue extracting MainActivity responsibilities and add target-device tests.
6. Keep README, ARCHITECTURE, SECURITY and PRODUCT_GAPS aligned with actual implementation.

## Development discipline

- Batch related source, tests and docs into atomic commits.
- Read latest source and blob SHA before edits; use expected-HEAD protection when updating main.
- Run tests/CI after each coherent batch and track the exact commit SHA.
- A green CI run is not target-device validation.
- Report only milestones, CI outcomes, material risks and actions required from the user.
