# JARVIS Product Vision & Architecture Principles

> **North star:** The user states an outcome. JARVIS understands the goal, plans a safe route, acts through controlled capabilities, verifies the real result, recovers when possible, and hands control back whenever human input is required.

This is the long-term product contract, not a statement that these capabilities already exist. Current implementation status is tracked in [PRODUCT_GAPS.md](PRODUCT_GAPS.md) and [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).

## 1. Product identity

JARVIS is intended to become a practical personal agent, beginning on Android. It must not become a Root command launcher, a chat wrapper around scripts, or a complicated automation editor that forces users to understand internal machinery.

The primary interaction is **goal-driven**:

- User: "Find out why my phone battery drains so quickly."
- JARVIS: determines what evidence is needed, selects authorized diagnostic capabilities, gathers and correlates observations, distinguishes facts from hypotheses, and reports what it could or could not verify.
- If a safe corrective action is available, JARVIS explains the effect and obtains the required authorization before changing state, then verifies the result.

The interface should hide implementation complexity while keeping consequential actions understandable and controllable.

## 2. The five core abilities

1. **Understand** — interpret intent and context; recognize negation, quotation, hypothetical language, ambiguity and missing information. Ask a focused question rather than guessing.
2. **Plan** — decompose goals into inspectable steps, dependencies, preconditions, expected outcomes, risk and recovery options.
3. **Act** — invoke typed, registered capabilities through the least-privileged suitable adapter (Android API first, then explicitly enabled Accessibility, then narrowly scoped Root where justified).
4. **Verify** — observe the resulting device state. A dispatched Intent, successful process exit or model assertion is not by itself proof that the user's goal was achieved.
5. **Learn** — retain user-approved, provenance-bearing preferences and validated task experience so future plans improve without silently expanding authority.

These are one connected task lifecycle, not independent feature silos.

## 3. Goal-driven task lifecycle

The intended loop is:

```text
User goal
  -> intent + context
  -> inspectable plan
  -> policy / capability / permission validation
  -> execute one bounded step
  -> observe actual state
  -> verify against the step's expected outcome
       success: continue
       recoverable failure: diagnose and choose an allowed alternative
       uncertainty / human input: pause and hand off
  -> summarize verified results, limitations and remaining work
```

Every task needs durable identity, step and attempt identity, explicit state transitions, cancellation semantics, idempotency/duplicate protection, bounded execution, audit events and a truthful terminal result. A task that may have caused side effects must never be blindly replayed after process death.

## 4. Unified capability system

A single code-owned Capability Registry is the extension point for Android APIs, app intents, diagnostics, Accessibility, Root and future integrations. Each capability manifest should declare:

- stable ID and version;
- typed input and output schema;
- preconditions and observable postconditions;
- privilege and risk classification;
- data accessed, data egress and network requirements;
- timeout, concurrency and cancellation behavior;
- idempotency characteristics;
- verifier and, where possible, compensating/rollback strategy;
- supported Android/API/ROM compatibility.

The broker selects the least powerful route that can complete the task. Callers, plugins and models cannot self-declare privileges or bypass schema and policy checks. Third-party skills are a later extension point and must be signed/versioned, permission-declared, compatibility-checked, sandboxed where feasible, auditable, and independently disableable.

## 5. Hybrid intelligence

Hybrid means the right work runs in the right place:

| Layer | Responsibility |
|---|---|
| Deterministic local engine | Explicit low-ambiguity commands, policy enforcement, state transitions, capability validation and offline operation |
| Optional local model | Lightweight language interpretation and private/offline assistance when device resources allow |
| Optional cloud model | Complex reasoning, planning and explanation when the user enables data egress |
| Execution broker | Independent authorization and controlled dispatch; never delegates authority to a model |
| Verification engine | Reads actual state and judges completion using code-owned evidence rules |

AI output is always an untrusted proposal. It may request registered typed capabilities, but it cannot issue arbitrary shell text, grant permissions, set its own trusted confidence, weaken policy or claim success without evidence. Provider failure must not disable deterministic local functions. Provider choice, network use and data sent off-device must be explicit and inspectable.

## 6. Memory and experience

Memory is local-first and separated by purpose:

- **User memory:** user-stated preferences and stable configuration, with provenance and user controls.
- **Task history:** compact task state and outcomes, subject to retention limits.
- **Validated experience:** reusable strategy hints derived from successful, verified tasks, with version, source, confidence, expiry and revalidation.

Memory must be inspectable, correctable, exportable and deletable by the user. Inferences remain labeled as inferences. Raw conversations, credentials, one-time codes, payment data, Root grants, authorization challenges and sensitive logs must not become reusable skill memory. Memory may influence planning, never authorization.

## 7. Failure recovery and human collaboration

Failure is a first-class path. JARVIS should classify failures, preserve bounded evidence, distinguish retryable from non-retryable outcomes, avoid duplicate side effects, and try an alternative only when policy allows. Reversible actions may have explicit compensating steps; irreversible actions require stronger confirmation and must not promise undo.

Tasks should support pause, resume, cancel, user takeover and revalidation. After human action, JARVIS must observe again before continuing. If safe recovery is not possible, it should stop, explain what is known and ask for help.

## 8. Proactive assistance without uncontrolled autonomy

Future proactive behavior may include opt-in anomaly alerts, storage warnings, repeated-failure diagnosis and user-defined scheduled/event-triggered tasks. Each proactive rule needs visible origin, scope, schedule/quiet hours, battery/network constraints, rate limits, audit history, pause/disable controls and a missed-run policy.

