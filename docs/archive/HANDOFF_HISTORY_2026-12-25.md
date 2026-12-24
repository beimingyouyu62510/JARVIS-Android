## Current continuation checkpoint — 2026-12-25 (autonomous evolution protocol)

- Added `docs/strategy/AUTONOMOUS_EVOLUTION_OPERATING_PROTOCOL.md` and linked it from `docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md`.
- Protocol covers the repeatable session loop, batch lifecycle, bottleneck-first priority, evidence ledger, bounded experiments, reusable playbooks, A0–A4 autonomy boundaries, rollback/escalation and batch record template.
- This is a process design rollout, not proof of measured efficiency improvement. Existing consolidated-CI experiment remains unevaluated.
- Next: on the next meaningful batch, use the batch record and identify one evidence-backed primary bottleneck; pilot bottleneck radar + retrospective for two batches. Keep only one primary implementation task and at most one independent secondary task.
- Preserve product delivery: do not let process design displace a useful JARVIS vertical slice. Do not change code/CI safety, permissions, privacy, release or product direction without required approval.

---

## Current continuation checkpoint — 2026-12-25 (IME static review)

- Live `main` HEAD: `dfd2ebd5bc6b49177aabcc54c7c0d679e20561f3`; latest code-bearing UI commit: `a55a33b011940cf9609a64beba2ee56fac521f1e`. No code was changed in this review.
- Static review of `MainActivity.kt` found the expected layout/inset structure: composer outside transcript scrolling; API 35+ system bars + display cutout + IME handling; API 26–34 visible-frame fallback; navigation visibility transition handling; post-layout transcript scroll-to-bottom.
- No definite source-level defect was confirmed. Runtime behavior is still unverified. The successful Actions run on `de878fb` predates `e879733` / `a55a33b` and is not evidence for the current IME code. `fetch_commit_workflow_runs` returned no push runs for `e879733`, `a55a33b` or the current documentation HEAD.
- Current UI validation gap: no dedicated Activity/UI instrumentation coverage for IME visibility, composer position or transcript scrolling. Avoid brittle screenshot assertions; consider deterministic layout/insets tests if the current architecture permits them.
- Next: continue the same batch with a focused review of message submission, asynchronous reply rendering and scroll anchoring; then consolidate CI once the batch is ready. On the OnePlus 9 Pro, manually verify keyboard open/close, send, long replies, navigation restoration, 115%/140% text scale, landscape and cutout. Do not claim the IME issue fixed until device evidence exists.
- Do not start a full CI solely for this documentation checkpoint. Preserve the existing batch-validation policy and do not weaken tests.

---

## Typography correction — 2026-12-25

- User installed the Liquid Glass build on OnePlus 9 Pro and reported that the default interface text is too small.
- Root cause: the app defaulted to 100%; many secondary labels used 9–12sp, and several manually-created TextViews (status chip, navigation, send button) bypassed the app font-scale preference.
- Current batch: set first-install default to 115%; widen selectable scale to 90–140%; centralize text sizing with a minimum readable baseline for micro-labels; include status, navigation, chat, composer, quick actions, diagnostics, logs and settings; preserve Android system font scaling.
- Validate exact-SHA fast CI, then install the new APK and review at 115% and 140% on OnePlus 9 Pro. Specifically check Chinese/English wrapping, compact rows, keyboard/composer, scrolling and bottom navigation. Do not claim physical visual validation until the user reports it.
- Previous Liquid Glass code SHA: 932bceaecd8f4333267e4372f86f6cfa22fc116d; its exact-SHA Android CI #339 passed (run 51641077297).

---

## UI polish milestone — 2026-12-25

- User reprioritized the next work batch: polish the app UI and launcher icon before resuming the physical-device feature-validation gate.
- Visual direction: iOS Liquid Glass as inspiration, not a literal iOS clone. Preserve JARVIS dark-first navy + technology-cyan identity, system language, optional light theme and local-first simplicity.
- Implement translucent gradient glass surfaces, subtle borders, floating header/navigation, consistent cards/chat/composer/buttons, and a redesigned adaptive J monogram icon. No new UI dependency and no API-31-only blur; minSdk 26 remains supported.
- Design specification: `docs/strategy/UI_DESIGN_SYSTEM.md`.
- Current status: source/resources/docs prepared in this commit; wait for exact-SHA Android CI before calling it build-verified. Physical-device visual review remains pending.
- Next: inspect CI, then request OnePlus 9 Pro visual feedback after a build artifact is available. Verify dark/light themes, font scale, keyboard, scrolling and launcher masks. Do not resume Accessibility work as part of visual polish.

---

## Continuation checkpoint — 2026-12-25 (re-baselined first vertical slice)

- Live `main` HEAD when this note was written: `e1013aa41bb5575760cb6a41c786e496352a13ec`. The latest code-bearing SHA remains `f87cc78696fec015b8c5f20471fdb290414f6f34`; commits after it are documentation-only. No new CI run is implied by this note.
- Exact-SHA Android CI #338 (`51635534416`) passed for `f87cc78`. API 35 AOSP ATD Instrumentation Run #34 (`51637273422`) passed 27 tests with 0 failures/errors/skips on descendant `b1397b8164adeeff3af775834c8acce2ce85d95c`.
- Re-baselined first executable slice: natural-language request → local/AI single-step plan → explicit review → exact-name app launch → optional API 35+ exact-package foreground observation → honest result/recovery. The implementation already exists; it is not yet a semantic in-app workflow and is not physically validated.
- Immediate next milestone is target-device validation on OnePlus 9 Pro / crDroid Android 17 / KernelSU Next, not another generic framework or Accessibility service. Test Root grant/diagnostics, exact app launch, Usage Access enable/revoke and foreground observation, cancellation/process cleanup, and KernelSU helper install/boot/uninstall. Keep results separated by evidence level.
- Accessibility remains disabled and production workflow catalog empty. Do not request Accessibility access until a specific reversible app action and an independently observable semantic postcondition have been selected.
- The first target-device smoke test can use app launch/foreground only; if Usage Access is unavailable or denied, launch remains usable and outcome must stay unresolved. Never treat package foreground as proof that an in-app task completed.
- Next assistant session: read this checkpoint, verify live branch/CI again, and ask only for the missing physical-device result if needed. Do not create another HEAD-only documentation commit unless a substantive batch is ready.

---

## Latest handoff — 2026-12-25

