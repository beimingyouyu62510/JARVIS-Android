# Architecture

## Design goals

1. Keep the core app independent of optional Root modules.
2. Make read-only behavior the default.
3. Separate intent/planning from privileged execution.
4. Preserve offline baseline functionality.
5. Make every privileged operation explicit, typed, logged and testable.
6. Verify requested state changes instead of trusting process exit codes.
7. Keep memory, conversation, diagnostics and audit events as separate data classes.

## Layers

- **UI:** Android Activity and future voice UI. Displays state and requests actions; it never constructs arbitrary shell commands.
- **Conversation / orchestrator:** later local or cloud model interface. Converts requests into proposed typed skill calls. Model output is untrusted input, not executable authority.
- **Task planner:** builds a previewable graph of typed operations, dependencies, conditions, retry policy and expected outcomes.
- **Capability registry:** versioned skill definitions with strict input/output schemas, declared permissions, data access, network needs, timeout and mutation classification.
- **Permission broker:** validates each operation at execution time, checks consent and current grants, and selects the least powerful execution path.
- **Platform adapters:** Android framework APIs first; Accessibility only for user-interface tasks; KernelSU `su` bridge for narrowly scoped operations that genuinely require Root.
- **Root executor:** fixed command registry, argument validation, timeout, bounded output, cancellation and audit record. No free-form shell entry point.
- **Verifier / recovery:** reads back state after an operation, classifies verified/unverified, and invokes a declared rollback only when safe and supported.
- **Skills:** small independently versioned capabilities. A skill cannot grant itself permissions.
- **Voice pipeline:** wake-word, VAD, ASR, dialogue, TTS and interruption components. Must work with supported Android foreground-service and microphone rules.
- **Memory service:** local-first structured memories with provenance, confidence, timestamps, expiry and user controls. Never used as an authorization source.
- **Audit and diagnostics:** append-only operation history separated from sensitive conversation content and bounded system logs.

## Execution lifecycle

`proposed → validated → awaiting_approval → running → verifying → succeeded | failed | cancelled | needs_attention`

- Read-only operations may use a low-friction policy, but are still logged.
- State-changing operations require a human-readable preview and explicit approval.
- Destructive/security-sensitive operations remain disabled by default.
- Duplicate requests require idempotency protection.
- Cancellation is best-effort and must report when the underlying operation cannot be interrupted safely.
- Every operation defines a timeout and bounded output.
- A process exit code is not sufficient proof of success; verify the resulting state.

## Current V0.1.2

Only the UI, local settings/logging and a small fixed diagnostic Root executor exist. The module is optional and does not form an IPC bridge. No AI, voice, Accessibility service, task planner, skill runtime, permission broker, verifier or memory engine is implemented yet.

## Root operation contract

Every future Root operation must declare:
- stable operation ID and version;
- exact input schema and validation;
- required privilege level;
- whether it changes state;
- expected output schema and verification method;
- timeout, output limit and cancellation behavior;
- rollback or recovery plan for mutations;
- user-confirmation policy;
- audit-log fields and sensitive-data classification;
- idempotency behavior.

## Privilege levels

- **P0:** public/read-only Android APIs.
- **P1:** user-approved Accessibility actions.
- **P2:** narrowly scoped read-only Root diagnostics.
- **P3:** reversible system changes, requiring explicit confirmation.
- **P4:** destructive or security-sensitive actions; disabled by default and require a separate high-friction confirmation.

AI planning and memory do not grant privileges. A request must pass the broker independently of model output.

## Reliability and privacy boundaries

- Prefer Android APIs, then Accessibility, then Root only when needed.
- Do not concatenate model output, notification text, OCR, web content or file contents into shell commands.
- Keep raw conversation, memory, audit events and system logs separate.
- Cloud providers receive only explicitly selected data required for a task; never Root credentials or unrestricted device telemetry.
- Local/offline tasks continue without an AI provider or network connection.
- Module markers are health hints only, not proof that the app can communicate with a module or that Root is authorized.
