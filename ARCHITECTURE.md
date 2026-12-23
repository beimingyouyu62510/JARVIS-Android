# JARVIS Android Architecture

## Product contract

The user expresses an outcome in natural language. JARVIS interprets the goal, selects an appropriate app or device capability, plans and executes steps, verifies the result, and asks the user to take over when confidence or permission is insufficient.

The user should not have to configure automation graphs, understand Root commands, or manage skill internals. Complexity belongs inside the system.

## Core layers

- **Conversation and orchestrator:** local/cloud model abstraction; converts user intent into a proposed typed task. Model output is untrusted data.
- **Task planner:** creates a resumable sequence of typed steps with preconditions, expected outcomes, deadlines and retry limits.
- **Task lifecycle coordinator:** owns legal state transitions and records dispatch/verification outcomes without executing platform operations.
- **Capability registry:** code-owned capability IDs, typed argument schemas, risk and execution-route metadata. A request cannot supply or override its own privileges.
- **Execution broker:** checks capability availability, current permissions, risk and confidence immediately before every action.
- **Platform adapters:** official APIs and app links first; Android Intents next; Accessibility for appropriate UI interaction; narrowly scoped Root only when needed.
- **Verifier:** checks resulting app/device state. A click or process exit code is not proof of task completion.
- **Human handoff:** pauses the current task with a clear explanation, lets the user operate the app, observes only the minimum necessary state change, then resumes the same task.
- **Experience service:** stores compact, privacy-safe and version-aware reusable skill metadata. It never grants permissions.
- **Resource manager:** loads models and skills on demand, releases idle resources and adapts to battery, thermal and memory pressure.
- **Audit and diagnostics:** bounded operational events, separate from conversation and reusable memory.

## Task lifecycle

PROPOSED → VALIDATING → AWAITING_APPROVAL → VALIDATING → RUNNING → VERIFYING → SUCCEEDED

Alternative states include AWAITING_USER, FAILED, CANCELLED, NEEDS_ATTENTION and BLOCKED. Approval and user handoff both return to VALIDATING; neither can resume execution directly.

TaskOrchestrator is a platform-independent in-memory lifecycle coordinator. The Root diagnostic path now creates a managed task, passes through validation and an explicit local execution decision, records dispatch only after the Root process starts, and classifies a typed process result as verified, failed or requiring attention. Root process outcomes distinguish completed exit codes, timeouts, interruption, explicit user cancellation and process-start failures; the active Root process can be stopped, cancellation is checked between preflight/authorization/dispatch stages, and partial output is retained where available; output truncation prevents a successful task from being marked verified. It distinguishes DISPATCHED from VERIFIED; only an explicit verification result can move a task to SUCCEEDED. Android Intent navigation remains dispatch-only because destination state is not yet observable. Snapshots are not persisted across process death.

## Execution policy

- Unsupported capability: block and explain.
- Missing permission: block and explain how the user can grant it.
- Low confidence: pause and request user takeover; do not guess.
- Read-only action with sufficient confidence: may execute automatically.
- Reversible or sensitive state change: require explicit approval according to risk.
- Destructive/security-critical action: disabled by default.
- Every operation has a typed schema, timeout, bounded output, idempotency behavior and verification rule.
- Never pass model-generated text, OCR, notifications, webpages or file contents directly to a shell.

