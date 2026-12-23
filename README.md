# JARVIS Android

A device-resident personal AI assistant foundation for Android, initially targeting OnePlus 9 Pro (lemonadep) with crDroid and KernelSU Next.

## Current build: V0.5.0 — typed capability foundation

JARVIS is an early-stage assistant. The AI provider, voice interaction, Accessibility-based UI automation, persistent skill learning and autonomous multi-step execution are not yet connected. Current natural-language handling uses a conservative local planner.

### Implemented
- Read-only device, battery, Root and KernelSU module diagnostics.
- A static typed capability registry for supported Android Settings navigation, installed-app launching and read-only diagnostics.
- Exact capability IDs, argument schemas, execution-route metadata, risk metadata and explicit Root requirements; unknown capabilities and malformed arguments are rejected.
- Local task routing through capability validation before platform dispatch.
- Installed-app launching by exact launcher label; ambiguous matches are rejected rather than guessed. Battery health remains part of device diagnostics; opening a dedicated battery-settings screen is not exposed as a JARVIS capability.
- Local settings and bounded JSONL event logs, with opt-in system logcat snapshots and manual export.
- Battery metric formatting that preserves raw diagnostic output and leaves ambiguous units unconverted.
- Platform-independent task execution contracts: task lifecycle transitions, uncertainty handoff decisions, permission/capability gates, and compact skill-experience confidence metadata.
- Unit tests for capability validation, local planning, dispatch, battery formatting and task execution contracts.

### Planned agent behavior
JARVIS should accept natural-language goals, choose suitable installed apps and execution routes, verify outcomes, and pause for user takeover whenever a step is uncertain or requires human action. After the user completes a handoff, JARVIS should resume the same task and only retain privacy-safe, verified reusable experience.

The intended execution preference is: official app/API integration or Android Intent first, Accessibility for user-interface interaction when appropriate, and narrowly scoped Root operations only when genuinely necessary. App availability, platform restrictions, authentication and payment flows mean that not every task can be fully automated.

### Safety and privacy
- AI output is untrusted input and must never become an arbitrary shell command.
- Capability IDs and schemas are code-owned; requests cannot declare their own privileges or execution routes.
- Missing capabilities or permissions are blocked, not guessed around.
- Uncertain operations request user takeover.
- Sensitive state changes require explicit approval.
- Destructive actions remain disabled by default.
- Experience metadata is not an authorization source.
- Raw interaction traces, credentials and payment data must not be retained as skill memory.
- Logs and future memory are local-first and user-controllable.

## Target device profile

The first intended device is OnePlus 9 Pro (lemonadep) running crDroid 13 / Android 17 with KernelSU Next. See DEVICE_PROFILE.md. This is a development target, not proof of device compatibility.

## Build

Requirements: JDK 17, Android SDK platform 35, Android Gradle Plugin 8.7.3 and Gradle 8.9.

```bash
gradle lintDebug testDebugUnitTest assembleDebug
```

APK output: app/build/outputs/apk/debug/app-debug.apk.

## Validation

CI checks shell syntax, KernelSU module ZIP layout, Android Lint, unit tests and debug APK compilation. A green CI run does not prove Root authorization, module installation, Accessibility behavior, background microphone behavior, cross-App operation or long-running performance on the target phone. Those require on-device testing.

## Development direction

The product principle is: **the user states the goal; JARVIS understands, plans, acts, verifies, and asks for help when uncertain.** Internal complexity should remain hidden from ordinary use. Skills are loaded on demand; reusable experience is distilled and version-aware rather than storing every interaction forever.

See ARCHITECTURE.md, PRODUCT_GAPS.md and SECURITY.md.
