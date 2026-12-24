# Authoritative current checkpoint — 2026-12-25 (product delivery resumed)

- **Last code-bearing main baseline before the lifecycle documentation updates:** `eef59b8a5e6555857f7cdf60f5b9458e795185f8`.
- **Latest code-bearing candidate:** `1162485ce12ea5c2da5de559bfec2c80aa31a10e` (asynchronous AI pending-placeholder cleanup plus three JVM regression tests); later main commits in this checkpoint are documentation-only.
- **Validation boundary:** the three focused JVM tests remain unexecuted; no exact-SHA Android CI is recorded for `1162485`. Latest successful Android CI run #349 tested older SHA `de878fb463d390939d77e1979674af91cb417609`, not this candidate. OnePlus 9 Pro device validation remains separate and pending. Do not claim build/runtime verification.
- **Engineering-efficiency foundation:** all 10 substantive rounds are complete. Do not expand process mechanisms without a concrete delivery bottleneck.
- **Next product milestone:** one narrow, reversible end-to-end task: user asks JARVIS to open a specifically named installed app. Existing one-step app-launch proposal and API 35+ foreground-observation components provide a plausible starting path; integration and end-to-end behavior are not yet proven.
- **Acceptance boundary:** explicit user review/authorization before launch; launch only the named installed app; report foreground entry only after independent package-filtered evidence. If Usage Access/opt-in is absent, app resolution is ambiguous, or observation is inconclusive, stop and hand off honestly. Foreground evidence does not prove an in-app task completed.
- **New AI lifecycle consistency gaps (static-reviewed, not yet fixed):** (1) On ordinary Activity recreation, the process mailbox intentionally redelivers an unacknowledged proposal, but `handledAiPlanningIds` is Activity-local and `showAiPlanReview()` appends its proposal summary again; the review card is correctly rebuilt, but the transcript can show a duplicate proposal message. (2) On OS process-death restoration, `savedInstanceState` can restore a stale planning placeholder or proposal-awaiting-review transcript even though the process-local request/proposal mailbox is gone and the review card cannot be rebuilt. These are UI truthfulness/presentation issues, not evidence of action replay. Next focused fix: make proposal presentation idempotent by request ID while still rebuilding the review card after Activity recreation; save a process-session identifier with transcript state and replace stale in-progress/review messaging only when the process actually changed. Never persist/replay an executable AI proposal.
- **Safety / scope:** no Root or Accessibility automation, no generic multi-step planner, no background sensing expansion, no permission broadening, and no automatic replay. Do not build generic abstractions before this narrow slice demonstrates a need.
- **Immediate sequence:** at the next coherent validation boundary, run the three `1162485` JVM regressions and exact-SHA Android CI; then implement the bounded process-session transcript reconciliation and add regression coverage. Keep target-device checks distinct.
- No product code, tests, CI workflow, permissions or validation depth changed in this documentation update. No build/CI was triggered.
---



# Authoritative current checkpoint — 2026-12-25 (engineering-efficiency Round 7)

- **Live main HEAD before this documentation update:** `f7997e4df1344f4ab4030b8ba233b379c1d2430c`.
- **Latest code-bearing commit:** `1162485ce12ea5c2da5de559bfec2c80aa31a10e`. It fixes asynchronous AI pending-placeholder removal when newer transcript messages exist and adds three JVM regression tests.
- **Validation boundary:** those tests have not yet been executed; no exact-SHA consolidated CI is recorded for this code candidate. OnePlus 9 Pro device validation remains a separate pending gate. Do not claim build/runtime verification.
- **Efficiency foundation phase:** Round 7/10 completed. The handoff was shortened into an actionable continuation note; the previous 126 KB handoff history is preserved verbatim at `docs/archive/HANDOFF_HISTORY_2026-12-25.md`. This removes the need to scan 116 historical headings to find the next action.
- **Single-source responsibilities:** this file owns current implementation/validation state; `HANDOFF.md` owns only the short session entry point and next safe action; the autonomous evolution batch log owns process decisions/history; strategy/protocol documents own durable rules.
- **Next efficiency round:** Round 8/10 should inspect reusable knowledge/playbooks and repeated rediscovery. Reuse or prune existing material; do not add a new tracker or playbook unless a repeated, evidenced failure justifies it.
- **No product code, tests, CI workflow, permission boundary or validation policy changed. No build/CI was triggered for this documentation-only round.

---

## Autonomous evolution operating protocol — 2026-12-25

- Added `docs/strategy/AUTONOMOUS_EVOLUTION_OPERATING_PROTOCOL.md` as the executable operating procedure beneath `ENGINEERING_EFFICIENCY_EVOLUTION.md`.
- It defines session start/work/close, batch states and exit criteria, bottleneck selection, an evidence ledger, bounded process experiments, reusable knowledge, autonomy levels A0–A4, stop/rollback/escalation conditions and a copyable batch record.
- The protocol separates development-system evolution from future in-product agent learning. It does not authorize new data collection, permission escalation, self-modification of safety boundaries or changes to product direction.
- Rollout is provisional. Consolidated CI remains the first experiment and has not yet been evaluated; the next batch should pilot bottleneck radar + the batch record for two batches. No efficiency gain is claimed before evidence exists.
- Current product work remains subject to the existing batch/validation policy. This documentation change does not trigger a full Android build.

---

## IME and conversation viewport static review — 2026-12-25

- Reviewed the current `MainActivity.kt` implementation at main HEAD `dfd2ebd5bc6b49177aabcc54c7c0d679e20561f3` (latest code-bearing UI commit `a55a33b011940cf9609a64beba2ee56fac521f1e`).
- Static review confirms the composer is a sibling of the transcript ScrollView; API 35+ applies system-bar/display-cutout safe insets and the larger of the safe bottom inset or IME inset; API 26–34 retains visible-frame keyboard detection; secondary navigation is hidden/restored only on keyboard visibility transitions; `showHome()` posts a transcript scroll-to-bottom after rebuilding content.
- No definite source-level defect was established in this pass. This is a static review only, not proof of correct runtime resizing, focus, scroll position or OEM behavior.
- Exact-SHA Android CI is not yet recorded for `e879733c5c4985d4801a09a56ab7a794098d73f0` or `a55a33b011940cf9609a64beba2ee56fac521f1e`. The latest successful push run visible in Actions predates these UI changes; do not treat it as validation for the current code.
- No dedicated Activity/UI instrumentation test currently covers keyboard open/close, composer visibility or transcript viewport behavior. Add focused coverage if it can be made deterministic without introducing brittle screenshot tests.
- Pending manual matrix on OnePlus 9 Pro / crDroid Android 17: repeated IME open/close; one-line and four-line composer; send while IME is open; long assistant reply and bottom-most text visibility; navigation bar restoration; 115% and 140% font scales; portrait/landscape and cutout handling.
- Keep the changes in the current development batch. Run consolidated Android CI against the exact resulting code SHA at the batch boundary (or earlier if integration risk/blocking evidence warrants it). Physical-device review remains a separate gate.

---

## Typography correction — 2026-12-25

- User-reported physical-device finding: default UI text is too small after installing the Liquid Glass build on OnePlus 9 Pro.
- Root cause reviewed in MainActivity.kt and SettingsStore.kt: default scale was 100%, many labels were 9–12sp, and several direct TextViews did not apply the in-app scale.
- Implemented in this batch: 115% first-install default; 90–140% selectable range; centralized readable minimum sizes for secondary labels; consistent sizing for status, navigation, chat, composer, quick actions, diagnostic output, logs and buttons. Android system font scaling remains active.
- Validation state: source change awaiting exact-SHA fast CI and a second physical-device visual review. The user's successful installation of the prior build is confirmed; the new typography build is not yet installed/verified.

---

## UI polish implementation — 2026-12-25

- User requested UI and launcher-icon polish before the next feature-validation batch, using iOS Liquid Glass as a visual reference.
- MainActivity now uses a dark/light atmospheric gradient canvas, translucent gradient glass surfaces with fine borders, floating header and bottom navigation, and consistent glass styling for cards, chat, composer, quick actions and controls.
- Launcher icon foreground is a centered J monogram/orbit/glint, with a separate gradient adaptive-icon background. This corrects the previous foreground artwork that included a full-bleed background inside the adaptive foreground layer.
- No new dependencies, permissions, services, background work or API-31-only blur. API 26 compatibility is retained by using gradients/alpha/strokes rather than backdrop blur.
- Design spec: [docs/strategy/UI_DESIGN_SYSTEM.md](docs/strategy/UI_DESIGN_SYSTEM.md).
- Status: implementation committed; build/lint and visual appearance remain unverified until CI and OnePlus 9 Pro review. No claim of Liquid Glass hardware blur.

## Latest verified checkpoint — 2026-12-25

