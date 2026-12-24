# JARVIS-Android — authoritative development state

Updated: 2026-12-25

## Current code and validation boundary

- **Main:** documentation-only checkpoint; the app-launch consent and transcript lifecycle candidate is not merged.
- **Active product branch:** `work/ai-transcript-process-recovery`, candidate SHA `50856fa3115ce3c3236ed451ad29bf716444575e`.
- **Branch baseline:** `b7ced66d1f721c32a0b80ae1a0247caddcbce6be`.
- **Validation:** prior candidate `b9e1ce0` passed Android CI #350 (lint, all JVM tests, debug build, AndroidTest compile, APK and KernelSU ZIP). API 35 instrumentation #35 ran 29 tests: 27 passed, 2 failed because the adapter test hard-coded `JARVIS Android` while the installed app label is `JARVIS`. The test fixture was corrected in current candidate `50856fa`; that correction has not yet been rerun. OnePlus 9 Pro / crDroid Android 17 validation remains pending.
- **Focused JVM coverage added but not executed:** eight `ChatTranscriptMessagesTest` cases, four `AppForegroundVerificationPolicyTest` cases, and three `AppLaunchExecutionPipelineTest` cases (15 total). Two additional Activity instrumentation cases cover interrupted launch after recreation and settings-only return; none have run.
- **Latest successful CI evidence from earlier code is not evidence for this candidate.** Validation must match the exact candidate SHA.

## Current product milestone

Complete the first narrow real-world workflow: user asks JARVIS to open one specifically named installed app; JARVIS resolves the exact target, obtains explicit user review/authorization, dispatches only that app, then independently observes whether that exact package entered the foreground.

The branch now has deterministic JVM integration coverage connecting the local planner/dispatcher, canonical capability routing, one-shot authorization, task lifecycle, typed Android launch result, and foreground-evidence verification. It covers verified success, dispatch without foreground evidence (NEEDS_ATTENTION), and ambiguous target failure. This is not yet a full chat/AI proposal/UI-to-platform end-to-end test, and it does not replace Android framework instrumentation or physical-device validation.

## Usage Access consent contract

- Usage Access is optional, disabled by default, and never requested at startup.
- On the first supported app-launch workflow, JARVIS explains why foreground verification needs Usage Access, what narrow observation is performed, what is not retained/uploaded, and that opening the app remains possible without it.
- The user can cancel this launch, continue without verification, or opt in and visit Android settings. A cancel does not record a choice; explicit enable/continue choices prevent repeated prompts. The user can later change the setting.
- Granting system access does not automatically execute the pending app launch: JARVIS asks the user to confirm continuation after returning.
- The command awaiting settings return exists only in the live Activity. Separate persisted setup/launch markers let JARVIS detect that the command was lost on Activity/process recreation. The post-settings confirmation is gated on a pending launch, an in-memory command, and no already-visible confirmation; explicit cancel, dialog dismissal, and continue each clear the pending command. It updates permission state, reports the interrupted request, and requires the user to issue the command again. It never persists or replays the command. The persisted consent field records an explicit choice, not merely that the dialog was displayed.
- If Android settings cannot be opened, pending state is cleared and the prompt choice remains available for retry.
- Without access, app launch remains available but is dispatch-only / NEEDS_ATTENTION. Never claim the app entered foreground without matching evidence.
- Foreground observation proves only that the target app entered foreground, not that an in-app task completed.

## Current isolated branch contents

- Request-ID-idempotent AI proposal transcript presentation while still rebuilding the review card on Activity recreation.
- Process-session-aware cleanup of stale AI transcript placeholders/review messages after OS process replacement; executable proposals are never persisted or replayed.
- First-use Usage Access explanation and explicit choice flow.
- Safe recovery when the user returns from system settings after Activity/process recreation; the old app-launch command is not replayed.
- Pure policy helpers and regression tests for consent eligibility, permission prerequisites, interrupted-launch reporting, and one-time post-settings confirmation eligibility. Activity instrumentation now covers interruption reporting after recreation and confirms settings-only visits are not misclassified.
- Three deterministic app-launch pipeline tests connecting planner/dispatcher → authorization → task completion/verification. These test the platform boundary with typed adapter results; they do not simulate Android framework behavior or cover the complete chat/AI UI path.

