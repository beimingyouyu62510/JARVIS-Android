# JARVIS Android — Project Audit

**Status: IN PROGRESS — first-pass architecture/product audit recorded; full audit not complete.**

- Audit baseline: `main` at `c3524832ed357e4689196d035614d1298ca027e6`
- Product version: V0.5.0
- Exact baseline CI: Android CI #209 — successful.
- Repository has no open GitHub issues at the time of this review.
- This document is a durable audit ledger. Continue from the remaining checklist in the next review session; do not treat this first pass as final approval.

## 1. Executive conclusion

The project has **not fundamentally drifted from its core theme**: a simple Android personal assistant that understands user goals, invokes phone capabilities safely, verifies outcomes and hands control back when needed.

There is, however, a clear **implementation balance problem**: the typed capability, authorization and task-policy foundation is becoming sophisticated while the user-visible intelligence and end-to-end task completion remain at prototype level. The current app is primarily a deterministic local command router plus read-only Root diagnostics, not yet an AI agent.

The foundational work is useful and should not be discarded. The correction is to stop adding architecture for its own sake, close the reliability gaps, then deliver a small but genuine end-to-end assistant capability.

## 2. Scope reviewed in this pass

- Repository tree and metadata; main branch and recent CI state.
- README, architecture, security, product gaps, device profile, recovery and development handoff documents.
- Gradle configuration, Android manifest and GitHub Actions workflow.
- Capability registry, typed router, authorization broker/gate/coordinator.
- Task state machine, orchestrator, verifier, recovery policy, snapshot codec/store/repository.
- Local planner and dispatcher.
- Android adapter, Root probe/executor/result handling.
- MainActivity UI/task lifecycle, settings, event logging and KernelSU helper module.
- Existing JVM tests and CI coverage.

This was a source/document audit. It was **not** a local build, static-analysis run outside CI, dynamic security test, APK installation, Android instrumentation run or target-device validation.

## 3. Product direction assessment

### Aligned with the intended product

- User describes a goal; JARVIS should hide internal automation complexity.
- Model output is not execution authority.
- Capabilities are code-owned and typed; arbitrary model-generated shell is not allowed.
- Root is narrowly scoped to fixed read-only diagnostic scripts at present.
- Sensitive log capture requires explicit confirmation.
- Android Intent acceptance is not falsely reported as task completion.
- Logs and recovery snapshots are separated from reusable memory.
- Resource-aware, local-first operation remains the stated direction.

### Product-level imbalance

The current usable product is still limited to opening Settings/apps and running read-only device/Root/KernelSU diagnostics. There is no AI provider, semantic UI observation, multi-step task planner, user handoff/resume UI, persistent memory engine, voice pipeline or cross-app completion loop.

This is acceptable for an early V0.5 foundation, but future work should be judged by whether it brings the assistant closer to completing a real user goal—not by the number of new abstractions or settings screens.

### Roadmap drift

The current PRODUCT_GAPS.md sequence puts Accessibility/human-in-the-loop UI at V0.6, experience storage at V0.7, voice at V0.8 and the hybrid orchestrator at V1.0. This differs from the previously agreed project sequence:

- V0.5: intelligent-agent core and unified capability system.
- V0.6: task orchestration, execution verification and failure recovery.
- V0.7: AI interface and intelligent intent understanding.
- V0.8: memory and skill experience.
- V0.9: cross-app control and enhanced perception.
- V1.0: reliable end-to-end task closure and stability/security.

This is a documentation/product-planning discrepancy, not proof that code has irreversibly gone off course. Reconcile it after the audit; do not let Accessibility or voice work jump ahead of the task and AI foundations without a deliberate decision.

## 4. Findings

Severity guide: **P1** = address before expanding autonomous behavior; **P2** = address before a stable public release or as part of planned cleanup. No confirmed arbitrary-shell execution path was found in this pass.

### P1 — Local planner can execute negated requests

File: `LocalTaskPlanner.kt`

The planner uses substring matching. Phrases such as “不要打开设置” contain “打开设置”; “不要检查 Root” contains “检查 Root”; English “don't open settings” contains “open settings”. These can be routed as positive commands. The current actions are mostly navigation/read-only diagnostics, but this violates the goal-first intent contract and could trigger an unexpected Root prompt.

**Required:** parse intent polarity and command boundaries conservatively; ambiguous, negated, quoted or hypothetical instructions must return UNKNOWN. Add Chinese and English regression tests before expanding the phrase catalogue.