- Latest code-bearing SHA `f87cc78696fec015b8c5f20471fdb290414f6f34` passed exact-SHA Android CI Run #338 (`51635534416`): Shell validation, KernelSU module ZIP validation, Android Lint, JVM tests, Debug APK build, and APK/module artifact uploads all succeeded.
- `system.logcat.capture` receives a 192 Ki-character bounded output budget for its fixed 500-line request; ordinary Root diagnostics retain 14,000 characters. Registry regression assertions cover the dedicated budget and unchanged defaults. The budget is below the 256 Ki-character local snapshot cap; actual device-side truncation behavior remains to be observed.
- Recovery-review retention fix in `a337bb2bf62fbfbbcda362e48b58dd7e38f7d10e` passed exact-SHA fast CI Run `51633143468`; reviewed terminal snapshots are protected from eviction and storage-unavailable behavior remains fail-closed.
- Latest `main` HEAD at this checkpoint is documentation commit `f6909f770ea2f81727b1508a62edef269828f37c`; latest code-bearing SHA remains `f87cc78696fec015b8c5f20471fdb290414f6f34`.
- API 35 full instrumentation passed Run #34 (`51637273422`), head `b1397b8164adeeff3af775834c8acce2ce85d95c`, direct descendant of code SHA `f87cc78`; inspected XML: 27 tests, 0 failures, 0 errors, 0 skipped on API 35 AOSP ATD. OnePlus 9 Pro / crDroid Android 17 / KernelSU Next physical-device validation remains pending.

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

# Development state

> **Checkpoint (2026-12-24):** live `main` HEAD at session start was `4b0edbe5b6a3719fea404eade98335592a2d681e`. Android CI #51497274258 passed. API 35 instrumentation #51497274123 failed during `compileDebugAndroidTestKotlin` because two assertions still referenced the renamed `AppLaunched` result. The current batch fixes the stale test references, adds instrumentation-source compilation to fast CI, and makes emulator execution manual/batch-triggered. This checkpoint is not yet validated; fetch live `main` and exact-SHA runs before further edits.

> **Checkpoint (2026-12-24):** attempted `main` checkpoint `0450a0d2813f2677746511358e8dc278de38c245` failed exact-SHA Android CI #51496944357 because one completion-handler consumer retained the old `AppLaunched` symbol. The fix is being applied to `AndroidCapabilityTaskCompletionHandler.kt`; do not treat this checkpoint as buildable. Its API 35 instrumentation run #51496944392 was still in progress at last check. The prior `fa2597b...` checkpoint passed Android CI #51496081963 and API 35 instrumentation #51496081974. Fetch live `main` and exact-SHA runs before every new edit.

## Product contract

- JARVIS is a practical, goal-driven Android assistant, not a Root command launcher.
- Architecture: hybrid; local deterministic capabilities first, AI provider later.
- Custom wake word is a long-term option, not a prerequisite for task-engine reliability.
- Full autonomy is the long-term ambition, but every capability remains code-defined, schema-validated, least-privilege, risk-checked, authorized and independently verified.
- Model output is untrusted; never execute model-generated shell text or let a model authorize its own capability calls.
- Hide advanced permission/execution/recovery complexity; keep the user experience simple.
- Reliability, privacy, low resource use and offline usefulness take precedence over feature count.

## Implemented foundation

- Typed capability registry, argument validation and deterministic routing.
- One-shot grants bound to task, step, capability and normalized arguments, with fresh Root preflight evidence where required.
- Sensitive system-log capture requires explicit user confirmation.
- `AuthorizedExecutionHandle` is issued only after grant consumption, policy approval and durable transition to RUNNING. It binds task/step/capability/attempt and canonical route.
- Root and Android adapters complete the handle once; a private completion token prevents forged evidence and the verifier accepts a handle's evidence only once. See ADR-0006.
- Process-scoped `JarvisApplication` / `TaskRuntime`; Activity recreation does not recreate the worker or task/auth/verification coordinators.
- `TaskSnapshotRepository` is wired to live lifecycle transitions. Durable writes precede in-memory publication; RUNNING is persisted before platform side effects.
- Startup recovery never replays potentially side-effecting tasks. Uncertain dispatched tasks become `NEEDS_ATTENTION`.
- Snapshot initialization failure degrades safely: no empty-history substitution, no silent overwrite/reset, capability execution is blocked and the UI warns the user.
- Root process execution has a single invocation gate, bounded chunked output, timeout/cancellation cleanup and typed outcomes. Ordinary reader exceptions now produce incomplete output; fatal reader Errors are rethrown on the command thread after cleanup.
- Diagnostic completion is delivered through a process mailbox with weak Activity listeners and acknowledgement after resumed-Activity presentation. If durable task closure fails after execution stops, a bounded process-local runtime fault preserves the last durable state and the displayed result carries an explicit history warning.
- Android Intent acceptance remains explicitly unverified; destination-state observation is not yet implemented. App-launch adapter outcomes use the precise name `AppLaunchDispatched` rather than implying confirmed foreground launch.

## Verification and test coverage

- Exact-SHA Android CI #51493174323 passed for code checkpoint `cb1bed81ebd860de39ab5cf94e207abc6a332261`, including lint, JVM unit tests, Debug APK build, shell validation and KernelSU module metadata/ZIP validation.
- API 35 AOSP ATD instrumentation #51493174426 passed all six tests (0 failed, 0 skipped): AtomicFile round-trip, interrupted-write rollback, corruption preservation, fresh-repository recovery policy, Activity recreation runtime identity, and stopped/resumed Activity completion delivery.
- Previous exact-SHA API 35 instrumentation #51492340894 passed five tests (0 failed, 0 skipped); its log confirms `/dev/kvm` with rw permissions and hardware acceleration enabled (`disable-linux-hw-accel: false`). Test execution completed in 47 seconds.
- JVM tests cover lifecycle transitions, authorization/replay/expiry, evidence binding, snapshot invariants/codec/repository, insertion-order eviction, partial task creation failure, runtime closure persistence faults, Root output-reader failure handling and completion mailbox behavior.
- Android instrumentation verifies actual Android `AtomicFile` round-trip, failed-write rollback, corruption preservation, fresh-repository recovery, Activity recreation identity, completion delivery while stopped, and TaskRuntime fail-closed startup on corrupt history. All seven tests passed on exact-SHA API 35 run #51493723906.
- The current recovery test models a fresh process runtime using a new repository instance over the same app-private file. It is not a force-stop/OS process kill and relaunch test.
- Physical OnePlus 9 Pro / crDroid / Android 17 / KernelSU Next testing remains pending. CI/emulator success is not physical-device evidence.

## Remaining priorities

1. **P1 — Recovery lifecycle validation:** complete the new exact-SHA AtomicFile recovery test; add a genuine OS process kill/relaunch test only when the instrumentation harness can reliably control process lifecycle without introducing flaky test-only behavior.
2. **P1 — Adapter validation:** add targeted Android adapter and Root process instrumentation; later test on the OnePlus 9 Pro after emulator checks are green.
3. **P1 — Destination verification:** Android Intent acceptance is still not destination-state verification. Implement observable postconditions for supported intents before claiming end-to-end success.
4. **P2 — Reliability hardening:** streamed log capture/truncation semantics, Android edge-to-edge/WindowInsets, KernelSU stale-marker handling, APK signer continuity and supply-chain checks.
5. **P2 — Product progress:** prioritize one genuine end-to-end assistant task with preview, permission, execution, read-back verification and failure recovery before broad Accessibility, voice or AI-provider expansion.

## Session protocol

- Every continuation begins by reading `HANDOFF.md`, then fetching live main HEAD and all workflows for that exact SHA.
- Read the actual source/tests/ADR before editing; never infer current implementation from old chat summaries.
- Make small, reviewable commits with source, tests and docs synchronized.
- A red CI run is stop-the-line. A queued/in-progress run is not green.
- Clearly distinguish source implementation, JVM CI, emulator instrumentation and physical-device validation.
- The user has authorized autonomous continuation when they say “继续”; pause only for material risk, irreversible action, missing user-only device validation or a genuinely ambiguous decision.

## Latest continuation record — 2026-12-24 (instrumentation runner)

- On `9d18979e73367af700aad7d1ff45973a8493c1a2`, Android CI #51483728646 passed; instrumentation #51483728760 failed before tests because Android Emulator 37.3.10 rejected `-accel off` without `ANDROID_I_WANT_MY_TCG=yes`.
- The first attempted workflow correction accidentally mapped the three file contents to the wrong paths. This was detected through live file and job verification; the recovery commit restores each file from the known-good parent and applies the intended workflow change with path-to-content mapping checked explicitly.
- No app instrumentation test has run successfully yet. Verify the next exact-SHA emulator boot and `connectedDebugAndroidTest` execution before expanding test scope.


## Latest continuation record — 2026-12-24 (background completion instrumentation)

- Added `completionPublishedWhileActivityStoppedIsDeliveredAfterResume` to Android instrumentation coverage.
- The test verifies pending completion delivery across Activity stop/resume, including acknowledgement side effects (busy released) and runtime result update.
- This test has not yet executed on an Android emulator. It is not counted as passing until an exact-SHA API 35 instrumentation workflow completes successfully.
- Previous exact-SHA Android CI for `15fd66a32fd872e9e43c3ee16f197e7b397f3c14` passed. Its API 35 instrumentation run was still in progress at the last check; an older attempt failed at emulator startup before app tests.
- Next gate: API 35 emulator startup and full `connectedDebugAndroidTest` on the new commit.