The initial platform-independent implementation is in TaskExecutionCore.kt, TaskOrchestrator.kt and CapabilityRegistry.kt. CapabilityExecutionRouter revalidates each typed invocation against the canonical registry definition immediately before dispatch, preventing caller-supplied route, risk, timeout or schema metadata from being trusted. Android framework navigation and exact-label app launch are isolated in AndroidCapabilityAdapter.kt; fixed Root diagnostic scripts and process execution are isolated in RootDiagnosticExecutor.kt; RootCommandResult.kt carries typed outcomes so lifecycle decisions do not parse user-facing strings. The registry currently covers only a small set of safe navigation and read-only diagnostic capabilities. It validates code-owned schemas before dispatch; by itself it is not a complete permission manager or verifier. `ExecutionAuthorizationBroker.kt` implements the one-shot authorization broker, composed by `AuthorizedCapabilityGate.kt` in the live Activity execution path: grants bind task ID, step ID, canonical capability ID, SHA-256 digest of normalized arguments, risk and Root requirement; grants are short-lived and one-shot, replay is rejected, and Root availability is checked both when requesting and consuming authorization. Non-read-only canonical capabilities are routed through an expiring explicit-confirmation challenge. The production registry now classifies `system.logcat.capture` as `SENSITIVE_ACTION` because system logs may contain personal data; the UI also presents an explicit disclosure and confirmation before capture. Other currently registered capabilities remain read-only. Pending challenges are capped at 128 and issued grants at 256; expired entries are pruned during new requests/consumption, and a full live collection rejects new authorization rather than evicting valid entries. Challenge confirmation consumes the challenge exactly once. `AuthorizedTaskCoordinator.kt` now centralizes task creation, capability/task identity matching, authorization request, optional explicit confirmation, one-shot grant consumption and the transition into RUNNING. Both Android Intent dispatch and Root diagnostics use this coordinator; Root evidence is still obtained by the caller on a worker thread and supplied at request/confirmation/consumption boundaries. Every rejection cancels a task that is still VALIDATING before any platform side effect can begin. Sensitive log capture additionally requires the UI's explicit confirmation and a broker challenge. Failed authorization cancels the pending task without dispatch. RootAccessProbeResult is app-side preflight evidence only and does not replace KernelSU's own enforcement; KernelSU remains authoritative when `su` is invoked.

## Experience lifecycle and storage policy

Experience is not a transcript archive.

1. Keep bounded raw diagnostic/operation events only as long as needed for debugging.
2. Distill successful, repeatable behavior into compact skill metadata and reusable steps.
3. Track app package, app version, validation time, success/failure evidence and confidence.
4. Revalidate after app version changes or unexpected UI changes.
5. Lower confidence after failures; do not reuse stale or weak experience automatically.
6. Merge duplicates and retire obsolete entries without deleting rare but useful skills solely due to inactivity.
7. Keep secrets, passwords, one-time codes, payment data and unnecessary screenshots out of long-term experience.
8. Provide user inspection, correction, export and deletion controls when persistent memory is implemented.

SQLite is the planned local store; semantic/vector retrieval is optional and should be added only if ordinary indexed retrieval is insufficient.

## App automation strategy

Prefer stable supported integrations over screen automation. UI automation must use semantic selectors and observed state, not fixed coordinates as the primary strategy. Vision may be a fallback when accessibility structure is unavailable. After every meaningful action, re-observe and verify. App updates invalidate or trigger revalidation of affected skill routes.

Android background execution, package visibility, protected windows, authentication, anti-bot controls and payment security can prevent full automation. Root does not remove every platform or app-level restriction.

## Resource policy

- Keep only the small interaction/runtime core resident.
- Load task-specific skills and models on demand.
- Prefer cloud inference for complex reasoning when configured and permitted; preserve useful offline deterministic capabilities.
- Stop temporary audio capture and release model/runtime resources after a task.
- Reduce nonessential work under low battery, thermal pressure or memory pressure.
- Never run periodic model reasoning merely to appear active.

## Current implementation status

The app currently has a diagnostic UI, local settings/logging, battery formatting, deterministic local intent planning, a typed capability registry and a platform-neutral dispatcher. Android Settings navigation and exact-name installed-app launch are handled by a dedicated Android framework adapter after capability validation; fixed Root diagnostics run through a separate Root execution boundary. The platform-independent TaskOrchestrator manages lifecycle transitions and distinguishes dispatch from verified completion, with unit tests. Root diagnostic execution is connected to it; Android Intent navigation remains dispatch-only. Device/battery reports and Root/KernelSU module checks are available as read-only diagnostics. The app does not yet include an AI provider, speech pipeline, broad app discovery registry, Accessibility service, cross-app task executor, user handoff UI, persistent experience database or automatic skill learning.

