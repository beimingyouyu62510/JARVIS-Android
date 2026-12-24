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
- **Human handoff:** pauses the current task with a clear explanation and lets the user take over. A subsequent instruction creates a fresh task ID and undergoes fresh validation; old unresolved work is never silently resumed.
- **Experience service:** stores compact, privacy-safe and version-aware reusable skill metadata. It never grants permissions.
- **Resource manager:** loads models and skills on demand, releases idle resources and adapts to battery, thermal and memory pressure.
- **Audit and diagnostics:** bounded operational events, separate from conversation and reusable memory.

## Task lifecycle and recovery

TaskRuntime is process-owned and initialized by JarvisApplication. TaskLifecycleCoordinator persists task creation and lifecycle transitions through TaskSnapshotRepository before publishing state; AtomicFileTaskSnapshotStore provides app-private atomic replacement. Startup recovery conservatively cancels undispatched proposals and marks uncertain dispatched work NEEDS_ATTENTION without replay. A separate bounded AtomicFile review store records user review state without mutating authoritative execution snapshots. Activity recreation retains the process-owned runtime; actual OS process-death/relaunch and target-device behavior remain validation gates. See [TASK_RECOVERY.md](TASK_RECOVERY.md) and ADR-0013/0014.

## Prepared Accessibility session boundary

`AccessibilitySessionRegistry` is a process-owned, ephemeral gate only. It binds an opaque session handle to one task/step/attempt identity, exact target package and installed app version, workflow ID, allowed operation IDs, monotonic expiry and bounded action count. It issues one outstanding action ticket at a time; the original ticket object can be claimed only once. Process death clears all sessions. The registry is not yet connected to an Android AccessibilityService, no production workflow is registered, and no screen content is inspected. See proposed ADR-0020.

## Execution policy

- Unsupported capability: block and explain.
- Missing permission: block and explain how the user can grant it.
- Low confidence: pause and request user takeover; do not guess.
- Read-only action with sufficient confidence: may execute automatically.
- Reversible or sensitive state change: require explicit approval according to risk.
- Destructive/security-critical action: disabled by default.
- Every operation has a typed schema, timeout, bounded output, idempotency behavior and verification rule.
- Never pass model-generated text, OCR, notifications, webpages or file contents directly to a shell.

The initial platform-independent implementation is in TaskExecutionCore.kt, TaskOrchestrator.kt and CapabilityRegistry.kt. CapabilityExecutionRouter revalidates each typed invocation against the canonical registry definition immediately before dispatch. Android framework navigation and exact-label app launch are isolated in AndroidCapabilityAdapter.kt; fixed Root diagnostic scripts and process execution are isolated in RootDiagnosticExecutor.kt; RootCommandResult.kt carries typed outcomes. ExecutionAuthorizationBroker and AuthorizedCapabilityGate enforce one-shot grants bound to task, step, capability and argument digest, with fresh Root preflight evidence and explicit confirmation for sensitive actions. AuthorizedTaskCoordinator centralizes authorization and the transition into RUNNING. Unified verification is route-bound: Root diagnostics use structured process results, while accepted Android Intents remain unverified until destination state can be observed.