## Hosted emulator strategy update — 2026-12-24

- Changed API 35 instrumentation from `google_apis` to `aosp_atd`; Play services are not required by the current test suite.
- Explicitly configured TCG software acceleration, 2 cores, 2048 MB RAM, disabled snapshots and a 900-second boot allowance.
- Workflow change: `95d9a1a1714c062f512d2859f7b11a8211b752a4`. This is a mitigation hypothesis, not a verified fix until the exact-SHA emulator job completes and runs the test suite.
- Background/foreground completion-delivery instrumentation was added in `83e9a4aa09bb8be4b953e6bf6700490857349764`; it remains unverified until emulator execution.


## Reliability follow-up — task closure faults and Root output

- Do not publish FAILED in memory if persisting FAILED failed. Preserve the last committed snapshot and expose a process-local runtime fault that says execution stopped but durable closure is unresolved.
- Diagnostic output must not look like an ordinary completed result when task-history persistence failed; append a clear warning independent of the command's own output.
- Root output-reader IOException is a partial/incomplete result, never silently complete output. Fatal Errors must not be swallowed on the reader thread; propagate them to the command thread after cleanup.
- New fault-injection and output-capture JVM tests are included in the next code batch and require exact-SHA CI confirmation.
- Hosted emulator baseline: five API 35 instrumentation tests passed on `95d9a1a...`; current workflow revision `b73bb59...` passed its instrumentation step and was awaiting final job cleanup at this checkpoint.


### Root reader finalization correction

- Final source review found a stale truncation flag reference after output capture was extracted. The follow-up uses `RootOutputCapture.markIncomplete()` and propagates remembered fatal reader Errors from the executor's `finally` block.
- This correction is not validated until the next exact-SHA CI and emulator runs pass.


### Root output-reader failure containment

- Ordinary reader IOException is a typed `OutputReaderFailure`, not a successful command with only an output-truncated warning.
- The executor polls reader failure during process wait and stops the child promptly to avoid pipe backpressure stalls.
- Fatal reader Errors cross the thread boundary and are rethrown after process/reader cleanup.
- Process-stop interruption restores the interrupt flag.
- New tests cover reader-failure classification and fatal propagation; exact-SHA CI/emulator validation is pending.


### Android Intent lifecycle closure and Root reader containment

- `AndroidCapabilityTaskCompletionHandler` contains exceptions from durable dispatch/verification closure and reports the last durable state without throwing onto the UI thread.
- Three JVM tests cover dispatch persistence failure, verification persistence failure, and the accepted-Intent NEEDS_ATTENTION classification.
- Root reader IOException is polled by the command thread, terminates the child promptly and returns typed OutputReaderFailure.
- Fatal reader Errors are recorded by the reader thread and rethrown only by the command thread after cleanup; the reader thread itself does not throw uncaught Errors.
- Exact-SHA Android CI #51490877673 and API 35 instrumentation #51490877676 passed; five emulator tests completed successfully.


### Partial task creation recovery

- If the durable PROPOSED→VALIDATING transition fails, remove the task only from the in-memory orchestrator; keep the last durable PROPOSED snapshot unchanged.
- PROPOSED snapshots are safe to evict under bounded history because they contain no dispatch evidence. Active nonterminal tasks remain protected.
- Fault-injection tests verify durable-state preservation, in-memory orphan removal and subsequent creation under a one-record capacity.
- Exact-SHA Android CI #51491634077 and API 35 instrumentation #51491634092 passed; five emulator tests completed successfully.


### Android AtomicFile recovery after runtime recreation

- Added a device-side test that persists PROPOSED/VALIDATING and RUNNING snapshots, creates a new repository instance over the same AtomicFile, and checks conservative recovery (CANCELLED before dispatch; NEEDS_ATTENTION after possible dispatch).
- Exact-SHA Android CI #51493723893 and API 35 instrumentation #51493723906 both passed; seven emulator tests completed successfully (0 failed, 0 skipped).
- This is fresh-runtime reconstruction against Android durable storage, not a real OS process kill/relaunch test.


### AtomicFile recovery instrumentation result

- Exact-SHA Android CI #51493174323 passed.
- Exact-SHA API 35 instrumentation #51493174426 passed all six tests (0 failed, 0 skipped); the emulator test task completed in 36 seconds.
- The fresh-repository test verified conservative recovery from actual Android AtomicFile data. It does not simulate an OS process kill/relaunch.


### Corrupt AtomicFile runtime-startup test

- The Android instrumentation suite now constructs a real `TaskRuntime` over an isolated app-files directory containing corrupt task history.
- It verifies `snapshotStorageReady=false`, the corrupt bytes are not overwritten, and the snapshot repository remains unavailable rather than appearing empty.
- Exact-SHA Android CI #51493723893 and API 35 instrumentation #51493723906 passed; all seven emulator tests passed (0 failed, 0 skipped).
- Android CI now uses build-relevant path filters and same-ref concurrency cancellation; documentation-only updates do not trigger full Android builds.


### Latest workflow/artifact verification — 2026-12-24

- Current `main` workflow/document checkpoint `61b57c4ec87915a8e8b69b97576128a0eeadb68f`: Android CI #51494276415 passed; API 35 instrumentation #51494276450 passed seven tests (0 failed, 0 skipped) in 38 seconds.
- Instrumentation report artifact ID `17730693463`; APK artifact ID `17729773445`; KernelSU module ZIP artifact ID `17730397299`. All expire 2027-01-07.
- This verifies hosted CI packaging and API 35 emulator tests only. It does not establish installation, Root authorization or module lifecycle on the OnePlus 9 Pro.
- Android Intent acceptance intentionally remains `NEEDS_ATTENTION` until a trustworthy destination observer exists; do not infer success from `startActivity()` returning normally.


### Android Intent adapter framework tests — 2026-12-24

- Added three API 35 instrumentation cases: exact launcher label resolves to the expected package/Intent; an unknown app produces no dispatch; Settings uses only `Settings.ACTION_SETTINGS`.
- `AndroidCapabilityAdapter` now accepts an injectable dispatch function, keeping test dispatch isolated from actual Activity navigation.
- Exact-SHA Android CI #51495461805 and API 35 instrumentation #51495461845 succeeded. The emulator used hardware acceleration and `connectedDebugAndroidTest` completed with `BUILD SUCCESSFUL`; report artifact ID `17731816372`.
- These tests do not establish destination postconditions. Android Intent outcomes remain `NEEDS_ATTENTION` until independently observed, per ADR-0009.


## Batch CI policy — 2026-12-24

- Related implementation, regression tests and documentation are developed as one coherent batch and committed together where practical.
- Every build-relevant push runs fast Android CI: shell and KernelSU package checks, Lint, JVM unit tests, Android instrumentation Kotlin source compilation, and Debug APK build/artifact upload.
- Fast CI compiles `compileDebugAndroidTestKotlin` but does not boot an emulator. This catches stale instrumentation APIs/types early at lower cost.
- API 35 AOSP ATD `connectedDebugAndroidTest` is manual-only through `workflow_dispatch`, triggered after a coherent Android batch, for milestone gates, or when framework behavior needs emulator evidence. The full instrumentation suite remains required at those gates.
- Emulator concurrency no longer cancels an in-progress batch validation. Fast CI retains same-ref cancellation for superseded pushes.
- A green fast CI does not imply emulator validation; report the two evidence levels separately. Never skip emulator validation at milestone/release gates.
- Initial defect motivating this policy: exact-SHA Android CI #51497274258 passed because Android test sources were not compiled, while API 35 instrumentation #51497274123 failed at test-source compilation due to two stale `AppLaunched` references.


## Product strategy update — 2026-12-24

- Accepted ADR-0011 and recorded the AI-native device ecosystem discussion in `docs/strategy/AI_NATIVE_DEVICE_ECOSYSTEM.md`.
- Long-term product identity: open, user-controlled personal agent layer; Android is the first host, not the permanent boundary.
- Long-term architecture: shared agent/task coordination plane plus independent per-device execution planes. Every device retains local capability registration, permission checks, authorization, verification, audit and recovery. Shared context is opt-in/revocable; permissions and Root authority never propagate implicitly.
- Differentiation hypotheses: model/provider independence, local-first privacy, bounded Root-aware Android capabilities, evidence-based execution and user-selected device interoperability. These require validation and are not claims of current competitive superiority.
- Immediate roadmap is unchanged: V0.5.x reliability and V0.6 task closure remain the priority; multi-device implementation is post-V1.0.
- Exact-SHA fast Android CI #51500041063 passed for code SHA `0cc88226df1a9ffb398c81fc6648b2efc2a7452f`. This covers Lint, JVM tests, instrumentation Kotlin source compilation, Debug APK build and KernelSU packaging. It is not emulator instrumentation or physical-device validation.


