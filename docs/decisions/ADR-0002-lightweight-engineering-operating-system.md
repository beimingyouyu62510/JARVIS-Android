# ADR-0002: Adopt a lightweight engineering operating system

- Status: Accepted
- Date: 2026-12-24
- Decision owners: Project owner; implementation and evidence maintained by the AI-assisted development workflow

## Context

JARVIS is a small, owner-led Android project with substantial AI-assisted implementation. It needs the coordination, quality and learning advantages of mature engineering organizations without the overhead of a large-company structure. Current risks include stale handoff notes, long feedback loops, scope drift, repeated manual checks, CI status confusion, and premature feature work ahead of reliability.

## Decision

Adopt the practices in [ENGINEERING_PLAYBOOK.md](../../ENGINEERING_PLAYBOOK.md):

1. Manage work by user outcomes and risk, not code volume.
2. Maintain one authoritative source for vision, roadmap, audit findings, decisions and current handoff.
3. Limit mainline implementation to one active coherent batch; parallelize independent research, not conflicting code edits.
4. Require Ready/Done criteria, small batches, exact-SHA CI evidence and explicit device-validation status.
5. Use risk-tiered test gates and stop-the-line on red CI or security regressions.
6. Record durable architecture/security/persistence decisions as ADRs.
7. Measure delivery bottlenecks and automate repeated toil; establish a baseline before setting targets.
8. Reassess the single largest bottleneck at each meaningful milestone.

## Alternatives considered

- **Copy a full enterprise Scrum process:** rejected; ceremony and role overhead would exceed the project's scale.
- **Maximize parallel AI agents and commits:** rejected; shared-file and mainline races can create rework and make provenance harder to verify.
- **Prioritize feature output over reliability:** rejected; JARVIS executes privileged actions and must preserve authorization, verification and recovery invariants.
- **Adopt all enterprise tooling immediately:** rejected; tooling is only useful when it removes a measured bottleneck.

## Consequences

### Positive

- More predictable scope and fewer unrelated changes per commit.
- Faster and clearer feedback from deterministic tests and exact-SHA CI.
- Reduced risk of false completion claims and undocumented architecture drift.
- Repeated manual work becomes visible and eligible for automation.
- Product value and engineering reliability remain balanced.

### Trade-offs

- Strict small batches may make large features appear to progress in smaller visible increments.
- Some device-specific assurance remains manual until instrumentation infrastructure exists.
- Metrics initially provide a baseline rather than immediate performance targets.

## Review triggers

Revisit this decision if the project gains multiple active human contributors, multiple independently maintained modules, a release cadence requiring parallel streams, or evidence that the current single-batch WIP limit is the dominant bottleneck.


## Complexity governance addendum — 2026-12-26

Treat accumulated complexity as an ongoing engineering risk, not merely a documentation-cleanup concern. New capabilities must justify their continuing maintenance, reliability, security, privacy, resource and user-experience costs.

Apply the existing lightweight operating model across documentation/knowledge, code and architecture, tests/evidence, dependencies/technical debt, permissions and execution safety, logs/runtime data, AI collaboration, and product/operational scope.

- Maintain one canonical home for each current fact; preserve historical decisions and evidence.
- Prefer small deterministic checks in existing GitHub Actions. Use reports for subjective signals such as duplication or architectural drift; do not auto-delete or rewrite based on heuristics or age.
- Turn confirmed recurring defects into regression tests, static invariants or concise preventive rules.
- Require owner review for ADRs, security/permission policy, authorization, persistence, privacy, autonomous execution and historical-evidence deletion.
- Establish a baseline before setting complexity metrics or thresholds. Every new governance gate must have a clear failure reason, bounded runtime and low maintenance cost.
- Do not add a separate management layer or service when the current repository, CI and review workflow can do the job.

The phased scope and automation boundaries are maintained in [the documentation and complexity audit](../audits/DOCUMENTATION_AUDIT_2026-12-26.md#long-term-complexity-governance). This extends the existing lightweight engineering system; it does not authorize broad process overhead or feature expansion.
