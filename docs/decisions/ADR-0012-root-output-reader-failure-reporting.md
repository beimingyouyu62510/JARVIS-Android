# ADR-0012: Preserve partial output on Root reader failure

- Status: Accepted
- Date: 2026-12-24

## Context

Root diagnostics capture command output on a dedicated reader thread. If that reader fails after capturing some output, execution must fail closed because the output is incomplete. Previously the failure result retained only the reader exception type. Already captured diagnostic output was discarded, and the generic failure formatter suggested checking KernelSU authorization even though the failure was in output capture.

## Decision

1. Preserve bounded partial output in `RootCommandResult.Failed` when the failure type is `OutputReaderFailure`.
2. Keep the verification outcome as `FAILED`; partial output is diagnostic context, not proof of command completion.
3. Use a failure-specific message that identifies output capture as incomplete and includes any captured partial output.
4. Do not display the generic KernelSU authorization hint for an output-reader failure.
5. Keep other Root failure formatting and the existing output size bound unchanged.

## Consequences

- Users retain useful diagnostic context when output reading fails.
- The message points toward the actual failure boundary rather than incorrectly blaming authorization.
- Partial output remains explicitly incomplete and cannot be verified as a successful task.
- The additional field defaults to an empty string, preserving existing call sites.

## Validation

- JVM tests assert the reader failure retains partial output.
- Formatter tests assert the incomplete-output warning, preserved output and absence of the misleading authorization hint.
- Fast Android CI compiles Android instrumentation sources and runs lint/unit/build/package checks.
- No claim is made about process-tree termination or physical-device behavior by this change.