No background action should be inferred from a vague preference. Proactive suggestions and autonomous execution are separate permissions. Always-on microphone or wake-word work is optional and must pass battery, thermal, foreground-service, privacy-indicator and immediate-stop release gates.

## 9. User experience

The default experience should remain simple:

- **Conversation:** natural-language goals, concise explanations and focused clarifications.
- **Task center:** current and past tasks, step timeline, progress, pause/cancel/resume and recovery state.
- **Voice entry:** optional push-to-talk first; custom wake-word only after measured device validation.
- **Settings and trust center:** provider/data controls, permissions, memory controls, skill management and device health.

Advanced diagnostics and logs remain available for troubleshooting, but are not the primary interface. Chinese and English are first-class languages. Voice must never be the only way to use JARVIS.

## 10. Resource, privacy and security principles

- Offline-first for core local operations; graceful degradation when Root, network, models or modules are unavailable.
- Load models and skills on demand; measure idle CPU, memory, battery and thermal impact on the target device.
- Prefer Android APIs; use Accessibility only with explicit enablement and semantic UI observation; use Root only for narrowly scoped capabilities that cannot be achieved otherwise.
- Least privilege, fail-closed validation, short-lived one-shot grants, task/step/attempt-bound evidence and bounded output.
- No arbitrary model-generated shell execution, no silent privilege escalation and no automatic replay of uncertain side effects.
- Local audit trail with redaction limits clearly disclosed; sensitive data egress requires narrow user choice.

## 11. Long-term platform evolution

Android is the first execution surface, not a permanent boundary. The same goal/task/capability contracts may later support a Windows companion, cloud services or other user-owned devices. Shared memory and task context require explicit user consent; each device retains its own capability registry, authorization boundary and audit trail. A failure or compromise on one surface must not grant authority on another.

## 12. Roadmap and non-negotiable sequencing

- **V0.5.x — Reliable capability core:** largely implemented; close remaining snapshot/review retention, output-bound, concurrency and target-device correctness gaps.
- **V0.6 — Honest single-task closure:** finish a useful task end-to-end with plan review, authorization, dispatch, observation, truthful verification, cancellation, recovery and handoff. Current task lifecycle is a foundation, not a complete agent loop.
- **V0.7 — Broader AI planning:** optional OpenAI planning currently supports one Settings-open or exact-name app-launch proposal. Expand to bounded multi-step plans only after each step has code-owned schemas, policy, identity, authorization and postconditions.
- **V0.8 — Memory and skill experience:** provenance, confidence, expiry/revalidation, local-first storage and user inspection/edit/export/delete. The current memory setting is only a preference; no memory engine exists.
- **V0.9 — First cross-app workflow:** Accessibility session/ticket/receipt security scaffolding exists, but no service or production workflow exists. Select one reversible, independently verifiable app workflow before enabling any Accessibility service.
- **V1.0 — End-to-end assistant and release hardening:** complete task loops, bounded recovery, privacy, explicit license, signed release and target-device regression.
- **Parallel, gated workstream — Voice:** push-to-talk and speech pipeline after task lifecycle/permission controls; always-on wake-word only after resource and privacy gates.
- **Long-term — Proactive and multi-device:** opt-in proactive services and additional execution surfaces, without shared implicit authority.

The sequence is dependency-driven. Do not accelerate AI, Accessibility, wake-word or state-changing Root features by weakening reliability gates.

## 13. Definition of meaningful progress

A feature counts as product progress only when it improves a real user task and includes:

1. a clear user goal and supported/unsupported scope;
2. code-owned capability and permission boundaries;
3. success and failure semantics;
4. verification evidence and truthful reporting;
5. cancellation, timeout and duplicate behavior;
6. tests appropriate to the layer;
7. resource/privacy impact and device validation where required;
8. documentation that distinguishes implemented, experimental and planned behavior.

A larger codebase, more commands, a green compile or an AI chat response alone is not evidence of a more capable assistant.

---

## English summary

JARVIS is a goal-driven personal agent, not a Root command launcher. Its connected core is **Understand → Plan → Act → Verify → Learn**. It uses a code-owned capability registry, least-privilege adapters, a durable task lifecycle, independent authorization and evidence-based verification. Hybrid AI may propose plans but never grants authority or executes arbitrary commands. Memory is user-controlled and cannot authorize actions. Failures must be contained, recoverable where safe, and handed back to the user when uncertain. Android is the first platform; any future desktop/cloud/device integration keeps independent permissions and audit boundaries.

This document defines the intended product direction. It does not claim that planned AI, memory, voice, Accessibility, proactive behavior or cross-device features are implemented.


## 14. Open, user-controlled multi-device agent direction

JARVIS is intended to become an open personal agent layer, with Android as its first host rather than its permanent boundary. The long-term system may coordinate user-selected phones, computers, wearables, vehicles and home devices. The shared agent plane may coordinate goals, plans and opt-in context, but every device must retain its own capability registry, permission broker, execution adapter, verifier and audit/recovery boundary. No device inherits another device's authority. Shared memory is opt-in and revocable.

This direction is strategic, not a reason to expand the current release scope. Complete reliable single-phone task execution, cancellation, verification and recovery first; add device adapters only after the task and capability contracts are stable. See [AI-native device ecosystem direction](docs/strategy/AI_NATIVE_DEVICE_ECOSYSTEM.md) and [ADR-0011](docs/decisions/ADR-0011-ai-native-multi-device-agent-direction.md).
