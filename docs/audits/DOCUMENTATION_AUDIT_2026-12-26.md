# Documentation Audit — 2026-12-26

> Status: interim findings. This is not a claim that every Markdown file, ADR, link, or historical record has been exhaustively reviewed. The audit compares the PR #1 source baseline `7564244c6e3369510d211aa45e550d16e6e61434` with the original PR #3 policy-document content baseline `f8d08994b0027dc71fe432c211201f49ebd317f8`. PR #3's review-workspace branch has since advanced beyond that initial checkpoint; its live head is tracked by GitHub metadata. Do not confuse a moving review-workspace head with the original policy content baseline.

## Scope and method

Reviewed the project entry and core product/architecture/process documents, collaboration charter/protocol and review materials, audit/state documents, plus PR metadata. A first-pass inventory and semantic review of all 20 ADRs is now recorded below. Full source-compliance review for every ADR, strategy-document review, and repository-wide internal-link/inbound-reference resolution remain outstanding.

Classifications:
- **Confirmed:** directly supported by inspected repository content or current PR metadata.
- **Needs verification:** evidence is incomplete or a previous interpretation was corrected.
- **Historical:** valid as a dated record but must not be presented as current state.

## Findings

| ID | Severity | Status | Finding and action |
|---|---|---|---|
| D-01 | P1 | Sync PR opened; pending review | PR #1 source baseline contains the legacy GPT/Grok protocol; PR #3 contains the canonical GPT/Claude/Mistral charter/protocol. Opened docs-only PR #5 from exact PR #1 head `7564244...`, copying only the two canonical policy files from PR #3's separate head. It remains Draft/unmerged; do not claim the source branch is synchronized until review and merge are authorized. Review assignments continue to pin code and policy refs separately. |
| D-02 | P1 | Confirmed | README validation table was stale (CI #336 / SHA `c1ff14...`) while PR #1 had later exact-SHA CI and instrumentation successes. README has now been updated on this docs branch to cite runs `51922255971` and `51922255968` for SHA `7564244...`. |
| D-03 | P1 | Needs verification | Earlier concern that TASK_RECOVERY.md described recovery UI integration as incomplete was not substantiated by the inspected current file. Do not treat as a confirmed defect; inspect all cross-references before closing. |
| D-04 | P1 | Confirmed | Review materials use multiple legitimate baselines: original findings at `7c4d09...`, current-head recheck/task briefs at `7564244...`, and design artifact blob `275b42...`. Label these as discovery, current review, and design-artifact refs; do not conflate them. |
| D-05 | P1 | Authority clarified on this branch; link audit pending | HANDOFF is the live operational source; PROJECT_AUDIT is the long-form chronological ledger; COMPREHENSIVE_AUDIT_2026-12-25 is a dated snapshot; DOCUMENTATION_AUDIT is the current documentation/complexity audit. The headers and HANDOFF source map now state this hierarchy. Repository-wide inbound-link verification remains open. |
| D-06 | P2 | Clarified on this branch; compliance review pending | ARCHITECTURE now labels the core layer list as target architecture and adds a current implementation snapshot distinguishing shipped foundations, narrow user-facing scope, optional observation, preparatory Accessibility scaffolding and unimplemented roadmap features. Full source-to-doc review remains open. |
| D-07 | P2 | Corrected on this branch | PRODUCT_GAPS.md is now a concise user-outcome register with explicit `[ ] / [~] / [x]` semantics and separate product priority versus validation status. Detailed approval-provenance designs, source traces and dated CI history remain in DEVELOPMENT_STATE.md. The file was reduced from 33,578 to 7,679 characters; no unique current product gap was intentionally discarded. |
| D-08 | P2 | Confirmed | HANDOFF.md (72,564 characters) duplicates large amounts of dated implementation, CI, and decision history already recorded in DEVELOPMENT_STATE.md and other logs. It has been replaced on this branch with a concise operational handoff; the historical record remains in DEVELOPMENT_STATE.md. |
| D-09 | P2 | Confirmed | README describes the project as open/publicly collaborative while explicitly noting that no LICENSE exists. Keep the factual license warning; do not imply that public visibility grants reuse rights. A license choice remains a product-owner decision. |
| D-10 | P1 | Corrected | PR #1 description has been replaced with one concise current snapshot pinned to head `7564244...`, exact CI/instrumentation runs, five source-confirmed P2 findings, the evidence limitation and device boundary. The contradictory historical status blocks were removed from the PR body; the dated evidence remains in project records. |
| D-11 | P1 | Partially corrected | Added `docs/ai-collaboration/REVIEW_ENTRY_INDEX.md` on PR #3 with exact source/policy/design refs, reports, G0/G1 gates and branch assignments. Corrected the register and PR body to disclose that Mistral's original report file is missing from the current repository snapshot; GPT cross-check 002 preserves the six findings, but the original report artifact remains an archival gap. |
| D-12 | P2 | Confirmed | README and HANDOFF repeated detailed validation history and boundaries. README's validation section is now reduced to the latest exact-SHA evidence; HANDOFF now points to DEVELOPMENT_STATE for historical detail. |
| D-13 | P2 | Partially resolved | Exact section comparison confirmed that multiple dated approval-provenance and task-lifecycle reviews in PRODUCT_GAPS were byte-for-byte duplicates of DEVELOPMENT_STATE. Those repeated engineering diaries were removed from PRODUCT_GAPS; the more complete broker-proof implementation record remains in DEVELOPMENT_STATE. Exact duplication between AUTONOMOUS_EVOLUTION_BATCH_LOG and DEVELOPMENT_STATE has also been addressed: 20 identical sections (49,342 characters) were replaced in the batch log with links to the canonical DEVELOPMENT_STATE entries, reducing the log from 121,451 to 79,137 characters. A further comparison found no exact shared section headings between DEVELOPMENT_STATE and PROJECT_AUDIT; one identical recovery-store checkpoint in PROJECT_AUDIT was replaced with a link to TASK_RECOVERY. A near-duplicate test-isolation entry in the batch log was reduced to its process lesson plus a link. Remaining semantic duplication still needs a controlled cross-reference audit. TASK_RECOVERY now explicitly distinguishes its current normative contract from dated historical checkpoints. |
| D-14 | P2 | Corrected on this branch; broader audit pending | The 20-file ADR directory had no index, and several decision files carried stale implementation/validation statements or growing chronological implementation diaries. Added an ADR index; appended dated corrections to ADR-0001/0005/0019/0020; extended ADR-0002 with the approved complexity-governance principle. No decision history was deleted. |
| D-15 | P2 | Corrected on this branch; remaining strategy audit pending | Clarified the strategy-document hierarchy: ENGINEERING_EFFICIENCY_EVOLUTION is the parent process policy; AUTONOMOUS_EVOLUTION_OPERATING_PROTOCOL is the operational procedure; PROJECT_HEALTH_REVIEW_CADENCE owns the schedule; AUTONOMOUS_EVOLUTION_BATCH_LOG records process learning; DEVELOPMENT_STATE owns technical implementation/validation detail. Removed the duplicate/stale 10-round phase and batch-sizing copies from the operating protocol, fixed section numbering and labeled dated project/delivery assessments as snapshots. |

## Changes made on this docs-only branch

1. Replaced the oversized HANDOFF with a short operational handoff: current refs, exact validation, safety boundaries, blockers, next actions, and a source-of-truth map.
2. Replaced the stale README validation table with the latest verified exact-SHA CI and API 35 instrumentation evidence.
3. No production code, permission, authorization policy, persistence behavior, or user data was changed.
4. No historical audit, ADR, or incident record was deleted.

## Consolidation policy

- Keep one canonical home for each *current* fact; use links elsewhere.
- Preserve dated evidence and decisions. Mark superseded guidance rather than silently rewriting history.
- Delete a duplicate file only after checking inbound links, unique content, and whether it is an evidentiary record.
- Do not combine product priority, engineering severity, and validation status into one ambiguous label.
- Do not label static source findings as dynamically reproduced defects.
- Do not infer physical-device validation from emulator CI.

## Long-term complexity governance

> **Engineering principle:** JARVIS must continuously control the complexity it accumulates. New capabilities are not considered healthy progress if they create disproportionate maintenance, security, operational, or collaboration burden.

This is a governance direction recorded for phased implementation; it does **not** mean that all checks or automation below already exist.

### Scope

Apply the same lifecycle discipline across the project, not only to Markdown:

1. **Documentation and project knowledge:** canonical ownership, duplicate/conflict detection, stale-state review, link integrity, and preservation of decision/incident evidence.
2. **Code and architecture:** identify dead or duplicated code, oversized classes/functions, unnecessary abstractions, dependency tangles, and drift between documented architecture and implementation.
3. **Tests and validation evidence:** identify redundant, flaky, obsolete, or low-value tests; map critical behavior to tests; distinguish JVM, emulator/instrumentation, and physical-device evidence.
4. **Dependencies and technical debt:** track deprecated or vulnerable dependencies, unnecessary libraries, abandoned workarounds, and temporary compatibility code that has become permanent.
5. **Permissions and execution safety:** continuously check least privilege, capability registration, approval-to-execution binding, lifecycle/revocation consistency, and fail-closed behavior. This is safety-critical and must not be weakened for convenience.
6. **Logs and runtime data:** define retention and rotation, separate ordinary diagnostics from security/audit evidence, redact sensitive data, and control resource overhead.
7. **AI collaboration and review knowledge:** pin source/policy refs, preserve reviewer independence, prevent conflicting edits, record evidence and decisions once, and turn confirmed recurring mistakes into preventive rules.
8. **Product and operational complexity:** assess whether each proposed feature improves the assistant's core user outcome enough to justify its ongoing UI, permission, battery, reliability, support, and maintenance costs.

### Phased rollout

| Phase | Focus | Intended outcome |
|---|---|---|
| A — current documentation audit | Canonical document ownership, duplicate/history cleanup, AI collaboration records, and recurrence-prevention rules | Reduce knowledge drift without losing evidence; establish a reliable project handoff |
| B — engineering foundations | Code complexity, test quality, dependency inventory, architecture drift, and static checks | Detect maintainability regressions early using existing CI where practical |
| C — capability/execution development | Permission, approval, execution, cancellation, recovery, and evidence lifecycle invariants | Make security and reliability constraints executable as tests and review gates before expanding autonomy |
| D — runtime maturity | Log/data retention, operational diagnostics, resource overhead, and dependency maintenance automation | Keep long-running behavior supportable without turning the product into a monitoring dashboard |

### Automation and safety boundaries

- Prefer existing GitHub Actions and lightweight scripts; do not introduce a new service or management platform when an existing check is sufficient.
- Automatically block objective, deterministic failures where the rule is well-defined (for example, malformed Markdown or broken local links).
- Use reports or review suggestions for subjective signals (possible duplication, stale content, excessive complexity, architectural drift); do not auto-delete or rewrite based only on age, file count, or heuristic similarity.
- Require human review for ADR changes, security/permission policy, authorization behavior, persistence, privacy, autonomous execution, and deletion of historical evidence.
- Every new gate must have a clear failure reason, bounded runtime, and documented way to resolve or waive a false positive. Governance cost must remain lower than the maintenance cost it prevents.
- Convert confirmed recurring defects into a regression test, static invariant, checklist, or documented rule where feasible; link the prevention mechanism to the original incident rather than copying its full narrative.

### Health signals to track

Use a small trend-oriented set rather than a large scorecard: broken internal links; unresolved duplicate/conflicting canonical facts; stale current-state claims; unowned or unexplained architecture drift; flaky/obsolete tests; dependency/security alerts; repeated incidents without preventive coverage; and governance checks that add disproportionate CI time or maintenance burden. Thresholds should be set only after collecting a baseline.



## ADR inventory and first-pass semantic audit

The exact source baseline `7564244c6e3369510d211aa45e550d16e6e61434` contains **20 numbered ADRs** in `docs/decisions/`. The directory had no index file; this batch adds [docs/decisions/README.md](../decisions/README.md) as the navigation and status entry point. The index lists the declared status and scope without equating acceptance with implementation completion.

| ADR | Declared status | First-pass disposition |
|---|---|---|
| 0001 — Durable task snapshot invariants | Accepted | Decision remains foundational. **Stale implementation statement found:** its Consequences section says the repository is not wired into the live coordinator/process owner, but source at the audited SHA shows `JarvisApplication` creates process-owned `TaskRuntime`, `TaskRuntime` initializes `AtomicFileTaskSnapshotStore` and supplies the repository to `TaskLifecycleCoordinator`, and `MainActivity` reads retained snapshots. Correct the dated implementation note without rewriting the original decision. |
| 0002 — Lightweight engineering operating system | Accepted | Existing home for the engineering operating model: one authoritative source, small batches, exact-SHA evidence, measured automation and reduced toil. Extend this decision with the approved complexity-governance principle rather than creating a separate management framework. |
| 0003 — Bind verification evidence to execution identity | Accepted | Foundational identity/provenance rule. Its one-step/process-local limitations remain explicit; no supersession identified. |
| 0004 — Live trusted execution policy | Accepted | Core authorization-policy rule; the root audit records its live enforcement and corresponding regression evidence. Keep code-owned confidence/risk and pre-side-effect policy enforcement. |
| 0005 — Process completion delivery | Accepted | Process-local mailbox and Activity replacement behavior. Clarify that mailbox payload is volatile while terminal snapshot history is separately projected read-only under ADR-0013. |
| 0006 — Authorized execution evidence | Accepted | Complements ADR-0003: the handle/token enforces provenance at adapter completion, while execution identity binds the task attempt. Not a duplicate. |
| 0007 — Volatile runtime fault | Accepted | Durable-closure uncertainty and Root output-reader lifecycle. |
| 0008 — Safe eviction of unstarted proposals | Accepted | Narrow capacity rule; only safe unstarted proposals/eligible terminal history may be evicted. |
| 0009 — Android Intent verification boundary | Accepted | Dispatch is not destination completion. ADR-0019 is a narrow opt-in refinement for foreground observation, not a replacement. |
| 0010 — Batched CI validation | Accepted | Fast CI and manually batched API 35 instrumentation; evidence classes remain distinct. |
| 0011 — AI-native multi-device agent direction | Accepted | Long-term direction only. It explicitly prioritizes a trustworthy single-device loop; no multi-device implementation is claimed. |
| 0012 — Root output-reader failure reporting | Accepted | Narrow user-facing treatment of partial output. Related to ADR-0007 but distinct: ADR-0007 covers runtime/cleanup semantics; ADR-0012 covers failure presentation and avoids misleading authorization messaging. |
| 0013 — Read-only recovered task history | Accepted | Read-only projection of durable history; no restoration/replay. Complements ADR-0014/0015. |
| 0014 — Separate recovery review state | Accepted | User review metadata remains separate from authoritative execution outcome. |
| 0015 — Explicit user handoff, fresh task | Accepted | Clarification/takeover creates a new task identity and fresh validation/authorization. |
| 0016 — AI planning excludes Root capabilities | Accepted | Defense-in-depth restriction for model-originated proposals; read-only does not mean unprivileged. |
| 0017 — Secure AI provider transport | Accepted | Transport, credential and request-scope boundary. Recheck current provider implementation separately before changing provider policy. |
| 0018 — User-visible AI planning | Accepted | User-facing configuration/review flow; complements transport security in ADR-0017. |
| 0019 — Optional app foreground observation | Accepted | Decision remains narrow and opt-in. **Documentation drift found:** its long appended implementation chronology ends with two API 35 test failures and a correction marked not rerun, while the later exact current source SHA `7564244...` has successful full API 35 instrumentation run `51922255968`. The old checkpoint must be retained as historical, then superseded by a concise current validation note. The ADR also contains a long sequence of implementation diary entries better owned by the development/audit ledger. |
| 0020 — Session-scoped Accessibility adapter | Proposed | Proposal only. Existing preparatory code-owned catalog/session/ticket scaffolding does not change the status: production catalog is empty; no AccessibilityService, manifest service permission, user enablement flow, UI inspection or concrete workflow is authorized. Its appended implementation chronology is lengthy and should be summarized/linked rather than allowed to grow indefinitely. |

### Cross-ADR structure findings

- No explicit supersession chain was identified in this first pass. The records are mostly complementary contracts; do not merge them merely because they touch the same lifecycle.
- ADR-0003 and ADR-0006 cover related but different evidence boundaries (identity binding versus authorized adapter completion).
- ADR-0007 and ADR-0012 cover related but different failure layers (runtime/cleanup truth versus user-facing output-reader failure).
- ADR-0009 and ADR-0019 cover dispatch-verification policy and one permitted narrow observer, respectively.
- ADR-0013, ADR-0014 and ADR-0015 cover recovered history, separate review metadata and fresh user intent, respectively.
- ADR-0017 and ADR-0018 cover transport security and user-facing planning; neither authorizes a broader proposal allowlist.
- ADR-0011 is aspirational product direction, not a reason to expand the current milestone into multi-device work.
- ADR-0020 remains Proposed despite preparatory code. Proposal status must not be interpreted as production authorization.

### ADR audit actions

1. Add and maintain the ADR index (completed in this branch).
2. Append dated implementation corrections to ADR-0001 and ADR-0019; preserve their earlier text as historical context.
3. Clarify the volatile-mailbox versus durable terminal-history boundary in ADR-0005.
4. Add the approved long-term complexity-governance rule to ADR-0002, reusing its existing lightweight engineering governance decision.
5. Keep ADR-0020 Proposed; move or summarize its changing implementation chronology only after verifying all referenced evidence.
6. Run a repository-wide reference check before any ADR deletion, renumbering or relocation. No ADR has been deleted or renumbered in this audit.
7. Complete source-compliance review for the remaining ADRs before declaring the ADR audit closed.

## Remaining work

1. Complete ADR-to-source compliance checks and repository-wide inbound-reference checks; the first-pass inventory/status map is now in the ADR index.
2. Reconcile PRODUCT_GAPS with current source and validation evidence.
3. Audit ARCHITECTURE, SECURITY, TASK_RECOVERY, strategy documents, and all historical status references.
4. Synchronize the role charter/protocol from PR #3 into the canonical source branch through a reviewed change.
5. Review PR #5's canonical role-charter/protocol sync; source-branch policy remains legacy until PR #5 is accepted and merged. Recover/archive Mistral's original report only if its source artifact is available; otherwise preserve the explicit missing-artifact note.
6. Establish baseline complexity/health signals before adding broad automated gates; implement deterministic, low-noise checks incrementally.
7. Finish the repository-wide link graph and verify all proposed consolidation candidates before removing anything. No ADR or audit evidence should be deleted solely to reduce file count.


## Project-specific mechanism gap assessment — proposed additions

> Status: architecture and governance recommendations from the current documentation/source review. These are **not all approved implementation tasks** and must not be represented as existing controls. Add only the smallest mechanism needed at the phase where its risk becomes real.

### Existing mechanisms to retain rather than duplicate

The repository already defines and partially implements task-state invariants, durable snapshots, conservative recovery/no replay, a typed capability registry, authorization broker and one-shot proofs, task/step/attempt-bound evidence, risk-tiered quality gates, failure-injection/regression practices, exact-SHA validation, bounded local logs, and an explicit target architecture. Do not create parallel registries, approval systems, incident databases, quality dashboards or AI management layers.

### Gaps worth closing

| Priority / timing | Mechanism | Current evidence and gap | Project-fit recommendation |
|---|---|---|---|
| **P1 — immediate security review** | **Trusted vs untrusted CI boundary** | `.github/workflows/android-ci.yml` currently grants workflow-wide `contents: write`, checks out PR-head code, and injects persistent Debug/Release signing secrets before Gradle executes. The PR build then runs repository-controlled Gradle/build logic. Same-repository PRs can receive repository secrets; this unnecessarily exposes signing material and a write-capable token to code under review. No credential compromise is asserted. | Split PR validation from trusted main/release publishing. PR jobs: read-only or no write token, `persist-credentials: false`, no persistent signing secrets, ephemeral debug signing only. Trusted, reviewed main/manual release job: narrowly scoped `contents: write` only for publishing and signing secrets only in the publishing/build step that needs them. Review every workflow permission and secret exposure before further expanding AI-assisted contributors. |
| **P1 — before adding state-changing capabilities** | **Complete capability contract, incrementally** | Current `CapabilityDefinition` contains ID, route, risk, argument names, Root requirement, timeout, output cap and idempotency. The product architecture also expects permission/data scope, preconditions/postconditions, cancellation/concurrency, verifier, recovery/compensation and platform compatibility; these are not yet all represented in the current registry contract. | Extend the existing registry, not create another framework. Add a field only when a real capability needs it; make the broker, adapter and verifier consume the same definition. Require each new capability to state: data read/written/egress, permission, side-effect/idempotency class, timeout/cancel behavior, independent success evidence, uncertainty outcome and supported environment. |
| **P1 — before background/autonomous execution** | **One obvious global pause / emergency stop** | Per-task cancellation and bounded execution concepts exist, but a single user-facing control that pauses all autonomous work, blocks new dispatch, cancels supported in-flight work and invalidates ephemeral sessions is not established as a complete product mechanism. | Add one simple pause/stop control when background or multi-step autonomy is introduced. It must be enforced centrally in the broker, not only hidden in UI state. It must not pretend to reverse an already-dispatched external side effect; such work remains uncertain and is reported honestly. No dashboard or elaborate automation console. |
| **P1 — before memory, voice capture or broader perception** | **Data lifecycle and privacy inventory** | Security policy describes local-first handling and current bounded logs; task snapshots intentionally omit sensitive payloads. A single operational inventory mapping each data type to collection trigger, location, retention, export, deletion, cloud egress and permission/revocation behavior is not yet established for future memory/voice/perception. | Maintain a compact data-flow/retention table in the existing security document. Add schema/field allowlists and redaction tests for logs; do not rely on regex redaction alone. Keep raw conversation, screen content, credentials, OTPs and Root output out of reusable memory. Add user-visible inspect/export/delete semantics before persistent memory ships. |
| **P1 — current milestone acceptance** | **One end-to-end device acceptance contract** | Unit and API 35 emulator/instrumentation coverage is substantial, but the real OnePlus 9 Pro / crDroid Android 17 journey remains unverified. The product gap register already records the integrated launch/consent/foreground-observation/cancel/recovery run as outstanding. | Define one repeatable golden journey plus critical negative paths on the actual target device. Record device/ROM/build, app SHA, KernelSU state, permission state, scenario, result and logs. Keep emulator, device and user-journey evidence separate. Extend to a second ROM/device only when a real compatibility target is chosen. |
| **P2 — before wider distribution** | **Release and recovery acceptance** | Signing separation and direct APK/KernelSU ZIP packaging exist, but package layout/build success alone does not prove upgrade, uninstall, rollback or recovery from a failed module installation. | Use a short release gate: artifact SHA-256 and source SHA, signer continuity, clean install, upgrade over prior version, app-data preservation, module install/upgrade/uninstall, failure recovery and known rollback path. Do not create a release-management platform. |
| **P2 — as AI providers and remote planning expand** | **Provider failure isolation and bounded degradation** | Current narrow AI planning and explicit cloud opt-in exist. A general provider-independent policy for timeouts, cancellation, bounded retries/cost, offline fallback and provider failure isolation should be made explicit before adding more providers or multi-step plans. | Keep deterministic local policy/execution available when a model/network fails. Model failure must never trigger a less-safe route or bypass user confirmation. Retry only pure planning requests within a small budget; never blindly retry an external side effect. |
| **P2 — before voice/wake-word/proactive features** | **Internal resource budgets** | The architecture names a resource manager, but always-on microphone, continuous perception and proactive work are explicitly deferred. | Before those features, define internal CPU/memory/battery/thermal/network budgets, event-driven operation, foreground/background limits, quiet periods and graceful degradation. Do not turn this into a battery-monitor UI or continuous polling system. |
| **P2 — lightweight ongoing hygiene** | **Dependency and workflow supply-chain maintenance** | CI uses external GitHub Actions and Gradle dependencies; no single compact recurring review is evidenced in the inspected workflow/docs. | Add low-noise automated update/security alerts for Gradle dependencies and Actions, with human-reviewed updates and exact-SHA CI. Pin Actions to immutable SHAs when practical and maintain readable version/update metadata. Avoid a heavy SBOM platform until release/distribution needs justify it. |
| **P3 — after user takeover becomes frequent** | **Evidence-based learning loop** | The architecture defines user takeover and validated experience, and a compact experience data type exists; a complete user-confirmed promotion/expiry/conflict/correction workflow is not yet a shipped product capability. | First collect only task-local feedback. Promote a correction to stable preference or reusable procedure only after explicit user confirmation and repeatable evidence; bind procedures to app/version and expire stale validation. Learning must never grant permissions or expand authority. |

### Adoption order and non-goals

1. Review and isolate CI secrets/token permissions first; this is a concrete security boundary, not optional process polish.
2. Keep the current app-launch vertical slice as the acceptance target; complete target-device evidence rather than starting a second workflow.
3. Before new state-changing capabilities, complete the existing capability contract and ensure cancellation, idempotency, independent verification and uncertain-outcome handling are defined together.
4. Before background autonomy, voice or broader perception, add the central pause/revocation path and internal resource budgets.
5. Before persistent memory or cross-device sync, define the data lifecycle and evidence-based learning rules.
6. Add only lightweight dependency/release checks when distribution scope justifies them.

**Explicitly do not adopt now:** microservices, a generic plugin marketplace, a second agent orchestrator, a multi-agent management hierarchy, a large metrics/quality dashboard, numerical process scorecards, always-on screen monitoring, broad Accessibility automation, automatic self-modification, or a separate incident/knowledge platform. These add more complexity than value at JARVIS's current scale.

The goal is not to maximize the number of mechanisms. It is to close the few missing safety and delivery loops at the point where JARVIS actually needs them.


### Follow-up: CI trust boundary remediation opened

- The concrete CI trust-boundary finding above was implemented as a separate draft code PR: [PR #6 — isolate PR CI from trusted release signing](https://github.com/beimingyouyu62510/JARVIS-Android/pull/6).
- Exact reviewed candidate head at this audit update: `84985cbe2fd7995ff2511d2dd86c71e8b8996ba0`.
- PR validation now has workflow-level `contents: read`, no persistent signing secrets, and checkout credential persistence disabled.
- Trusted release signing is isolated to a manually dispatched main-only workflow build job; repository write permission is confined to a separate artifact-publishing job.
- PR #6 targets the existing code-integration branch `work/ai-transcript-process-recovery`, not `main`. Existing workflow pull-request branch filters target `main`, so no PR-triggered Actions run is currently recorded for PR #6. Do not describe this candidate as CI-validated. The PR body records this validation boundary; a trusted validation path must be confirmed before integration.
- Release workflow execution remains untested because it is intentionally restricted to main and requires the repository's signing secrets.
- No evidence indicates that signing credentials were compromised; the finding was excessive exposure surface, not a confirmed incident.

### Follow-up: capability contract source audit

Reviewed the capability registry, execution router, authorization gate, Android adapter, verification coordinator, task execution policy and recovery policy at code baseline `7564244c6e3369510d211aa45e550d16e6e61434`.

**Confirmed current boundaries:**

- `CapabilityRegistry` is the code-owned canonical source for capability ID, route, risk, argument names, Root requirement, timeout, output cap and idempotency.
- `CapabilityExecutionRouter` revalidates the registry definition and rejects non-canonical invocation metadata before dispatch.
- `AuthorizedCapabilityGate` composes routing with one-shot authorization; a grant must be consumed against the same task/step/capability/arguments immediately before dispatch.
- `TaskVerificationCoordinator` requires one-shot invocation-bound evidence and checks the registered route before selecting a verifier.
- `TaskRecoveryPolicy` intentionally preserves terminal history, cancels eligible pre-dispatch work and sends uncertain in-flight work to attention; it never replays a capability.

**Gap:** Android result support remains keyed by hard-coded capability IDs inside `AndroidIntentCapabilityVerifier`, while the registry does not yet describe the verifier/result contract. The registry also does not yet express the complete data-scope, precondition/postcondition, cancellation/concurrency and compensation contract envisioned for future state-changing capabilities. This is a bounded maintainability/extension gap for the current narrow capability set, not evidence of an authorization bypass or current unsafe behavior.

**Action:** Added a lightweight capability onboarding gate to the root `ENGINEERING_PLAYBOOK.md`. It requires explicit data scope, permission/consent, side-effect/idempotency, timeout/cancellation/concurrency, independent verification, uncertainty/recovery and platform support for each new state-changing capability. It deliberately extends the existing registry incrementally and does not introduce another framework. A shared verifier contract should be implemented only when a real new capability makes the current ID mapping a concrete source of drift.

No production source changed in this follow-up. No new runtime behavior or capability was authorized. Source review is bounded to the listed files and exact code baseline; it is not a complete ADR-to-source compliance audit.

### Follow-up: task lifecycle, foreground observation and process-recovery trace

Reviewed the app-launch closure path, task lifecycle coordinator, snapshot repository/recovery policy, process-owned completion mailbox, foreground observer, and the accepted ADR-0003/ADR-0006 contracts against code baseline `7564244c6e3369510d211aa45e550d16e6e61434`.

**Trace confirmed:**

1. Authorization issues an `AuthorizedExecutionHandle` only after one-shot grant consumption, policy approval and durable `RUNNING` transition.
2. Android Intent dispatch is performed by the platform adapter. Its result explicitly describes dispatch, not destination-task completion.
3. The closure worker persists `VERIFYING` before querying UsageEvents when foreground verification is enabled. Usage Access is rechecked during polling; unavailable, revoked or timed-out observation does not become positive evidence.
4. The verifier checks the invocation's private one-shot completion token and canonical route. An app launch is marked `VERIFIED` only when a matching foreground event is observed no earlier than the actual dispatch timestamp. Otherwise it becomes `NEEDS_ATTENTION`; opening Android Settings is also not represented as verified completion.
5. Lifecycle transitions persist before the in-memory orchestrator publishes them. If final closure persistence fails, the durable snapshot remains at its last committed state and the UI is warned not to retry blindly.
6. Completion UI delivery is process-owned and Activity listeners are weakly held; pending results remain in the mailbox until an active Activity acknowledges them. This protects Activity recreation, not process death.
7. On process restart, snapshots are validated and recovered before use. In-flight/ambiguous states become `NEEDS_ATTENTION`; no capability is replayed. Recovery review feedback is separate metadata and cannot change the execution result or authorize retry.

**No confirmed lifecycle safety defect found in this bounded trace.** The implementation is conservative where outcome is uncertain. This does not establish device-level reliability: the UsageEvents API, permission revocation, Activity transitions, process kill and Root-manager behavior still require physical-device acceptance on the target OnePlus/crDroid environment. The existing API 35 emulator instrumentation is not equivalent to that device test.

**Remaining bounded limitations:**

- Completion mailbox and authorization handles are process-local; after process death, only the privacy-minimized snapshot survives. This is intentional and documented, but means the UI cannot reconstruct rich completion evidence.
- The foreground signal proves only that the requested package entered foreground, not that an in-app workflow completed or that the user remained on the intended screen.
- The foreground closure uses a dedicated daemon thread rather than the process worker executor. Current polling is bounded (maximum 10 seconds by observer contract) and no side effect is replayed; revisit concurrency/resource coordination before adding long-running or parallel capabilities.
- The snapshot write-ahead timestamp is the durable RUNNING boundary, while the observer uses the adapter's actual Intent-dispatch timestamp. Keep those meanings distinct in future schema/documentation changes.

No production source changed. No runtime behavior was changed or authorized by this audit. This is a bounded source trace, not a full device acceptance or complete ADR compliance audit.
