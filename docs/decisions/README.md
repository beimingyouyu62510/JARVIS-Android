# Architecture Decision Records

This index is the navigation point for the numbered ADRs in this directory. It records each document's declared status and scope; it does **not** claim that every implementation requirement is currently complete.

**Status legend**
- **Accepted** — the decision is approved as an architectural constraint. Implementation and validation status must still be checked against current source and exact-SHA evidence.
- **Proposed** — a design proposal only. It does not authorize production permissions, services, user-facing workflows, or autonomous behavior.

**Current operational state:** use [HANDOFF.md](../../HANDOFF.md) for the active work baseline and validation boundaries. Use [PROJECT_AUDIT.md](../../PROJECT_AUDIT.md) as the long-form audit ledger, and dated files under [current documentation audit](../audits/DOCUMENTATION_AUDIT_2026-12-26.md) as point-in-time audit reports. Historical validation notes embedded in an ADR must not be treated as the latest build status.

## Decision inventory

| ADR | Status | Decision |
|---|---|---|
| [ADR-0001](ADR-0001-durable-task-snapshots.md) | Accepted | Durable task snapshot invariants; legal state transitions, write-ahead persistence, no replay. |
| [ADR-0002](ADR-0002-lightweight-engineering-operating-system.md) | Accepted | Lightweight engineering operating model; authoritative sources, small batches, exact-SHA evidence and measured automation. |
| [ADR-0003](ADR-0003-bind-verification-evidence-to-execution-identity.md) | Accepted | Bind verification evidence to task, step, capability and attempt identity. |
| [ADR-0004](ADR-0004-live-trusted-execution-policy.md) | Accepted | Enforce code-owned intent confidence, risk policy and authorization before side effects. |
| [ADR-0005](ADR-0005-process-completion-delivery.md) | Accepted | Process-owned completion mailbox independent of Activity lifetime. |
| [ADR-0006](ADR-0006-authorized-execution-evidence.md) | Accepted | Issue one-shot authorized execution handles and provenance-bound completion evidence. |
| [ADR-0007](ADR-0007-volatile-runtime-fault.md) | Accepted | Preserve last durable state and report process-local runtime/closure faults honestly. |
| [ADR-0008](ADR-0008-safe-eviction-of-unstarted-proposals.md) | Accepted | Evict only unstarted PROPOSED records or eligible terminal history under bounded capacity. |
| [ADR-0009](ADR-0009-android-intent-verification-boundary.md) | Accepted | Intent dispatch is not destination verification; keep unobserved launches unresolved. |
| [ADR-0010](ADR-0010-batched-ci-validation.md) | Accepted | Fast CI plus deliberately batched, separately identified API 35 instrumentation. |
| [ADR-0011](ADR-0011-ai-native-multi-device-agent-direction.md) | Accepted | Long-term user-controlled, model-independent personal-agent direction; single-device task closure comes first. |
| [ADR-0012](ADR-0012-root-output-reader-failure-reporting.md) | Accepted | Preserve partial Root output while reporting reader failure as failure, not success or authorization denial. |
| [ADR-0013](ADR-0013-read-only-recovered-task-history.md) | Accepted | Present recovered tasks as read-only history; never restore execution authority or replay. |
| [ADR-0014](ADR-0014-separate-recovery-review-state.md) | Accepted | Keep user review metadata separate from authoritative execution snapshots and outcomes. |
| [ADR-0015](ADR-0015-explicit-user-handoff-fresh-task.md) | Accepted | User takeover/clarification creates a fresh task identity and fresh authorization path. |
| [ADR-0016](ADR-0016-ai-planning-excludes-root-capabilities.md) | Accepted | Exclude Root capabilities from model-originated proposals, even if read-only. |
| [ADR-0017](ADR-0017-secure-ai-provider-transport.md) | Accepted | Constrain remote AI transport, credential storage, request scope and proposal validation. |
| [ADR-0018](ADR-0018-user-visible-ai-planning.md) | Accepted | Expose narrow, reviewed AI planning without bypassing existing execution controls. |
| [ADR-0019](ADR-0019-optional-app-foreground-observation.md) | Accepted | Optional, opt-in, narrowly scoped foreground observation for app-launch tasks only. |
| [ADR-0020](ADR-0020-session-scoped-accessibility-adapter.md) | Proposed | Future bounded, session-scoped Accessibility workflow contract; no service or production workflow is authorized. |

## Relationship map and reading order

- **Task lifecycle and recovery:** ADR-0001, ADR-0003, ADR-0005, ADR-0006, ADR-0007, ADR-0008, ADR-0013, ADR-0014 and ADR-0015. These are complementary boundaries, not interchangeable descriptions.
- **Authorization and AI:** ADR-0004, ADR-0016, ADR-0017 and ADR-0018. Model proposals remain separate from code-owned authorization.
- **Android dispatch and observation:** ADR-0009 and ADR-0019. The latter is a narrowly scoped optional observer, not semantic in-app completion.
- **Accessibility future direction:** ADR-0020 is Proposed. Existing preparatory code does not change that status or authorize a manifest service, permission prompt or real workflow.
- **Engineering operations and product direction:** ADR-0002, ADR-0010 and ADR-0011.
- **Root diagnostic reporting:** ADR-0007 defines runtime/closure fault semantics; ADR-0012 defines the narrower user-facing handling of output-reader failures. They overlap in subject matter but are not duplicates.

## Maintenance rules

1. Keep one architectural decision per ADR. Do not delete a record merely because implementation has evolved.
2. When a decision is replaced, create a new ADR and link both records in both directions. Do not silently rewrite the old decision.
3. Keep current status and concise decision rationale here. Put changing implementation/CI chronology in the development or audit ledger, not as an ever-growing tail in an ADR.
4. When implementation status changes, append a short dated correction to the ADR only when needed to preserve important context, and link to the authoritative evidence.
5. Review source compliance separately from ADR status. **Accepted does not mean implemented; Proposed does not mean approved for production.**