## Immediate next actions

1. Run consolidated Android CI and API 35 instrumentation against exact current candidate SHA `50856fa3115ce3c3236ed451ad29bf716444575e`; the previous candidate's JVM/CI suite already passed.
2. If instrumentation passes, exercise first-use dialog button interaction and actual system-settings handoff on emulator/device.
3. Complete the remaining chat → AI proposal → review → consent → authorization → platform dispatch → foreground evidence integration. Do not call the current JVM pipeline tests full end-to-end coverage.
4. Validate separately on the OnePlus 9 Pro / crDroid Android 17 device; emulator and physical-device evidence must remain distinct.
5. Merge only after exact-SHA validation and review.

## Safety and scope

- No expansion of Root, Accessibility automation, app data access, background sensing, permission scope, or autonomous authority.
- No generic multi-step agent framework before the first vertical slice is proven.
- Do not run builds merely for documentation changes. Do not claim success from dispatch-only evidence.
- Engineering-efficiency phase (10 substantive rounds) is complete; do not add process overhead without a demonstrated bottleneck.

Historical audit snapshots and earlier checkpoints are preserved in `docs/archive/`; they are historical records, not current implementation state.


## Post-settings confirmation lifecycle checkpoint — 2026-12-25

- Candidate SHA: `b9e1ce0dce79c94b0d40141b8fa071de84246510` on `work/ai-transcript-process-recovery`; not merged or validated.
- The pending launch marker remains until the user chooses continue/cancel or dismisses the confirmation. Repeated Activity resumes do not show duplicate confirmation; a lost in-memory command after recreation is reported and never replayed.
- Added one pure policy regression case for confirmation eligibility and two Activity instrumentation cases: interrupted launch after recreation, and settings-only return without a false interruption notice.
- Focused pending coverage is now 15 JVM tests plus 2 Activity instrumentation tests. No build, tests, CI, or device run has been performed for this SHA.


## Static compile-risk correction — 2026-12-25

- Candidate advanced to `b9e1ce0dce79c94b0d40141b8fa071de84246510` on `work/ai-transcript-process-recovery`.
- Static review found that `pendingCommand` is nullable while `executeCapability` requires a non-null `LocalTaskCommand.InvokeCapability`. The post-settings confirmation branch now captures a checked non-null `commandToResume` before creating dialog callbacks.
- This is a source-level correction only. No build, unit test, instrumentation, CI, merge, or device validation has run for the new SHA.


## Exact-SHA validation and instrumentation fixture correction — 2026-12-25

- `b9e1ce0dce79c94b0d40141b8fa071de84246510`: Android CI #350 / run `51668395541` passed. This included lint, JVM unit tests, Debug build, AndroidTest compilation, APK and KernelSU module artifacts.
- The same SHA's API 35 instrumentation #35 / run `51668594041` executed 29 tests: 27 passed and 2 failed in `AndroidCapabilityAdapterInstrumentedTest`.
- Both failures had one test-fixture cause: tests hard-coded `JARVIS Android`, while the installed application label from the manifest is `JARVIS`. The launch test therefore resolved no matching app; the rejected-dispatch test never reached its injected dispatch exception. Product app-name resolution and manifest were not weakened or changed.
- Corrected the tests to obtain the installed app label from `activity.applicationInfo.loadLabel(packageManager)` and assert the resolved label. New candidate: `50856fa3115ce3c3236ed451ad29bf716444575e`.
- This test-only correction has not yet been built or rerun. No PR/merge or OnePlus 9 Pro device validation has occurred.