### P1 — Confidence/uncertainty policy is not connected to the live execution path

Files: `TaskExecutionCore.kt`, `AuthorizedTaskCoordinator.kt`, `ExecutionAuthorizationBroker.kt`

`ExecutionPolicy` defines a confidence threshold and handoff behavior, but the live coordinator path shown in this audit requests/consumes authorization and enters RUNNING without calling that policy. The broker distinguishes READ_ONLY from other risks (confirmation), and Root preflight is checked, but the confidence/handoff model is not currently a live gate.

**Required:** decide which trusted component produces confidence and availability evidence; connect a single policy decision before grant consumption/dispatch. Never accept confidence supplied by an untrusted plan/model. Otherwise remove/defer unused scaffolding so docs do not imply a working policy.

### P1 — Snapshot repository is not connected to task execution

Files: `TaskSnapshotRepository.kt`, `TaskSnapshotStorage.kt`, `TaskLifecycleCoordinator.kt`, `MainActivity.kt`

The codec, AtomicFile adapter and transactional repository exist, but current Activity code still constructs a fresh in-memory TaskLifecycleCoordinator. No task lifecycle change is persisted, and no process-start recovery is invoked. Thus task continuity/process-death recovery is not implemented in the running app.

Additional repository invariant gaps:
- A new snapshot can be inserted in any state (including RUNNING/SUCCEEDED) as long as revision is zero; initial PROPOSED/NONE should be enforced.
- Existing updates enforce identity and revision but do not enforce legal TaskStateMachine transitions or valid state/outcome combinations.
- Dispatch evidence can be cleared or rewritten by a later snapshot update.
- The real AtomicFile adapter has no Android instrumentation/process-death test yet; repository tests use a fake store.

**Required:** enforce snapshot invariants first; integrate at process scope; durably save RUNNING before any side effect; fail closed on write/corruption errors; never persist or restore grants/challenges; test real AtomicFile and process death.

### P1 — Task ownership and worker lifetime are Activity-scoped

Files: `MainActivity.kt`, `TaskLifecycleCoordinator.kt`

MainActivity constructs its own TaskLifecycleCoordinator, authorization gate, verifier and single-thread worker. `onDestroy()` calls `worker.shutdownNow()`. Activity recreation therefore destroys that Activity's worker and loses its in-memory task coordinator; a process-level task owner does not exist yet. The UI state and execution state are too tightly coupled.

**Required:** move task/process ownership to an application-scoped component or lifecycle-safe service/repository. Activity recreation must not silently cancel or orphan work. Define cancellation semantics separately from Activity destruction and test rotation, backgrounding, process death and return to foreground.

### P1 — Verification evidence is not bound to a task/attempt

File: `TaskVerificationCoordinator.kt`

The verifier receives a capability ID and evidence type, but the evidence has no task ID, step ID, capability ID or execution-attempt identity. Root evidence for one Root capability could be passed with another Root capability ID and still be accepted because both share a route. MainActivity currently passes the locally paired result, so this is a latent architectural flaw rather than a demonstrated current UI exploit.

**Required:** wrap evidence with immutable task/step/capability/attempt identity and reject any mismatch before changing lifecycle state.

### P1 — No Android instrumentation or target-device regression layer

The CI workflow runs shell checks, Lint, JVM unit tests and Debug APK build. There are no `androidTest` sources, UI tests, connected-device tests or automated Root/KernelSU integration tests. The primary OnePlus 9 Pro / Android 17 profile is documented as user-reported and still requires on-device verification.

The app targets SDK 35 while the documented device runs Android 17. MainActivity uses legacy system-bar color/visibility APIs and no visible WindowInsets handling was found in the reviewed source. Validate edge-to-edge layout and system-bar behavior on the target OS.

**Required:** add Android framework/storage/UI tests where feasible and a repeatable manual device test checklist; explicitly test target Android 17 edge-to-edge behavior.

### P2 — MainActivity is a large mixed-responsibility class

File: `MainActivity.kt` (about 51 KB)

It currently owns view construction, conversation state, command planning, authorization, Root worker management, task state changes, diagnostics presentation, settings and log export. This increases regression risk and makes Activity lifecycle behavior harder to reason about.

**Required:** extract conversation UI/state, task controller, Root work coordinator, settings UI and log UI incrementally. Do not introduce abstraction layers without a real ownership/testing benefit.