### Root output-reader failure reporting — 2026-12-24

- `OutputReaderFailure` now carries the bounded partial output captured before the reader failed.
- User-facing formatting identifies incomplete output capture, preserves available diagnostic context and avoids the misleading generic KernelSU authorization hint.
- Verification remains `FAILED`; partial output cannot be treated as successful completion. See ADR-0012.
- Validation is pending for the resulting source commit; no emulator or physical-device result is claimed.


## Root process lifecycle review — 2026-12-24

- Reviewed live source at `a10a5222c900e60090766028380b1972c64123a2`: `RootDiagnosticExecutor.stopProcess` sends destroy, waits, escalates to destroyForcibly and waits again for the direct `Process`. `RootInvocationGate.Invocation.cancel` signals that same direct process. This is useful direct-child cleanup, but is not proof that descendants spawned by `su -c` or shell pipelines are terminated.
- Reader shutdown closes the process input stream and joins for at most 500 ms; the reader is daemonized. The current implementation therefore has a bounded cleanup attempt, not a guarantee that the reader thread has exited in every implementation.
- No portable descendant-process mechanism has been accepted yet. Avoid adding assumptions about Java ProcessHandle availability, `setsid`, process groups, `pkill`, or vendor-specific `su` semantics without API-level and device evidence.
- Exact-SHA Android CI #51554068608 for `a10a5222c900e60090766028380b1972c64123a2` completed successfully: shell validation, KernelSU package validation, Lint, JVM unit tests, Debug APK build and both artifact uploads passed. This is fast CI only; no emulator or physical-device result is claimed.
- Next: complete CI; design a testable process lifecycle seam; verify direct-process cancellation, timeout, reader closure and bounded return with deterministic JVM tests; retain explicit device-level caveat for descendant cleanup.


### Bounded Root process lifecycle extraction — 2026-12-24

- Extracted direct-process termination and output-reader closure into `RootProcessLifecycle`, keeping Android process ownership policy independently testable.
- Added deterministic JVM coverage for graceful exit, forcible escalation, failure to exit within both wait bounds, already-exited processes, pipe-close/reader completion, and reader join timeout.
- Cleanup now reports incomplete direct-process or reader cleanup through structured logs; a reader that remains alive marks output incomplete. This does not terminate or verify descendant processes.
- Exact-SHA fast CI for code commit `1745039e556350597442e0a0f934668eb78fec12` is queued as run #51557942083 at the last check. Do not claim it passed until the full run completes.
- No API 35 instrumentation or physical-device test has been run for this batch. Descendant process behavior remains a OnePlus 9 Pro / crDroid / KernelSU Next device-validation gap.


## Latest continuation record — 2026-12-24 (Root invocation cancellation boundaries)

- Code commit: `35e1acb6aa03bc5895716470db84a955931ca19b` (`Test Root invocation cancellation boundaries`).
- Added JVM tests proving cancellation before process attachment still terminates the late-attached process; cancellation after attachment terminates the attached process; and cancellation after detachment does not touch the detached process.
- The tests exercise both sides of the `attachProcess`/cancel ordering and the cleanup boundary without changing the already-correct atomic synchronization implementation.
- Exact-SHA Android CI #51560400042 was pending at the time of this record. The parent SHA's run #51558021690 was still in progress; neither is a successful validation result.
- No API 35 emulator run or physical-device test was performed for this batch. Direct-process cleanup remains bounded; descendant-process termination is not guaranteed.


## Latest continuation — Root invocation cancellation and recovery integration review (2026-12-24)

- Code SHA under validation: `35e1acb6aa03bc5895716470db84a955931ca19b`; added JVM regression tests for cancellation before process attachment, after attachment and after detachment. No production code change was justified by the race review.
- Reviewed the caller chain from `MainActivity` through `DiagnosticTaskRunner`, `RootCommandExecutor` and `RootInvocationGate`. The shared busy guard prevents a new diagnostic from starting before the previous completion is delivered; cancellation is bound to the active invocation and late attachment checks the cancellation flag. The reviewed interleavings do not establish a defect.
- Reviewed recovery integration: `JarvisApplication` creates one process-owned `TaskRuntime`; its repository initializes at startup; lifecycle writes are durable before in-memory publication and the RUNNING write-ahead transition precedes adapter dispatch. Recovery never replays work.
- Documentation correction: `TASK_RECOVERY.md` previously described the repository as not integrated. That statement was stale and is corrected in this checkpoint. An OS-level process kill/relaunch test remains distinct from the existing fresh-repository instrumentation test.
- CI #51560400042 is still reported `in_progress` at Gradle with no updated timestamp since 09:57:01 UTC; job logs return BlobNotFound and there are no artifacts. Do not treat this as a green or red code result. Documentation-only commits are excluded by current CI path filters; no source/workflow push should be used to dislodge the run.
- No API 35 emulator or physical OnePlus 9 Pro test was run for this code SHA.


## Recovered task history design contract — 2026-12-24

- Accepted ADR-0013 after reviewing `TaskRuntime`, `TaskSnapshotRepository`, `TaskRecoveryPolicy`, `TaskLifecycleCoordinator`, `TaskOrchestrator` and `MainActivity`.
- Confirmed implementation state: startup recovery results are exposed by `TaskRuntime.recoveryResults`, but are not presented in the UI and are not hydrated into the active orchestrator.
- Decision: recovered tasks remain read-only history, never executable `ManagedTask` entries. Inspection must have no adapter/Root side effects. A user-requested recheck creates a new task ID and requires fresh intent, validation, policy and authorization.
- Privacy boundary: do not persist or expose task arguments, conversation text, raw Root output, grants or challenges. Unknown capability IDs remain generic historical entries.
- This batch changes documentation/design only; no code or tests changed. Exact-SHA CI #51560400042 remains stalled at Gradle with no new update; do not classify as green/red. No emulator or physical-device validation.
- Next: implement the safe recovery-summary projection and unit tests, then compact Home summary/read-only inspection. Do not connect a “continue” action until fresh task creation and authorization are enforced end to end.

### Read-only recovered-task Home summary — implementation (2026-12-24)

- Added `TaskRecoveryPresentation`, a pure Kotlin projection that exposes only task ID, safe capability display labels and update timestamp for unresolved `NEEDS_ATTENTION` records.
- Removed/unknown capability IDs remain visible under a generic label. Pre-dispatch cancellations and preserved terminal records are not misrepresented as pending attention.
- Home now shows a compact “待确认操作 / ACTIONS NEEDING ATTENTION” card for unresolved records. The detail dialog explicitly states that the prior operation is unconfirmed and inspection does not execute or retry anything.
- No recovered task is hydrated into `TaskOrchestrator`; no adapter, Root command, verifier, grant restoration or continuation action is introduced.
- JVM tests cover projection filtering, unknown capability labels, safe metadata-only shape and empty states.
- Fresh revalidation is intentionally not wired yet. It must create a new task from fresh user input and pass current validation/authorization.

### Recovery UI localization and wording correction — 2026-12-24

- Home recovery labels now follow the resolved system locale via `SettingsStore.isChinese()`, including when the preference is set to “follow system”.
- The detail dialog uses an actual paragraph break and clearly directs users to submit a fresh request in the conversation; it does not imply a resume button or replay.

### Recovered-task dialog formatting fix — 2026-12-24

- Corrected the read-only recovery detail dialog to use a real paragraph break rather than displaying escaped newline characters.

## Recovered-task Home UI — 2026-12-24

- Implementation code SHA `34d0557d35ae36b164537e9c5720b0f1ccfb4579`: added a privacy-safe projection of recovered `NEEDS_ATTENTION` metadata and a compact Home card with read-only detail dialog.
- Added `TaskRecoveryPresentationTest` cases for filtering, unknown capability labels, metadata-only presentation and empty states.
- Localization uses resolved system locale. The dialog states that the prior action is unconfirmed and does not retry or execute anything.
- Exact-SHA fast CI #51563314420 is queued for this code SHA. Earlier superseded runs #51560400042 and #51563233864 were cancelled by concurrency; they are not code-failure evidence. Do not call this SHA verified until the latest run finishes.
- No emulator or OnePlus 9 Pro physical-device validation has been run for this batch.

## Recovered-task review state — architecture checkpoint (2026-12-24)

- Accepted ADR-0014: acknowledgement is separate from execution outcome. The durable task snapshot remains immutable after recovery; user-reported completion is never system verification.
- Planned review states: NOT_REVIEWED, REVIEWED_UNRESOLVED, USER_REPORTED_COMPLETED, USER_REPORTED_NOT_COMPLETED. Review state must not trigger retries or alter old task identity/authorization.
- Store review metadata separately with schema versioning, bounded retention, atomic replacement and fail-closed corruption handling. Keep reviewed items accessible in history.
- Existing read-only Home projection/detail is implemented at code SHA `34d0557d35ae36b164537e9c5720b0f1ccfb4579`. Separate review storage, user acknowledgement UI and fresh-task revalidation remain unimplemented.
- Exact-SHA Android CI #51563314420 is still `in_progress` at Gradle as last observed (updated_at 10:14:09Z UTC); no artifacts. This is not a green or red result. No API 35 emulator or physical OnePlus validation for this batch.
- Next implementation gate: review-store model + JVM tests, then UI. Fresh revalidation must create a new task and repeat current validation and authorization; no old task replay.