- Live `main` HEAD at this checkpoint: `f6909f770ea2f81727b1508a62edef269828f37c`; latest code-bearing SHA: `f87cc78696fec015b8c5f20471fdb290414f6f34`.
- Exact-SHA Android CI Run #338 (`51635534416`) for `f87cc78` completed successfully: shell validation, KernelSU ZIP validation, Android Lint, JVM tests, Debug APK build, and APK/module artifact uploads all passed.
- Artifacts: `jarvis-android-apk-v0.5.0` and `jarvis-ksu-module-v0.1.1`; available from [Run #338](https://github.com/beimingyouyu62510/JARVIS-Android/actions/runs/51635534416), subject to the 14-day retention window.
- `system.logcat.capture` now has a capability-specific 192 Ki-character bounded output budget for its fixed 500-line request; ordinary Root diagnostics remain at 14,000 characters. The logcat budget remains below the 256 Ki-character local snapshot cap. Runtime behavior and truncation on the target device are not yet validated.
- Recovery-review cross-store retention fix (`a337bb2`) and logcat output-budget fix (`f87cc78`) both have exact-SHA fast CI evidence. The earlier audit findings for these two implementation gaps are closed at the code/fast-CI level, not at the full runtime/device-validation level.
- API 35 full instrumentation passed: Android Instrumentation Run #34 (`51637273422`), run head `b1397b8164adeeff3af775834c8acce2ce85d95c` (direct descendant of code SHA `f87cc78`). Inspected XML: 27 tests, 0 failures, 0 errors, 0 skipped on API 35 AOSP ATD. Artifact: `android-instrumentation-results-51637273422`.
- Remaining validation gate: OnePlus 9 Pro / crDroid Android 17 / KernelSU Next physical-device smoke test. Emulator success does not establish OEM/Root/module compatibility.
- Preserve all existing handoff notes below; refresh only their latest checkpoint when new evidence is available.
- Health review cadence: weekly lightweight, biweekly comprehensive, milestone audits. Policy: `docs/strategy/PROJECT_HEALTH_REVIEW_CADENCE.md`.

## Project health review policy — adopted 2026-12-25

- Every 7 days: lightweight health check of live main/CI, blockers, progress and documentation freshness.
- Every 14 days: comprehensive audit with a dated report and prioritized, testable work plan.
- At each major milestone: focused end-to-end milestone audit.
- Trigger an immediate focused review for material security, data-integrity, authorization or release-blocking issues.
- Policy and required evidence/output format: [docs/strategy/PROJECT_HEALTH_REVIEW_CADENCE.md](docs/strategy/PROJECT_HEALTH_REVIEW_CADENCE.md).
- First lightweight check due 2027-01-01; first comprehensive audit due 2027-01-08. These are due dates, not an automatic background scheduler.

## Latest verified checkpoint — 2026-12-25

- Latest code-bearing SHA: `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486`; exact-SHA Android CI #336 (run `51631074949`) passed all fast validation and artifact-upload steps.
- CI #335 (run `51630586076`) also passed. It fixed task-state ordering so foreground verification persists `VERIFYING` before waiting for UsageEvents, with lifecycle closure off the UI thread.
- CI #336 also passed canonical verifier binding: capability ID, invocation route and result type must agree; malformed app-launch evidence and cross-capability foreground evidence cannot verify.
- Latest full API 35 AOSP ATD run #33 passed 26 tests on older SHA `ec74b7df90438c347d8b88098beae03d6995f76d`; current-SHA emulator validation and OnePlus 9 Pro physical-device validation remain pending.
- ADR-0020 remains Proposed; production Accessibility workflow catalog is empty. No AccessibilityService, manifest service/permission, screen inspection or user-facing automation exists.
- Open audit items: recovery-review cross-store retention if a reviewed task becomes terminal; Root logcat output cap versus requested 500 lines; missing LICENSE; CI action deprecation warnings.

## Latest code checkpoint — 2026-12-24

- Latest code SHA: `5add9c82484a585353dd26a570deec2840f18f8c` (mainline session-gate implementation and regression-test correction).
- Previous code SHA `1cee24dbd2382b8fc301ce400c425eee6e107726` failed Android CI #324 (`51617571650`) in the combined Gradle validation step. Static review identified a mismatched expiry-test expectation; the implementation returns `EXPIRED` when a pending ticket expires, and the test now asserts that result. The fix is in `5add9c8`; do not treat it as verified until its exact-SHA CI finishes.
- Android CI #325 (`51617939869`) is running for exact code SHA `5add9c82484a585353dd26a570deec2840f18f8c`. Shell and KernelSU ZIP checks have passed; Android Lint/JVM tests/instrumentation-source compilation/Debug build are in progress.
- `AccessibilitySessionRegistry` is process-owned and ephemeral. It binds a session to task/step/attempt, package, app version, workflow, allowed operation IDs, expiry and a bounded one-shot action budget. It is not connected to an AccessibilityService, does not inspect UI, and adds no manifest service or permission.
- ADR-0020 remains Proposed. No generic UI automation is implemented. A concrete app-specific reversible workflow and independently verifiable postcondition must be selected before any user-facing Accessibility action is built.
- API 35 full Instrumentation for the foreground observer and consent-revocation fix remains pending manual execution. OnePlus 9 Pro / crDroid Android 17 / KernelSU Next validation remains pending.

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
- Implementation commit `188dfc2562d32dbdc8394ccdd1524cae815a767c`; exact-SHA Android CI #322 (`51616599168`) passed. API 35 full Instrumentation remains pending manual execution.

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

# Development handoff

### Next work order

1. Run the API 35 AOSP ATD Instrumentation workflow for current main before adding Android Accessibility components.
2. Continue read-only review of task authorization, process-owned runtime and completion delivery.
3. Implement only a platform-independent Accessibility session contract with fake-backed JVM tests, following proposed ADR-0020. Do not add a manifest service or request Accessibility opt-in in this batch.
4. Select the first concrete app workflow only after the user/device environment and a reversible, independently verifiable postcondition are known.
5. Keep README claims aligned with actual shipped behavior; current APK has no Accessibility automation.


## Current implementation batch — live unresolved-task review (2026-12-24)

- Live main HEAD before this batch: `45f24be941697701f7918589e6ddc201c463c80b`.
- Confirmed gap: Home derived its unresolved card only from immutable startup `recoveryResults`. A task newly reaching `NEEDS_ATTENTION` during the current process was durably saved but not shown until the next process start.
- Fix in this batch: project pending items from the authoritative current snapshot repository; allow the review repository to register a task only after TaskRuntime confirms its persisted snapshot is currently `NEEDS_ATTENTION`; keep review data separate from execution outcome.
- Added JVM coverage for current-session presentation and dynamic review registration, plus API 35 instrumentation for writing a current-session self-report and recovering it after a fresh runtime is created.
- User-reported completion remains separate review metadata; the authoritative task snapshot must remain `NEEDS_ATTENTION`. No retry, grant restoration, adapter or Root side effect is introduced.
- Exact-SHA fast CI #51590325821 passed; manual API 35 instrumentation remains pending.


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



> **Purpose:** Make every development session restartable from repository evidence, without depending on chat history or an individual assistant's memory.
>
> **Start here:** Read this file first, then [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md), [PRODUCT_GAPS.md](PRODUCT_GAPS.md), and the relevant source/tests. The live GitHub branch and exact-SHA CI results always override copied status text.


## Authoritative live checkpoint — 2026-12-24

- Live main HEAD at this checkpoint: `fcbe5d29dbec03bbd1c22fe7a078efe0fc33596a`. This is a documentation-only commit following code SHA `c74b1aff427094716db0ff2f5628baf9beb72b34`.
- Android CI #51585785227 passed for code SHA `c74b1aff`: Shell validation, KernelSU ZIP validation, Android Lint, JVM unit tests, Android instrumentation-source compilation, Debug APK build and artifact uploads.
- Manual API 35 AOSP ATD instrumentation run #51586283287 completed successfully on the documentation checkpoint (same code tree as `c74b1aff`): **19 tests, 0 failures, 0 errors, 0 skipped**. This includes both `RootProcessLifecycleInstrumentedTest` cases for direct Android process termination and output-pipe reader shutdown.
- Artifact `android-instrumentation-results-51586283287` was inspected; the XML test report confirms all 19 cases passed. The workflow's instrumentation job and report upload both succeeded.
- Root cleanup currently owns only the direct `Process`; process descendants are not guaranteed to terminate. The new emulator tests deliberately use `exec` so they test one direct process, not a process tree. No `su` or KernelSU integration was exercised.
- Physical OnePlus 9 Pro / crDroid Android 17 / KernelSU Next validation, genuine OS process-death/relaunch, and Android Intent destination-state verification remain open gates.
- Next engineering focus: inspect and design least-privilege, observable postconditions for supported Android Intent actions; do not equate `startActivity()` acceptance with task success. Keep Root process-tree behavior explicitly unclaimed until a safe, minSdk-compatible strategy and device evidence exist.

## 1. Historical checkpoint notes (do not override live status)


- Branch: `main`
- Current `main` HEAD: `4b0edbe5b6a3719fea404eade98335592a2d681e` (`Fix renamed Android launch outcome consumer`).
- Exact-SHA Android CI #51497274258 passed Lint, JVM unit tests, Debug APK build, shell validation, KernelSU module metadata/ZIP validation and artifact uploads.
- Exact-SHA API 35 instrumentation #51497274123 failed before executing tests: `AndroidCapabilityAdapterInstrumentedTest.kt` still referenced the old `AppLaunched` type twice. This is a test-source compilation defect, not an emulator/runtime failure.
- The next batch corrects those references, makes ordinary Android CI compile Android instrumentation sources (without booting an emulator), and changes the emulator workflow to manual batch-only dispatch.
- Android Intent dispatch remains deliberately unverified: `startActivity()` acceptance only yields `NEEDS_ATTENTION`, never `VERIFIED`. The adapter result is `AppLaunchDispatched`; no destination read-back observer is implemented yet (ADR-0009).
- Root output capture polls reader failures while the process runs. Ordinary IO failures terminate the child promptly and become typed `OutputReaderFailure`; fatal `Error` values are rethrown by the command thread after cleanup. Process-tree termination on all OEM Root implementations still needs device validation.
- Physical OnePlus 9 Pro / Android 17 / KernelSU Next validation, Root-manager compatibility, battery/thermal behavior, and real OS process-death behavior remain pending.
- Product version remains V0.5.0; internal architecture commits do not imply a user-facing release.

**Mandatory freshness check:** Before any code edit, fetch `main` and confirm its HEAD. Fetch the workflow run associated with that exact SHA; never assume the checkpoint above is still current. If HEAD has moved, inspect the intervening commits and use the new state.

## 2. Product and engineering invariants

1. JARVIS is a practical goal-driven Android assistant, not a Root command launcher.
2. The intended loop is Understand → Plan → Act → Verify → Learn. Do not claim a task succeeded merely because an API accepted a request.
3. Local deterministic capabilities are the first execution layer; AI is a later proposal/planning layer.
4. Model output is untrusted. Never execute model-generated shell text or let a model authorize its own capability calls.
5. Every capability is code-defined, schema-validated, least-privilege, risk-checked, authorized and independently verified.
6. Fail closed on uncertain authorization, invalid state, persistence failure, stale evidence or ambiguous intent.
7. Never automatically replay a possibly side-effecting task after process death.
8. Keep advanced permission/execution/recovery complexity internal; keep the user experience simple.
9. Reliability, privacy, low resource use and offline usefulness take precedence over feature count.
10. Do not begin broad Accessibility, always-on wake word, skill learning or provider expansion while task ownership, persistence and recovery remain incomplete.

## 3. What is implemented — and what is not

### Implemented foundation (source and tests exist)

- Typed capability registry, argument validation and execution routing.
- One-shot grants bound to task, step, capability and normalized arguments.
- Fresh Root preflight checks and explicit sensitive-log confirmation.
- Task lifecycle and authorized task coordination.
- Root invocation isolation, bounded chunked output, timeout/cancellation cleanup.
- Unified route-bound verification; Android Intent acceptance remains unverified.
- `AuthorizedExecutionHandle` binds immutable task/step/capability/attempt identity and canonical route; adapters complete it once, and a private token allows one verification only.
- Snapshot codec/repository/storage foundation with PROPOSED-only creation, legal transitions, state/outcome consistency, write-once dispatch evidence and strict UTF-8 decoding; repository is live-wired to lifecycle and process startup with persist-before-side-effect behavior.
- Pure Kotlin crash-recovery policy that does not replay potentially side-effecting operations; process-scoped runtime and acknowledgement-based Activity-safe completion mailbox are implemented.
- Planner guards against common negation/quotation/conditional false positives; exact phrase boundaries now feed code-owned route confidence into the live execution policy.

### Known limitations (not implemented or not yet verified)

- Execution identity remains in-memory and single-step (`step-1`); the invocation token is not cryptographic attestation or a persisted multi-step execution record.
- No complete Accessibility observation, destination-state verification or multi-app task closure.
- No AI provider, voice pipeline, custom wake-word engine or persistent user-memory engine.
- Android instrumentation tests and an API 35 emulator workflow are present, but the first successful exact-HEAD emulator run is pending.
- No signed production release pipeline or physical-device validation is claimed.
- OnePlus 9 Pro / crDroid / Android 17 / KernelSU Next real-device validation remains pending.

When status is uncertain, inspect code and tests; do not promote a design document or TODO into an implementation claim.

## 4. Next execution queue

Work in this dependency order. Finish and verify one coherent batch before starting the next.

### Completed — Trusted confidence policy in the live execution path
- Exact local command grammar matches receive a code-owned route-confidence score; ambiguous/compound requests remain UNKNOWN.
- The model/user text cannot set its own confidence field. Direct capability UI actions and explicitly confirmed system-log capture use distinct code-owned explicit-origin scores.
- After the one-shot authorization grant is consumed, the live coordinator evaluates `ExecutionPolicy` using the canonical registry risk, trusted confidence, capability availability, confirmed permission and explicit approval.
- Any non-EXECUTE decision transitions to confirmation, user handoff or blocked state before the platform side effect. Low-confidence handoff carries no execution identity and cannot dispatch.
- Regression tests cover exact command boundaries, confidence propagation, low-confidence handoff and sensitive-action approval.
- See [ADR-0004](docs/decisions/ADR-0004-live-trusted-execution-policy.md).

### P1 — Process-level task ownership and durable task closure
- [x] Introduce a process-level runtime owner; Activity recreation no longer shuts down the task worker or recreates task/auth/verification coordinators.
- [x] Wire the hardened snapshot repository to live lifecycle transitions, with durable state changes committed before in-memory lifecycle publication.
- [x] Persist the RUNNING write-ahead boundary before any capability side effect; persistence failure prevents authorization/dispatch.
- [x] Keep grants, challenges, raw arguments, conversations and Root output out of snapshots.
- [x] Restore state on startup without replay. Any task that may have dispatched becomes needs-attention/unknown until safely reconciled.
- [x] Add JVM coverage for durable RUNNING boundary, persist-failure fail-closed behavior, dispatch/verification persistence and conservative process-restart recovery.
- [x] Replace Activity-capturing worker completion callbacks with a lifecycle-safe process event/result channel; JVM mailbox tests cover listener replacement, pending retention and acknowledgement.
- [x] Add instrumentation coverage for AtomicFile round-trip, interrupted-write rollback, corruption preservation, and Application runtime identity across Activity recreation. Exact-HEAD emulator result remains pending.
- Evaluate Service/WorkManager only if task duration/background execution requirements justify them; do not add infrastructure speculatively.

### P1 — Execution evidence provenance (implemented) and remaining platform validation
- [x] Issue a route-bound `AuthorizedExecutionHandle` only after authorization consumption and durable RUNNING transition.
- [x] Require adapters to complete the handle once; verifier validates the private token and consumes evidence once. Wrong-route, forged-token and replay attempts fail closed.
- [x] Document the boundary and its limitations in [ADR-0006](docs/decisions/ADR-0006-authorized-execution-evidence.md).
- [x] Add Android instrumentation source for AtomicFile round-trip/rollback/corruption and Application runtime identity across Activity recreation.
- [ ] Obtain a successful exact-HEAD API 35 emulator run; then extend Activity background/foreground mailbox delivery and process-death tests.
- Replace the placeholder single-step identity with real step/attempt records only when multi-step orchestration is introduced; persist only minimum safe recovery provenance.

### P3 — Focused reliability and device validation
- AtomicFile instrumentation source is present; after its emulator run, add targeted Root process, logger and Android adapter tests.
- Resolve streamed log capture/truncation semantics, Android edge-to-edge/WindowInsets, KernelSU stale marker behavior, debug APK signer continuity and supply-chain hardening.
- Build a repeatable manual test matrix for the user's OnePlus 9 Pro / current ROM / Android version / KernelSU Next, recording device, build SHA, steps, expected and actual results.
- Distinguish CI, emulator, instrumentation and physical-device evidence.

The detailed product priority order remains in [PRODUCT_GAPS.md](PRODUCT_GAPS.md); this queue is the immediate engineering handoff, not a competing roadmap.

## 5. Session start protocol

Every new development session must:

1. Read this file and the latest [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).
2. Fetch the live `main` ref and latest commit; compare it with the checkpoint above.
3. Fetch the Android CI run for the exact live HEAD. Record status and conclusion separately; an in-progress run is not green.
4. Inspect commits since the last verified checkpoint and any changed files relevant to the next task.
5. Read the actual source, tests and related ADR before editing. Do not rely on old chat summaries for current implementation details.
6. Select the highest-priority unblocked task in Section 4; identify its acceptance criteria and regression risks before changing code.
7. If a critical ambiguity or destructive/irreversible decision exists, stop and ask the user. Otherwise proceed autonomously within the agreed product contract.

## 6. Definition of Ready and Done

A change is **Ready** only when:
- The user-visible/product problem is clear.
- The affected module and current behavior are identified from source.
- Dependencies, security/privacy impact and failure modes are understood.
- Acceptance criteria and tests are specified.

A change is **Done** only when:
- Implementation, focused tests and necessary regression tests are committed together.
- Lint and relevant test/build checks pass.
- The exact commit SHA is known and the workflow for that exact SHA is completed successfully.
- Documentation, roadmap, audit findings and ADRs are updated when the change alters architecture, behavior, risk or project direction.
- Unverified device behavior is explicitly marked pending.
- No unsupported success claim, hidden failing check or known regression is left behind.

A green CI run is necessary evidence, not proof of physical-device correctness.

## 7. Commit, CI and failure protocol

- Work on the current mainline in one active code batch; avoid parallel edits to the same files.
- Keep commits small, coherent, reviewable and revertible. Include source + tests + docs for the same change where practical.
- Read the latest file/blob SHAs before creating replacements. Update `main` with expected-HEAD protection; if rejected, fetch and reconcile rather than force-pushing.
- After a commit, verify the new branch HEAD equals the intended commit and fetch its exact workflow run.
- If CI is red: stop feature work, inspect the failing job/step/log, fix the cause, add a regression test where appropriate, commit the fix and verify the new exact SHA.
- Do not call a run successful while it is queued/in-progress, and do not infer success from only one job.
- Never overwrite a user's intervening changes or rewrite shared history.

## 8. Evidence and reporting vocabulary

Use these labels consistently:

- **Implemented:** present in source and supported by relevant tests.
- **CI-verified:** the exact commit's full required workflow completed successfully.
- **Device-verified:** tested on a named physical device, OS/ROM and build.
- **Designed / planned:** documented but not implemented.
- **Pending:** evidence or user action is still required.
- **Blocked:** a concrete dependency or unresolved decision prevents safe progress.

For each milestone, record: date, commit SHA, changed areas, tests, exact CI run/result, device validation state, known limitations and next action.

Do not report every small operation to the user. Report milestone outcomes, meaningful risks, CI status, and only the device actions or decisions the user must perform.

## 9. Session end / handoff update protocol

Before ending a work session:

1. Ensure all intended changes are committed, or clearly identify any uncommitted/unfinished work (prefer not to leave partial repository edits).
2. Update this file's checkpoint, implementation status and next execution queue if they changed.
3. Append a concise dated entry to [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md) containing commit SHA, exact CI run/result and any caveats.
4. Update [PROJECT_AUDIT.md](PROJECT_AUDIT.md), [PRODUCT_GAPS.md](PRODUCT_GAPS.md) or an ADR when the change affects audit status, roadmap priority or architecture decisions.
5. Verify that links and filenames are correct and that the live branch HEAD matches the handoff checkpoint.
6. Leave one clear next action, not a vague instruction such as "continue improving."

## 10. User interaction contract

The user has authorized autonomous continuation when they say **“继续”**. Continue with the highest-priority unfinished task in this handoff and the live repository; do not ask for routine approval or repeat known context. Pause only for material risk, irreversible action, missing user-only device validation, or a genuinely ambiguous product decision. Keep progress reports concise.


### Read-only recovered-task Home summary — implementation (2026-12-24)

- Added `TaskRecoveryPresentation`, a pure Kotlin projection that exposes only task ID, safe capability display labels and update timestamp for unresolved `NEEDS_ATTENTION` records.
- Removed/unknown capability IDs remain visible under a generic label. Pre-dispatch cancellations and preserved terminal records are not misrepresented as pending attention.
- Home now shows a compact “待确认操作 / ACTIONS NEEDING ATTENTION” card for unresolved records. The detail dialog explicitly states that the prior operation is unconfirmed and inspection does not execute or retry anything.
- No recovered task is hydrated into `TaskOrchestrator`; no adapter, Root command, verifier, grant restoration or continuation action is introduced.
- JVM tests cover projection filtering, unknown capability labels, safe metadata-only shape and empty states.
- Fresh revalidation is intentionally not wired yet. It must create a new task from fresh user input and pass current validation/authorization.

## 27. Recovered task history design and current CI stall — 2026-12-24

- Live `main` at this checkpoint: `2630fb82d41748a55c53883b89edccb9d7ef126d`. The prior code-under-test SHA remains `35e1acb6aa03bc5895716470db84a955931ca19b`.
- Android CI #51560400042 still reports `in_progress` in the Gradle lint/unit-test/debug-build step; its `updated_at` remains `2026-12-24T09:57:01Z`. This is unresolved infrastructure/run status, not a pass or source failure. Handle it in GitHub Actions UI if still stuck; available repository actions do not provide a supported cancel operation.
- Source review confirms `TaskRuntime.recoveryResults` is currently not displayed and recovered snapshots are not hydrated into `TaskOrchestrator`. This is intentional separation today, but leaves a user-facing recovery gap.
- Accepted ADR-0013 defines the safe next step: read-only summary; no recovered executable tasks or execution identities; no adapter/Root action on inspect; fresh user input, new task ID, current validation and fresh authorization for any recheck.
- No production code was changed in this documentation/design batch. No emulator or physical-device validation is claimed.
- Next implementation batch: add a privacy-safe recovery projection and tests first, then compact Home visibility/read-only inspection. Only after those tests pass should fresh revalidation UI be connected.

## 11. Latest continuation record — 2026-12-24

- Confirmed CI #236 completed successfully for current HEAD `0e26b641ea48d47c1cca49428c8e52515497ec37`.
- CI #235 passed the preceding failure-after-dispatch fix. Both full workflows completed successfully, including lint, JVM tests, Debug APK build and APK/KernelSU artifact upload.
- Follow-up lifecycle fix: execution failures are legal from RUNNING and VERIFYING in both coordinator and orchestrator; MainActivity records failures from either state. Regression tests cover non-persisted and persisted lifecycle paths.
- Immediate next task: remove Activity capture from process-owned worker completion paths using a process-level event/result channel; then add actual AtomicFile/instrumentation coverage.
- Current device status: OnePlus 9 Pro / crDroid / Android 17 / KernelSU Next validation remains pending. Do not install an unverified module or describe CI as device validation.


## 12. Latest continuation record — 2026-12-24 (Activity-safe completion)

- Current HEAD `5d0f2987d3057ca31c32f37de5ce7283f631ba49`; exact-SHA Android CI #51480272422 completed successfully.
- Added `DiagnosticTaskRunner` to remove Activity ownership from the process worker's execution closure.
- Added `DiagnosticCompletionMailbox`: pending completions survive Activity replacement, listeners are weak references, UI delivery is acknowledged, and busy remains asserted until the resumed Activity acknowledges the result.
- Added JVM tests for delivery after Activity replacement, acknowledgement, no redelivery after acknowledgement and pending completion retention.
- Initial compile failure on `743c2f4` was a public/internal Kotlin API visibility mismatch; corrected in `57d0b7b`. The exact current HEAD CI passes.
- Next: add platform-level AtomicFile/Activity recreation tests and test the new event flow on OnePlus 9 Pro / Android 17. No physical-device validation is claimed.


## 13. Fail-closed task snapshot startup (2026-12-24)

- [x] Application startup no longer fails solely because task snapshot initialization throws: TaskRuntime records the failure and continues in degraded mode.
- [x] Repository remains uninitialized; all snapshot reads/writes remain rejected. No empty history is substituted and no corrupt file is overwritten.
- [x] MainActivity displays a task-storage warning and blocks capability execution while durable history is unavailable.
- [x] JVM test covers load failure, no empty-history fallback and no write attempt after failed load.
- [ ] No automatic corruption repair/reset is performed. Preserve the original bytes for user-controlled diagnosis; a future export/repair workflow must be explicit and backup-first.
- [ ] Android AtomicFile recovery and actual device validation remain pending.


## 14. Latest continuation record — 2026-12-24 (API 35 emulator runner)

- Live main before the runner fix: `9d18979e73367af700aad7d1ff45973a8493c1a2`.
- Android CI #51483728646 completed successfully for that exact SHA.
- Android Instrumentation #51483728760 failed before Gradle tests started. Logs show Android Emulator 37.3.10 exited because software CPU emulation was not explicitly enabled after the hosted runner disabled hardware acceleration. The emulator error recommends `ANDROID_I_WANT_MY_TCG=yes`.
- A subsequent documentation/workflow commit accidentally mismapped file contents to paths. This was detected immediately by verifying the live workflow and job list; the next commit restores all three files from the known-good parent and applies only the intended workflow setting.
- No instrumentation assertion or app test result has yet been produced. The next exact-SHA run must confirm that the emulator boots and executes `connectedDebugAndroidTest`.
- Physical OnePlus 9 Pro validation remains pending.


## 15. Latest continuation record — 2026-12-24 (background completion instrumentation)

- Latest code checkpoint before this documentation refresh: `83e9a4aa09bb8be4b953e6bf6700490857349764`.
- Added an Android instrumentation test that moves MainActivity to the stopped/CREATED state, publishes a process-mailbox completion while no Activity listener is registered, resumes the Activity, and asserts that the pending completion is acknowledged, the busy flag is released and the diagnostic result is presented to the process runtime.
- This is source coverage only until the API 35 emulator successfully boots and executes `connectedDebugAndroidTest`.
- The latest API 35 run for `15fd66a32fd872e9e43c3ee16f197e7b397f3c14` was still in progress at the time of this update. Earlier run `51483728760` failed before tests because the emulator device never appeared; it did not produce an app-test failure.
- Android CI for `15fd66a32fd872e9e43c3ee16f197e7b397f3c14` passed, including lint, JVM tests, debug APK build and APK/KernelSU artifact uploads.
- Next: resolve the hosted emulator boot issue, then run the full exact-HEAD instrumentation suite. Do not expand platform scope until the first emulator execution is green.


## 16. Hosted emulator strategy update — 2026-12-24

- The first TCG-enabled API 35 `google_apis` emulator attempt remained in boot polling without exposing `emulator-5554`; no instrumentation assertions ran.
- Switched the hosted test image to API 35 `aosp_atd`, which is designed for automated testing and does not include unneeded Google Play services. The test suite uses Android framework and AndroidX Test APIs only.
- Explicitly selected software acceleration, 2 CPU cores, 2048 MB RAM, no snapshots, and a 900-second emulator boot timeout; the job timeout is 35 minutes.
- The workflow change is in `95d9a1a1714c062f512d2859f7b11a8211b752a4`. Await the exact-SHA result before treating the runner strategy as successful.
- The Activity stopped/resumed mailbox test is included in the preceding code commit `83e9a4aa09bb8be4b953e6bf6700490857349764`.


## 17. Task closure fault visibility and Root reader hardening — 2026-12-24

- A durable transition can fail after a Root process has started. Do not rewrite the in-memory task to FAILED when the corresponding snapshot write failed; that would break persist-before-publish and misrepresent durable history.
- Keep the last committed snapshot (commonly RUNNING) intact for conservative restart recovery, and record a bounded process-local `TaskRuntimeFault` describing the task ID, last durable state, failure class and timestamp.
- Diagnostic completion must append an explicit warning when task-history closure could not be committed, even if the Root command returned output. Command execution, verification and durable lifecycle completion are separate facts.
- Root output capture is isolated in `RootOutputCapture`: ordinary reader exceptions preserve bounded partial output but mark it incomplete; fatal `Error` values are remembered and rethrown on the command thread after reader cleanup.
- JVM fault-injection tests cover repeated snapshot write failure and Root output reader IOException/Error/truncation. These tests require exact-SHA CI confirmation.
- Physical OnePlus 9 Pro validation remains pending.


## 18. Root reader cleanup follow-up — 2026-12-24

- A final source review found one stale reference to the removed local truncation flag in the reader-still-alive branch.
- The follow-up adds an explicit capture-level incomplete marker and checks for fatal reader Errors in the executor's `finally` block, covering interruption and exceptional exits as well as normal completion.
- Treat the fix as unverified until the next exact-SHA Android CI and instrumentation runs complete.


## 19. Root reader failure must not stall child process — 2026-12-24

- The reader thread can fail while the Root child continues writing. Merely marking output incomplete is insufficient: a full pipe can block the child until its timeout.
- The command thread now polls reader failure while waiting for process exit. Ordinary reader failures stop/clean the child promptly and return typed `OutputReaderFailure`; fatal `Error` values are rethrown after cleanup.
- Process-stop interruption now restores the thread interrupt flag after force-destroying the child.
- Tests cover ordinary IOException classification and fatal Error propagation. Exact-SHA CI and emulator results are required before calling this validated.


## 20. Android Intent closure and Root reader failure containment — 2026-12-24

- Android Intent dispatch and app-launch lifecycle closure is extracted from `MainActivity` into `AndroidCapabilityTaskCompletionHandler`. Persistence exceptions are contained and returned as metadata; the UI warns that the action may already have been dispatched and must not be blindly retried.
- Fault-injection tests cover failed durable dispatch transition (last durable state RUNNING), failed verification transition (last durable state VERIFYING), and normal accepted-Intent classification as NEEDS_ATTENTION.
- Root output reader fatal Errors are not rethrown on the reader thread. The reader records them; the command thread polls, terminates the child, cleans streams, then rethrows the fatal Error. Ordinary IO failures become typed OutputReaderFailure and cannot leave a pipe-blocked child running until timeout.
- Exact-SHA Android CI #51490877673 and API 35 instrumentation #51490877676 both passed. Five emulator tests completed successfully (0 failed, 0 skipped).


## 21. Partial task-creation failure and safe proposal eviction — 2026-12-24

- Task creation deliberately persists `PROPOSED` before transitioning to `VALIDATING`. If the second write fails, keep the durable `PROPOSED` snapshot truthful but remove the in-memory task because it never became a usable task and no side effect could have started.
- Under bounded-history pressure, `PROPOSED` is safely evictable alongside terminal history: it has no dispatch timestamp and cannot represent a started operation. `VALIDATING`, `RUNNING`, `VERIFYING`, `AWAITING_USER` and other nonterminal states remain protected.
- Fault-injection tests verify that a failed PROPOSED→VALIDATING write leaves durable PROPOSED state, removes the in-memory orphan, and allows later task creation to evict the safe proposal.
- Exact-SHA Android CI #51491634077 and API 35 instrumentation #51491634092 both passed; five emulator tests completed successfully (0 failed, 0 skipped).


## 22. AtomicFile recovery after runtime recreation — 2026-12-24

- Added `atomicFileRecoveryAfterRuntimeRecreationNeverReplaysPossiblyDispatchedWork` to Android instrumentation coverage.
- The test writes PROPOSED→VALIDATING and PROPOSED→VALIDATING→RUNNING snapshots through Android `AtomicFile`, then creates a fresh repository instance against the same file to model a new process runtime.
- Expected policy: pre-dispatch work becomes CANCELLED; possibly dispatched RUNNING work becomes NEEDS_ATTENTION with no automatic replay.
- This is a real Android AtomicFile persistence/recovery test, but it is not an OS-level kill/relaunch test. Do not describe it as proving Android process-death behavior.
- Exact-SHA Android CI #51493174323 passed. API 35 instrumentation #51493174426 passed the new test: six tests completed successfully (0 failed, 0 skipped); the emulator test task completed in 36 seconds.


## 23. AtomicFile recovery instrumentation passed — 2026-12-24

- Exact-SHA Android CI #51493174323 passed for `cb1bed81ebd860de39ab5cf94e207abc6a332261`.
- Exact-SHA API 35 AOSP ATD instrumentation #51493174426 passed all six tests (0 failed, 0 skipped); `connectedDebugAndroidTest` completed in 36 seconds.
- The new AtomicFile test confirmed that a fresh repository instance reading the same app-private file recovers pre-dispatch work as CANCELLED and possibly dispatched RUNNING work as NEEDS_ATTENTION.
- The hosted runner exposed `/dev/kvm` with rw permissions. This test run is a successful emulator validation, not an OS-level process kill/relaunch test and not a physical-device validation.
- Next reliability gate: test process-death recovery through a controlled Android lifecycle harness if it can be made deterministic; otherwise preserve the current explicit limitation and prioritize adapter postcondition verification.


## 24. Runtime startup fails closed on corrupt AtomicFile history — 2026-12-24

- Added `taskRuntimeFailsClosedOnCorruptAtomicFileWithoutReplacingIt` to Android instrumentation.
- The test creates an isolated app files directory containing corrupt task-history bytes, constructs the actual `TaskRuntime` over that context, and verifies startup records `snapshotStorageReady=false`, preserves the original bytes and leaves repository reads unavailable.
- Exact-SHA Android CI #51493723893 and API 35 instrumentation #51493723906 passed. All seven emulator tests passed (0 failed, 0 skipped); the instrumentation task completed in 36 seconds.
- This closes the tested Android startup fail-closed path. It does not prove OS process kill/relaunch, OEM storage behavior or target-device compatibility.
- CI workflow efficiency update: `a00e0d73c83b14d43953d1e792d5ede73efc3f3b` adds build-relevant paths and concurrency cancellation to Android CI. Documentation-only commits no longer trigger the Android build.


## 25. Main-branch CI and artifact retention verified — 2026-12-24

- Current `main` HEAD `61b57c4ec87915a8e8b69b97576128a0eeadb68f` passed Android CI #51494276415 and API 35 instrumentation #51494276450.
- Android CI passed Lint, JVM tests, Debug APK build, shell checks, KernelSU module checks and artifact uploads.
- Instrumentation passed seven tests (0 failed, 0 skipped) in 38 seconds; test report artifact ID `17730693463` is retained until 2027-01-07.
- APK artifact ID `17729773445` and KernelSU module artifact ID `17730397299` are retained until 2027-01-07.
- The next product boundary is Android destination verification. Do not upgrade Intent dispatch to success without observable destination-state evidence; see ADR-0009.


## 26. Android Intent adapter framework tests — 2026-12-24

- Added API 35 instrumentation for exact visible launcher-label resolution and explicit package dispatch, unknown app names producing no dispatch, and the exact Settings action Intent.
- The adapter accepts an injectable dispatch boundary so framework resolution can be tested without actually leaving the JARVIS Activity.
- Exact-SHA Android CI #51495461805 and API 35 instrumentation #51495461845 both completed successfully. Instrumentation log confirms `disable-linux-hw-accel: false`, `connectedDebugAndroidTest`, `BUILD SUCCESSFUL`, and report artifact ID `17731816372`.
- This validates framework query/Intent construction and dispatch boundaries on API 35. It does not verify that a destination Activity reached its intended state; dispatch remains `NEEDS_ATTENTION` under ADR-0009.
- The package visibility `<queries>` declaration currently uses the launcher intent signature rather than `QUERY_ALL_PACKAGES`; retain least-privilege visibility and test it on supported OS versions.


## Batch development and validation policy

- Group related source fixes, regression tests and documentation into one coherent, reviewable batch before committing. Do not create a commit solely to trigger another full validation run for each tiny correction.
- Every push still runs the fast Android CI. It includes `compileDebugAndroidTestKotlin`, so Android instrumentation source compilation errors are caught without starting an emulator.
- API 35 emulator instrumentation is manual-only via GitHub Actions `workflow_dispatch`. Trigger it after a coherent Android batch, before a milestone, or when a change specifically needs framework/emulator evidence.
- A manual emulator run validates the complete current instrumentation suite, not only the newest test. Keep regression cases in that suite.
- If fast CI fails, stop the batch and fix it before requesting emulator validation. If emulator tests fail, inspect the exact failing test/log, fix and rerun the batch suite.
- Never trade away required validation: manual-only means fewer duplicate emulator runs, not skipping emulator tests at meaningful gates. Record exact SHA and both workflow outcomes separately.


## Strategic product-direction record — 2026-12-24

- Recorded the discussion about AI-native phones, agentic operating systems and integrated device ecosystems in `docs/strategy/AI_NATIVE_DEVICE_ECOSYSTEM.md`.
- Accepted ADR-0011: JARVIS's long-term position is an open, user-controlled personal agent layer. Android is the first host, not the permanent boundary.
- Long-term multi-device architecture separates shared goal/task coordination from per-device execution. Each device keeps independent capabilities, authorization, verification, audit and recovery. Shared context is opt-in; authority is never inherited across devices.
- Competitive examples from the discussion are a research watchlist only. Verify specific product names, availability and capabilities from primary sources before making technical decisions.
- This does not change immediate scope: continue V0.5.x reliability and V0.6 task closure. Do not begin companion apps or multi-device orchestration before a trustworthy single-device end-to-end loop exists.
- Latest fast Android CI for code SHA `0cc88226df1a9ffb398c81fc6648b2efc2a7452f`: run #51500041063 passed (Lint, JVM tests, Android instrumentation Kotlin compilation, Debug build and KernelSU packaging). This documentation-only follow-up does not require emulator execution. API 35 instrumentation remains manual at the agreed batch/milestone gates; physical OnePlus 9 Pro validation remains pending.


## Root output-reader failure reporting — 2026-12-24

- Fixed a diagnostic reporting gap: when the Root output reader fails after collecting bounded output, `RootCommandResult.Failed` now retains that partial output.
- The formatter identifies this as an incomplete output-capture failure and does not incorrectly advise checking KernelSU authorization. Verification remains `FAILED`; partial output is not success evidence.
- See ADR-0012. This is a reporting/evidence-preservation fix, not a claim that child-process trees are fully terminated on every Android ROM.


## CI stall and task-recovery documentation correction — 2026-12-24

- Live `main` at this documentation checkpoint was `8076eae2cb02e9717d4a2bfe8e1b9bacd5ff7108`; code under validation is `35e1acb6aa03bc5895716470db84a955931ca19b`.
- Android CI run #51560400042 targets that exact code SHA. GitHub continues to report the single `validate` job as `in_progress` at the Gradle step, with `updated_at=2026-12-24T09:57:01Z`; the job log download returns BlobNotFound and no artifacts are listed. This is an infrastructure/run-stall signal, not evidence of a source failure or success.
- The current CI workflow path filter excludes documentation-only files. A docs-only handoff correction does not start another Android build or cancel the stalled run; do not push source/workflow changes until the stalled run is resolved.
- Corrected `TASK_RECOVERY.md`: its previous integration-boundary text was stale. Live source now wires the repository into `TaskRuntime`/Application startup and `TaskLifecycleCoordinator`; durable writes precede in-memory publication and dispatch. The remaining evidence gaps are OS-level process kill/relaunch and physical-device validation.
- Next: resolve run #51560400042 through GitHub Actions UI if it remains stuck (inspect and cancel the run there if appropriate), then resume exact-SHA validation. Continue to distinguish JVM tests, Android emulator instrumentation and physical OnePlus validation.

### Recovery UI localization and wording correction — 2026-12-24

- Home recovery labels now follow the resolved system locale via `SettingsStore.isChinese()`, including when the preference is set to “follow system”.
- The detail dialog uses an actual paragraph break and clearly directs users to submit a fresh request in the conversation; it does not imply a resume button or replay.

### Recovered-task dialog formatting fix — 2026-12-24

- Corrected the read-only recovery detail dialog to use a real paragraph break rather than displaying escaped newline characters.

## 28. Read-only recovered-task Home UI and validation handoff — 2026-12-24

- Implementation code SHA: `34d0557d35ae36b164537e9c5720b0f1ccfb4579` (recovered-task Home summary, read-only detail and paragraph formatting).
- Added `TaskRecoveryPresentation` and four JVM tests. Home shows up to three unresolved `NEEDS_ATTENTION` entries, plus a remaining count. The detail dialog is explicitly read-only and asks for fresh intent in the conversation for any new action.
- Localization follows `SettingsStore.isChinese()`, so “follow system” works. Unknown capability IDs use a generic label.
- Exact-SHA fast Android CI #51563314420 is queued for the implementation SHA above. The preceding runs #51560400042 and #51563233864 were cancelled by same-ref concurrency when newer commits superseded them; neither is a source failure nor a successful validation. Do not report the current SHA as CI-green until #51563314420 completes.
- The current latest `main` may advance with this documentation-only handoff update; CI is tied to the code SHA above. No API 35 emulator or physical-device validation has been run for this batch.
- Next: poll #51563314420. If green, move to the next safe gap: define a user-confirmed resolution/acknowledgement for recovered attention items and then a fresh-task revalidation flow. Do not add a replay/resume path or stale grant restoration.

## 29. Recovery review-state decision and current validation checkpoint — 2026-12-24

- Latest documentation decisions: ADR-0014 separates user review/acknowledgement from the immutable execution outcome. Opening or acknowledging a recovered item must never rewrite its original `NEEDS_ATTENTION` snapshot as success/failure.
- Review states are distinct: not reviewed, reviewed but unresolved, user-reported completed, and user-reported not completed. User reports are not trusted verification and do not authorize retry.
- Review metadata will use a separate versioned, bounded, atomic store; corruption must fail closed without mutating the original task snapshots. Reviewed items remain accessible in history.
- Read-only Home visibility is implemented at code SHA `34d0557d35ae36b164537e9c5720b0f1ccfb4579`; fresh-task revalidation and review-state persistence are not implemented yet.
- Current main before this checkpoint's documentation-only updates: `666491737f98175d031977aacc978a999c38a117`. The exact-SHA fast CI #51563314420 targets code SHA `34d0557d35ae36b164537e9c5720b0f1ccfb4579`; last observed status remains `in_progress` at Gradle, `updated_at=2026-12-24T10:14:09Z`, with no artifacts. Treat as stalled/unknown, not pass/fail.
- Older CI #51560400042 was cancelled; #51563314420 is the relevant run. Documentation-only commits are excluded from Android CI path filters.
- Next: implement and test the separate review metadata store (atomicity, corruption, duplicate/unknown task IDs, retention), then add explicit user choices and retain a review-history route. Only after that build fresh-task revalidation through current intent/validation/authorization. Never replay old dispatch.
- No API 35 emulator or physical OnePlus 9 Pro validation has been run for the Home recovery UI batch.


## 30. Recovery review store — implementation checkpoint (2026-12-24)

- Added a separate versioned review metadata model and strict codec in `RecoveryReviewStorage.kt`; review state is not part of `TaskRecoverySnapshot`.
- Added an app-private `AtomicFileRecoveryReviewStore` with bounded reads, atomic replacement, fsync and fail-closed corruption behavior.
- Added `RecoveryReviewRepository`: initialization validates every stored task ID against the caller-supplied authoritative task-history ID set; unknown references fail closed. Writes are persisted before in-memory publication.
- Review history is bounded to 100 records and capacity fails closed rather than silently evicting reviewed items. Only task ID, review state and update time are persisted.
- Added JVM tests for codec/version/UTF-8 validation, duplicate IDs, unknown task references, timestamp monotonicity, write failure, immutable execution snapshots and retention. Added Android AtomicFile instrumentation coverage for round-trip, interrupted-write rollback and corruption preservation.
- This is a storage/model layer only. It is not yet wired into `TaskRuntime` or the Home UI. The future integration must supply a durable known-task history set that does not orphan review records when task snapshots are pruned.
- Android CI #51563314420 remained in progress at the last poll (Gradle step; last update 2026-12-24T10:14:09Z UTC). The next source push supersedes that stalled same-ref run; verify the new exact-SHA run before calling this batch green.
- No API 35 emulator execution or physical OnePlus validation has been performed for this batch.
- Next: poll the new exact-SHA fast CI. Then design runtime wiring with cross-store retention semantics before adding user-facing review controls. Never silently drop a reviewed record or rewrite execution outcome.


### Review-store integration boundary and exact-SHA CI update

- Current Android CI run #51565383460 targets implementation SHA `5609112d1987a33137ad6e76e2485f7bc62bb772`; it is now `in_progress` at job setup, with no artifacts or conclusion yet. The prior #51563314420 remains stale/in-progress with no updated timestamp since 10:14:09Z; do not infer success or failure.
- The review store should be initialized only with the complete set of retained `NEEDS_ATTENTION` task IDs from `TaskSnapshotRepository`. Current snapshot retention deliberately does not evict `NEEDS_ATTENTION` records, so their review records remain attached to durable history. Do not pass evictable terminal/PROPOSED records as reviewable IDs.
- If the task-history retention policy changes, revisit this invariant before integration. Review records must not become orphaned or silently disappear.


## Parallel work checkpoint — review runtime/UI integration preparation (2026-12-24)

- Read-only architecture review completed while CI #51565383460 runs. `TaskRuntime` owns the process-lifetime `TaskSnapshotRepository`; startup recovery is completed before the runtime is exposed. `MainActivity` currently reads `runtime.recoveryResults` and presents up to three items with read-only detail.
- `TaskSnapshotRepository.all()` provides the durable retained snapshot set. Runtime integration should initialize review metadata against `all().filter { state == NEEDS_ATTENTION }`, not only the three Home summaries and not terminal/evictable entries.
- Existing retention logic evicts terminal and unstarted PROPOSED entries only; `NEEDS_ATTENTION` is retained. This is the current cross-store referential-integrity guarantee.
- Review-store failure must be isolated from execution-snapshot health: keep original recovery entries visible, show that review status is unavailable, and disable review writes. Do not convert corruption into an empty store or reset review history.
- Home UI should remain compact. Keep the first three attention items on Home; expose reviewed/self-reported states in an accessible recovery-history view, clearly distinguish self-report from system verification, and never hide reviewed entries.
- No code was changed during this read-only preparation. Exact-SHA CI #51565383460 is still in progress at Gradle validation at last poll; no artifacts/conclusion. No emulator or physical-device validation.
- Next implementation batch: add independent review-store readiness/failure state to `TaskRuntime`; add repository/runtime JVM coverage; add explicit review actions and an all-items history surface; test that each review action is side-effect-free and that corrupt review storage does not poison task snapshot availability.


## 31. Recovery review runtime integration — implementation checkpoint (2026-12-24)

- Runtime wiring is implemented across code commits `8499a5821d1fb602157447acc45b64a91b2acfa3`, `ed96d751efccfd08ba25aefbb3c983798a4b9ad0` and `85a7e76e3797f46554e3b0af5b3eaffdf8c76b4e`.
- `TaskRuntime` now owns an independent app-private `task-recovery/review.v1` AtomicFile repository. It initializes only after primary task snapshots load successfully, using the complete retained `NEEDS_ATTENTION` ID set.
- Review-store initialization errors are isolated: they expose a separate readiness/failure state and do not mark healthy primary snapshot storage unavailable, reset review data, or disable task execution. If primary snapshot storage is unavailable, review state is also unavailable rather than presenting false NOT_REVIEWED values.
- Added a pure projection helper and JVM coverage proving the reviewable ID set includes all retained attention snapshots and excludes terminal history.
- The existing UI remains read-only; review actions and all-items history are **not yet implemented**. Do not claim user acknowledgement is available.
- CI #51565383460 still reports in_progress at Gradle validation for its original SHA `5609112d1987a33137ad6e76e2485f7bc62bb772`; it does not validate the later runtime wiring. The new code commits may have superseded/cancelled that run; inspect exact-SHA runs for current HEAD.
- No API 35 emulator or physical OnePlus validation has been performed for runtime wiring.
- Next: add tests for runtime failure isolation and repository integration, then add compact review actions/history UI. Ensure review-store corruption cannot poison task snapshot readiness and that reviewed items remain accessible.


### Review initialization fault-isolation tests — 2026-12-24

- Extracted `initializeRecoveryReviewSafely` as the exact initialization boundary used by `TaskRuntime`.
- Added JVM tests proving a corrupt secondary review store reports review-unavailable without changing healthy primary snapshot readiness, and proving review storage is not read when primary history is unavailable.
- The helper catches ordinary `Exception` failures only; VM-fatal `Error` conditions still propagate.
- Code commits: `bf5a48993c11786b3e5c285983b3dcfc24fb66e5`, `429cefc76deb58f169c119ab51fff58e608afbb0`, `1baab0d2932b76c6cd14615f2635fe54d2a9d6bb`.
- These commits supersede the earlier in-progress CI target; check the exact-SHA run for the latest source. No emulator or physical-device validation has been performed.
- Next: run exact-SHA CI, then add review state/history UI with explicit self-report labels and no execution side effects.


## CI incident — JVM test deadlock caused by zero-duration Thread.join (2026-12-24)

- Android CI run #51569632447 (`1baab0d2932b76c6cd14615f2635fe54d2a9d6bb`) was manually cancelled after 53m26s. The log proves Gradle reached `:app:testDebugUnitTest` at 10:54:31 UTC and emitted no later task completion before cancellation at 11:45:53 UTC.
- Root cause: `RootProcessLifecycleTest.reportsReaderThatDoesNotExitWithinBoundedJoin` called `closeOutputReader(..., joinMillis = 0)` while the reader thread waited on a latch that the test released only after the call returned.
- Production code forwarded zero to `Thread.join(0)`. Java defines `join(0)` as an unbounded wait, creating a deterministic deadlock. This was not an Android SDK download, Gradle dependency, lint, APK packaging or emulator issue.
- Fix: zero join duration now performs an immediate reader-liveness check without calling `join`; positive durations retain bounded joining. The regression test has a 2-second JUnit timeout so a future regression fails instead of hanging CI indefinitely.
- The cancelled run did not validate the source SHA. Verify the fix with the next exact-SHA fast CI before resuming feature work.

## CI incident closure — zero-timeout Thread.join deadlock (2026-12-24)

- Root cause confirmed from run #51569632447: Gradle reached `:app:testDebugUnitTest` at 10:54:31 UTC and made no further progress because `RootProcessLifecycleTest.reportsReaderThatDoesNotExitWithinBoundedJoin` deadlocked.
- Java `Thread.join(0)` means wait indefinitely. The test released its reader latch only after the call returned, so it could never finish.
- Fixed in `d949bdc79561fe07c1408fdc689e1e6b0a3f4c3a`: zero-duration join now performs an immediate liveness check; positive durations retain bounded joining. The regression test has a 2-second timeout.
- Exact-SHA Android CI #51580336041 passed on the fix commit. Gradle reported `BUILD SUCCESSFUL in 57s`; the complete workflow took about 102 seconds. Lint, JVM unit tests, Android test-source compilation, Debug APK assembly and artifact uploads completed.
- Added CI safety limits: validation job timeout 15 minutes and combined Gradle validation step timeout 10 minutes. The single Gradle invocation is retained to avoid repeated configuration/startup overhead; task progress remains visible in its log.
- This closes the 2026-12-24 CI hang. It does not constitute emulator instrumentation or physical-device validation.


## Recovered-task review UI — implementation batch (2026-12-24)

- Added an all-items recovery history entry point from the Home recovery card; reviewed items remain visible and display their independent review state.
- Read-only detail now offers three explicit user feedback actions: reviewed but unresolved, user-reported completed, and user-reported not completed.
- Feedback writes only to the separate RecoveryReviewRepository; the original TaskRecoverySnapshot remains unchanged. No adapter, verifier, Root command, retry, or grant restoration is called.
- Review-store unavailability is shown explicitly and disables feedback actions while preserving the read-only history.
- Runtime timestamp handling is monotonic and repository persistence remains write-before-publish. Failed writes are surfaced without changing the original recovery record.
- Exact-SHA CI and emulator/device validation are pending for this batch.



## Latest handoff — recovery review UI CI green; runtime instrumentation next (2026-12-24)

- Verified current main HEAD before this checkpoint: `2fafb6072dbf3ed8e242025344e6464ccf008ac7`.
- Exact-SHA Android CI run #51581477424 completed with conclusion `success`; all 21 job steps completed, including Gradle validation and both APK/KernelSU artifact uploads.
- Recovery history UI now exposes all retained attention items and independent review state. User actions write only review metadata; execution snapshots and trusted outcomes remain unchanged.
- Current batch adds Android instrumentation around actual `TaskRuntime` construction: corrupt secondary review data must not hide healthy primary history; corrupt/unavailable primary history must prevent review-store initialization; a failed review write must leave the authoritative task snapshot and published review state unchanged.
- Validation boundary: fast CI compiles Android instrumentation sources but does not execute them. No API 35 emulator run or physical OnePlus 9 Pro validation has been performed for the new runtime fault-isolation cases.
- Next: inspect exact-SHA fast CI result; after it passes, run the manual API 35 instrumentation workflow for this batch. Do not start fresh-task revalidation until these failure boundaries are exercised. Never replay a recovered task or restore stale authorization.


## Current checkpoint — review-store write failure injection (2026-12-24)

- Main HEAD before this batch: `04824e9635478d1d5d0c872a5433d07dc3c26a9c`; exact-SHA Android CI #51582016474 completed successfully.
- `TaskRuntime` now accepts an internal `RecoveryReviewStore` dependency, defaulting to the same app-private AtomicFile store. Production construction remains unchanged; tests can inject deterministic storage failures.
- Replaced filesystem-directory manipulation in `failedReviewWriteLeavesAuthoritativeRecoverySnapshotUnchanged` with a store that loads from the real AtomicFile store and throws `IOException` on save. The test asserts review storage initializes, the write fails, the authoritative snapshot remains identical, and in-memory review state remains `NOT_REVIEWED`.
- The primary-history parent directory is created before the secondary review bytes are written in `unavailablePrimaryHistoryDoesNotRewriteSecondaryReviewFile`; no directory-creation defect was found there.
- The three runtime-level Android instrumentation cases are source changes only until a manual API 35 instrumentation workflow completes. No emulator or physical-device result is claimed.
- Next: exact-SHA fast CI, then run the manual API 35 instrumentation suite. Do not expand recovery behavior until these failure boundaries pass.


## Latest verified checkpoint — recovery review instrumentation (2026-12-24)

This section supersedes earlier pending-instrumentation statements in this file.

- Live `main` HEAD: `08b01a574e80db3771032f0938fa5a598ff7373e` (`Make recovery review write-failure test deterministic`). The branch was re-fetched after validation and remained at this SHA.
- Exact-SHA fast Android CI run #51583876330 completed successfully: Shell validation, KernelSU ZIP validation, Android Lint, JVM unit tests, Android instrumentation-source compilation, Debug APK build and both artifact uploads passed.
- Exact-SHA manual API 35 AOSP ATD instrumentation run #51584776058 completed successfully. The full `connectedDebugAndroidTest` task passed and the report artifact was uploaded.
- The downloaded XML report confirms **17 tests, 0 failures, 0 errors, 0 skipped**. Coverage includes Android capability adapter behavior (4), AtomicFile review store (3), AtomicFile task snapshot store (5), and TaskRuntime lifecycle/fault isolation (5).
- In particular, the runtime-level tests now pass on Android for secondary review-store corruption isolation, primary-history failure gating, failed review-write non-publication, process-runtime identity across Activity recreation, and stopped/resumed Activity completion delivery.
- This is emulator evidence only. It does not establish OnePlus/crDroid/Android 17/KernelSU Next compatibility, true OS process-kill/relaunch recovery, Root process-tree termination, or destination-state verification.
- Next: preserve this green checkpoint; inspect and instrument the remaining Root process lifecycle and Android postcondition boundaries in a focused batch. Keep the no-replay rule. Physical OnePlus validation remains a user-only gate.


## Next focused validation batch — Android Root process lifecycle

- The recovery/review milestone is validated at `0de01b1458350718a1736ddab6690b6b4b7dbc67`; fast CI #51583876330 and API 35 instrumentation #51584776058 passed (17/17).
- The next batch adds real Android `Process` instrumentation for bounded direct-process termination and output-reader pipe closure/join. It intentionally uses a direct `exec` of Toybox sleep, not `su`, so it tests Android process/pipe semantics without requiring Root or risking a shell-child leak.
- These tests do not prove KernelSU behavior, descendant process-tree termination, cancellation races in the full Root executor, or physical-device compatibility. Do not broaden those claims.
- Fast CI should compile the new instrumentation source. After it passes, run the manual API 35 workflow once for the coherent batch. If emulator behavior is green, retain physical OnePlus validation as a separate user-only gate.


### Android process lifecycle test batch — fast CI checkpoint

- New test-source commit: `c74b1aff427094716db0ff2f5628baf9beb72b34`.
- Fast CI run #51585785227 completed successfully: lint, JVM tests, Android instrumentation-source compilation, Debug APK build, Shell validation, KernelSU ZIP validation and artifacts all passed.
- No `workflow_dispatch` instrumentation run exists yet for this SHA. The new Android process/pipe tests therefore remain compile-verified but not emulator-executed.
- Required next action: manually run [Android Instrumentation](https://github.com/beimingyouyu62510/JARVIS-Android/actions/workflows/android-instrumentation.yml) on `main`. Do not claim this batch fully validated until `connectedDebugAndroidTest` passes.


## Validation checkpoint — live unresolved-task review (2026-12-24)

- Code HEAD: `97c89581cd7f2dc11f705802c7bbd4c3e637de20` (`Fix live unresolved task review projection`).
- Exact-SHA Android CI run #51590325821 completed successfully. Shell validation, KernelSU ZIP validation, Android Lint, JVM tests, instrumentation-source compilation, Debug APK build and artifact uploads all passed.
- The code batch fixes the stale Home projection: unresolved tasks are now derived from the current authoritative snapshot repository, including tasks that become `NEEDS_ATTENTION` during the current process.
- Review registration is permitted only after TaskRuntime confirms the retained snapshot is currently `NEEDS_ATTENTION`. Review metadata remains separate from the immutable execution snapshot; user self-report does not verify, retry, restore grants or trigger platform/Root work.
- Added JVM coverage for current-session projection and API 35 instrumentation source for current-session review persistence across fresh TaskRuntime construction.
- **Manual API 35 instrumentation is still pending** for this code tree; no matching `workflow_dispatch` run exists yet. Fast CI compiles the instrumentation source but does not execute it.
- Physical OnePlus 9 Pro / crDroid Android 17 / KernelSU Next validation remains pending.
- Next: run the manual API 35 suite for this checkpoint, then inspect launched-app user handoff and cancellation semantics without broadening permissions.


## Documentation checkpoint — bilingual README accuracy review (2026-12-24)

- README was comprehensively rewritten in Chinese and English against live source, workflow configuration, and current engineering/product status.
- README commit: `c42021f48ea00be246216d657ff270e656698623`.
- Updated content: project identity and maturity; implemented capability scope and exact registered capability IDs; Root/non-Root boundary; authorization and recovery safeguards; current-session recovery review; target architecture vs shipped features; APK and optional KernelSU module installation; source build requirements; CI/instrumentation split; exact validation evidence and pending gates; device compatibility caveats; roadmap, contribution guidance and document links.
- Corrected stale test claims: the prior API 35 run #51586283287 passed 19 tests on its tested code tree; the newer live-session recovery code has a green fast CI #51590325821, but its matching full API 35 instrumentation run remains pending. No physical OnePlus device validation is claimed.
- README states app V0.5.0, minSdk 26, compileSdk 35, JDK 17, Gradle 8.9, AGP 8.7.3, and optional KernelSU helper v0.1.1 based on current build/module metadata.
- Documentation-only change; no production source, permissions, build logic, or tests changed. No Android CI run is expected from the README-only commit.


## Current implementation batch — explicit user handoff and fresh task identity (2026-12-24)

- Static review found that low-confidence policy decisions already persisted `AWAITING_USER`, but MainActivity displayed them as generic authorization failures. The orchestrator also allowed same-task revalidation from `AWAITING_USER` and `NEEDS_ATTENTION`, conflicting with ADR-0013.
- Updated the UI to explain that no action was executed and ask the user to restate the goal/target. The new message is a fresh request, not a continuation of the old task.
- Removed same-task revalidation from `AWAITING_USER` and `NEEDS_ATTENTION`; explicit `AWAITING_APPROVAL` revalidation remains available. Added a durable low-confidence handoff regression test and updated orchestrator tests to require a new task ID.
- No Accessibility/Usage Access permissions, foreground monitoring, adapter side effects, or user-report trust changes were introduced.
- Code commit: `000c4c45bde1df952f29d2e6844f65a1755dbf9b`. Exact-SHA fast CI and matching API 35 instrumentation are pending. Physical OnePlus validation remains pending.
- Accepted decision: [ADR-0015](docs/decisions/ADR-0015-explicit-user-handoff-fresh-task.md).


### Verification follow-up — fresh-task state-machine regression test (2026-12-24)

- Final test-source review found one older `TaskExecutionCoreTest` still asserted that `AWAITING_USER` and `NEEDS_ATTENTION` could re-enter `VALIDATING` under the same task ID. Updated it to assert those transitions are rejected while `AWAITING_APPROVAL` revalidation remains allowed.
- Follow-up commit: `0e5f54cba8cdc468741c144b18a6e8f16baba2ae`.
- Exact-SHA Android CI run #51592639746 is pending at the time of this note. The earlier run for `000c4c45` is superseded by this follow-up; only the latest exact-SHA result should be used.
- API 35 instrumentation for the latest code is not yet dispatched. Physical-device validation remains pending.

## Latest authoritative checkpoint — 2026-12-24

- Live `main` HEAD at this checkpoint: `52cacbb196a26b02455ca7e5eb3dcf8a66be19eb`.
- Exact-SHA Android CI #51594515037 (run 306) completed successfully: shell validation, KernelSU ZIP validation, Android Lint, JVM unit tests, Android instrumentation-source compilation, Debug APK build and both artifact uploads.
- Fixed two stale test expectations from the fresh-task handoff change: the durable `app.launch` test now supplies its required label; recovery tests now assert that `NEEDS_ATTENTION` cannot transition back to `VALIDATING` under the same task ID.
- The preceding code run #51592639746 failed only those two unit tests; the new exact-SHA run is green.
- Next product direction: follow [DELIVERY_ACCELERATION_PLAN.md](docs/strategy/DELIVERY_ACCELERATION_PLAN.md). Advance AI planning and a thin user-visible task loop in parallel with bounded reliability work; do not continue infrastructure-only expansion.
- No AI provider or Accessibility service is implemented yet. Do not imply the accelerated plan itself is code.
- Before the next code batch, inspect current main, the actual planner/chat flow, capability registry and tests. First implementation target is a strict provider-neutral AI plan contract with no model-controlled privilege or execution authority.

## AI planning security contract — 2026-12-24

- Added `AiCapabilityProposal` and `AiPlanValidator` as the first implementation slice of the accelerated AI roadmap.
- AI proposals contain only a capability ID and string arguments; no model-provided risk, confidence, permission, route, task identity or executable command.
- The initial AI allowlist is limited to registered read-only capabilities and excludes sensitive system-log capture.
- Registry schema validation is mandatory. An accepted proposal can become an execution command only through an explicit user-review call.
- One capability per proposal for this first slice; multi-step plans and a live AI provider are not implemented yet.
- JVM tests cover allowlisting, schema rejection, malformed fields and explicit review gating.
- Next: add provider parsing/transport and a user-visible review flow; do not wire model output directly to execution.

## AI proposal validation correction — 2026-12-24

- Exact-SHA CI #51595124330 failed one new validator test: trimming the capability ID before checking control characters silently removed a trailing newline.
- Corrected validation to reject the raw model-supplied ID rather than normalize it. AI output is treated as untrusted structured data; malformed values must be rejected, not repaired.
- The validator suite includes a regression assertion for a newline-suffixed capability ID.


## AI privilege boundary hardening — 2026-12-24

- Exact-SHA fast CI for the previous raw-identifier validator fix passed: run #51607964754, code SHA `448334cdc9d0207fb2748d530d68986754cd2d16`.
- Current AI proposal allowlist is now limited to `android.settings.open` and `app.launch`. The registered Root-required capabilities `device.report`, `root.status` and `kernelsu.modules` are excluded even though their risk classification is read-only.
- Added a second independent `requiresRoot` rejection after registry validation, plus regression tests for all currently registered Root capabilities.
- Accepted ADR-0016: `docs/decisions/ADR-0016-ai-planning-excludes-root-capabilities.md`.
- Code commit: `a6453857ddbbcc41256491985b116870b05edb91`. Exact-SHA fast CI is pending; do not treat this commit as validated until its run completes.
- Next: after CI passes, inspect the existing chat and settings flow, then implement the smallest secure provider slice. No provider/network/key storage or AI UI is claimed yet.


## AI provider foundation — 2026-12-24

- Previous AI Root-exclusion code SHA `a6453857ddbbcc41256491985b116870b05edb91` passed exact-SHA Android CI #309.
- Added initial HTTPS OpenAI Chat Completions transport, bounded request/response handling, fixed endpoint with redirects disabled, strict one-action JSON response parsing, and Android Keystore AES-256-GCM credential storage.
- Added Android instrumentation coverage for parser schema rejection and credential encryption-at-rest / removal.
- Added INTERNET permission; cleartext traffic remains disabled. No provider key UI or live chat wiring exists yet, so the provider is not user-operable in this checkpoint.
- Accepted ADR-0017: `docs/decisions/ADR-0017-secure-ai-provider-transport.md`.
- Code commit: `674e253c97cee40fd6ab4de97bcd0b7870f1d8f9`; exact-SHA fast CI #310 is running. Instrumentation tests have been added but are not yet executed on emulator.
- Privacy boundary: only the submitted task text and planner instructions are sent to the fixed provider endpoint. Logs, Root output, task history and device telemetry are not sent. API use may incur separate charges; ChatGPT subscription does not include API credits.
- Next: after exact-SHA CI, add a settings UI for saving/removing the key with clear remote-processing and billing disclosure; then connect chat through background execution and explicit proposal review. Local planner remains fallback.


## Latest authoritative checkpoint — secure AI chat integration (2026-12-24)

- Live branch base before this batch: `5be61e2b139782013080b4199d5ed713f58c434c`; current source checkpoint: `394219d71cc9bab77de0a9b700660b62e76e2925`.
- Previous provider-foundation code SHA `674e253c97cee40fd6ab4de97bcd0b7870f1d8f9` passed exact-SHA Android CI #310 (Lint, JVM unit tests, instrumentation-source compilation, Debug APK and KernelSU artifact upload).
- The current batch adds an OpenAI API-key settings dialog with explicit remote-processing and billing disclosure, encrypted save/removal through the existing Android Keystore credential store, and a Home status showing whether remote planning is configured.
- Chat now uses the provider on a background thread when a key exists. A returned proposal must pass `AiPlanValidator`; the UI displays a one-action preview and only the real positive-button callback creates a command through `toCommandAfterUserReview(true)`. The existing authorization/task pipeline remains mandatory.
- If no key exists, the provider fails, or a proposal is rejected, the deterministic local planner remains the fallback. Provider errors and proposal details are not logged; only bounded metadata/reason categories are recorded.
- Explicit data boundary: task text and fixed planner instructions go to the fixed OpenAI HTTPS endpoint. Logs, Root output, task history and device telemetry are not sent. API charges are separate from ChatGPT subscriptions.
- AI scope remains limited to `android.settings.open` and `app.launch`; no Root, arbitrary shell, multi-step plan, Accessibility, or autonomous execution.
- Exact-SHA fast CI for the current integration commit is pending. The API 35 instrumentation tests for parser and encrypted credential storage are also pending execution; CI compilation is not runtime evidence.
- Android Intent dispatch remains unverified destination state. A successful launch request is not proof the target app completed the user's goal.
- Next: complete exact-SHA CI; run the manual API 35 instrumentation batch; then have the user configure their own API key and test one low-risk app-launch/Settings flow on-device. OnePlus 9 Pro / crDroid Android 17 validation remains a separate release gate.


### CI #311 compile fix

- Exact-SHA run #311 failed at `MainActivity.kt:902`: `EditText` has no Kotlin `singleLine` property setter. Replaced it with the Android `setSingleLine(true)` method. No behavioral change intended. The failure was a compile-time UI wiring issue; shell and KernelSU ZIP checks passed. Re-run exact-SHA CI after this fix.


## Authoritative checkpoint — AI chat integration CI green (2026-12-24)

- Live `main` HEAD: `59b840659d74577448c5d284f7b9927e33e01ca4` (`Fix AI credential dialog EditText compilation`). The branch was re-fetched and confirmed at this SHA.
- Exact-SHA Android CI #312 / run `51610845062` completed successfully. All 21 job steps completed: JDK/Android SDK/Gradle setup, shell validation, KernelSU module metadata and ZIP validation, Android Lint + JVM unit tests + Android instrumentation-source compilation + Debug APK build, and both APK/KernelSU artifact uploads.
- The preceding #311 failure was a Kotlin compile error caused by assigning the nonexistent `EditText.singleLine` property. The fix uses `setSingleLine(true)`; no behavioral change was intended.
- Manual API 35 instrumentation lookup for this exact SHA returned no `workflow_dispatch` run. Provider parser/Keystore instrumentation sources compile in fast CI but have not yet been runtime-executed on the emulator. OnePlus 9 Pro / crDroid Android 17 / KernelSU Next validation remains pending.
- Static source review confirms the current Android Intent completion path is conservative: a one-shot route-bound invocation produces evidence; accepted Settings/app-launch intents are classified `NEEDS_ATTENTION`, never `VERIFIED`; dispatch/verification persistence failures preserve the last durable state and show a no-blind-retry warning. Do not add Usage Access or broad Accessibility merely to force a success state.
- Static review also identified an AI request lifecycle weakness: the remote planner thread belongs to the Activity instance. If the Activity is destroyed before callback delivery, the callback is discarded; after recreation, the new Activity may accept another request. This can waste a paid API request and lose the pending UI state, although it does not bypass authorization or execute stale model output. Next focused code batch: move remote planning request ownership/result delivery into the process-scoped runtime (or an equally lifecycle-safe coordinator), preserve one-in-flight semantics across Activity recreation, and add deterministic JVM tests. Do not introduce persistent request replay or auto-execute a proposal after recreation; the user must still review the current proposal.
- Next validation gate: manually dispatch the API 35 AOSP ATD instrumentation workflow for the current AI/provider batch, then continue the lifecycle-safe AI request fix as a separate coherent code batch. No emulator or physical-device result is claimed until observed.


## AI request lifecycle implementation — process-owned coordinator (2026-12-24)

- Moved provider planning ownership from `MainActivity` to the process-scoped `TaskRuntime`. The credential store is now also owned by the runtime, so Activity recreation does not create a second request owner.
- Added a single-flight coordinator with one process-local in-flight request and a weak-listener completion mailbox. A completed proposal remains pending until the user explicitly approves or cancels it; a new remote request is blocked while that review is outstanding.
- Activity listeners attach only while resumed. A response that arrives while no Activity is active remains available to the next resumed Activity. Dialog dismissal by Back/outside tap is disabled so the pending proposal cannot be silently lost; explicit Cancel acknowledges it.
- Provider exceptions are converted to a bounded failure category. No provider request or proposal is persisted, replayed after process death, or auto-executed after Activity recreation. Existing local validation, preview, explicit approval, authorization and task lifecycle remain mandatory.
- Added deterministic JVM tests for one-in-flight enforcement, pending-review gating, Activity replacement/redelivery, acknowledgement and provider exception containment.
- This batch still requires exact-SHA fast CI and manual API 35 instrumentation. Physical OnePlus validation remains pending.


### CI #313 compile failure and correction (2026-12-24)

- Exact-SHA Android CI #313 / run `51611896346` failed in `compileDebugKotlin`; shell validation and KernelSU ZIP validation passed. No unit tests or artifact uploads ran because compilation stopped first.
- Three compile defects were identified from the exact job log: (1) the public Activity override exposed an internal completion event type; (2) TaskRuntime had not exposed the listener attach/detach/dispatch methods used by MainActivity; (3) Kotlin trailing-lambda binding selected the final Executor parameter instead of the planner function.
- Corrected the event/listener API visibility, added the TaskRuntime delegation methods, and passed the planner via the named `planner =` argument. Also ensure the in-flight gate is released in a `finally` block if result publication fails.
- This correction is not validated until the next exact-SHA Android CI run completes. Do not dispatch emulator instrumentation before the corrected fast CI is green.


## AI request lifecycle validation checkpoint (2026-12-24)

- Exact-SHA Android CI #314 / run `51612187052` passed for `9a4b051c6136dd00f5b3488e089b371cfa0db7b7`: Android Lint, JVM unit tests, instrumentation-source compilation, Debug APK build, shell validation, KernelSU ZIP validation, and APK/module artifact uploads all succeeded.
- Exact-SHA API 35 AOSP ATD Instrumentation #32 / run `51612658744` also passed. Downloaded and inspected the XML report: **23 tests, 0 failures, 0 errors, 0 skipped**. This includes 3 AI provider parser/Keystore tests, 4 Android capability adapter tests, 3 review-store AtomicFile tests, 5 task-snapshot AtomicFile tests, 2 Root process/pipe lifecycle tests, and 6 TaskRuntime lifecycle/recovery tests.
- The AI planning coordinator JVM suite is included in the successful fast CI unit-test task; API 35 instrumentation does not claim to test real provider network requests or actual process death/restart.
- A follow-up hardening issue was identified in source review: a fatal `Error` from the planner (as distinct from an ordinary `Exception`) could leave the in-process single-flight flag set if the process survived. A small follow-up now releases that flag in `finally` while allowing fatal errors to propagate, with a deterministic regression test. This follow-up needs its own exact-SHA fast CI; the already-passed #314/#32 results apply only to the prior SHA.
- OnePlus 9 Pro / crDroid Android 17 / KernelSU Next physical-device validation remains pending.


## Accessibility workflow registry and CI checkpoint (2026-12-25)

- Exact-SHA fast Android CI #326 / run `51621918171` passed for `e90bfaf44f441b2b17df74d70de6f7af2629f064`. Shell validation, KernelSU ZIP validation, Android Lint, JVM unit tests, instrumentation-source compilation, Debug APK build, and both artifact uploads completed successfully.
- Added `AccessibilityWorkflowRegistry`, an immutable code-owned catalog. The production catalog is intentionally empty until a concrete workflow is reviewed and added in source.
- `AccessibilitySessionRegistry.openSession` now accepts only workflow ID, exact target package and app version, then resolves the binding through the catalog. Callers can no longer supply an arbitrary `AccessibilityWorkflowBinding` to create a session.
- Tests cover empty production catalog, unknown workflow, package/version mismatch and duplicate workflow IDs, while retaining session expiry, ticket identity, one-shot claim and action-budget tests.
- This remains preparatory authorization infrastructure: no AccessibilityService, manifest service declaration, permission prompt, screen/node inspection, real workflow or cross-app action exists.
- ADR-0020 remains Proposed. Do not choose a target app or invent an installed-app workflow. The next safe engineering step is to review the registry/session boundary and build fake-backed workflow resolution/verification contracts without adding a platform service. Selecting the first real app-specific workflow remains a user/device-dependent decision.
- Manual API 35 instrumentation for the latest Accessibility/session changes is still pending; fast CI compilation is not emulator runtime evidence. OnePlus 9 Pro / crDroid Android 17 / KernelSU Next validation remains pending.


## Session budget ownership — workflow-defined limits (2026-12-25)

- Session lifetime and action count are now part of each immutable code-owned workflow definition, not parameters accepted by `openSession`.
- Defaults are 15 seconds and one action; the catalog rejects TTL values outside 1–60 seconds and action budgets outside 1–3 at construction time.
- The resolved workflow binding carries these limits into the session handle. Callers and future AI planners cannot request a longer session or larger action budget.
- JVM tests cover invalid TTL/action-budget definitions, catalog-owned expiry, default one-action exhaustion, and a deliberately two-action test workflow. Production catalog remains empty.
- No AccessibilityService, manifest service, permission prompt, UI inspection or real workflow is added. ADR-0020 remains Proposed.
- Exact-SHA fast CI for this batch is pending; API 35 instrumentation and OnePlus physical-device validation remain separate gates.

## Accessibility ticket-to-receipt security checkpoint — 2026-12-25

- Commit `0012df635f8fbecfedfde40e42c6a0d04f2e23c9` introduced ticket-bound expected postconditions and one-shot receipt creation; follow-up `eea295c51c60c65487631e771c27ae2793f5708c` corrected the corresponding test assertion.
- Exact-SHA Android CI #333 passed. Earlier #332 was cancelled when the test-only correction was pushed; it is not the verification record for the final SHA.
- Do not overstate this as a cryptographic capability boundary: these are in-process, code-owned object/identity constraints. Production catalog remains empty, so no actual app action can yet be authorized through this adapter.

## Next-session execution order

1. Recheck live `main`, exact-SHA CI and this handoff before editing.
2. Resolve recovery-review cross-store retention before adding cancel/dismiss actions for `NEEDS_ATTENTION` records or changing snapshot eviction.
3. Fix and test Root logcat capture sizing so bounded capture can produce a useful local snapshot without routine truncation.
4. Design one genuinely useful end-to-end task. Do not add AccessibilityService until a concrete installed app, reversible operation and independent postcondition are selected.
5. Run manual API 35 instrumentation for the current code-bearing SHA, then perform OnePlus 9 Pro device checks when the user can install and grant Root/Usage Access.


## Canonical product naming — 2026-12-25

- User confirmed the single canonical product name is **JARVIS**.
- The installed Android app label must be exactly `JARVIS`; use `for Android` only as a platform descriptor in documentation.
- Keep repository name `JARVIS-Android`, namespace and application ID `dev.jarvis.android` unchanged to preserve Android package identity and upgrade/data continuity.
- Naming standard: `docs/strategy/BRAND_IDENTITY.md`. Verify launcher, system App Info, in-app header, notification/share copy and README after the naming change.


## APK signing continuity — 2026-12-25

- Root cause confirmed in `app/build.gradle.kts` and `.github/workflows/android-ci.yml`: CI runs `assembleDebug` on ephemeral GitHub-hosted runners without a persistent signing identity.
- Add a dedicated stable Debug keystore for CI upgrade continuity and a separate protected Release keystore. The application ID remains `dev.jarvis.android`.
- Signing setup and migration instructions: `docs/strategy/APP_SIGNING.md`.
- Until the Debug key is created and all four Debug secrets are configured, CI APKs remain ephemeral-signed and cannot be promised as in-place upgrades. First migration may require one uninstall; export logs first because uninstall clears app data.
- Never commit keys or passwords. User must generate and back up the persistent Debug keystore locally, then add the four `JARVIS_DEBUG_*` repository secrets. The separate Release keystore and four Release secrets can be added before the first formal Release build.


## Unified conversation interface — 2026-12-25

- Product direction accepted: JARVIS is a conversation-first assistant. Text, voice, task progress, approvals and outcomes share one continuous interaction surface.
- MVP implementation: home conversation-first layout; system overview/tools/latest-result panels removed from the main path; compact core/AI status; contextual starter prompts; inline AI proposal review; capability progress and result messages.
- Voice input delegates to Android system speech recognition and returns an editable draft; it never auto-submits. Assistant messages can be read aloud using Android TextToSpeech. Text remains the fallback. No direct microphone permission or always-on listener is added.
- Code-bearing SHA for this work: pending commit/CI. Verify exact-SHA CI before installation. Physical OnePlus 9 Pro verification is still required.
- Explicitly out of scope for this MVP: wake word, background recording, streaming speech, full-duplex interruption, persistent chat database, multi-step plan execution and Accessibility UI automation.


## Home simplification direction — 2026-12-25

- User clarified that Home should be simple and contain only intelligent interaction, with a more polished and convenient conversation interface.
- Product rule: Home is the conversation surface, not a dashboard. Keep conversation, contextual task progress/approval/outcomes and the unified composer; move diagnostics, logs, settings and system details to their own destinations.
- Next UI batch after repairing the current compile failure: review the actual Home view hierarchy, remove any remaining non-conversation dashboard/status/suggestion clutter, and refine typography, spacing, message bubbles, composer and empty state. Do not add unrelated cards.
- Current blocking CI #345 failed at MainActivity.kt:598: the local val text: TextView shadows the TextView property in the speech action, so the assignment must be this.text = .... Exact-SHA fix and CI rerun are required before distributing an APK.


## Conversation-first Home implementation — 2026-12-25

- Removed the Home dashboard-style status row (local core / remote AI), duplicate conversation heading/container and three permanent starter suggestion buttons.
- Header now shows only the JARVIS mark and product name; the version and local-core status badge were removed from the primary interaction surface.
- Home now uses a compact empty-state greeting followed by the assistant's short interaction guidance; existing and new messages render directly on the transcript canvas rather than inside a nested glass panel.
- Retained only conditional safety/interaction elements: unsafe task-history warning, unresolved task review, pending AI approval and cancellation while a task is active. These appear only when relevant.
- Diagnostics, logs and settings remain in their own tabs. The bottom composer remains persistent and separate from the transcript scroll area.


## Conversation UI feedback and device-validation follow-up — 2026-12-25

- Exact-SHA Android CI #347 / run `51648776864` passed for `0509cc7390c27776e862c18629237dbba659a34b`. The run completed lint, JVM unit tests, instrumentation-source compilation, Debug APK build, KernelSU ZIP validation and direct-download Release publication.
- Screenshot review identified repeated Text-to-Speech-unavailable notices being appended as ordinary assistant chat messages. Changed unavailable speech-recognition / speech-playback feedback to short Toast notices; transient device-service availability must not pollute or duplicate the conversation transcript.
- The same screenshots show the composer disappearing behind the IME in one state and the transcript being obscured by the composer in another. Manifest already requests `adjustResize`; this is not considered fixed by source inspection. Next batch must reproduce and address IME/window-inset sizing and transcript bottom-padding/scroll behavior on API 35+ and the OnePlus 9 Pro.
- CI success is build/test evidence only. Keyboard behavior, font scaling, long messages and actual TTS/recognition availability remain physical-device validation items.


## Immediate next actions

1. Verify the Toast-only speech feedback patch with exact-SHA Android CI.
2. Investigate Android 15+ edge-to-edge / IME insets against the current `adjustResize` layout. Keep the composer visible above the keyboard and hide only the secondary navigation bar.
3. Ensure the transcript scroll viewport ends above the composer and the final message can be fully scrolled into view with the keyboard both open and closed.
4. Add/adjust focused tests where feasible; then request a short OnePlus 9 Pro validation pass for keyboard open/close, long multi-line messages, TTS unavailable and speech-recognition unavailable states.
5. Keep the home conversation-only. Do not reintroduce dashboard cards or persistent diagnostic notices.


## Engineering process improvement system — 2026-12-25

- Adopted `docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md` as an active policy for continuously improving planning, implementation, validation, handoff and release practices.
- The mechanism is an evidence-led loop: observe → diagnose → propose → experiment → evaluate → standardize/revert → revisit.
- Default full Android CI cadence is approximately one run per five meaningful work sessions, with earlier builds for coherent vertical slices or integration blockers and immediate focused validation for security, authorization, data-integrity, persistence/recovery or release-signing risks.
- Do not weaken tests or safety gates to reduce CI frequency. Track completed outcomes, redundant/cancelled CI runs, rework, handoff friction, quality/safety and product alignment.
- First experiment: use consolidated validation batches and evaluate actual CI/rework data at the next batch boundary. No efficiency gain is claimed before measurement.
- Routine low-risk, reversible workflow improvements may be proposed and implemented autonomously with documentation. Material security/privacy/data/release/cost/product-direction changes still require user approval.


## Accepted long-term agent architecture — 2026-12-25

- Read `docs/strategy/AGENT_ARCHITECTURE_BLUEPRINT.md` before proposing new product capabilities.
- The user accepted the long-term direction: a closed-loop personal agent spanning perception, memory, planning, authorization, execution, independent verification, recovery and learning; Android first, with Windows/cross-device expansion later.
- Keep the roadmap phased. Do not expand the current implementation batch into wake-word, always-on sensing, broad Accessibility, proactive autonomy or cloud memory.
- Immediate priority remains current Android execution reliability and UI/IME stability. A documented future capability is not an implemented or validated capability.
- When considering an addition, require a concrete user scenario, measurable value, permission/data/resource cost, independent postcondition, failure/recovery plan and test strategy.


## Accepted long-term agent architecture — 2026-12-25

- Read `docs/strategy/AGENT_ARCHITECTURE_BLUEPRINT.md` before proposing new product capabilities.
- The user accepted the long-term direction: a closed-loop personal agent spanning perception, memory, planning, authorization, execution, independent verification, recovery and learning; Android first, with Windows/cross-device expansion later.
- Keep the roadmap phased. Do not expand the current implementation batch into wake-word, always-on sensing, broad Accessibility, proactive autonomy or cloud memory.
- Immediate priority remains current Android execution reliability and UI/IME stability. A documented future capability is not an implemented or validated capability.
- When considering an addition, require a concrete user scenario, measurable value, permission/data/resource cost, independent postcondition, failure/recovery plan and test strategy.


## Current continuation checkpoint — 2026-12-25

- Latest main HEAD: `a55a33b011940cf9609a64beba2ee56fac521f1e`; verified repository tree contains 166 entries. This commit adds display-cutout safe insets to the API 35+ window layout and corrects the tree count in this handoff.
- No CI has been run for this latest batch yet; this is intentional under the consolidated-CI cadence. Source review is not a substitute for build or physical-device validation.

- The repository tree is restored and verified: 166 entries include the Android source tree, CI workflows, README and accepted agent architecture blueprint. The immediately preceding malformed documentation-only tree was corrected by restoring the complete source tree from the last complete code commit and reapplying the docs.
- Toast-only speech-service notice fix passed exact-SHA Android CI #348 / run `51650055285` for code SHA `77614fa401d7a9bfd4c6160a545698567ef9afa4`.
- Remaining UI defect: keyboard/IME layout on Android 15+ edge-to-edge. The composer must remain above the IME, secondary navigation may hide, and transcript must remain fully scrollable above the composer.
- This batch adds native API 35+ system-bar, display-cutout and IME inset handling and retains the visible-frame fallback on API 26–34. It explicitly requests `ADJUST_RESIZE`; physical OnePlus 9 Pro verification remains required.
- Android CI now runs automatically for PRs to main and is manually dispatched on main at the end of a consolidated work batch. Manual dispatch on main also publishes prerelease APK/module assets. Test coverage is unchanged.
- Do not claim the IME fix is verified until exact-SHA CI and physical-device keyboard open/close checks are complete.


## Current continuation checkpoint — 2026-12-25 (autonomous evolution pilot)

- Live main HEAD at pilot start: `737aa2ca7fbbe3f841dfa4d9b971696f9436bc66`.
- Two-batch pilot started; see `docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md`. Batch 1 is ACTIVE.
- Bottleneck candidate: fragmented validation evidence for current UI/IME and typography work (exact candidate SHA CI plus separate physical-device confirmation). This is evidence-backed but not yet measured as a time/rework cost.
- Continue with one primary product task, record exact SHA and evidence, and close Batch 1 honestly. Do not start a full build just for this docs-only pilot setup; retain consolidated validation at the batch boundary.


## Current continuation checkpoint — 2026-12-25 (Batch 1 transcript fix)

- Focused review found and corrected a stale asynchronous AI placeholder: completion previously removed the “Planning your task securely…” message only if it was the last transcript item. Newer messages could leave it stuck indefinitely.
- Added UI-independent `ChatTranscriptMessages.removePendingAssistantMessage` and JVM regression tests covering newer messages, duplicate placeholders and no-match behavior.
- Tests are added but not yet executed. Do not claim the fix is CI-verified until consolidated Android CI runs against the exact candidate SHA. This change does not prove IME or physical-device behavior.
- Continue with focused completion-delivery/scroll review; retain exact-SHA CI and OnePlus 9 Pro checks as separate validation gates.


## Current continuation checkpoint — 2026-12-25 (Batch 1 candidate)

- Live code candidate: `1162485ce12ea5c2da5de559bfec2c80aa31a10e`; includes the async transcript placeholder fix and three JVM regression tests.
- Static review also checked the AI completion mailbox: results remain pending until acknowledgement and are redispatched on listener reattachment/resume. This is source-level evidence only.
- The new tests have not been executed. Run consolidated Android CI against the exact candidate SHA at the batch boundary; keep OnePlus 9 Pro IME/font/scroll checks as a separate physical-device gate. Batch 1 remains ACTIVE.


## Current continuation checkpoint — 2026-12-25 (10-round engineering-efficiency phase)

- User-approved priority: complete 10 substantive dialogue/work rounds focused on strengthening engineering efficiency before returning to the next product-capability milestone.
- Round 1/10 completed: project inventory, gap analysis, strengths/weaknesses and phase agreement. Assessment: [PROJECT_STATUS_AND_GAP_ASSESSMENT_2026-12-25.md](docs/strategy/PROJECT_STATUS_AND_GAP_ASSESSMENT_2026-12-25.md).
- Count substantive analysis, useful process changes/experiments or consequential decisions; do not count short “continue” messages separately.
- Focus areas: prioritization, decomposition/acceptance, WIP and batch control, CI/validation, evidence, handoff, knowledge reuse, failure diagnosis, automation selection and retrospective. A round may simplify or reject ideas; do not force a new mechanism every time.
- Keep the existing ~5 meaningful work-session code/CI batch cadence separate from the 10 dialogue rounds. No CI/build is triggered merely by these documentation updates.
- After Round 10: review evidence and overhead, remove process bloat, then resume the first end-to-end real daily-use task on the target phone.
- No product code changed in this documentation update.


## Current continuation checkpoint — 2026-12-25 (engineering-efficiency Round 2)

- Ten-round phase: Round 2/10 completed with an evidence-based CI flow review; see `docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md`.
- Historical Android CI sample #340–#349: 8 success, 1 cancelled, 1 source-code failure. #345 was a Kotlin compile error at `MainActivity.kt:598`, not a runner/infrastructure failure; #346 was cancelled during Gradle validation, but the exact cancellation cause is unknown.
- Current `.github/workflows/android-ci.yml` uses PR validation plus manual main dispatch and `cancel-in-progress: true`. Potential edge case: concurrent manual main dispatches can cancel one another. Recommendation is to preserve superseded-PR cancellation but disable cancellation for manual dispatch; defer the small workflow edit until a relevant config batch or observed collision.
- No CI run was started for this docs-only diagnostic. Do not claim measured savings; evaluate the current consolidated cadence at the next completed code batch.
- Next efficiency round: improve task prioritization/decomposition and acceptance criteria without adding a new dashboard or metrics burden.


## Current continuation checkpoint — 2026-12-25 (engineering-efficiency Round 3)

- Ten-round phase: Round 3/10 completed. The priority decision gate is in `docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md` §10; evidence and rationale are in `docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md`.
- Priority order: safety/integrity blockers → evidence-backed blockers on the active path → one concrete end-to-end user task → only foundations required by that slice → unrelated polish/expansion deferred.
- Every primary task now requires a concise outcome, preconditions/authority, independent success evidence, failure/recovery behavior and validation plan. Qualitative trade-offs only; no numerical score/dashboard.
- Current recommendation: park broad Accessibility automation, wake-word/always-on sensing, Windows expansion and unrelated polish. First address any verified blocker preventing trustworthy use of the existing narrow execution path; then choose one reversible everyday task with an independently observable postcondition.
- No product code, CI workflow or validation policy was changed; no CI run was started.
- Next round: improve task decomposition and dependency/WIP control without introducing another scoring framework.


## Current continuation checkpoint — 2026-12-25 (engineering-efficiency Round 4)

- Ten-round phase: Round 4/10 completed; see `docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md`.
- Current status source: latest `DEVELOPMENT_STATE.md` checkpoint, with the batch ledger as the evidence record. Earlier checkpoint blocks in either file are historical.
- Dependency-aware decomposition is defined in `docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md` §13: serial by default on shared mutable boundaries; parallelize independent outputs; agree on typed contracts before dependent implementation; prioritize the critical path; recombine work when coordination costs exceed independence.
- Existing WIP limits are unchanged: one primary task, one genuinely independent secondary task, one bounded research item at most.
- No product code, CI workflow or validation policy changed; no CI run was started.
- Next round: review batch sizing and WIP using actual flow evidence, without adding a board or dashboard.


## Current continuation checkpoint — 2026-12-25 (engineering-efficiency Round 5)

- Ten-round phase: Round 5/10 completed; see `docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md`.
- Current status authority: latest checkpoint in `DEVELOPMENT_STATE.md`; process decisions/evidence: batch ledger.
- Batch sizing: one coherent primary outcome and its integration boundary; approximately five meaningful work sessions is a soft guide, not a quota.
- Validation: immediate focused checks after localized changes; consolidated full Android CI on exact candidate SHA when the batch is integrated and reviewed; risk-triggered validation before dependent work for security, permissions, Root/Accessibility, persistence/recovery, privacy, release and destructive-operation risks.
- Preserve test depth and separate CI evidence from physical-device evidence. Do not combine unrelated work merely to share a build.
- No product code, workflow configuration, tests or permissions changed; no CI run was started.
- Next round: evidence quality and confidence labels.


## Current continuation checkpoint — 2026-12-25 (engineering-efficiency Round 6)

- Ten-round phase: Round 6/10 completed; see `docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md`.
- Evidence-quality review concluded the existing operating protocol is sufficient; no extra confidence scale, evidence database or dashboard was added.
- Evidence levels remain implemented, static-reviewed, focused-test, exact-SHA CI, emulator and physical-device. Mark conclusions confirmed / inferred / unknown and scope each claim to its exact SHA, scenario and environment.
- The dated comprehensive audit is a historical snapshot; use the latest `DEVELOPMENT_STATE.md` checkpoint for current status and the batch ledger for process evidence.
- No product code, test suite, workflow or validation policy changed; no CI run was started.
- Next round: handoff/context continuity and stale-state ambiguity.
