# AI-native device ecosystem direction

- Recorded: 2026-12-24
- Status: Accepted as long-term product direction; implementation is deferred behind the current reliability roadmap.
- Related: [PROJECT_VISION.md](../../PROJECT_VISION.md), [PRODUCT_GAPS.md](../../PRODUCT_GAPS.md), [ADR-0011](../decisions/ADR-0011-ai-native-multi-device-agent-direction.md)

## Executive decision

JARVIS remains worth building even as major platform vendors and AI companies move toward agentic phones and device ecosystems. Their activity validates the direction, but it also raises the competitive bar. JARVIS must not attempt to reproduce a vendor's entire mobile OS, train a frontier model, or compete on raw model size.

The product ambition is an **open, user-controlled personal agent layer**: the user expresses an outcome; JARVIS coordinates authorized capabilities across applications and, eventually, user-selected devices; it verifies outcomes and reports uncertainty honestly.

Android is the first host and execution surface, not the permanent product boundary. The phone is initially the primary control point, not the only device JARVIS may ever manage.

## Market landscape discussed

The conversation identified several industry directions:

1. **AI-enhanced existing mobile OSs** — assistants are integrated into Android/iOS/vendor systems and gain access to more system and application context.
2. **Agentic phones and intent-first interfaces** — users describe an outcome and the assistant orchestrates app/service actions rather than requiring manual app navigation.
3. **AI-native OS experiments** — projects explore making an agent a first-class system interaction and capability layer.
4. **Integrated device ecosystems** — phones, wearables, computers, vehicles and home devices exchange context and actions.
5. **Cross-device agents** — one agent coordinates tasks across multiple execution surfaces.

Examples mentioned for further competitive/technical research included Google/Gemini and Android, Apple Intelligence and App Intents, Huawei HarmonyOS/Xiaoyi, Samsung Galaxy AI, Honor YOYO, ByteDance/Doubao phone integrations, StepFun/STEPX, Brain Technologies/Natural AI, Taku OS and rabbit. This list is a research watchlist, not a verified feature matrix or endorsement. Product availability, names, capabilities and regional rollout must be rechecked from primary sources before making implementation decisions.

## Where JARVIS can differentiate

JARVIS should focus on areas where a user-controlled, open implementation can be valuable:

- **User choice:** avoid binding the product to one phone vendor, AI provider or proprietary ecosystem.
- **Root-aware capability depth:** offer narrowly scoped, explicitly authorized capabilities unavailable to ordinary apps, while retaining least privilege and clear safety boundaries.
- **Model independence:** deterministic local operation first, with optional local and remote models behind a provider interface.
- **Verifiable execution:** distinguish a dispatched action from a verified result; maintain evidence, cancellation, recovery and human handoff.
- **Privacy and data control:** local-first context and memory, explicit data-egress choices, and per-device authorization.
- **Interoperability:** define stable capability and task contracts so additional devices can join without redesigning the task engine.

These are strategic hypotheses, not claims that JARVIS currently outperforms commercial assistants.

## Target architecture

The long-term architecture should separate the shared agent plane from device execution planes.

### Shared agent plane

- Goal and context interpretation.
- Planning and dependency management.
- User-controlled memory with provenance and expiry.
- Task coordination and status aggregation.
- Provider abstraction and policy-aware model routing.

### Per-device execution plane

Each device maintains its own:
- capability registry and compatibility declarations;
- permission broker and authorization state;
- execution adapter and resource limits;
- local evidence/verifier implementation;
- audit trail and recovery boundary.

A shared agent may request a device capability, but it cannot inherit that device's authority. Every action is re-authorized locally. Shared memory/context is opt-in, scoped and revocable. Compromise or failure on one device must not grant control of another.

### Device expansion sequence

1. Android phone: finish reliable local task execution and verification.
2. Android cross-app operation: semantic observation and carefully scoped UI interaction.
3. Companion surfaces: evaluate desktop and wearable adapters only after the capability/task contracts stabilize.
4. Home/vehicle/other integrations: prefer established user-controlled integration platforms and explicit APIs over brittle screen automation.
5. Multi-device orchestration: coordinate tasks, context and handoff while preserving independent device permissions.

## Non-goals and guardrails

- Do not build a new Android distribution or replace Android as a prerequisite.
- Do not train a general-purpose foundation model.
- Do not add multi-device abstractions before the single-device capability contracts are stable.
- Do not use unrestricted shell execution or model-generated commands as an integration protocol.
- Do not silently synchronize private memory, logs, credentials or Root authority.
- Do not equate UI dispatch, API acceptance or process exit code with goal completion.
- Do not expand features by weakening cancellation, verification, audit, privacy or release gates.

## Roadmap impact

This direction changes the long-term architecture, not the immediate execution order:

- **V0.5.x:** complete reliability and capability-core hardening.
- **V0.6:** close task orchestration, cancellation, durable recovery, verification and user handoff.
- **V0.7:** introduce model/provider interfaces as untrusted planners over registered capabilities.
- **V0.8:** add provenance-bearing user memory and reusable validated experience.
- **V0.9:** add semantic cross-app observation and execution.
- **V1.0:** deliver a trustworthy end-to-end Android assistant.
- **Post-V1.0:** add optional companion/device adapters and multi-device orchestration, each behind independent permissions and validation gates.

## Success criteria for the long-term direction

The direction is meaningful only when a user can:
1. express a goal once without manually selecting every app/device;
2. inspect what JARVIS plans and which device capabilities it will use;
3. grant or deny each device's requested authority independently;
4. see progress and verified outcomes across devices;
5. pause, cancel, take over or revoke access;
6. keep core local tasks useful when cloud AI or network access is unavailable;
7. inspect, correct and delete shared context and task history.

## Current truth

This document records a strategic direction. It does not mean multi-device orchestration, AI providers, persistent intelligent memory, voice, Accessibility or proactive behavior are implemented. Current code and validation status remain authoritative in `DEVELOPMENT_STATE.md` and `PRODUCT_GAPS.md`.