## Recovery review store — implemented storage layer (2026-12-24)

- Added `RecoveryReviewState` and `RecoveryReviewRecord` as a separate review domain, with the four ADR-0014 states. It stores only task ID, state and timestamp; it has no execution arguments, output, grants or authorization material.
- Added strict version-1 `RecoveryReviewCodec`, a 100-record/16-KiB bound, duplicate-ID rejection, strict UTF-8 decoding and malformed/unknown-version rejection.
- Added `AtomicFileRecoveryReviewStore` using Android `AtomicFile`, including bounded reads, fsync and rollback on failed writes.
- Added `RecoveryReviewRepository` with explicit authoritative known-task IDs, unknown-reference fail-closed behavior, monotonic timestamps, write-before-publish semantics and no silent eviction at capacity.
- JVM tests cover empty/default state, all-state round trip, duplicate/unsupported/malformed payloads, unknown task references, failed writes, immutable execution snapshots and capacity. Android instrumentation covers AtomicFile round-trip, interrupted-write rollback and corrupt-file preservation.
- **Not yet integrated:** `TaskRuntime`, Application startup, Home presentation and user acknowledgement UI do not use this store yet. Runtime integration must define how review records remain attached to retained task history across execution-snapshot pruning; do not simply initialize against a transient snapshot subset.
- CI validation is pending for the new implementation SHA. No emulator or physical OnePlus validation has been run for this batch.


### Review-store retention integration invariant

- Runtime integration should initialize review state from the complete retained `NEEDS_ATTENTION` snapshot set, not arbitrary terminal history. Current `TaskSnapshotRepository` eviction excludes `NEEDS_ATTENTION`, so reviewed recovery items remain available in the same durable task history.
- Preserve this invariant if snapshot retention changes; never silently prune a reviewed recovery item.
- Exact-SHA Android CI #51565383460 for `5609112d1987a33137ad6e76e2485f7bc62bb772` is in progress at job setup; no conclusion or artifacts yet. Older run #51563314420 remains stale/in-progress and is not validation evidence.


## Recovery review runtime integration — prepared, not yet implemented (2026-12-24)

- Static architecture review confirms `TaskRuntime` owns the process-lifetime snapshot repository and startup recovery results; `MainActivity` renders the existing read-only Home card from those results.
- The complete retained task set is available via `TaskSnapshotRepository.all()`. Bind review records only to retained `NEEDS_ATTENTION` snapshots. Current eviction removes only terminal/PROPOSED records, so attention items are retained.
- Treat review storage as a secondary subsystem: corruption/unavailability disables review-state writes and shows an explicit unavailable state, but does not reset data, rewrite task snapshots, or disable task execution if the primary snapshot store remains healthy.
- UI integration must keep reviewed items accessible in history, distinguish user self-report from trusted verification, and never add retry/resume side effects.
- Next batch: TaskRuntime wiring and JVM tests, then compact Home state and an accessible recovery history UI with side-effect-free review actions.
- CI #51565383460 for code SHA `5609112d1987a33137ad6e76e2485f7bc62bb772` remains in progress at Gradle validation at last poll; no artifacts/conclusion. No emulator or physical-device validation has been run.


## Recovery review runtime wiring — implementation status (2026-12-24)

- `TaskRuntime` now owns a separate `RecoveryReviewRepository` backed by `AtomicFileRecoveryReviewStore` at app-private `task-recovery/review.v1`.
- Initialization is gated on successful primary snapshot initialization and binds review records to the complete retained `NEEDS_ATTENTION` snapshot IDs, not the Home screen's truncated list.
- Review-store readiness/failure is independent from `snapshotStorageReady`. Corrupt/unavailable review metadata is not reset and does not disable otherwise healthy task execution; review state is unavailable instead of being misreported as NOT_REVIEWED.
- `TaskRecoveryPresentation.reviewableTaskIds` is covered by JVM tests for inclusion of all attention records and exclusion of terminal records.
- Code commits: `8499a5821d1fb602157447acc45b64a91b2acfa3`, `ed96d751efccfd08ba25aefbb3c983798a4b9ad0`, `85a7e76e3797f46554e3b0af5b3eaffdf8c76b4e`.
- **Not implemented yet:** UI acknowledgement controls, self-reported outcome controls, all-items recovery history, runtime instrumentation for review-store failure isolation, and real-device validation.
- Next: test runtime integration/failure isolation, then implement review UI. Never let user self-report become trusted verification or a retry grant.


### Review initialization failure-isolation coverage — 2026-12-24

- Extracted the review-only startup boundary used by `TaskRuntime` into `initializeRecoveryReviewSafely`.
- JVM tests verify corrupt review metadata leaves healthy primary snapshot readiness independent, and primary-history failure prevents touching the secondary review store.
- Ordinary review storage/format exceptions produce an explicit unavailable state; fatal VM Errors are not swallowed.
- UI acknowledgement/history and Android runtime instrumentation remain outstanding. Latest code commits: `bf5a48993c11786b3e5c285983b3dcfc24fb66e5`, `429cefc76deb58f169c119ab51fff58e608afbb0`, `1baab0d2932b76c6cd14615f2635fe54d2a9d6bb`.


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



## Recovery review history UI — CI-verified implementation (2026-12-24)

- Code SHA: `2fafb6072dbf3ed8e242025344e6464ccf008ac7`.
- Exact-SHA Android CI #51581477424: success. Shell/KernelSU validation, Lint, JVM unit tests, instrumentation source compilation, Debug APK assembly and APK/KernelSU artifact uploads all completed successfully.
- MainActivity provides all-items recovery history and separate user review labels/actions. Runtime persists review metadata independently; original execution snapshots remain immutable.
- Secondary review storage unavailable state is explicit; mutations are disabled while primary read-only history remains accessible.
- Next code batch: Android instrumentation for runtime-level failure isolation and failed review writes. These tests are source additions until a manual API 35 instrumentation workflow actually runs. No physical-device validation.


## Current checkpoint — review-store write failure injection (2026-12-24)

- Main HEAD before this batch: `04824e9635478d1d5d0c872a5433d07dc3c26a9c`; exact-SHA Android CI #51582016474 completed successfully.
- `TaskRuntime` now accepts an internal `RecoveryReviewStore` dependency, defaulting to the same app-private AtomicFile store. Production construction remains unchanged; tests can inject deterministic storage failures.
- Replaced filesystem-directory manipulation in `failedReviewWriteLeavesAuthoritativeRecoverySnapshotUnchanged` with a store that loads from the real AtomicFile store and throws `IOException` on save. The test asserts review storage initializes, the write fails, the authoritative snapshot remains identical, and in-memory review state remains `NOT_REVIEWED`.
- The primary-history parent directory is created before the secondary review bytes are written in `unavailablePrimaryHistoryDoesNotRewriteSecondaryReviewFile`; no directory-creation defect was found there.
- The three runtime-level Android instrumentation cases are source changes only until a manual API 35 instrumentation workflow completes. No emulator or physical-device result is claimed.
- Next: exact-SHA fast CI, then run the manual API 35 instrumentation suite. Do not expand recovery behavior until these failure boundaries pass.


## Latest continuation record — API 35 recovery review validation (2026-12-24)

- Live `main` HEAD: `08b01a574e80db3771032f0938fa5a598ff7373e`.
- Fast CI #51583876330 passed for this exact SHA, including lint, JVM tests, Android instrumentation-source compilation, Debug APK build, Shell/KernelSU validation and artifact uploads.
- Manual API 35 AOSP ATD instrumentation #51584776058 passed `connectedDebugAndroidTest`. Downloaded test XML: 17 tests, 0 failures, 0 errors, 0 skipped.
- Test classes: `AndroidCapabilityAdapterInstrumentedTest` (4), `AtomicFileRecoveryReviewStoreInstrumentedTest` (3), `AtomicFileTaskSnapshotStoreInstrumentedTest` (5), and `TaskRuntimeLifecycleInstrumentedTest` (5).
- The three previously pending runtime fault-isolation tests passed on emulator, including deterministic injected review-store save failure. This validates the secondary-store isolation behavior on API 35, not on the physical OnePlus device.
- Next priorities: (1) targeted Root process lifecycle instrumentation/validation, especially cancellation, reader shutdown and child-process limitations; (2) define observable postconditions for supported Android intents before claiming destination success; (3) keep genuine OS process-death and physical-device validation explicitly pending. Do not add broad Accessibility/voice/provider features ahead of these reliability gates.
- Evidence boundary: emulator pass is not a physical-device pass; Activity recreation is not OS process death; Intent dispatch acceptance is not destination verification.


