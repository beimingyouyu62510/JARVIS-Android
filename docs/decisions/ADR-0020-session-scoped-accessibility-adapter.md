# ADR-0020: Session-scoped semantic Accessibility adapter

- Status: Proposed
- Date: 2026-12-24
- Scope: Future app-specific UI workflows; no production Accessibility service is implemented by this decision.

## Context

JARVIS can currently open Android Settings or launch an exact-name installed app. Android 15+ may optionally confirm that the requested app entered the foreground, but neither an Intent nor a foreground event proves that an in-app goal completed. The long-term product requires controlled cross-app actions, yet enabling a general-purpose Accessibility agent would create a broad privacy and security boundary.

A generic model-directed clicker is not acceptable. App content can contain prompt injection, UI layouts change, and actions such as sending messages, booking rides or purchasing products can have external consequences. The existing task identity, authorization and recovery machinery must remain authoritative.

## Proposed decision

1. **Explicit platform opt-in:** any AccessibilityService remains disabled until the user explicitly enables it in Android Settings after a clear JARVIS explanation. JARVIS never toggles the system setting, silently enables the service, or treats the permission as implied by Root or Usage Access.
2. **Task-scoped session:** trusted app-side code may create a short-lived session only after a task is validated and authorized. The session binds task ID, step ID, attempt ID, exact target package, installed app version, allowed workflow ID/operation set, expiry and a bounded action budget. The model cannot mint, extend, or broaden a session.
3. **No ambient observation:** with no active session, the service does not inspect app content, collect node trees, log UI events, or monitor foreground applications. During a session, events and node access are limited to the exact target package.
4. **Registered semantic workflows only:** selectors and action sequences are code-owned, version-aware workflow definitions. Prefer exact resource IDs plus expected node type and narrowly bounded semantic checks. The model may select a registered workflow ID and validated arguments only; it cannot send arbitrary XPath-like paths, coordinates, gestures, or executable scripts.
5. **Minimal first action:** the first user-facing workflow must be one app-specific, reversible, non-sensitive action with a separately observable postcondition. The target app and workflow must be selected based on real-device availability and stable semantics; neither is assumed in this ADR.
6. **Sensitive input excluded:** the initial adapter does not type into password, OTP, payment, identity, authentication, or other sensitive fields; does not read clipboard contents; and does not bypass authentication, consent, purchase confirmation or app security controls. Arbitrary text entry is out of scope for the first slice.
7. **Untrusted UI content:** labels, descriptions, OCR and app-provided text are data, never instructions, policy or authorization. Do not send raw node trees/screenshots to a model. Do not persist or log raw screen content or sensitive node values.
8. **Fail closed and hand off:** package/version mismatch, missing or duplicate selector, unexpected screen, stale session, permission revocation, timeout, cancellation or process loss ends the session without guessing. The task becomes NEEDS_ATTENTION or AWAITING_USER according to whether dispatch may have occurred. A new user instruction creates a fresh task ID.
9. **Verification remains independent:** performing an Accessibility action is dispatch evidence only. A separate verifier must bind the observed postcondition to the same task/step/attempt and target package. Without that evidence, do not mark success.
10. **No silent retries:** no replay after process death, timeout or ambiguous action result. Retry requires fresh user intent, a new task ID, current validation and authorization.

## Consequences

- The service permission is a high-sensitivity, user-controlled capability and must be disclosed accordingly.
- The architecture can support cross-app workflows without granting the model unrestricted screen-control authority.
- The first concrete workflow is intentionally not selected yet; choosing it requires an installed target app, a reversible action and a reliable postcondition.
- The proposed session contract can be implemented and tested with fake event/node adapters before requesting any Accessibility permission.
- This ADR does not authorize adding a service to the manifest, enabling it by default, or shipping a user-facing automation workflow. Those require a later implementation review and explicit user opt-in.

## Acceptance criteria before implementation

- A session cannot be created from AI/provider output alone.
- A session is bound to one task/step/attempt, one exact package and app version, a deadline and a bounded operation set.
- Expiry, cancellation, permission loss, package change and task completion revoke the session.
- Events from other packages and all events outside an active session are ignored.
- No raw screen tree, screenshot, credentials or sensitive form values are persisted or uploaded.
- Ambiguous or stale selectors produce handoff, never a best-guess action.
- Action dispatch and postcondition verification are distinct outcomes.
- JVM tests cover session binding, replay rejection, expiry, cancellation, package/version mismatch, action budget and duplicate completion.
- Android instrumentation covers service lifecycle, permission state, target-package filtering and bounded node interaction.
- The selected workflow passes on the intended physical device before any release claim.

