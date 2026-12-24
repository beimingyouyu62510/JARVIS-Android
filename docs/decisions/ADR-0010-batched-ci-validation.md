# ADR-0010: Batched CI validation and manual emulator gates

- Status: Accepted
- Date: 2026-12-24

## Context

The repository previously started API 35 emulator instrumentation automatically on every push or pull request touching Android implementation, tests or build configuration. Small sequential commits could therefore start repeated emulator jobs. The fast Android CI did not compile Android instrumentation test sources, allowing stale test references to escape until the expensive emulator workflow.

## Decision

1. Keep a fast push-triggered Android CI for build-relevant changes.
2. Include `compileDebugAndroidTestKotlin` in fast CI. This compiles instrumentation sources without booting an emulator.
3. Make API 35 emulator instrumentation manual-only through `workflow_dispatch`. Run the complete suite after a coherent Android change batch, before milestone acceptance, or when Android framework behavior needs emulator evidence.
4. Batch related implementation, regression tests and documentation into coherent commits. Avoid one commit per tiny related correction.
5. Keep fast CI cancellation for superseded same-ref pushes. Do not cancel an in-progress manual emulator batch because another manual request was queued.
6. Preserve distinct evidence labels: fast CI success is not emulator success, and neither proves physical-device behavior.

## Consequences

- Fewer automatic emulator runs and less repeated emulator startup cost.
- Instrumentation Kotlin compilation errors are caught by every fast CI run.
- Emulator runtime behavior is checked at explicit batch/milestone gates rather than on every intermediate commit.
- Developers must remember to manually trigger the full emulator suite at those gates; the handoff and development-state documents record this requirement.
- This policy reduces redundant execution, not test coverage. The full suite remains required at meaningful validation gates.

## Validation

The first implementation batch must:
- Replace stale `AppLaunched` references in Android instrumentation tests.
- Add `compileDebugAndroidTestKotlin` to fast CI.
- Remove push/pull-request triggers from the emulator workflow while retaining `workflow_dispatch`.
- Verify exact-SHA fast CI and manually triggered API 35 instrumentation separately.
