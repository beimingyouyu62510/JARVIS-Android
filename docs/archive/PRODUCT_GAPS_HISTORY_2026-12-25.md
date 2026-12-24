# JARVIS-Android — Product Gap History (archived 2026-12-25)

This file preserves the previous chronological product-gap and validation snapshots verbatim. It is historical evidence, not the live gap register. Read `PRODUCT_GAPS.md` on `main` for current open gaps.

---

## UI typography readability — 2026-12-25

- [x] Physical-device feedback identified undersized default typography on the first Liquid Glass build.
- [x] Static source audit found inconsistent text scaling: 100% default, 9–12sp micro-labels, and direct TextViews bypassing the app scale.
- [ ] Verify new 115% default and 90–140% scale control with exact-SHA Android CI.
- [ ] OnePlus 9 Pro visual acceptance at 115% and 140%: no clipped Chinese/English text, row collisions, composer overlap, or navigation truncation.
- Acceptance: body copy is comfortably readable at first launch; supporting labels remain legible; larger system/app font settings remain usable without clipping.

---

## UI/UX gaps — 2026-12-25

- [P2] First Liquid Glass-inspired visual pass is implemented, but still requires exact-SHA CI and physical-device review for clipping, contrast, font scaling, keyboard, scrolling and adaptive icon masks.
- [P2] Current UI remains a programmatic single-Activity view hierarchy; future component extraction should be incremental and driven by confirmed UX needs, not a large framework migration.
- Do not add a UI library solely for blur. The minSdk 26 baseline and low overhead take priority over expensive visual effects.

## Latest verified checkpoint — 2026-12-25

- Latest code SHA `f87cc78696fec015b8c5f20471fdb290414f6f34` passed exact-SHA Android CI Run #338 (`51635534416`), including Lint, JVM tests, Debug APK build, KernelSU ZIP validation, and artifact uploads.
- Recovery-review cross-store retention and logcat output-budget implementation gaps are closed at the code/fast-CI level. `system.logcat.capture` has a dedicated 192 Ki-character cap for its fixed 500-line request; runtime capture may still truncate if a device emits more data than the bound.
- API 35 full instrumentation passed Run #34 (`51637273422`): 27 tests, 0 failures, 0 errors, 0 skipped on API 35 AOSP ATD; XML artifact inspected. Physical OnePlus 9 Pro / crDroid Android 17 / KernelSU Next validation remains pending.
- Remaining product/release gaps include: no LICENSE (requires user decision), CI action deprecation warnings, MainActivity size/maintainability, no real multi-step cross-app workflow, no trusted semantic completion verification for general app tasks, and no target-device validation.

## Latest verified checkpoint — 2026-12-25