## Root privilege boundary

Root operations must use a fixed typed allowlist, validated arguments, least privilege, timeout, cancellation, audit and read-back verification. The optional KernelSU module marker is not an app-to-module IPC bridge and is not proof of Root authorization.


### Unified task lifecycle facade (V0.5)

The Activity delegates task identity and lifecycle transitions to `TaskLifecycleCoordinator`, while `AuthorizedTaskCoordinator` centralizes the shared authorization-to-RUNNING sequence. Root diagnostics and Android Intent dispatches both enter the same task lifecycle and authorization flow. An accepted Android Intent is recorded as dispatched and then `NEEDS_ATTENTION`, because the current app cannot yet observe the destination screen and must not claim end-to-end success. Failed Android dispatches are recorded as failed. The Activity routes both Android Intent and Root diagnostic dispatch through the authorization gate; this remains an app-side gate and does not replace platform or KernelSU enforcement. The in-memory task table has a hard configurable capacity (100 by default). When full, the oldest terminal task is evicted to make room; if every retained task is still active, new task creation is rejected rather than evicting active work. Snapshots are still lost after process death.


Authorization broker resource bounds: pending user-confirmation challenges are capped at 128 and issued grants at 256. Expired entries are pruned when new requests are made, and a full live collection rejects new authorization rather than evicting valid entries. Sensitive-action confirmation is exercised against the production `system.logcat.capture` registration as well as injected test-only capabilities.

### Root preflight boundary

`RootAccessProbe` and `SuRootAccessProbe` provide typed, time-stamped preflight evidence. Only a successful `su -c 'id -u'` with exit code 0 and UID 0 is classified as available. Timeout, interruption, explicit cancellation, non-root UID, truncated output, and process failure remain non-granted states. The live diagnostic path propagates a cancellation token through Root preflight and checks it again before consuming authorization and before dispatch; the Root executor polls cancellation while the process runs and returns a distinct cancelled result with partial output where available. The probe may trigger KernelSU's authorization UI and must run on a worker thread. `ExecutionAuthorizationBroker` requires available evidence measured with Android's monotonic elapsed-realtime clock and no older than five seconds at request, confirmation, and grant consumption. This evidence is an app-side preflight signal, not a durable or cryptographically unforgeable permission token; KernelSU remains authoritative when `su` is invoked. The live Activity routes Root diagnostics through the authorization gate and consumes a matching one-shot grant immediately before starting the fixed diagnostic process. This is not a claim of end-to-end task completion: process success is classified separately, and log capture remains sensitive.


## Process-death recovery policy

The pure-Kotlin `TaskRecoveryPolicy` classifies versioned, metadata-only task snapshots after process death. PROPOSED and never-dispatched VALIDATING work is cancelled; VALIDATING after handoff/prior dispatch, AWAITING_APPROVAL/AWAITING_USER and RUNNING/VERIFYING work becomes NEEDS_ATTENTION; terminal history is preserved. Recovery never resumes execution, persists authorization grants/challenges, or replays Root commands. Any continuation must pass fresh validation and obtain fresh authorization. This is currently a tested policy only: durable snapshot storage and startup restoration are not implemented. See [TASK_RECOVERY.md](TASK_RECOVERY.md).


## Unified capability verification

All adapter outcomes now pass through `TaskVerificationCoordinator`, which selects a verifier using the canonical capability definition and evidence type. Root diagnostics can be verified only from a complete successful Root result; nonzero exit is failure, truncation/timeout/interruption require attention, and explicit cancellation remains cancellation. Android Intent acceptance is dispatch evidence only and remains `NEEDS_ATTENTION` until the destination state can be observed. Evidence from the wrong adapter or an unknown capability cannot produce success. This is an internal verifier contract; Accessibility/UI observation is not implemented yet.
