# JARVIS Agent Architecture Blueprint

> **Document role:** long-term technical architecture blueprint. [PROJECT_VISION.md](../../PROJECT_VISION.md) owns the product north star; this file describes the target agent architecture and sequencing. It is not a shipped-feature checklist. Use [HANDOFF.md](../../HANDOFF.md) and [PRODUCT_GAPS.md](../../PRODUCT_GAPS.md) for current implementation and acceptance status.

**Status:** Accepted as long-term product architecture; phased implementation only.  
**Accepted:** 2026-12-25  
**Current priority:** Complete a reliable, verifiable Android task-execution loop before broadening the feature surface.

## 1. Product definition

JARVIS is a goal-oriented personal agent. It should understand what the user wants, gather only the context needed, plan within explicit policy, invoke approved device capabilities, verify observable outcomes, recover safely, and learn from confirmed user feedback.

The phone is the first agent body. Android is the initial execution environment, not the permanent product boundary. Windows and optional cloud services may become additional bodies or reasoning resources later.

The product is not a Root manager, diagnostics dashboard, generic chatbot, or collection of disconnected automations.

## 2. Core closed loop

`Understand → Contextualize → Plan → Authorize → Execute → Verify → Recover/Report → Learn`

Every stage has a distinct responsibility:
- **Understand:** convert natural language into a goal and clarify only material ambiguity.
- **Contextualize:** obtain the minimum relevant device/task/user context under explicit privacy and resource limits.
- **Plan:** decompose goals into bounded steps with dependencies, preconditions and expected postconditions.
- **Authorize:** apply code-owned capability policy, risk classification and user consent. Model output never grants authority.
- **Execute:** invoke registered capabilities through typed, bounded adapters.
- **Verify:** compare independent evidence with the expected postcondition; dispatch acceptance is not task completion.
- **Recover/report:** preserve truthful state, avoid blind retries, offer a safe recovery or user takeover.
- **Learn:** retain only appropriately confirmed preferences and reusable experience.

## 3. Long-term capability domains

### 3.1 Perception and context
Observe relevant device state, foreground context, connectivity, media/navigation/call state and task progress only when needed and permitted. Prefer event-driven, bounded observations over continuous polling. Provide clear opt-in for sensitive signals, immediate revocation, local processing and resource budgets.

### 3.2 Memory
Separate:
- user-confirmed stable preferences;
- user-provided facts with provenance and freshness;
- task/session context with bounded retention;
- confirmed operational procedures and outcomes;
- unverified hypotheses, which must never silently become facts.

Memory needs expiry, correction, conflict resolution, deletion/forgetting semantics and user visibility. Local-first is the default; remote synchronization is optional and separately consented.

### 3.3 Planning
Support multi-step plans with explicit dependencies, preconditions, postconditions, timeouts, cancellation and bounded replanning. Plans are proposals, not authority. Every step must resolve to a registered capability and pass local policy before execution.

### 3.4 Capability ecosystem
Use a unified registry and contract for capability identity, typed arguments/results, availability, permission requirements, risk, idempotency, execution bounds, verification strategy and recovery behavior. Adapters remain narrow and replaceable. Extensions cannot bypass the same policy and audit path.

### 3.5 Verification and recovery
Represent dispatch, observation, verification and user-reported completion as distinct evidence classes. Never upgrade an outcome based only on a click, accepted Intent, package foreground event or model assertion. Preserve durable state before side effects; uncertain outcomes require review rather than automatic replay.

### 3.6 Proactive intelligence
Later, support user-configurable proactive behavior: from quiet, user-requested assistance through bounded suggestions to explicitly authorized actions. Proactive behavior must have explainable triggers, rate limits, quiet periods, cancellation and an easy global pause. No ambient high-impact actions by default.

### 3.7 Takeover and learning
When JARVIS cannot safely continue, hand control to the user with concise context. After takeover, ask for or infer only the minimum feedback needed. Distinguish one-time choices from stable preferences; promote a procedure to reusable knowledge only after confirmation and repeatable evidence.

### 3.8 Cross-device agent
Treat Android, Windows and optional cloud execution as separately authorized capability providers under one task model. Each device has its own identity, permissions, availability and evidence. Cross-device plans must handle offline devices, partial completion, cancellation and ownership transfer without duplicate side effects.

## 4. Cross-cutting quality requirements

- **Trust and transparency:** show what JARVIS understood, what it plans to do, what it actually did, what evidence supports the result and what remains unresolved.
- **Privacy by minimization:** collect the least data, at the latest useful moment, for the shortest useful period.
- **Resource intelligence:** prefer local deterministic operations; use remote reasoning only when valuable and allowed. Respect battery, thermal, memory, network and data-cost budgets.
- **Offline degradation:** preserve core local interaction and safe capabilities without network access.
- **Extensibility:** use versioned, typed contracts rather than hard-coded feature branches.
- **User control:** permissions are revocable; autonomy is scoped; pause, cancel, inspect and correct remain accessible.
- **Operational resilience:** bounded work, timeouts, cancellation, durable state, idempotency where possible and explicit uncertainty.

## 5. Delivery phases

| Phase | Focus | Exit condition |
|---|---|---|
| A — Reliable Android execution | Single-step understanding/planning, explicit review, typed capability execution, honest verification, durable recovery | At least one useful end-to-end task works repeatably with independently observable postconditions |
| B — Agent foundations | Unified capability contracts, bounded multi-step planning, contextual perception, user-confirmed memory and takeover learning | Plans remain policy-bounded and recover safely across interruption/restart |
| C — Personal assistance | Configurable proactive suggestions/reminders and resource-aware scheduling | Proactive behavior is explainable, rate-limited, revocable and demonstrably useful |
| D — Multi-device | Android + Windows capability providers, optional cloud reasoning/synchronization | Cross-device tasks preserve authorization, state ownership and evidence integrity |

Phases are sequencing guidance, not promises of dates. Do not start a later phase merely because its design is documented.

## 6. Current implementation boundary

The immediate implementation priority remains the reliable Android execution foundation and current UI stability work. The existing narrow app-launch/Settings path is a first executable slice, not proof of general cross-app task completion.

Do not prematurely add:
- always-on microphone or wake-word service;
- continuous screen surveillance;
- broad Accessibility automation without a concrete reversible workflow and independent postcondition;
- unrestricted model-generated shell or code execution;
- automatic purchasing, payments, messaging or other high-impact actions;
- cloud memory synchronization before its privacy and consent model is designed.

## 7. Architecture evolution and decision gates

For each new capability, document: user value, concrete scenario, data collected, permission/risk, resource cost, failure modes, independent verification, recovery, tests and rollback. Prefer the smallest vertical slice that proves a real user goal.

Security, privacy, authorization, data integrity and release boundaries require explicit review. The agent may identify gaps and propose improvements, but it must not autonomously weaken its own safety policy, grant itself permissions or replace core code without review.

**North-star rule:** optimize for reliably completed user goals, not feature count. The architecture should become more capable without making everyday interaction more complicated.
