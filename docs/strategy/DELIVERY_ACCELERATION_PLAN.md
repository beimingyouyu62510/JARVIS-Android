# JARVIS delivery acceleration plan

> **Document role:** dated planning strategy recorded on 2026-12-24/25, not the live status dashboard or a guaranteed schedule. Current product priorities and blockers are maintained in [HANDOFF.md](../../HANDOFF.md) and [PRODUCT_GAPS.md](../../PRODUCT_GAPS.md). The 30–45 day target is an aggressive planning estimate, not a commitment.

- Date: 2026-12-24
- Status: Active delivery strategy
- First usable-assistant target: 30–45 days (an aggressive planning target, not a guaranteed release date)

## Re-baselined first vertical slice — 2026-12-25

The first narrow execution slice is now implemented in the codebase and has CI + API 35 emulator evidence. It is deliberately smaller than general phone automation:

1. User asks to open a named installed app in Chinese or English.
2. Local rules or the optional configured AI provider produce a typed single-step proposal.
3. The user explicitly reviews and approves the proposal.
4. JARVIS dispatches the Android launcher intent through the existing authorization/task lifecycle.
5. If the user separately enables the feature and grants Android Usage Access on API 35+, JARVIS may verify only that the exact target package entered foreground.
6. If foreground evidence is absent, unavailable or revoked, the task remains unresolved; no automatic retry occurs.

**Current evidence:** exact-SHA fast CI #338 passed for code SHA `f87cc78`; API 35 AOSP ATD Instrumentation #34 passed 27 tests on direct descendant `b1397b8`. Neither is physical-device validation.

**Immediate next milestone:** validate this already-implemented slice on OnePlus 9 Pro / crDroid Android 17 / KernelSU Next. Do not build a new generic Accessibility service or expand infrastructure before this gate. The production Accessibility workflow catalog remains empty. A semantic in-app workflow requires a user-selected target app, one reversible action and an independent postcondition.


## UI polish before the next device-validation batch — 2026-12-25

The user has reprioritized the next work batch: deliver a coherent JARVIS visual identity before continuing the physical-device feature-validation checklist.

- Adopt a Liquid Glass-inspired Android treatment: layered translucent surfaces, cool edge highlights, restrained depth and floating navigation.
- Preserve the existing JARVIS dark-first navy / technology-cyan identity, optional light theme, system language and concise local-first UX.
- Refresh the adaptive launcher icon around a centered J monogram and orbital motif.
- Avoid adding UI dependencies, continuous animation, screenshot blur or API-31-only rendering paths. Keep minSdk 26 and accessibility/readability.
- Design and acceptance criteria: [UI design system](UI_DESIGN_SYSTEM.md).
- Gate: exact-SHA CI first, then OnePlus 9 Pro visual review. This milestone does not replace the pending Root/Usage Access/KernelSU physical-device functional checks.


## Why the sequence is changing

The project has invested in durable task state, authorization, Root isolation, verification boundaries and recovery. Those foundations are valuable, but continuing to expand infrastructure before delivering visible intelligence would delay the product indefinitely.

From this checkpoint onward, reliability work and user-visible assistant capability must advance together. Stabilize the existing foundation, then build thin end-to-end slices. Do not wait for every planned subsystem to be complete before introducing AI.

## First usable assistant: definition of done

A limited but genuinely useful JARVIS release must be able to:

1. Accept a natural-language request in Chinese or English.
2. Produce a structured, inspectable plan using a configured AI provider, with deterministic local fallback.
3. Map every proposed operation to a code-owned capability ID and validated argument schema.
4. Show a concise preview and obtain confirmation where required by risk or uncertainty.
5. Execute through the existing authorization and task lifecycle.
6. Distinguish dispatch from verified completion; report unknown outcomes honestly.
7. Hand off ambiguity or unsupported actions without side effects, and require a fresh task ID after the user clarifies.

The first release is intentionally limited to a small set of supported tasks. It is not a claim of general-purpose autonomous phone control.

## Parallel workstreams

### A. AI understanding and planning — immediate