## Next validation batch — Android Process and pipe semantics (2026-12-24)

- Added `RootProcessLifecycleInstrumentedTest` to exercise an actual Android child process: bounded termination and output-reader shutdown after pipe closure.
- The process command uses `/system/bin/sh -c 'exec /system/bin/toybox sleep 30'` so the shell is replaced by the tested process; this avoids creating a separate descendant that could outlive the test.
- These tests validate the Android runtime implementation of `Process` and pipe behavior only. They do not invoke `su`, claim KernelSU compatibility, or validate process-tree termination.
- Pending exact-SHA fast CI and the next manual API 35 instrumentation batch. The previous recovery review checkpoint remains green; this new test source is not yet validated.


### Android Process lifecycle test batch — status

- Commit `c74b1aff427094716db0ff2f5628baf9beb72b34` fast CI #51585785227: SUCCESS.
- New instrumentation source compiles; lint, JVM tests, Debug APK, Shell and KernelSU validation pass.
- No manual API 35 instrumentation run is associated with this SHA yet. Actual Android process termination and pipe-reader shutdown behavior remains pending emulator execution.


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
- Exact-SHA fast CI #51590325821 passed; manual API 35 instrumentation remains pending.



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


## Latest batch — explicit user handoff and fresh task identity (2026-12-24)

- Low-confidence policy decisions already transitioned to durable `AWAITING_USER`, but the UI treated the result as a generic authorization failure. The user-facing response now explicitly says nothing was executed and asks for a clearer new request.
- Same-task revalidation from `AWAITING_USER` and `NEEDS_ATTENTION` has been removed to enforce ADR-0013's fresh-task-ID rule. `AWAITING_APPROVAL` can still revalidate after explicit approval.
- Added JVM coverage that confirms low-confidence handoff is durably stored as `AWAITING_USER`, carries no execution identity, and does not enter RUNNING. Updated orchestrator tests to require a new task ID after handoff.
- Code commit: `000c4c45bde1df952f29d2e6844f65a1755dbf9b`. Exact-SHA CI/API 35 verification pending. No new permissions or ambient observer added.
- See [ADR-0015](docs/decisions/ADR-0015-explicit-user-handoff-fresh-task.md).


### Verification follow-up — fresh-task state-machine regression test (2026-12-24)

- Final test-source review found one older `TaskExecutionCoreTest` still asserted that `AWAITING_USER` and `NEEDS_ATTENTION` could re-enter `VALIDATING` under the same task ID. Updated it to assert those transitions are rejected while `AWAITING_APPROVAL` revalidation remains allowed.
- Follow-up commit: `0e5f54cba8cdc468741c144b18a6e8f16baba2ae`.
- Exact-SHA Android CI run #51592639746 is pending at the time of this note. The earlier run for `000c4c45` is superseded by this follow-up; only the latest exact-SHA result should be used.
- API 35 instrumentation for the latest code is not yet dispatched. Physical-device validation remains pending.

## Latest authoritative checkpoint — 2026-12-24

- Live `main` HEAD: `52cacbb196a26b02455ca7e5eb3dcf8a66be19eb`.
- Android CI #51594515037 (run 306) passed for this exact SHA. The Gradle step, lint, JVM tests, instrumentation-source compilation, Debug APK and artifact uploads all succeeded.
- The fresh-task handoff tests now agree with ADR-0015: a recovered `NEEDS_ATTENTION` task cannot resume validation under its old ID; fresh user intent must create a new task.
- Product sequencing is accelerated by [DELIVERY_ACCELERATION_PLAN.md](docs/strategy/DELIVERY_ACCELERATION_PLAN.md): AI planning and the first visible end-to-end capability now advance alongside bounded reliability work.
- Actual current limitation: chat still routes through deterministic `LocalTaskPlanner`; no AI provider, voice pipeline or Accessibility service exists. The next implementation should make AI proposals structured, validated and non-authoritative, then connect them to the existing authorization/task pipeline.
- The 30–45 day first-usable-assistant target is aspirational and depends on provider setup and OnePlus real-device validation.

## AI planning security contract — 2026-12-24

- Added a provider-neutral, untrusted AI proposal contract in `AiTaskPlanning.kt`.
- Only a narrow code-owned read-only capability allowlist is accepted; model-provided privilege, risk, confidence and shell content are not part of the data model.
- All arguments pass through `CapabilityRegistry.validate`. AI proposals require explicit user review before conversion to an executable command.
- New JVM tests cover valid app launch, unknown/sensitive capability rejection, argument-schema rejection, malformed fields and review gating.
- This is contract/validator code only: no network provider, settings UI, model call or Accessibility service is implemented in this commit.

## AI proposal validator correction — 2026-12-24

- CI #51595124330 exposed a validator defect: trimming a model-provided capability ID before checking control characters normalized malformed input.
- The fix validates the raw capability ID, preserving strict rejection semantics. One regression test covers newline-suffixed IDs.
- No production execution path was reached by the failed test; fix is confined to proposal validation.


### AI planning privilege boundary (2026-12-24)

The AI proposal validator now permits only non-Root `android.settings.open` and `app.launch` proposals. It independently rejects any registry definition marked `requiresRoot`, in addition to the exact allowlist, argument-schema and read-only risk checks. This closes the distinction between read-only effect and privileged execution: Root diagnostics remain available only through existing non-AI application flows. Regression tests cover every currently registered Root capability. See ADR-0016. Code SHA `a6453857ddbbcc41256491985b116870b05edb91`; exact-SHA CI pending.


### Secure AI provider foundation (2026-12-24)

Added `AiProvider.kt`: AES-256-GCM credential encryption using an Android Keystore key, strict proposal JSON parser, fixed HTTPS OpenAI Chat Completions transport, disabled redirects, bounded body sizes, connect/read timeouts, and generic error handling that does not expose provider response bodies. Added Android instrumentation tests for parser rejection and credential encryption-at-rest. Manifest now requests INTERNET while cleartext remains disabled. This is infrastructure only: no settings UI, live chat integration or user-operable provider setup exists yet. Code SHA `674e253c97cee40fd6ab4de97bcd0b7870f1d8f9`; exact-SHA fast CI #310 running; emulator instrumentation pending. See ADR-0017.


## Latest implementation checkpoint — user-operable AI planning (2026-12-24)

- Source code checkpoint: `394219d71cc9bab77de0a9b700660b62e76e2925` (AI settings and chat integration).
- Previous provider foundation `674e253c97cee40fd6ab4de97bcd0b7870f1d8f9` passed Android CI #310, including Lint, JVM tests, Android instrumentation-source compilation, Debug APK build and artifact uploads.
- Added Settings → Voice & AI → OpenAI API key configuration/removal. The disclosure states that chat task text is sent to OpenAI, local logs/Root output/task history/device telemetry are not uploaded, and API charges are separate from ChatGPT subscriptions.
- API key remains encrypted by the existing AES-256-GCM Android Keystore store. The UI never logs or displays the saved key.
- Configured chat requests run off the UI thread. Provider proposals pass the existing strict parser and `AiPlanValidator`, then appear in a review dialog. Only the explicit user approval button converts the validated plan into a command; normal authorization and task lifecycle remain in force.
- No key / network error / rejected proposal falls back to the deterministic local planner.
- AI remains a single-action proposal limited to non-Root Settings/app-launch capabilities. No model-controlled permission, risk, route, shell, Root, task ID, verification result or multi-step execution.
- Current integration fast CI is pending. Existing provider parser/Keystore instrumentation is present but has not yet been run on API 35 for this code checkpoint.
- Remaining critical gaps: destination-state verification, genuine OnePlus 9 Pro validation, provider usability and failure/recreation edge cases. A dispatch acknowledgement is not verified task success.


### CI #311 compile fix

- Exact-SHA run #311 failed at `MainActivity.kt:902`: `EditText` has no Kotlin `singleLine` property setter. Replaced it with the Android `setSingleLine(true)` method. No behavioral change intended. The failure was a compile-time UI wiring issue; shell and KernelSU ZIP checks passed. Re-run exact-SHA CI after this fix.


## Latest checkpoint — AI provider integration fast CI (2026-12-24)

- Live `main` HEAD: `59b840659d74577448c5d284f7b9927e33e01ca4`.
- Exact-SHA Android CI #312 / run `51610845062` passed. All job steps completed successfully, including shell validation, KernelSU ZIP validation, Android Lint, JVM unit tests, instrumentation-source compilation, Debug APK build, and APK/KernelSU artifact uploads.
- Fixed the #311 compile failure by replacing invalid `EditText.singleLine` assignment with `setSingleLine(true)`.
- Manual API 35 instrumentation run for this exact SHA is absent. Provider parser and Keystore Android instrumentation are compiled but not emulator-executed. Physical OnePlus validation remains pending.
- Source review: Android Intent dispatch is correctly treated as unverified (`NEEDS_ATTENTION`), and persistence closure failures preserve last durable state with explicit UI warning. No destination-state observer or semantic task completion is implemented.
- Source review found the remote AI planning thread is Activity-owned. Activity destruction can discard a response; recreation can allow a second request while the original network call still runs. This is a potential duplicate API cost / lost-response issue, not an authorization bypass. Next batch should move request ownership and one-in-flight coordination to the process-scoped runtime, with lifecycle-safe result delivery and no automatic proposal execution after recreation.