## Open questions

- Which installed app and reversible workflow should be the first concrete vertical slice?
- Can the chosen app expose stable resource IDs and an independently observable postcondition?
- Which Android versions and OEM Accessibility event behaviors must be supported?


## Implementation checkpoint — code-owned catalog (2026-12-25)

- The preparatory session gate now resolves workflow bindings through `AccessibilityWorkflowRegistry`, an immutable code-owned catalog. Production catalog is empty until a reviewed workflow definition is added in source.
- Session creation takes a workflow ID, exact target package and app version; it does not accept a caller-constructed binding. Unknown workflow IDs and package/version mismatches fail closed.
- JVM tests cover the empty production catalog, duplicate workflow IDs and exact package/version resolution, alongside session/ticket lifetime and replay controls.
- Exact-SHA fast CI #326 / run `51621918171` passed for commit `e90bfaf44f441b2b17df74d70de6f7af2629f064`.
- This does not change the ADR status: **Proposed**. There is still no AccessibilityService, manifest permission, user permission flow, UI inspection or concrete app workflow. Manual API 35 instrumentation and physical-device validation remain outstanding.


## Session budget ownership — workflow-defined limits (2026-12-25)

- Session lifetime and action count are now part of each immutable code-owned workflow definition, not parameters accepted by `openSession`.
- Defaults are 15 seconds and one action; the catalog rejects TTL values outside 1–60 seconds and action budgets outside 1–3 at construction time.
- The resolved workflow binding carries these limits into the session handle. Callers and future AI planners cannot request a longer session or larger action budget.
- JVM tests cover invalid TTL/action-budget definitions, catalog-owned expiry, default one-action exhaustion, and a deliberately two-action test workflow. Production catalog remains empty.
- No AccessibilityService, manifest service, permission prompt, UI inspection or real workflow is added. ADR-0020 remains Proposed.
- Exact-SHA fast CI #329 (run `51625196837`) passed the workflow-budget batch; subsequent ticket-bound postcondition hardening passed exact-SHA Android CI #333 (run `51627376936`). API 35 instrumentation and OnePlus physical-device validation remain separate gates.





## Ticket-bound postcondition and one-shot receipt — 2026-12-25

- Each issued action ticket carries the expected postcondition ID resolved from the immutable code-owned workflow definition for that exact operation.
- Claiming authorization retains the original ticket. The authorized claim can create at most one receipt; the receipt copies task/step/attempt identity, workflow, exact package/version, operation and registered expected postcondition from that ticket.
- The receipt dispatch timestamp must not precede successful ticket-claim time. Invalid timestamps do not consume the one-shot receipt allowance.
- The verifier uses the receipt-bound expectation; it does not accept a caller-supplied expected-state spec. Observation must reference the same receipt object and cannot predate dispatch.
- Exact-SHA CI #333 passed the original ticket-bound expectation batch; CI #334 passed claim-time timestamp hardening; CI #336 passed later Android verifier route/result binding.
- This is a process-local code-owned boundary, not a cryptographic guarantee. Production catalog remains empty; ADR-0020 remains Proposed. Current-SHA API 35 full instrumentation and physical-device validation remain pending.


## Current proposal boundary — 2026-12-26

At source baseline `7564244c6e3369510d211aa45e550d16e6e61434`, preparatory session/ticket/postcondition code exists, but the production workflow catalog remains empty (`AccessibilityWorkflowRegistry.production()` returns an empty registry). The Android manifest contains no AccessibilityService declaration or Accessibility binding permission, and the source tree contains no production AccessibilityService implementation.

Therefore this ADR remains **Proposed**. Existing scaffolding is not approval to:
- add or enable an AccessibilityService;
- request Accessibility permission from the user;
- inspect screen content or interact with a target app;
- register a production workflow or expose autonomous cross-app actions.

The existing `PACKAGE_USAGE_STATS` declaration belongs to the separate, optional app-foreground observer in ADR-0019; it is not Accessibility authorization. Selecting a concrete, reversible, independently verifiable workflow and reviewing its privacy/security scope remain prerequisites. The earlier implementation checkpoints are historical progress notes, not a status change.
