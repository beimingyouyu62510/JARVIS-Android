# ADR-0003: Bind verification evidence to execution identity

- Status: Accepted
- Date: 2026-12-24

## Context

The verifier previously accepted a capability ID alongside a result object. It could confirm that the result type matched a route, but it could not prove that the result belonged to the task, step, capability or retry attempt currently being completed. MainActivity paired these values correctly, but the contract relied on caller discipline and was fragile under future retries, multi-step execution and concurrency.

## Decision

Introduce immutable `TaskExecutionIdentity(taskId, stepId, capabilityId, attemptId)`.

- A trusted lifecycle transition to RUNNING creates a new attempt identity only after authorization succeeds.
- The identity remains attached to the ManagedTask for that attempt and is cleared when the task returns to fresh validation.
- Adapter evidence carries the identity active when the operation was dispatched.
- The verification coordinator rejects evidence whose identity differs from the expected identity.
- The lifecycle coordinator independently checks the identity against the task's currently active attempt before recording verification.
- Dispatch is rejected if the task has no active execution identity.

The current product executes one capability per task, so the step identifier is currently `step-1`. It must become an explicit step record before multi-step execution is enabled.

## Alternatives considered

- Keep passing capability IDs and rely on caller correctness: rejected because the contract does not enforce provenance.
- Add only task ID: rejected because it cannot distinguish capabilities, steps or retries within a task.
- Use a cryptographic signature: deferred; the current threat model is preventing accidental internal misbinding, not defending against malicious arbitrary code already executing inside the app process.
- Persist attempt identity immediately: deferred until the process-level task owner and snapshot integration are implemented together, avoiding an isolated schema change with no live recovery consumer.

## Consequences

- Cross-task, cross-step, cross-capability and cross-attempt evidence reuse is rejected.
- Retry attempts receive distinct identities.
- Verifier and lifecycle layers both enforce identity.
- Current identity is in-memory and single-step; process death recovery and explicit multi-step persistence remain open work.