## Process-owned AI request lifecycle — implementation batch (2026-12-24)

- AI provider requests now belong to process-scoped `TaskRuntime`, not an Activity thread. A single-flight coordinator prevents duplicate remote calls across Activity recreation.
- Results are held in a weak-listener mailbox until an active Activity presents the proposal and the user explicitly approves/cancels it. The pending proposal is not persisted or replayed after process death, and is never auto-executed after recreation.
- Activity registers the result listener while resumed; an off-screen completion is delivered when the next Activity resumes. Explicit proposal review remains required, and a pending review blocks a second remote request.
- Added JVM tests for request single-flight, pending-review gate, recreation redelivery, acknowledgement and provider exception containment. Exact-SHA CI/emulator validation is pending.


### CI #313 compile failure — root cause and fix

- Exact-SHA Android CI #313 (`51611896346`) failed during Kotlin compilation, before unit tests/build artifacts. Shell and KernelSU ZIP checks passed.
- Failures: public Activity override exposed an internal event type; TaskRuntime listener delegation methods were missing; trailing-lambda binding passed the planner lambda to the Executor parameter.
- Fixed API visibility, added TaskRuntime listener methods, and used the named planner argument. The coordinator now releases its single-flight flag in a `finally` block around result publication.
- Follow-up exact-SHA CI is required; no emulator result is claimed.


## AI coordinator validation checkpoint (2026-12-24)

- Exact-SHA fast Android CI #314 / run `51612187052` passed for `9a4b051c6136dd00f5b3488e089b371cfa0db7b7`, including lint, JVM tests, instrumentation-source compilation, Debug APK, Shell validation and KernelSU ZIP validation.
- Exact-SHA API 35 AOSP ATD instrumentation #32 / run `51612658744` passed. Its downloaded XML report confirms 23 tests, 0 failures, 0 errors and 0 skipped. Coverage includes AI provider parser/Keystore (3), capability adapter (4), review AtomicFile (3), task snapshot AtomicFile (5), Root process/pipe (2), and TaskRuntime/recovery lifecycle (6).
- The API 35 result does not prove real provider network behavior or OS process-death recovery. Physical OnePlus validation remains pending.
- Follow-up static review found fatal planner `Error` could strand the process-local single-flight flag if the process survived. A `finally` release and regression test have been added; this follow-up SHA still needs fast CI.


## Accessibility workflow catalog — fast CI validated (2026-12-25)

- Live `main` HEAD at this checkpoint: `e90bfaf44f441b2b17df74d70de6f7af2629f064`.
- Exact-SHA fast Android CI #326 / run `51621918171` passed. All steps succeeded: shell scripts, KernelSU ZIP metadata/layout/CRC, Android Lint, JVM unit tests, instrumentation-source compilation, Debug APK build, APK artifact upload and KernelSU module artifact upload.
- Added `AccessibilityWorkflowRegistry` as an immutable code-owned catalog. Production returns an empty catalog; definitions can only be added by reviewed source changes. There is no provider/runtime registration API.
- Session creation now resolves a workflow ID against exact package name and app version through the catalog; arbitrary caller-supplied workflow bindings are no longer accepted. Added tests for empty production catalog, unknown/mismatched definitions and duplicate IDs.
- This code is a preparatory gate only. No AccessibilityService, manifest service, permission request, UI tree access, gesture, real app workflow or automation claim is present.
- ADR-0020 remains Proposed. Manual API 35 instrumentation for this exact batch and physical OnePlus validation are not yet complete.
- Next: continue fake-backed workflow contract and independent postcondition-verification design; do not add an AccessibilityService or select a concrete target app without a device-grounded reversible workflow.


## Session budget ownership — workflow-defined limits (2026-12-25)

- Session lifetime and action count are now part of each immutable code-owned workflow definition, not parameters accepted by `openSession`.
- Defaults are 15 seconds and one action; the catalog rejects TTL values outside 1–60 seconds and action budgets outside 1–3 at construction time.
- The resolved workflow binding carries these limits into the session handle. Callers and future AI planners cannot request a longer session or larger action budget.
- JVM tests cover invalid TTL/action-budget definitions, catalog-owned expiry, default one-action exhaustion, and a deliberately two-action test workflow. Production catalog remains empty.
- No AccessibilityService, manifest service, permission prompt, UI inspection or real workflow is added. ADR-0020 remains Proposed.
- Exact-SHA fast CI for this batch is pending; API 35 instrumentation and OnePlus physical-device validation remain separate gates.

## Comprehensive audit summary — 2026-12-25

- JARVIS is a safety-oriented Android assistant prototype, not yet a general-purpose phone agent.
- Implemented: limited local planning, optional OpenAI single-action planning with user review, capability registry, one-shot authorization, read-only Root diagnostics, durable task/recovery foundations, optional API 35+ foreground observation, and Accessibility session/ticket/postcondition scaffolding.
- Not implemented: multi-step plans, persistent memory engine, voice/wake word, AccessibilityService, production UI workflow catalog, general cross-app actions or semantic in-app verification.
- API 35 run #33 passed 26/26 on older SHA `ec74b7df90438c347d8b88098beae03d6995f76d`. Current SHA `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486` has fast CI #336 success; exact-SHA API 35 and OnePlus validation remain open.
- See [Comprehensive Project Audit](docs/audits/COMPREHENSIVE_AUDIT_2026-12-25.md).


## Product identity — 2026-12-25

- Canonical display/brand name: **JARVIS**. Android launcher and system App Info label are exactly `JARVIS`; `for Android` is a platform descriptor only.
- Repository name `JARVIS-Android`, namespace and application ID `dev.jarvis.android` remain stable technical identifiers. Display-name changes must not change package identity.
- Brand/naming acceptance criteria: `docs/strategy/BRAND_IDENTITY.md`.
- Stable CI Debug signing and separate protected Release signing remain an open release-infrastructure task; do not present ephemeral-runner Debug APKs as reliably upgradeable until a persistent signing key is configured.


## APK signing continuity — 2026-12-25

- Signing audit: Debug build currently has no explicit signing config; CI runs `assembleDebug` on a fresh hosted runner, so the default debug keystore is not persistent across runs.
- Planned implementation: optional persistent CI Debug signing from `JARVIS_DEBUG_*` Actions secrets, separate Release signing from `JARVIS_RELEASE_*` secrets, and a hard guard against unsigned Release builds.
- Until Debug secrets are configured, CI artifacts remain ephemeral-signed and are not guaranteed to update previous CI installs. See `docs/strategy/APP_SIGNING.md`.


## Unified conversation interface MVP — 2026-12-25

- User approved making the conversation-first assistant experience the primary interaction model.
- Scope: unify text composer, Android system speech recognition draft input, optional on-device TTS playback, inline AI proposal approval, task progress messages and execution outcomes.
- Safety: speech transcripts are drafts only and require explicit send; AI proposal approval remains a separate explicit user action and is revalidated by local capability/authorization/task lifecycle; no wake-word/background microphone service or new microphone permission is added.
- The primary home screen is conversation-first; detailed diagnostics remain in Logs/diagnostic history rather than competing with the conversation.
- Exact code SHA and CI status: pending commit. Physical-device voice/IME/accessibility checks remain open.


## Home simplification and CI repair — 2026-12-25

- User direction: Home should be simple and dedicated to intelligent interaction; improve the conversation UI's visual polish and ease of use.
- Adopted product boundary: Home contains conversation and context-relevant task interaction only. Diagnostics, logs, settings and device/system details stay outside the Home content path.
- CI #345 (51648135323) failed at Kotlin compilation, MainActivity.kt:598: local val text shadows the TextView.text property in the speech action. The correction is this.text = ...; this is a compile defect, not an SDK setup or Gradle performance issue.
- The compile correction and this design/handoff update are being committed as a small repair batch. The broader visual simplification remains the next implementation batch and must be validated by exact-SHA CI and device review.


## Conversation-only Home visual refinement — 2026-12-25

- Implemented the user's requested minimal intelligent-interaction home: compact JARVIS identity header, transcript-first content and persistent composer.
- Removed repeated local/remote status chips, version subtitle, separate conversation title, nested transcript card and permanent quick-action suggestions.
- Empty state now contains a brief greeting and one-line instruction; active conversations use the available transcript area directly.
- Conditional safety and task controls remain available only when applicable (storage safety warning, unresolved task review, AI proposal confirmation, active task cancellation).
- Pending exact-SHA CI and physical OnePlus 9 Pro visual review; do not describe the visual result as device-verified yet.


## Conversation UI feedback and device-validation follow-up — 2026-12-25