- Add a provider-neutral planning interface and a strict structured-output contract.
- Support a user-configured provider; keep deterministic local planning available when no provider is configured or the network is unavailable.
- Treat every model response as untrusted data. Accept only registered capability IDs, exact argument schemas, bounded strings and supported plan shapes.
- Never accept model-supplied permissions, risk levels, confidence scores, shell commands, executable code or arbitrary URLs.
- Keep sensitive Root capabilities outside the model's initial proposal allowlist.
- Make provider/network use explicit and opt-in. Do not upload logs, credentials, files or device telemetry as planning context.
- Initially require a user-visible plan review for AI-generated proposals until real-device evidence supports a narrower low-risk policy.

### B. Real phone interaction — start after the plan contract

- Prototype a separately opt-in Android Accessibility adapter for semantic UI observation and narrowly scoped actions.
- Accessibility must be disabled by default, user-enabled through Android settings, visibly disclosed and revocable.
- Prefer semantic nodes and stable resource identifiers over fixed screen coordinates.
- Bind observations and actions to the active task, step and attempt; reject stale screen evidence.
- Begin with one reversible, demonstrable workflow. Do not introduce broad unattended interaction or destructive actions.
- Keep Root as a separate, narrowly scoped adapter; never turn model output into arbitrary `su` commands.

### C. Reliability and validation — continuous, bounded

- Fix correctness defects immediately, but freeze unrelated architecture expansion unless it blocks the next vertical slice.
- Every user-visible capability must include focused JVM tests and relevant Android instrumentation.
- Batch related tests into one fast CI run; run emulator instrumentation at meaningful integration milestones.
- Validate on the OnePlus 9 Pro / crDroid / KernelSU Next before claiming target-device compatibility.
- Track implemented, CI-verified, emulator-verified and physical-device-verified states separately.

### D. User experience — alongside capability work

- Keep the Home screen centered on asking JARVIS to do something, not exposing internal diagnostics.
- Show concise plan, permission and result summaries; put technical details in logs/history.
- Add voice only after the text task loop is useful. Push-to-talk precedes always-on wake word.
- Do not build a complex task console, generic automation editor or battery-monitoring product as a substitute for assistant capability.

## Aggressive milestone sequence

| Window | Deliverable |
|---|---|
| Days 1–7 | Provider-neutral AI plan contract, strict validator, test fixtures and local fallback |
| Days 8–14 | Configurable provider adapter, secure credential handling, plan preview and explicit execution handoff |
| Days 15–30 | First narrow Accessibility observation/action workflow with invocation-bound evidence |
| Days 30–45 | First limited daily-use assistant slice, tested on the target phone where feasible |

These windows are targets for sequencing and prioritization. Provider credentials, service availability, Android/OEM behavior and physical-device test findings can change the schedule.

## Release gates

- No model-generated shell or arbitrary code execution.
- No model-controlled permission, capability risk or authorization.
- No silent upload of conversation or device data.
- No Accessibility use before explicit user enablement and clear disclosure.
- No success claim based only on API/Intent acceptance.
- No automatic replay after uncertain dispatch or process death.
- No destructive or irreversible action without a separate, explicit authorization path.
- No release claim based solely on CI or emulator results.

## Operating rule

For every infrastructure change, identify the next user-visible capability it enables. If a task does not improve safety, unblock the next vertical slice or resolve a confirmed defect, defer it.

## Project health review cadence (adopted 2026-12-25)

The project now follows [Project health review cadence](PROJECT_HEALTH_REVIEW_CADENCE.md):

- Lightweight health check every 7 days.
- Comprehensive audit every 14 days, with a dated report and prioritized executable work plan.
- Milestone-specific audits after major vertical slices.
- Immediate focused review for material security, data-integrity, authorization or release-blocking findings.

Audits must distinguish static review, JVM/unit tests, instrumentation compilation, emulator runtime evidence and physical-device evidence. Related fixes are batched to reduce redundant CI. Each finding carries severity, evidence, impact, dependencies, relative effort, tests and acceptance criteria. The cadence is an engineering policy, not an automatic background scheduler; it runs during project work sessions and a missed review is performed at the next session.
