# JARVIS-Android — authoritative development state

Updated: 2026-12-25

## Current code and validation boundary

- **Main:** documentation-only checkpoint `e1d784d52c7caf28a8236df6f755e5b2d89c9d98`; the new app-launch consent code is not merged.
- **Active product branch:** `work/ai-transcript-process-recovery`, candidate SHA `869754a2b418c14a7162620a433c2c531d94aa4b`.
- **Branch baseline:** `b7ced66d1f721c32a0b80ae1a0247caddcbce6be`.
- **Validation:** candidate has not been built; no tests or CI have run for this SHA. Do not describe it as build-verified. OnePlus 9 Pro / crDroid Android 17 validation is also pending.
- **Focused tests added:** eight `ChatTranscriptMessagesTest` cases (three existing plus five new) and three `AppForegroundVerificationPolicyTest` cases. Eleven tests are pending execution.
- **Latest successful CI evidence from earlier code is not evidence for this candidate.** Validation must match the exact candidate SHA.

## Current product milestone

Complete the first narrow real-world workflow: user asks JARVIS to open one specifically named installed app; JARVIS resolves the exact target, obtains explicit user review/authorization, dispatches only that app, then independently observes whether that exact package entered the foreground.

Current implementation pieces include the local planner, app-target resolver, authorization broker, Android launch adapter, task lifecycle persistence, and API 35+ package-filtered foreground observer. Their complete chat-to-observation integration and target-device behavior remain unproven.

## Usage Access consent contract

- Usage Access is optional, disabled by default, and never requested at startup.
- On the first supported app-launch workflow, JARVIS explains why foreground verification needs Usage Access, what narrow observation is performed, what is not retained/uploaded, and that opening the app remains possible without it.
- The user can cancel this launch, continue without verification, or opt in and visit Android settings. A cancel does not record a choice; explicit enable/continue choices prevent repeated prompts. The user can later change the setting.
- Granting system access does not automatically execute the pending app launch: JARVIS asks the user to confirm continuation after returning.
- The command awaiting settings return exists only in the live Activity. Separate persisted setup/launch markers let JARVIS detect that the command was lost on Activity/process recreation. It updates permission state, reports the interrupted request, and requires the user to issue the command again. It never persists or replays the command. The persisted consent field records an explicit choice, not merely that the dialog was displayed.
- If Android settings cannot be opened, pending state is cleared and the prompt choice remains available for retry.
- Without access, app launch remains available but is dispatch-only / NEEDS_ATTENTION. Never claim the app entered foreground without matching evidence.
- Foreground observation proves only that the target app entered foreground, not that an in-app task completed.

## Current isolated branch contents

- Request-ID-idempotent AI proposal transcript presentation while still rebuilding the review card on Activity recreation.
- Process-session-aware cleanup of stale AI transcript placeholders/review messages after OS process replacement; executable proposals are never persisted or replayed.
- First-use Usage Access explanation and explicit choice flow.
- Safe recovery when the user returns from system settings after Activity/process recreation; the old app-launch command is not replayed.
- Pure policy helpers and regression tests for consent eligibility, permission prerequisites, and interrupted-launch reporting.

## Immediate next actions

1. Finish static review of the complete branch diff and check for API/lifecycle edge cases.
2. At the next coherent validation boundary, run the eleven focused JVM tests and consolidated Android CI against the exact branch SHA.
3. If CI passes, run API 35 instrumentation for observer/permission behavior and separately validate on the OnePlus 9 Pro / crDroid Android 17 device.
4. Complete an integration-level chat → proposal → review → authorization → app launch → foreground evidence test. Component tests alone are not end-to-end evidence.
5. Merge only after exact-SHA validation and review; keep emulator and physical-device evidence separate.

## Safety and scope

- No expansion of Root, Accessibility automation, app data access, background sensing, permission scope, or autonomous authority.
- No generic multi-step agent framework before the first vertical slice is proven.
- Do not run builds merely for documentation changes. Do not claim success from dispatch-only evidence.
- Engineering-efficiency phase (10 substantive rounds) is complete; do not add process overhead without a demonstrated bottleneck.

Historical audit snapshots and earlier checkpoints are preserved in `docs/archive/`; they are historical records, not current implementation state.