- Exact-SHA Android CI #347 / run `51648776864` passed for `0509cc7390c27776e862c18629237dbba659a34b`. The run completed lint, JVM unit tests, instrumentation-source compilation, Debug APK build, KernelSU ZIP validation and direct-download Release publication.
- Screenshot review identified repeated Text-to-Speech-unavailable notices being appended as ordinary assistant chat messages. Changed unavailable speech-recognition / speech-playback feedback to short Toast notices; transient device-service availability must not pollute or duplicate the conversation transcript.
- The same screenshots show the composer disappearing behind the IME in one state and the transcript being obscured by the composer in another. Manifest already requests `adjustResize`; this is not considered fixed by source inspection. Next batch must reproduce and address IME/window-inset sizing and transcript bottom-padding/scroll behavior on API 35+ and the OnePlus 9 Pro.
- CI success is build/test evidence only. Keyboard behavior, font scaling, long messages and actual TTS/recognition availability remain physical-device validation items.


## Engineering Efficiency Evolution System — 2026-12-25

- Established `docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md` as the active process-improvement policy.
- Process improvement now follows an evidence-led loop: observe, diagnose, propose, experiment, evaluate, standardize or revert, and revisit.
- Default full Android CI cadence: approximately every five meaningful work sessions, not every user message. Earlier coherent integration builds and immediate risk-triggered validation remain allowed/required.
- Track delivery flow, CI efficiency, rework, handoff/context quality, safety/quality and product alignment. Do not optimize CI count at the expense of tests or reliability.
- First process experiment is consolidated validation batching. Its effectiveness is not yet measured; evaluate after the next completed batch.


## Long-term agent architecture accepted — 2026-12-25

- Accepted `docs/strategy/AGENT_ARCHITECTURE_BLUEPRINT.md` as the long-term product architecture.
- The target is a closed-loop personal agent: understand → contextualize → plan → authorize → execute → verify → recover/report → learn.
- The blueprint covers perception, local-first memory, bounded multi-step planning, a unified capability ecosystem, independent verification/recovery, configurable proactive intelligence, user takeover/learning and future Android/Windows/cloud providers.
- This is an architectural direction, not authorization to implement every domain now. Current priority remains a reliable Android execution loop and the active UI stability batch.
- Wake-word/always-on listening, continuous screen observation, broad Accessibility, high-impact autonomous actions and cloud memory sync remain deferred behind concrete value, consent, safety and verification gates.
- Do not claim these blueprint capabilities are implemented merely because they are documented.


## Android 15+ IME handling and consolidated CI — 2026-12-25

- Current UI work adds native WindowInsets handling on API 35+ for system bars, display-cutout safe areas and IME, keeping the composer in the safe visible region and hiding only the secondary navigation bar while the keyboard is open. API 26–34 retain the legacy visible-frame fallback and manifest/runtime `adjustResize`.
- Physical device verification remains pending; source changes do not prove the keyboard behavior is fixed.
- CI now runs automatically for PRs to main and is manually dispatched on main at the end of a consolidated work batch. Validation steps are unchanged.


## Latest UI stability checkpoint — 2026-12-25

- Latest main code/documentation checkpoint: `a55a33b011940cf9609a64beba2ee56fac521f1e`.
- API 35+ inset padding now combines system bars and display-cutout safe areas, then applies the larger of the safe bottom inset and IME inset. The composer remains a fixed sibling below the transcript; secondary navigation hides while the IME is visible.
- This is a source-level layout improvement only. No CI or OnePlus 9 Pro physical-device verification has been run for this commit.


## Autonomous evolution pilot started — 2026-12-25

- Started the two-batch pilot defined by the operating protocol. Evidence ledger: `docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md`.
- Batch 1 is ACTIVE at starting HEAD `737aa2ca7fbbe3f841dfa4d9b971696f9436bc66`. The current bottleneck candidate is fragmented validation evidence: latest UI/IME and typography work still needs exact-candidate-SHA CI and separate OnePlus 9 Pro physical-device confirmation.
- This is a hypothesis grounded in current handoff/state, not a measured time-loss baseline. No time-saved, rework-reduced or quality-improved claim is made.
- The pilot adds no dashboard, metrics, automation or CI run. Its purpose is to make the next real work batch and its validation evidence easier to reason about.


## Autonomous evolution Batch 1 — focused transcript review

- Focused review of the live `MainActivity.kt` found a reproducible stale-placeholder path: `removePendingAiMessage()` removed the asynchronous AI pending indicator only when it was the last transcript item. A follow-up user message or other assistant notice appended before completion prevented cleanup.
- Fix: extract the operation to UI-independent `ChatTranscriptMessages`, remove the most recent matching assistant placeholder from any transcript position, and add JVM regression tests for intervening messages, duplicate placeholders and non-matches.
- This addresses one concrete UI state defect; it does not validate IME layout, Activity lifecycle delivery or physical-device behavior. Tests are authored but not yet executed; consolidated exact-SHA CI remains pending at batch boundary.


## Autonomous evolution Batch 1 — code candidate checkpoint

- Committed the asynchronous transcript placeholder fix and three focused JVM regression tests. Candidate code SHA: `1162485ce12ea5c2da5de559bfec2c80aa31a10e`.
- Re-fetched the live source/test files after commit. The helper removes the most recent matching assistant placeholder regardless of newer transcript entries; tests cover intervening messages, duplicate placeholders and non-matching entries.
- Reviewed `AiPlanningCoordinator` and its completion mailbox: pending results are retained until acknowledgement and redispatched to reattached listeners. Static review found no additional defect in that path; no runtime claim is made.
- Regression tests have not yet run. Exact-SHA consolidated CI and physical OnePlus 9 Pro checks remain pending; Batch 1 remains ACTIVE.


## Ten-round engineering-efficiency foundation phase — 2026-12-25

- User approved a bounded 10-round substantive dialogue phase to strengthen engineering-efficiency mechanisms before resuming the next product-capability milestone.
- Round 1/10: project status/gap/strength/weakness assessment and phase decision; see [Project Status and Gap Assessment](docs/strategy/PROJECT_STATUS_AND_GAP_ASSESSMENT_2026-12-25.md).
- Count meaningful analysis, process improvement, experiment or decision; short continuation messages do not count separately.
- Work from existing authoritative process docs; avoid parallel paperwork, unmeasured claims and process bloat. Preserve all safety/test gates and the independent ~5-work-session CI batch cadence.
- After Round 10, evaluate and prune the process, then return to the first real, independently verifiable daily-use task workflow.


## Authoritative current checkpoint — 2026-12-25 (engineering-efficiency Round 4)

- The current status authority is this latest checkpoint plus the active batch ledger; older checkpoint sections below are historical records and must not be interpreted as current HEAD or current validation status.
- Latest verified main HEAD before this documentation update: `9f969b827f660e8cebf7676a9031fa4e6259a88b`.
- Engineering-efficiency phase: Round 4/10 completed. The dependency-aware decomposition rules are in `docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md` §13; rationale is in `docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md`.
- Current WIP remains one primary task, one genuinely independent secondary task and at most one bounded research item. Serial work on shared mutable interfaces; parallel work only after dependencies/contracts are clear.
- No product code or CI workflow changed; no CI/build was triggered for this docs-only round.
- Treat this checkpoint as current after the commit containing this update is verified. Historical entries below are retained for traceability.


## Authoritative current checkpoint — 2026-12-25 (engineering-efficiency Round 5)

- Latest verified main HEAD before this documentation update: `d6cfb401d370b5ecdb6c4477586d14ea51fbdf5b`.
- Engineering-efficiency phase: Round 5/10 completed. Batch sizing and three-level validation timing are defined in `docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md` §14 and `docs/strategy/AUTONOMOUS_EVOLUTION_OPERATING_PROTOCOL.md` §14; evidence and rationale are in the batch ledger.
- The approximately five-meaningful-work-session cadence remains a soft guide. Batch readiness depends on one coherent outcome and stable integration boundary. Immediate focused checks, exact-SHA consolidated CI and risk-triggered early validation are distinct layers.
- No product code, CI workflow, test depth or permission boundary changed; no CI/build was triggered for this docs-only round.
- Historical checkpoint entries below are retained for traceability, not current-state authority.


## Authoritative current checkpoint — 2026-12-25 (engineering-efficiency Round 6)

- Latest verified main HEAD before this documentation update: `2fc89a0bd0cc3be894544d69fdbbfc209e551356`.
- Engineering-efficiency phase: Round 6/10 completed. Evidence-quality review found the existing protocol sufficient; no new evidence scale, dashboard or database was justified.
- Use the existing distinctions: implemented, static-reviewed, focused-test, exact-SHA CI, emulator and physical-device evidence; label conclusions confirmed, inferred or unknown. Evidence is limited to its tested SHA, scenario and environment.
- The dated comprehensive audit is a historical snapshot, not the live project status source. Latest status is maintained here and in HANDOFF; detailed process evidence remains in the batch ledger.
- No product code, tests, CI workflow, validation policy or permissions changed; no CI/build was triggered.
- Historical checkpoint entries below remain for traceability.
