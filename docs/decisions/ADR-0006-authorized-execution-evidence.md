# ADR-0006: Bind verification evidence to an authorized invocation

- Status: Accepted
- Date: 2026-12-24
- Scope: V0.5 task execution and verification boundary

## Context

Previously, adapters returned raw results and callers wrapped them with a separately supplied `TaskExecutionIdentity`. Equality checks rejected many stale or cross-task results, but the API still allowed a caller to manufacture a result wrapper around an arbitrary identity. It also left result provenance implicit at the adapter boundary.

## Decision

- A successful authorization flow issues an `AuthorizedExecutionHandle` only after grant consumption, policy approval, and the durable transition into `RUNNING`.
- The handle captures the exact task, step, capability and attempt identity, plus the canonical capability route.
- An adapter completes the handle once with the result type allowed for that route. A second completion or a result from the wrong adapter route is rejected.
- The handle creates a private completion token carried by the evidence. The verifier checks token ownership and consumes verification exactly once before consulting the canonical capability verifier.
- Lifecycle closure continues to use the handle's captured identity; callers no longer provide an independent identity to the verifier.
- If evidence cannot be produced or is rejected after dispatch, the task is closed as `FAILED` rather than left in `VERIFYING`.

## Consequences

- Stale, cross-task, cross-capability, cross-step and cross-attempt evidence cannot be accepted merely by copying identity fields.
- Duplicate completion and replay of the same evidence object are rejected.
- This is an in-process type/API integrity boundary, not cryptographic attestation and not protection against arbitrary malicious code already executing inside the app process.
- Multi-step persistence, adapter-specific platform attestation and Android instrumentation remain future work.
- Current tests are JVM unit tests; CI success does not prove Android process, Activity, Root-manager or device behavior.

## Validation

- JVM tests cover route mismatch, duplicate completion, forged token rejection, cross-task/attempt forgery, and one-time verification.
- Exact-SHA CI is required before this decision is considered build-verified.