### P2 — Development handoff metadata was stale

At audit start, DEVELOPMENT_STATE.md still named commit `4c84fbb` and CI #207 while live main was `c352483` and CI #209.

**Required:** update the baseline at every meaningful handoff and keep this audit ledger linked from it.

### P2 — Placeholder settings can imply capabilities that do not exist

SettingsStore persists a memory mode although no memory engine is implemented; the UI explains this. Root confirmation is fixed/enforced and the stored preference is not a real toggle. These are clearly labelled in parts of the UI, but should remain visibly “planned/policy only” or be hidden until functional.

### P2 — Engineering/release hygiene gaps

- No Gradle Wrapper is committed; builds depend on a locally installed Gradle or CI setup action.
- No LICENSE file or repository license metadata is present. Do not invent a license; owner must choose one.
- CI produces Debug APK and optional module ZIP only; no signed Release build or release verification.
- Workflow action references use major tags rather than immutable commit SHAs.
- No automated dependency vulnerability/SBOM review was observed in the current workflow.
- KernelSU module status marker is not an IPC bridge and may be stale if the module is disabled without uninstalling; keep this clearly described and never treat it as proof of app Root authorization.

### P2 — Diagnostic privacy is consent-based but redaction is best-effort

System log capture is explicitly confirmed and stored privately, with manual export. Redaction patterns cover a few common token/password-like forms but cannot guarantee removal of IP addresses, account identifiers, app-specific secrets or arbitrary personal data in log messages. The existing warning to review before sharing is important and should remain prominent at export time too.

## 5. Positive controls confirmed

- No general-purpose shell capability is registered.
- Root scripts are fixed by capability ID; callers do not supply shell text.
- Capability definitions and argument schemas are code-owned and revalidated before routing.
- Authorization grants bind task, step, capability and normalized argument digest; grants are short-lived and one-shot.
- Root preflight evidence is checked for freshness at request and consumption.
- Sensitive system-log capture has a separate explicit confirmation.
- Snapshot schema is bounded and excludes arguments, conversation, Root output, grants and challenges.
- Recovery policy never resumes RUNNING/VERIFYING work automatically.
- Root output is bounded; timeout/cancellation are represented with typed results.
- Intent acceptance is correctly treated as unverified.

## 6. Audit continuation checklist

The next review must continue from these tasks; do not restart the audit from scratch.

### Phase 2 — Deep code-path and edge-case review
- [ ] Trace every user action from UI entry to capability dispatch and result presentation.
- [ ] Audit Root process concurrency, cancellation races, timeout cleanup, reader-thread lifecycle and output truncation.
- [ ] Audit authorization challenge/grant expiry, replay, identity binding, clock behavior and exception paths.
- [ ] Audit task state transitions, revision semantics, outcome consistency and cancellation races.
- [ ] Audit snapshot codec malformed UTF-8, semantic consistency, AtomicFile rollback and concurrent access.
- [ ] Audit log rotation, retention, redaction, snapshot export and exception-message leakage.
- [ ] Audit Android 15+ / Android 17 edge-to-edge, activity recreation, background execution and package visibility.
- [ ] Cross-check all README, PRODUCT_GAPS, ARCHITECTURE, SECURITY and version claims against source.

### Phase 3 — Test and release readiness
- [ ] Map every production class to its current test coverage and identify untested branches.
- [ ] Inspect CI step results, test count, warnings and artifact metadata.
- [ ] Define a manual OnePlus 9 Pro / crDroid 13 / Android 17 / KernelSU Next test matrix.
- [ ] Review APK/module installation, upgrade, disable, uninstall and recovery behavior.
- [ ] Check resource use, battery/thermal impact and long-running behavior on-device.

### Phase 4 — Final product alignment decision
- [ ] Reconcile the roadmap with the previously agreed V0.5–V1.0 order.
- [ ] Separate essential product capabilities from development-only diagnostics and placeholder settings.
- [ ] Produce a prioritized remediation plan: P0/P1/P2, dependencies, tests and acceptance criteria.
- [ ] Only after the audit is complete, decide which fixes to implement first.

## 7. Audit exit criteria

The audit is complete only when all production code paths, security boundaries, persistence/lifecycle behavior, tests, build/release configuration, device assumptions and product roadmap have been reviewed; every material finding has a severity and acceptance criterion; and the final recommendation clearly distinguishes confirmed defects, latent risks, missing functionality and device-only unknowns.
