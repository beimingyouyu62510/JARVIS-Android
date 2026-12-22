# Architecture

## Design goals

1. Keep the core app independent of optional Root modules.
2. Make read-only behavior the default.
3. Separate intent/planning from privileged execution.
4. Preserve offline baseline functionality.
5. Make every privileged operation explicit, typed, logged and testable.

## Layers

- **UI:** Android Activity and future voice UI. Displays state and requests actions; it never constructs arbitrary shell commands.
- **Capability / permission broker:** validates a typed operation, checks user consent and policy, and decides whether a normal Android API, Accessibility, or Root is required.
- **Platform adapters:** Android framework APIs first; Accessibility only for user-interface tasks; KernelSU `su` bridge for narrowly scoped operations that genuinely require Root.
- **Root executor:** fixed command registry, argument validation, timeout, output limits, cancellation and audit record. No free-form shell entry point.
- **Skills:** small independently versioned capabilities with declared permissions and input/output schemas.
- **AI orchestrator:** later hybrid local/cloud planner. It proposes typed operations; it never receives an unrestricted Root shell.
- **Voice pipeline:** later wake-word, ASR, dialogue, TTS and interruption components. Must work with supported Android foreground-service and microphone rules.

## Current V0.1.1

Only the UI and a small fixed diagnostic Root executor exist. The module is optional and does not form an IPC bridge. No AI, voice, Accessibility service, task planner or skill runtime is implemented yet.

## Root operation contract

Every future Root operation must declare:
- stable operation ID and version;
- exact input schema and validation;
- required privilege level;
- whether it changes state;
- expected output schema;
- timeout and cancellation behavior;
- rollback or recovery plan for mutations;
- user-confirmation policy;
- audit-log fields.

## Privilege levels (planned)

- **P0:** public/read-only Android APIs.
- **P1:** user-approved Accessibility actions.
- **P2:** narrowly scoped read-only Root diagnostics.
- **P3:** reversible system changes, requiring explicit confirmation.
- **P4:** destructive or security-sensitive actions; disabled by default and require a separate high-friction confirmation.

AI planning and memory do not grant privileges. A request must pass the broker independently of model output.