- Latest code-bearing SHA: `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486`; exact-SHA Android CI #336 (run `51631074949`) passed all fast validation and artifact-upload steps.
- Foreground observation now persists `VERIFYING` before the bounded UsageEvents query and performs lifecycle closure off the UI thread (CI #335 passed).
- Android verifier rejects capability/result-type and canonical-route mismatches; malformed app-launch evidence cannot verify (CI #336 passed).
- Latest full API 35 AOSP ATD run #33 passed 26 tests on older SHA `ec74b7df90438c347d8b88098beae03d6995f76d`; exact-SHA emulator validation for current code and OnePlus 9 Pro physical-device validation remain pending.
- ADR-0020 remains Proposed; production Accessibility workflow catalog is empty and no AccessibilityService, manifest service/permission, screen inspection or user-facing automation exists.
- Open audit items: recovery-review cross-store retention after a reviewed task becomes terminal; Root logcat output cap versus requested 500 lines; missing LICENSE; CI action deprecation warnings.
## Latest code checkpoint — 2026-12-24

- Latest code SHA: `5add9c82484a585353dd26a570deec2840f18f8c` (mainline session-gate implementation and regression-test correction).
- Previous code SHA `1cee24dbd2382b8fc301ce400c425eee6e107726` failed Android CI #324 (`51617571650`) in the combined Gradle validation step. Static review identified a mismatched expiry-test expectation; the implementation returns `EXPIRED` when a pending ticket expires, and the test now asserts that result. The fix is in `5add9c8`; do not treat it as verified until its exact-SHA CI finishes.
- Android CI #325 (`51617939869`) is running for exact code SHA `5add9c82484a585353dd26a570deec2840f18f8c`. Shell and KernelSU ZIP checks have passed; Android Lint/JVM tests/instrumentation-source compilation/Debug build are in progress.
- `AccessibilitySessionRegistry` is process-owned and ephemeral. It binds a session to task/step/attempt, package, app version, workflow, allowed operation IDs, expiry and a bounded one-shot action budget. It is not connected to an AccessibilityService, does not inspect UI, and adds no manifest service or permission.
- ADR-0020 remains Proposed. No generic UI automation is implemented. A concrete app-specific reversible workflow and independently verifiable postcondition must be selected before any user-facing Accessibility action is built.
- API 35 full Instrumentation for the foreground observer and consent-revocation fix remains pending manual execution. OnePlus 9 Pro / crDroid Android 17 / KernelSU Next validation remains pending.

## Accessibility preparation gate — 2026-12-24

- ADR-0020 records a proposed session-scoped semantic Accessibility design. It is not implemented, not enabled, and does not add a manifest service or permission yet.
- The next safe preparation step is a platform-independent session contract and fake-backed JVM tests: task/step/attempt binding, exact package + app version, expiry, cancellation, operation allowlist and bounded action count.
- Do not build a generic screen reader/clicker or choose a target app by assumption. A user-facing vertical slice requires a concrete installed app, one reversible action, stable semantic selectors and a separately observable postcondition.
- API 35 full Instrumentation for latest main SHA `188dfc2562d32dbdc8394ccdd1524cae815a767c` remains pending manual execution. Exact-SHA fast CI #322 passed.

## Latest verified checkpoint — 2026-12-24

- Live `main` HEAD at this checkpoint: `188dfc2562d32dbdc8394ccdd1524cae815a767c`.
- Exact-SHA Android CI Run #322 (`51616599168`) passed all steps: shell validation, KernelSU ZIP validation, Android Lint, JVM unit tests, instrumentation-source compilation, Debug APK build, and APK/module artifact uploads.
- Consent-revocation hardening is implemented: each foreground-observation poll re-checks both the in-app opt-in and Android Usage Access. A regression test was added; fast CI compiled the instrumentation source, but the full API 35 instrumentation suite for this SHA has not yet been run.
- API 35 AOSP ATD full instrumentation for the foreground-observation implementation remains a manual validation gate. OnePlus 9 Pro / crDroid Android 17 / KernelSU Next remains a separate physical-device gate.
- Current app behavior remains narrow: AI may propose only Settings open or exact-name app launch; foreground evidence proves only target-app foreground, not in-app completion. No Accessibility service or cross-app automation is implemented.

## Consent revocation hardening — 2026-12-24

- Static review found that the observer re-checked Android Usage Access before each query, but the in-app opt-in was checked only before starting the observer thread.
- The observer now receives a live consent predicate that re-checks both the in-app opt-in setting and Android Usage Access before every query. Turning the feature off during its bounded observation stops the next query; it does not affect the already-dispatched app launch.
- Added API 35 instrumentation coverage proving that consent revocation after one poll prevents subsequent UsageEvents queries.
- This is a narrow privacy-boundary fix. It does not broaden permissions, retain usage events, or change verification semantics.
- Code and documentation changes are committed together; exact-SHA fast CI and API 35 instrumentation status must be recorded from their actual runs.

## Foreground verification CI checkpoint (2026-12-24)

- Exact code SHA `71abfb5d9c87d9a62d93a421d441e876f10ef346` passed Android CI Run #321 (`51615691135`). Shell validation, KernelSU ZIP validation, Android Lint, JVM unit tests, instrumentation-source compilation, Debug APK build, and both artifact uploads succeeded.
- Artifacts: `jarvis-android-apk-v0.5.0` and `jarvis-ksu-module-v0.1.1`; both are available from the linked Actions run and expire after 14 days.
- The API 35 AOSP ATD instrumentation suite has not yet been run against this exact SHA. Run the manual Android Instrumentation workflow before treating the new UsageEvents query as emulator-validated.
- Physical OnePlus 9 Pro / crDroid Android 17 / KernelSU Next validation remains pending.
## Privacy refinement — API 35 package-filtered foreground observation (2026-12-24)

- Final implementation narrows ADR-0019 further: foreground verification is supported only on Android 15 / API 35 and later. This avoids using the older Usage Events API that cannot filter by package at the system query layer.
- API 35+ uses UsageEventsQuery.Builder with both setPackageNames(exactTargetPackage) and setEventTypes(ACTIVITY_RESUMED). No other app's event records are returned by the filtered query.
- On Android 8–14 (API 26–34), the optional verification feature reports unsupported and does not query UsageStats events. Normal app launching remains available.
- This supersedes the earlier draft's API 26–28 MOVE_TO_FOREGROUND fallback. The permission remains explicit opt-in, disabled by default, and revocable.
- Current code SHA: 71abfb5d9c87d9a62d93a421d441e876f10ef346. Exact-SHA fast CI Run #321 passed; API 35 Instrumentation for this implementation is pending a manual run. No physical-device verification claim.
## Accepted app foreground observation — implementation checkpoint (2026-12-24)

- User approved ADR-0019; status is now Accepted.
- Added opt-in, disabled-by-default Usage Access setting with an explicit bilingual rationale and Android Special app access handoff. Enabling requires both the JARVIS setting and Android Usage Access; revocation is checked before every query.
- Added bounded one-shot foreground event observation for app.launch only. It queries a short interval for the exact package and requires an ACTIVITY_RESUMED event (API 29+) or MOVE_TO_FOREGROUND event (API 26–28) at/after this launch's dispatch-start timestamp.
- A matching event may verify only that the target app entered foreground. It does not verify semantic in-app completion. No event data is persisted, logged, uploaded, or used for usage analytics.
- If opt-in/access is absent, revoked, unavailable, stale, or times out, app launch remains usable and task outcome remains NEEDS_ATTENTION.
- Implementation commit: 3883725260b5f72f6c69ed850186501bc7df77c7. Fast CI and API 35 instrumentation for this exact SHA are pending; no validation claim yet. OnePlus 9 Pro / crDroid Android 17 validation remains pending.
## Proposed next capability — optional app foreground observation (2026-12-24)

- Static review confirms current app launch dispatch remains NEEDS_ATTENTION; the existing Home recovery card already supports separate user reports without changing execution truth.
- Evaluated Android UsageStatsManager.queryEvents() as a narrow possible observer for the app.launch postcondition only: target package Activity resumed after this exact dispatch. This cannot verify semantic completion inside the app.
- Android requires the sensitive PACKAGE_USAGE_STATS special access. Proposal is disabled by default, user-enabled only from Settings with a clear rationale, checked before every observation, and safely degrades to unresolved on denial/revocation/stale/ambiguous evidence.
- Proposed ADR-0019 is deliberately Proposed, not Accepted. No manifest permission or production code was added. Implementation awaits explicit user approval.
## Latest continuation — AI planner lifecycle hardening (2026-12-24)

- Live main HEAD before this documentation checkpoint: `2f156313a1743dab7e426e9125ad6ddafd8f5d4d`.
- Exact-SHA Android fast CI #315 (run `51613458023`) completed successfully. All 21 job steps passed, including Shell validation, KernelSU ZIP validation, Android Lint, JVM unit tests, instrumentation-source compilation, Debug APK build and APK/module artifact uploads.
- Code change in `AiPlanningCoordinator`: a fatal planner `Error` is still rethrown, but the single-flight gate is released in `finally`; regression test `fatalPlannerErrorIsRethrownButDoesNotStrandSingleFlightGate` passed in JVM CI.
- Prior exact-SHA API 35 AOSP ATD instrumentation #32 (run `51612658744`) passed 23 tests with zero failures/errors/skips on the preceding coordinator implementation. The latest patch changes only the coordinator fatal-error cleanup/JVM regression path; no claim is made that #32 executed the latest SHA.
- OnePlus 9 Pro / crDroid Android 17 / KernelSU Next validation remains pending.

## Current product-facing execution checkpoint

- Android Settings and exact-name app launch are dispatch-only capabilities. UI copy correctly distinguishes “request accepted/launched requested” from task completion; the verifier leaves these outcomes unresolved rather than marking them successful.
- Platform review found no justified permission-free signal that proves the destination app's semantic task completed. Activity lifecycle callbacks are not destination evidence; Usage Access only indicates package foreground/usage; broad Accessibility is not enabled by default.
- Next: inspect the live UI/task lifecycle and design a minimal, explicit user acknowledgement path for dispatch-only actions. User acknowledgement must remain separate from trusted verification, must not authorize retry, and must never mutate the immutable execution outcome. No new ambient permission is justified for this step.

---

# Product gap analysis and capability roadmap

This document compares JARVIS with mature Android automation and voice-assistant patterns. It is a design reference, not a claim that these capabilities are implemented.

## Product position

JARVIS is a device-resident assistant for a rooted Android phone. Its differentiator is not a chat screen or a large list of shell commands. It should combine:

1. Natural-language interaction and persistent, user-controlled memory.
2. A typed capability system that can operate Android APIs, Accessibility and narrowly scoped Root actions.
3. Reliable task execution with previews, progress, cancellation, verification and recovery.
4. Offline-first operation, with optional local or remote AI providers.
5. A transparent audit trail that explains what it observed, decided, requested and changed.

## Lessons from established products

| Reference | Mature pattern worth learning | JARVIS adaptation |
|---|---|---|
| Tasker | Events, contexts, variables, reusable tasks, plugins and broad automation | Typed triggers, conditions, actions, variables and reusable skills; expose advanced flows without forcing every user to build them |
| MacroDroid | Accessible trigger-condition-action authoring and templates | Plain-language task creation that produces an editable, inspectable workflow |
| Automate | Explicit visual flow and step-by-step execution | A task timeline/flow viewer with input, output, duration, status and retry points |
| Offline voice assistants using sherpa-onnx/Vosk | Local wake-word, VAD, ASR and TTS components; cloud LLM is optional | Keep wake-word and basic commands local; let users select speech models and disable microphone listening completely |
| Home Assistant Assist-style systems | A clean separation between conversation, intent, integrations and device actions | AI proposes typed skill calls; capability broker independently authorizes every call |

## Important gaps not to overlook

### P0 — Reliability and safety foundation

- **Capability registry:** every skill declares stable ID/version, input/output schema, privilege level, data access, network requirement, timeout and whether it changes state.
- **Permission broker:** choose the least powerful route (Android API → user-approved Accessibility → Root). Check permissions immediately before execution; never trust an old grant.
- **Plan preview:** show the exact steps, affected targets, expected side effects and privilege before any state-changing task.
- **Execution state machine:** queued → validating → awaiting approval → running → verifying → succeeded/failed/cancelled/needs-attention.
- **Cancellation and kill switch:** cancel pending work, stop supported running work, and prevent new autonomous work. Explain when a command cannot be safely interrupted.
- **Verification:** a successful process exit or accepted Android Intent dispatch is not proof that the requested device state changed. Settings navigation remains dispatch-only. App launch may verify only that the exact target package entered the foreground, and only with explicit opt-in plus Android 15+ Usage Access; this is not semantic in-app completion (ADR-0019).
- **Recovery and undo:** define rollback for reversible actions; for irreversible actions, require stronger confirmation and clearly say no undo exists.
- **Idempotency and duplicate protection:** prevent repeated taps, voice retries or model retries from applying the same change twice.
- **Audit timeline:** record operation ID, skill version, permission path, approval, start/end, exit/result, verification and recovery. Do not store raw secrets or full conversation by default.
- **Failure containment:** bounded output, timeouts, process-tree cleanup where possible, concurrency limits, crash recovery and stale-task detection.

### P1 — A useful assistant rather than a Root command launcher

- **Device context:** battery/charging/thermal state, storage pressure, network/VPN state, foreground app, screen state and permission health, collected only when needed.
- **Diagnostics as reports:** normalized units, detected hardware nodes, confidence/availability, comparison over time and exportable support bundle.
- **Task engine:** reusable workflows with triggers, conditions, variables, branches, delays, retries and user-visible run history.
- **Notification and quick-action entry points:** notification actions, Quick Settings tile and launcher shortcut; voice must not be the only way to operate it.
- **Offline command catalogue:** local deterministic commands for flashlight, timers, volume, simple settings and diagnostic queries where Android APIs permit.
- **Network resilience:** local tasks continue offline; provider calls have timeouts, retry/backoff, connectivity awareness and explicit data-egress controls.
- **Import/export and backup:** versioned, validated settings/skill bundles; secrets excluded or encrypted separately; preview before import.
- **Health center:** show Root authorization, module marker, microphone permission, notification permission, battery-optimization status, storage and model availability without claiming that a module marker proves Root integration works.

### P2 — Personal intelligence

- **Memory with provenance:** distinguish user-stated facts, inferred preferences, temporary context and task history. Store source, timestamp, confidence and expiry.
- **Memory controls:** inspect, edit, correct, export and delete individual entries; local-first by default; never silently promote guesses into facts.
- **Conversation continuity:** summaries and task context with explicit retention controls; separate memory from raw transcripts.
- **Skill ecosystem:** signed/versioned skill manifests, declared permissions, compatibility checks, disable/uninstall and per-skill audit.
- **Provider abstraction:** local model, user-configured API and later providers behind one interface; no API key required for offline features.
- **Voice interruption:** barge-in, “stop”, pause/resume, push-to-talk fallback, visible microphone state and an obvious way to disable always-listening.
- **Accessibility and multilingual UX:** Chinese/English first, speech confidence display, editable transcript and confirmation for ambiguous commands.

### P3 — Advanced capabilities (only after the foundations)

- Context-aware suggestions that are opt-in, explain why they appeared and can be muted.
- Scheduled and event-driven tasks with quiet hours, battery/network constraints and missed-run policy.
- Optional integrations such as Home Assistant, calendar, reminders and user-selected web services.
- A desktop companion for development, log inspection and workflow editing, without making the phone depend on a PC.
- A local event bus/MCP-style adapter only after skill permissions and schema validation are stable.

## Recommended implementation order

The authoritative long-term product principles are in [PROJECT_VISION.md](PROJECT_VISION.md). This roadmap follows the agreed dependency order; it supersedes the earlier draft sequence in this file.

1. **V0.5.x — Reliable capability core (current stabilization):** fix planner negation/quotation/conditional false positives; resolve trusted confidence policy; strengthen snapshot invariants; bind verification evidence to route-bound one-shot invocation handles (implemented in ADR-0006); isolate Root invocation state and guarantee bounded cleanup. Validate AtomicFile and Activity lifecycle on an API 35 emulator before expanding privileges.
2. **V0.6 — Task orchestration and closure:** process-level task ownership, persist-before-side-effect snapshots, legal state/outcome transitions, cancellation, idempotency, invocation-bound verification, crash recovery and user handoff/resume. Code foundation is implemented; seven API 35 instrumentation tests pass on the current lifecycle baseline, while physical-device validation remains a gate.
3. **V0.7 — AI interface and intent understanding:** hybrid provider abstraction, natural-language goal interpretation and inspectable planning. Model output is an untrusted proposal limited to registered typed capabilities; local deterministic commands remain useful offline.
4. **V0.8 — Memory and skill experience:** provenance-bearing local-first memory, confidence, expiry/revalidation, deduplication and user inspect/edit/correct/export/delete controls. Memory never grants authorization.
5. **V0.9 — Cross-app control and perception:** semantic Accessibility adapter, app/screen observation, task/step/attempt-bound evidence and multi-app execution. Avoid fixed-coordinate-only automation.
6. **V1.0 — End-to-end task completion and release hardening:** bounded retries and compensating actions, long-run reliability, privacy, signed release, full target-device regression and documented compatibility.

**Parallel, gated voice workstream:** after task lifecycle and permission controls are stable, evaluate push-to-talk and local VAD/ASR/TTS. Custom always-on wake-word is optional and must pass battery/thermal, foreground-service, microphone-indicator, reboot and immediate-stop release gates. Voice must not block the task engine.

**Long-term evolution:** opt-in proactive assistance and additional execution surfaces (such as a Windows companion or cloud services) may be explored only after the core contracts are stable. Each device keeps independent permissions and audit boundaries; shared memory/context requires explicit user choice.

## Release gates

- A CI-green APK is not a device-validated APK.
- No autonomous state-changing Root action until schema validation, consent, audit, timeout, cancellation, verification and recovery are implemented and tested.
- No always-on wake-word release until battery impact, microphone indicator, foreground-service behavior, reboot behavior and stop control are tested on the target phone.
- No cloud provider receives Root credentials, raw logs, private files or device telemetry without an explicit, narrow user choice.
- Every feature must remain useful or fail clearly when Root, a module, network, AI provider or speech model is unavailable.

## Current implementation status — 2026-12-25

JARVIS is an early Android assistant prototype with conversational UI, settings, local event logs, a limited deterministic Chinese/English planner and an optional OpenAI remote planner. The remote planner is user-configured, sends chat task text only, and can propose one non-Root action: open Android Settings or launch an exact-name installed app. The proposal is untrusted, schema-validated and shown for explicit user review before entering the local capability/authorization/task path. It is not a general multi-step agent.

The code-owned capability registry exposes Android Settings, app launch and a small set of read-only Root diagnostics. There is no arbitrary shell execution. Sensitive system-log capture requires explicit confirmation. Root commands use fixed scripts, bounded output/timeouts and direct-process cleanup; the KernelSU module marker is not an app IPC bridge.

Task execution has process-owned coordination, durable AtomicFile snapshots, persist-before-side-effect boundaries, conservative recovery, fresh-task handoff and separate recovery-review metadata. User feedback remains independent of authoritative execution outcome. The optional app foreground observer is disabled by default, requires in-app opt-in and Usage Access, and runs only on API 35+ with exact-package/event filtering. It can verify only target-app foreground entry; Settings dispatch and in-app outcomes remain unverified.

Accessibility has only preparatory process-local session, ticket, claim, receipt and postcondition-verifier contracts. The production workflow catalog is empty. There is no AccessibilityService, manifest service/permission, screen inspection, concrete app workflow or user-facing automation.

Not implemented: voice or wake word, persistent memory/learning engine, multi-step AI planning, general cross-app orchestration, semantic in-app postcondition verification, scheduled/proactive tasks, signed production release and verified OnePlus 9 Pro compatibility. The memory setting stores a preference only.


### Verification status

- Exact-SHA fast Android CI #336 passed for code SHA `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486`: Shell checks, KernelSU ZIP validation, Android Lint, JVM tests, Instrumentation source compilation, Debug APK and module artifact uploads.
- Full API 35 AOSP ATD instrumentation #33 passed 26 tests with zero failures/errors/skips on older SHA `ec74b7df90438c347d8b88098beae03d6995f76d`; it does not cover later Accessibility ticket/receipt or latest Android lifecycle/verifier changes.
- Android launch verification is capability- and route-bound. Only `app.launch` evidence with a valid exact-package foreground observation can be `VERIFIED`; Settings dispatch remains `NEEDS_ATTENTION`. Foreground observation does not prove an in-app goal.
- The latest code has not yet passed an exact-SHA API 35 full instrumentation run or a physical OnePlus 9 Pro / crDroid Android 17 / KernelSU Next test.
- Open items: review metadata retention if a reviewed `NEEDS_ATTENTION` task becomes terminal; Root logcat output cap versus requested line count; real positive UsageEvents behavior; actual Root/KernelSU authorization; module install/boot/uninstall on the target phone.


### 2026-12-24 reliability update

- Current `main` checkpoint `d6438e92e40a33656162f5d78169eef8ca20101c`: Android CI passed, including lint, JVM tests, debug APK and KernelSU module packaging.
- API 35 AOSP ATD instrumentation passed all five tests on the same SHA. The KVM-enabled emulator started quickly and completed `connectedDebugAndroidTest`.
- Durable task-closure fault visibility and Root output capture hardening are implemented. Follow-up work is tightening reader-failure polling so a failed reader cannot leave the child blocked on a full pipe.
- This remains CI/emulator validation, not OnePlus 9 Pro physical-device validation.


### Partial task-creation failure boundary (2026-12-24)

A task creation may durably write PROPOSED and then fail while persisting VALIDATING. The runtime now removes only the unstarted in-memory task, preserves the last committed PROPOSED snapshot, and permits safe eviction of PROPOSED snapshots under capacity pressure. No active or potentially dispatched task is made evictable. Fault-injection coverage is included in the current CI run.


### Latest Android recovery validation — 2026-12-24

Exact-SHA Android CI #51493723893 and API 35 instrumentation #51493723906 passed for code checkpoint `a5daa767ea3127c72f6dae5d942ac7e77ff1e076`. Seven emulator tests passed (0 failed, 0 skipped). The new startup test confirms a corrupt AtomicFile leaves `TaskRuntime.snapshotStorageReady=false`, preserves the original bytes and keeps the repository unavailable. This is not an OS-level process kill/relaunch or physical-device test.

Android CI now filters out documentation-only commits and cancels superseded same-ref builds. The instrumentation workflow continues to run only for Android source, tests, build configuration or its own workflow changes.


### Latest main verification and artifact status — 2026-12-24

Current `main` HEAD `61b57c4ec87915a8e8b69b97576128a0eeadb68f` passed Android CI #51494276415 and API 35 AOSP ATD instrumentation #51494276450. Seven instrumentation tests passed (0 failed, 0 skipped) in 38 seconds. CI uploaded the V0.5.0 Debug APK (artifact `17729773445`), V0.1.1 KernelSU module ZIP (artifact `17730397299`) and instrumentation reports (artifact `17730693463`); these artifacts expire 2027-01-07. Successful packaging is not proof of installation or Root/module compatibility on the target phone.

Android Intent dispatch remains intentionally `NEEDS_ATTENTION`: the current adapter sees only that Android accepted the launch request. Do not report `VERIFIED` until a trusted observer can read back the destination state. The next implementation decision must weigh least-privilege observation against adding sensitive Accessibility/Usage Access permissions. See ADR-0009.

Outstanding device gates remain: OnePlus 9 Pro / Android 17 / KernelSU Next compatibility, Root authorization, module lifecycle, battery/thermal behavior, and genuine OS process-death/relaunch recovery.


## Long-term direction — open multi-device agent (2026-12-24)

JARVIS should evolve beyond a phone-only assistant into an open, user-controlled personal agent layer. Android remains the first execution surface. Future surfaces may include desktop, wearables, vehicles and home systems, but only after the single-device task contracts are stable.

Long-term architecture requirements:
- Separate a shared agent/coordination plane (goals, plans, opt-in context and task status) from per-device execution planes.
- Every device owns its own capability registry, permission broker, authorization, execution adapter, verifier, audit trail and recovery boundary.
- Shared memory/context is explicit, scoped, inspectable and revocable; no implicit cross-device synchronization of sensitive data.
- No device inherits another device's Root grants, credentials or execution authority.
- Prefer stable APIs and user-controlled integrations; avoid brittle coordinate-only UI automation as the default integration contract.
- Preserve provider independence, local-first operation and truthful evidence-based completion.

Differentiation hypotheses: user choice, bounded Root-aware Android capabilities, model independence, privacy controls, verifiable execution and interoperability. These are hypotheses to validate, not claims of superiority over commercial platforms.

**Scope gate:** do not start companion apps or multi-device orchestration now. Keep the agreed order: V0.5.x reliability → V0.6 task closure → V0.7 AI interface → V0.8 memory → V0.9 cross-app perception → V1.0 end-to-end Android release → post-V1.0 optional device adapters. See [AI-native device ecosystem direction](docs/strategy/AI_NATIVE_DEVICE_ECOSYSTEM.md) and [ADR-0011](docs/decisions/ADR-0011-ai-native-multi-device-agent-direction.md).


### Root process ownership and cleanup boundary (2026-12-24)

- Current implementation owns and terminates the direct `su` Process with bounded graceful/forcible waits. It does not yet guarantee termination of descendant processes or prove reader-thread exit on every Android/OEM implementation.
- This is a reliability validation gap, not a confirmed user-visible defect on the target OnePlus device. Do not advertise process-tree cleanup as implemented.
- Next engineering gate: define a minSdk 26-compatible ownership strategy with deterministic JVM tests, API 35 instrumentation where meaningful, and a physical OnePlus 9 Pro / crDroid / KernelSU Next check before claiming device-level process-tree behavior.


### Bounded Root process lifecycle extraction — 2026-12-24

- Direct `Process` termination and output-reader closure now have a dedicated lifecycle helper and deterministic JVM tests. Failure to exit within configured wait bounds is observable and reader non-exit marks output incomplete.
- `RootInvocationGate` now has explicit JVM regression coverage for cancellation before process attachment, after attachment, and after detachment. This verifies direct-process cancellation handoff boundaries without changing the atomic implementation.
- These are JVM-level ownership/cancellation tests only. Descendant-process termination is explicitly not guaranteed. Keep process-tree cleanup as an open device-level validation gap; do not infer it from direct-process tests.


### Recovered task history and review — current status (2026-12-24)

- Startup recovery and the read-only Home summary/detail are implemented. Recovered tasks are not hydrated into the active orchestrator and cannot be replayed.
- The separate review-state model, strict codec, bounded repository and Android AtomicFile store are implemented in code SHA `5609112d1987a33137ad6e76e2485f7bc62bb772`. The execution snapshot schema remains unchanged.
- JVM tests cover codec validation, duplicate/unknown references, write failure, timestamp monotonicity, immutable execution snapshots and bounded non-evicting retention. Android instrumentation covers AtomicFile round-trip, interrupted-write rollback and corrupt-file preservation.
- **Next:** integrate review state into process-owned `TaskRuntime`, then expose a compact review/history UI. Review storage corruption must disable review mutations and show an explicit warning without resetting review data, rewriting execution snapshots, or disabling otherwise healthy task execution.
- Reviewed entries remain accessible in history. User-reported completion/not-completion remains visibly self-reported and never changes `NEEDS_ATTENTION`, never counts as verification and never authorizes retry.
- Current retention binding: reviewable IDs come from all retained `NEEDS_ATTENTION` snapshots. This state is not evicted by the current snapshot repository. Revisit both stores before changing that policy.
- Exact-SHA Android CI #51565383460 targets code SHA `5609112d1987a33137ad6e76e2485f7bc62bb772`. At the last check it was in progress at the Gradle validation step; no conclusion or artifacts. No API 35 emulator or physical OnePlus validation has been performed.


### Recovery review runtime integration — implementation update (2026-12-24)

- The separate review metadata store is now wired into process-owned `TaskRuntime`. It uses its own app-private AtomicFile and independent readiness/failure status.
- The reviewable ID set is derived from all retained `NEEDS_ATTENTION` snapshots. Terminal and unstarted PROPOSED records are excluded; the Home list's three-item presentation limit does not truncate the review domain.
- If primary task history is unavailable, review status is unavailable. If only review storage fails or is corrupt, original task history remains available and task execution is not disabled. Corrupt review bytes are not silently cleared.
- Added JVM coverage for the complete reviewable-ID projection.
- Remaining: runtime-level failure-isolation tests, review-state UI actions, accessible full history, and explicit self-report labeling. No emulator or physical-device validation for this integration yet.


### Recovery review initialization fault isolation — 2026-12-24

- The runtime now uses a separately testable initialization boundary for secondary review metadata.
- JVM regression tests cover corrupt review-store isolation from healthy primary task history and the rule that review storage is not touched when primary task history is unavailable.
- This verifies the failure-boundary logic, not Android process-death behavior or physical-device storage behavior. Review controls/history UI remain outstanding.


## Recovered-task review UI — implementation batch (2026-12-24)

- Added an all-items recovery history entry point from the Home recovery card; reviewed items remain visible and display their independent review state.
- Read-only detail now offers three explicit user feedback actions: reviewed but unresolved, user-reported completed, and user-reported not completed.
- Feedback writes only to the separate RecoveryReviewRepository; the original TaskRecoverySnapshot remains unchanged. No adapter, verifier, Root command, retry, or grant restoration is called.
- Review-store unavailability is shown explicitly and disables feedback actions while preserving the read-only history.
- Runtime timestamp handling is monotonic and repository persistence remains write-before-publish. Failed writes are surfaced without changing the original recovery record.
- Exact-SHA CI and emulator/device validation are pending for this batch.


## Current checkpoint — review-store write failure injection (2026-12-24)

- Main HEAD before this batch: `04824e9635478d1d5d0c872a5433d07dc3c26a9c`; exact-SHA Android CI #51582016474 completed successfully.
- `TaskRuntime` now accepts an internal `RecoveryReviewStore` dependency, defaulting to the same app-private AtomicFile store. Production construction remains unchanged; tests can inject deterministic storage failures.
- Replaced filesystem-directory manipulation in `failedReviewWriteLeavesAuthoritativeRecoverySnapshotUnchanged` with a store that loads from the real AtomicFile store and throws `IOException` on save. The test asserts review storage initializes, the write fails, the authoritative snapshot remains identical, and in-memory review state remains `NOT_REVIEWED`.
- The primary-history parent directory is created before the secondary review bytes are written in `unavailablePrimaryHistoryDoesNotRewriteSecondaryReviewFile`; no directory-creation defect was found there.
- The three runtime-level Android instrumentation cases are source changes only until a manual API 35 instrumentation workflow completes. No emulator or physical-device result is claimed.
- Next: exact-SHA fast CI, then run the manual API 35 instrumentation suite. Do not expand recovery behavior until these failure boundaries pass.


## Validation update — recovery review storage (2026-12-24)

- The previously pending runtime fault-isolation batch is now validated: fast CI #51583876330 passed and API 35 AOSP ATD instrumentation #51584776058 passed all 17 tests (0 failures/errors/skips).
- Secondary review-store corruption/failure is isolated from authoritative task history; failed review writes do not publish metadata or mutate execution snapshots. AtomicFile rollback/corruption handling and Activity lifecycle delivery also passed.
- These results close the API 35 emulator validation gap for the current recovery-review implementation. They do not close physical OnePlus validation, true OS process-death/relaunch validation, or Root process-tree cleanup.
- Next reliability gaps remain Root lifecycle validation and observable Android intent postconditions. A successful `startActivity()`/dispatch is not proof that the requested destination state was reached.


## Latest validation — Android process lifecycle instrumentation (2026-12-24)

- Code SHA: `c74b1aff427094716db0ff2f5628baf9beb72b34`; fast Android CI #51585785227 passed.
- API 35 AOSP ATD instrumentation #51586283287 passed on the same code tree (workflow dispatched from documentation HEAD `fcbe5d29dbec03bbd1c22fe7a078efe0fc33596a`): 19 tests, 0 failures, 0 errors, 0 skipped. The downloaded XML report was inspected.
- `RootProcessLifecycleInstrumentedTest` passed both actual Android direct-process termination and output-pipe reader closure/join cases.
- This proves direct-process and pipe behavior on the API 35 emulator only. It does not prove process-tree termination, `su`/KernelSU behavior, OS process-death recovery, or physical OnePlus compatibility.
- Code review found no confirmed production defect in the current direct-process cleanup path. The remaining explicit limitations are direct-child-only ownership and lack of target-device evidence. Avoid changing process ownership semantics without a tested minSdk-compatible design.
- Next: define trustworthy destination-state observation for supported Android Intent routes, with least-privilege boundaries. Intent dispatch acceptance remains `NEEDS_ATTENTION`, not `VERIFIED`.


## Current engineering checkpoint — Android destination observation review (2026-12-24)

- Live main HEAD before this documentation batch: `185db4d394cbaa92b69b2c9eb48600bf38f5998a`.
- Reviewed `AndroidCapabilityAdapter`, `TaskVerificationCoordinator`, `CapabilityRegistry`, the manifest, and JVM/API 35 adapter tests.
- The manifest already declares a narrowly scoped `<queries>` intent signature for `ACTION_MAIN` + `CATEGORY_LAUNCHER`. This is the appropriate limited package-visibility declaration for the current exact-name launcher lookup; do not replace it with `QUERY_ALL_PACKAGES`.
- Current Android adapter tests cover exact visible launcher resolution, no-match/no-dispatch, Settings intent shape, and dispatch exceptions. JVM verifier tests ensure accepted Settings/app launch dispatch remains `NEEDS_ATTENTION`, never `VERIFIED`.
- Platform feasibility review: Activity lifecycle callbacks describe this application's Activity transitions. They do not identify the external foreground package or prove the destination's semantic task completed. A lifecycle return to JARVIS is not destination evidence.
- Usage Access / UsageStats observation would require a separate special-access permission and would only provide package-usage/foreground evidence, not semantic completion inside the target app. Accessibility would be broader still. Neither is justified as a default dependency for this baseline.
- Decision: keep the default observer permission-free. Treat dispatch acceptance as `NEEDS_ATTENTION`; treat any future user confirmation as a user report, not trusted verification. A future opt-in observer must be a separate capability with explicit scope, consent, revocation, freshness and task/attempt binding.
- No production code or permissions changed in this batch. The current narrow package query and verifier behavior are already correct; avoid adding an ambient observer just to create a green success state.
- Next: inspect UI presentation and cancellation semantics for launched-app tasks, then design a small user-facing acknowledgement/handoff path that cannot promote self-report into `VERIFIED`. Physical-device validation remains open.



## Current implementation batch — live unresolved-task review (2026-12-24)

- Live main HEAD before this batch: `45f24be941697701f7918589e6ddc201c463c80b`.
- Confirmed gap: Home derived its unresolved card only from immutable startup `recoveryResults`. A task newly reaching `NEEDS_ATTENTION` during the current process was durably saved but not shown until the next process start.
- Fix in this batch: project pending items from the authoritative current snapshot repository; allow the review repository to register a task only after TaskRuntime confirms its persisted snapshot is currently `NEEDS_ATTENTION`; keep review data separate from execution outcome.
- Added JVM coverage for current-session presentation and dynamic review registration, plus API 35 instrumentation for writing a current-session self-report and recovering it after a fresh runtime is created.
- User-reported completion remains separate review metadata; the authoritative task snapshot must remain `NEEDS_ATTENTION`. No retry, grant restoration, adapter or Root side effect is introduced.
- Validation is pending exact-SHA fast CI and manual API 35 instrumentation.



## User handoff closure — first safe increment (2026-12-24)

- Low-confidence requests now have a clear UI response: no action was executed; the user should restate the goal or target. The restated request is a new task, not a replay.
- Same-task revalidation from `AWAITING_USER` and `NEEDS_ATTENTION` is blocked to preserve task identity and the ADR-0013 fresh-task rule. Explicit approval of a still-pending `AWAITING_APPROVAL` task remains separate.
- Remaining work: surface pending `AWAITING_USER` records in a compact task history, provide an explicit safe dismissal/acknowledgement path, and eventually learn only from verified outcomes—not from self-report. Do not add broad monitoring permissions to solve this UI gap.

## Delivery acceleration update (2026-12-24)

The sequence above is now accelerated: do not defer AI until every recovery and reliability enhancement is complete. Keep the existing safety core, but develop AI planning and the first user-visible end-to-end task in parallel. The active execution plan is [DELIVERY_ACCELERATION_PLAN.md](docs/strategy/DELIVERY_ACCELERATION_PLAN.md).

Immediate priority:
1. Provider-neutral AI planning contract and strict structured-output validation.
2. User-configured provider with secure credential handling and deterministic local fallback.
3. AI plan preview → capability validation → authorization → execution → honest result/handoff.
4. A separately opt-in, revocable Accessibility adapter for one narrow semantic UI workflow.
5. Target-phone validation before expanding to more apps or autonomy.

The 30–45 day first-usable-assistant target is an aggressive planning target, not a delivery guarantee. Existing safety invariants remain unchanged: models cannot issue shell commands, grant permissions, choose risk levels or claim verification.

### AI planning contract — first implementation slice

The first code slice now defines an untrusted, provider-neutral `AiCapabilityProposal` and strict `AiPlanValidator`. The model can propose only one capability ID plus string arguments; a narrow code-owned read-only allowlist is applied, sensitive log capture is excluded, and every argument is checked by the existing capability registry. No model-provided risk, confidence, permission, route, task identity or shell text is accepted. An accepted proposal still requires explicit user review before it can become an executable command. This does not yet include a provider, network transport or UI integration.

### Validator hardening follow-up

A CI regression test caught that normalizing a capability ID with `trim()` could remove a trailing control character before validation. The validator now checks the original raw identifier and rejects malformed model output rather than silently repairing it.


### AI planning security gate — Root exclusion (2026-12-24)

- [x] Restrict the initial AI proposal allowlist to non-Root Android Settings and app-launch capabilities.
- [x] Independently reject registry capabilities with `requiresRoot = true`; read-only risk classification alone is insufficient.
- [x] Add regression coverage for current Root diagnostics and document the decision in ADR-0016.
- [ ] Complete exact-SHA CI for code SHA `a6453857ddbbcc41256491985b116870b05edb91`.
- [ ] Implement provider transport, structured response parsing and secure credential storage only after inspecting current chat/settings integration points.


### AI provider and credential security — first infrastructure slice (2026-12-24)

- [x] Add fixed HTTPS OpenAI Chat Completions transport with redirects disabled and cleartext traffic disabled.
- [x] Bound task input and provider response sizes; apply connect/read timeouts; avoid logging credentials and request/response bodies.
- [x] Parse only the exact single-action JSON schema; keep the existing allowlist/registry validator as a separate required gate.
- [x] Encrypt API credentials using AES-GCM with an Android Keystore key; persist only ciphertext and IV.
- [x] Add instrumentation tests for parser rejection and encrypted credential storage/removal.
- [ ] Exact-SHA fast CI for code SHA `674e253c97cee40fd6ab4de97bcd0b7870f1d8f9` (#310 running at checkpoint).
- [ ] Execute new instrumentation tests on API 35 emulator.
- [ ] Add settings UI to configure/remove credentials with explicit privacy and separate API billing disclosure.
- [ ] Wire provider calls into chat on a background thread; validate proposal; show preview; require a real UI confirmation before passing it to the existing task/authorization pipeline.
- [ ] Keep deterministic local planner as fallback when provider is not configured or unavailable.

No API key UI or active provider chat call is available to users yet. The provider foundation must not be described as a completed AI assistant integration.


## AI-first user workflow — current implementation checkpoint

- [x] Secure fixed-HTTPS OpenAI transport, strict one-action JSON parsing, bounded I/O and Android Keystore AES-GCM API-key storage.
- [x] Settings UI for saving/removing the API key with explicit remote-processing and separate-billing disclosure.
- [x] Background chat planning when a key is configured; provider proposal must pass the existing capability validator and be previewed.
- [x] A real user approval button is the only UI path that converts the validated AI proposal into a command; existing authorization and task lifecycle still gate execution.
- [x] Deterministic local planner fallback when no key is configured, provider/network fails, or a proposal is rejected.
- [ ] Exact-SHA fast CI for source checkpoint `394219d71cc9bab77de0a9b700660b62e76e2925`.
- [ ] Execute provider parser and Keystore instrumentation on API 35 emulator.
- [ ] User-configured API key and OnePlus 9 Pro physical-device smoke test.
- [ ] Destination-state observation and end-to-end goal verification remain unimplemented.

The first AI experience supports only a single proposed action: open Android Settings or launch an exactly named installed app. The task text and fixed planner instructions are sent to OpenAI only after the user configures a key. Local logs, Root output, task history and device telemetry are not sent. Provider access may incur API charges separate from a ChatGPT subscription. Model output never controls privilege, authorization, execution route, shell commands or verification.


### CI #311 compile fix

- Exact-SHA run #311 failed at `MainActivity.kt:902`: `EditText` has no Kotlin `singleLine` property setter. Replaced it with the Android `setSingleLine(true)` method. No behavioral change intended. The failure was a compile-time UI wiring issue; shell and KernelSU ZIP checks passed. Re-run exact-SHA CI after this fix.


## AI integration — current validation and lifecycle gap (2026-12-24)

- Exact-SHA Android CI #312 passed for `59b840659d74577448c5d284f7b9927e33e01ca4`, including Lint, JVM tests, Android instrumentation-source compilation, Debug APK build, and KernelSU package validation/artifacts.
- The AI provider parser and encrypted credential instrumentation tests are present and compile, but the matching manual API 35 emulator workflow has not yet been run. OnePlus 9 Pro physical validation remains pending.
- Android Settings/app-launch dispatch is deliberately classified as `NEEDS_ATTENTION`; a successful Intent dispatch is not a verified destination state. No Usage Access or broad Accessibility observer is enabled by default.
- Newly identified P1 lifecycle issue: remote AI planning is currently launched by an Activity-owned thread. Destroying the Activity before callback delivery can discard the result; recreating the Activity can permit a duplicate request while the original call remains active. This may waste paid API usage and lose UI state. It does not currently bypass local validation, user review, authorization, or task lifecycle.
- Next: make AI request ownership process-scoped and result delivery lifecycle-safe, enforce one in-flight request across Activity recreation, and ensure a returned proposal is only displayed for explicit user review—never auto-executed after recreation. Add deterministic tests for recreation, duplicate submission, completion while no Activity is resumed, and provider failure.


## AI lifecycle reliability — process-owned request handling (2026-12-24)

- Implemented process-scoped ownership for remote AI planning, replacing Activity-owned request threads. A single-flight gate spans Activity recreation, and a weak-listener mailbox retains completed results until explicit user review.
- Pending proposals block new provider requests until approved or cancelled. Dialog Back/outside dismissal is disabled; explicit Cancel is required to acknowledge and discard a proposal.
- Requests/results remain process-local and are never replayed after process death. A proposal is never auto-executed after Activity recreation; local validation and explicit confirmation remain required.
- Deterministic JVM coverage added. Awaiting exact-SHA CI and manual API 35 instrumentation; physical OnePlus validation remains pending.


### AI coordinator compile correction

- CI #313 identified three Kotlin integration errors in the first process-owned AI request batch: public override/internal event visibility mismatch, missing TaskRuntime listener delegates, and trailing-lambda binding to the wrong constructor parameter.
- All three are corrected in the follow-up source. The result publication path also releases the in-flight gate in `finally`. Await exact-SHA CI before marking the lifecycle improvement validated.


## Validation milestone — process-owned AI request lifecycle

- Fast CI #314 passed on `9a4b051c6136dd00f5b3488e089b371cfa0db7b7`.
- API 35 AOSP ATD Instrumentation #32 passed on the same SHA; inspected report: 23 tests, 0 failures, 0 errors, 0 skipped. AI provider parser/Keystore, capability adapter, AtomicFile persistence, Root process/pipe and TaskRuntime lifecycle suites all ran.
- This is emulator evidence only; no real OpenAI network request, process-kill recovery, or OnePlus 9 Pro physical validation is claimed.
- A follow-up hardening change releases the coordinator single-flight gate in `finally` if a fatal planner `Error` propagates while the process remains alive. A regression test is added; awaiting its own fast CI.


## Accessibility workflow registration checkpoint (2026-12-25)

- The session gate now resolves workflow bindings from an immutable code-owned `AccessibilityWorkflowRegistry`; production catalog is intentionally empty. Model/provider output cannot register a workflow or pass an arbitrary binding into session creation.
- Exact-SHA fast CI #326 / run `51621918171` passed on `e90bfaf44f441b2b17df74d70de6f7af2629f064`, including Lint, JVM tests, instrumentation-source compilation, Debug APK and APK/KernelSU artifact uploads.
- Tests cover production-empty behavior, unknown workflow, exact package/version matching and duplicate IDs in addition to existing session/ticket controls.
- Still absent: AccessibilityService, manifest service, user permission flow, UI-node inspection, real workflow, app-specific postcondition verifier and cross-app execution.
- ADR-0020 remains Proposed. Next engineering slice is fake-backed workflow resolution and verifier contracts. Choosing the first real workflow requires a confirmed installed app and a reversible operation with a reliable independent postcondition; do not assume either.
- Manual API 35 instrumentation for this exact code and OnePlus 9 Pro physical validation remain pending. CI source compilation is not runtime proof.


## Session budget ownership — workflow-defined limits (2026-12-25)

- Session lifetime and action count are now part of each immutable code-owned workflow definition, not parameters accepted by `openSession`.
- Defaults are 15 seconds and one action; the catalog rejects TTL values outside 1–60 seconds and action budgets outside 1–3 at construction time.
- The resolved workflow binding carries these limits into the session handle. Callers and future AI planners cannot request a longer session or larger action budget.
- JVM tests cover invalid TTL/action-budget definitions, catalog-owned expiry, default one-action exhaustion, and a deliberately two-action test workflow. Production catalog remains empty.
- No AccessibilityService, manifest service, permission prompt, UI inspection or real workflow is added. ADR-0020 remains Proposed.
- Exact-SHA fast CI for this batch is pending; API 35 instrumentation and OnePlus physical-device validation remain separate gates.

