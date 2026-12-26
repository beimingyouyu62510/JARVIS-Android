## Read-only terminal task history — 2026-12-25

- Revisited the process-death terminal-feedback gap without adding persistent acknowledgement data. Existing snapshots already retain bounded task identity, capability ID, terminal state, revision and update time; TaskRuntime recovery results also distinguish preserved terminal outcomes from unresolved tasks.
- Chosen no-new-storage alternative: present the newest three retained terminal snapshots on Home as recent task history, separately from the existing NEEDS_ATTENTION recovery card. The history explicitly describes recorded terminal states, not undelivered notifications.
- Added TaskRecoveryPresentation.recentTerminalSnapshots: only SUCCEEDED, FAILED, CANCELLED and BLOCKED are eligible; order newest-first; limit is explicit and positive; output contains only task ID, capability labels, terminal state and update time.
- Home shows the bounded read-only projection and status labels (Verified / Failed / Cancelled / Blocked). It does not offer retry, replay, authorization, or task-state mutation.
- Added JVM tests for terminal-only filtering, newest-first ordering, bounded output and preserving the distinction between unresolved and terminal tasks.
- Privacy decision: no new persisted fields, acknowledgement store, preference, command, argument, grant, transcript text or execution metadata. This is a read-only projection of the existing bounded snapshot history.
- Trade-off: because no durable acknowledgement is stored, the same retained history may appear again after later cold starts. This is intentional history, not an exactly-once notification. If product requirements later demand one-time delivery, that requires a separate explicit data-retention decision.
- Validation must be attributed to the exact resulting branch HEAD; physical OnePlus 9 Pro validation remains separate.
- PR #1 remains open, Draft and unmerged.

## Process-death terminal feedback gap — 2026-12-25

- Follow-up review after the Activity-recreation mailbox fix found a separate, narrower gap: `TaskRecoveryPolicy` intentionally preserves terminal snapshots (`SUCCEEDED`, `FAILED`, `CANCELLED`, `BLOCKED`) unchanged after process death, but `MainActivity.addRecoveredTaskCard()` and `TaskRecoveryPresentation.pendingAttentionSnapshots()` surface only `NEEDS_ATTENTION` items.
- Therefore, if a terminal task snapshot is durably committed but the process dies before its final chat feedback is durably acknowledged/presented, the new process retains the authoritative terminal outcome but currently does not surface that outcome in the Home recovery UI. The old process-local completion mailbox cannot survive this boundary.
- This is a presentation/delivery gap, not evidence that task execution is replayed or that the durable task state is incorrect. Current policy correctly never replays work and never converts dispatch acceptance into success.
- Recommended minimal design: add a bounded, privacy-safe terminal-feedback acknowledgement keyed only by task ID and terminal snapshot revision. After a final result is actually appended/presented in chat, persist its acknowledgement. At startup, compare retained terminal snapshots with acknowledgements and surface only unacknowledged terminal outcomes in a compact, read-only recovery notice. Acknowledgement failure must cause at-least-once re-presentation, never loss of the authoritative snapshot. Do not persist chat text, commands, arguments, grants or retry state.
- Keep unresolved `NEEDS_ATTENTION` review semantics separate from terminal feedback delivery; do not overload user-review states to represent UI delivery.
- Add JVM tests for: terminal result committed but unacknowledged → shown after process restart; acknowledged terminal result → not shown again; ack write failure → remains eligible; different task revisions/IDs remain isolated; terminal outcomes remain unchanged and no execution callback is reachable.
- No production code changed in this review. This is the next bounded implementation slice; it should use a small dedicated delivery-ack store only if existing storage boundaries support it cleanly.
- **Disposition:** `UNRESOLVED` (confirmed by source review; implementation not started). Real-device process-kill behavior remains unverified.

## Android capability completion delivery — 2026-12-25 (validation pending)

- Static lifecycle review found a same-process Activity recreation gap: Android capability closure correctly persisted the terminal task state, but its final chat feedback was posted only to the Activity instance that initiated the operation. If that Activity was destroyed before the UI callback ran, the feedback was dropped; a recreated Activity did not receive it.
- Added a process-owned `AndroidCapabilityCompletionMailbox` in `TaskRuntime`, following the existing weak-listener completion-delivery pattern. The event carries only task ID, dispatch result and optional closure warning; it is process-local and is never used to replay execution.
- `MainActivity` subscribes while resumed, de-duplicates by task ID, presents the feedback, then acknowledges the event. A replaced Activity detaches; a new Activity receives any unacknowledged completion.
- Added JVM tests in `AndroidCapabilityCompletionMailboxTest` for Activity replacement, acknowledgement, duplicate delivery and independent task IDs.
- Candidate code commit: `cacdec004a90f974e54ccbc07711ea40da4d6068`.
- Android CI run `51762171740` and Instrumentation run `51762171732` were triggered for the exact candidate; both were still running/pending at documentation time. Do not mark the correction closed until both exact-SHA checks finish successfully.
- Intermediate implementation `37d986bff8c0b7a04efe74acbe3d44aad33f0ecd` failed compilation because its public Activity listener method exposed an internal event type. Corrected in `cacdec0` by making the listener callback task-ID-only and resolving the internal event through `TaskRuntime`. This is a caught compile-time issue, not a runtime defect.
- **Scope boundary:** this mailbox protects feedback across Activity replacement while the Android process remains alive. It does not persist UI events across process death and does not restore or replay commands. Durable task snapshots remain authoritative after process death; user-facing presentation of already-terminal tasks after process death remains a separate review item.
- **Disposition:** `CORRECTED_PENDING` until exact-SHA CI and emulator validation complete. Real OnePlus 9 Pro behavior remains unverified.

## Latest continuation checkpoint — AI transcript process-recovery correction (2026-12-25)

- **Exact product/test candidate:** `2d67b94aaf2a9b4152050333ec75c0f66bb6e2f3`.
- Static review found that process-restart reconciliation removed every assistant transcript entry matching the AI proposal-summary prefix whenever an unresolved request was present. This could erase older, already-reviewed proposal summaries from chat history.
- Correction: distinguish an unresolved in-flight request from an unresolved proposal review using a boolean-only saved Activity state marker. A plain in-flight request removes only its pending placeholder; a pending review removes only the latest matching proposal summary. Older completed summaries remain intact.
- Added JVM regressions:
  - `processRestartPreservesCompletedProposalHistoryWhileNewRequestIsInFlight`
  - `processRestartRemovesOnlyLatestPendingReviewAndPreservesOlderProposalSummaries`
- **Android CI #393** (run ID `51761318787`) passed for exact SHA `2d67b94a...`: shell/KernelSU checks, Android Lint, JVM unit tests, Debug build, APK and KernelSU module uploads all succeeded.
- **Android Instrumentation #77** (run ID `51761318796`) passed for the same exact SHA on API 35 AOSP ATD; instrumentation report upload succeeded.
- **Disposition:** `PREVENTION_CLOSED` for transcript reconciliation behavior covered by the JVM regressions and exact-SHA CI/emulator suite. This does not prove actual process-kill timing or OnePlus 9 Pro behavior.
- No executable AI proposal, command, app label or package identity was added to persisted state. No replay path, permission, Root/Accessibility authority or autonomous execution scope was added.
- **Latest branch head at this checkpoint:** `2d67b94aaf2a9b4152050333ec75c0f66bb6e2f3`.
- **PR #1:** remains open, Draft and unmerged. Passing checks do not authorize merge.
- Real-device validation remains deferred until the user is available. Continue with code-level review and stable JVM/emulator coverage; do not treat emulator results as device evidence.

# Authoritative current checkpoint — 2026-12-25

## Latest continuation checkpoint — 2026-12-25 (after prompt-interruption fix)

- **Latest product candidate:** `caaf31177710f93a6248e731a0fce565c3c646ca`.
- **Android CI #377** (run ID `51684603697`): success for exact candidate SHA. Shell validation, KernelSU module metadata/ZIP layout, Android Lint, JVM unit tests, Debug build, APK upload and KernelSU module upload all passed. Release preparation/publication skipped as expected for a PR.
- **Android Instrumentation #61** (run ID `51684603581`): success for the same exact SHA on API 35 AOSP ATD; instrumentation report upload passed.
- New interruption behavior: `SettingsStore.appForegroundVerificationPromptPending` persists only a boolean marker, synchronously committed before the first-use Usage Access prompt is shown. The marker is cleared on positive/negative/neutral/cancel exits. If Activity/process recreation interrupts the dialog, the next Activity reports the interrupted request, confirms the app was not launched and says the old request will not be replayed. This behavior is implemented and the candidate builds/tests pass, but a dedicated lifecycle regression test is still absent.
- **Privacy/execution boundary:** neither the pending command nor resolved app target is persisted; no automatic replay path was added. The marker is an interruption notice only.
- Prior workflow safeguards remain validated: CI #375 (run ID `51684289871`) and Instrumentation #59 (run ID `51684289921`) passed their lightweight change-detection jobs for workflow-only HEAD `98699627...`, and skipped expensive jobs as intended.
- **Physical-device boundary:** OnePlus 9 Pro / crDroid Android 17 validation remains pending.
- **Integrated-flow boundary:** complete chat UI → review → authorization → actual launch → independent foreground evidence → user feedback and lifecycle recovery has not been proven end-to-end on the physical device.
- **PR #1:** open, Draft and unmerged. No merge authorization is implied by green checks.

## Immediate next actions

1. Inspect the Activity recreation and process-death semantics around first-use consent and the separate system-settings handoff.
2. Preserve the invariant: never persist or replay executable app-launch commands or resolved app targets.
3. Validate the first app-launch vertical slice on OnePlus 9 Pro and record device evidence.
4. Keep subsequent builds consolidated; documentation-only updates should use the lightweight workflow path.


# Latest continuation checkpoint — 2026-12-25

- **Latest branch HEAD:** `98699627d3c144bb06808d707308f823610e0615` (workflow-only changes).
- **Validated product code candidate:** `e4aa93b1877f4267e6ae44278535eb67b29b4b90`.
- **Android CI #373** (run ID `51683213533`) passed for exact candidate `e4aa93b...`: shell validation, KernelSU metadata/ZIP layout, Android Lint, JVM unit tests, Debug build and APK/module artifact uploads all passed; release steps were skipped as expected for a PR.
- **Android Instrumentation #57** (run ID `51683213517`) passed for the same exact candidate on API 35 AOSP ATD; test-report upload passed. Instrumentation #55 (run ID `51683137165`) also passed for source-equivalent `e8f55b7...`; `e4aa93b` changed workflow filtering only.
- The first-use Usage Access cancellation path now provides explicit bilingual chat feedback that the operation was cancelled, the app was not launched and no Usage Access permission was changed.
- CI change detection was refined: PR actions other than `synchronize` and manual dispatches force full validation; subsequent synchronize events inspect the latest commit. Workflow-only changes are excluded from expensive-job relevance.
- Expensive-job concurrency now belongs to the `validate` and `instrumentation` jobs, not the workflow level, with `cancel-in-progress: false`. A documentation/workflow-only commit cannot occupy those groups or cancel a running/pending code validation.
- **Workflow behavior verified:** Android CI #375 (run ID `51684289871`) and Instrumentation #59 (run ID `51684289921`) passed for exact workflow-only HEAD `98699627...`; both lightweight change detectors passed and the expensive jobs were skipped.
- **Physical-device boundary:** OnePlus 9 Pro / crDroid Android 17 validation remains pending.
- **End-to-end boundary:** the full chat UI → AI review → authorization → real Intent → UsageEvents → final feedback/process-recovery path remains unproven as one integrated journey.
- **PR #1** remains open, Draft and unmerged. No merge is authorized or implied by green checks.

## Immediate next actions

1. Review the complete app-launch path and task lifecycle behavior on preflight rejection, cancellation, permission denial and inconclusive foreground observation.
2. Add only stable Activity-level regression coverage; avoid brittle UI tests.
3. Perform OnePlus 9 Pro device validation separately and record real evidence.
4. Continue the first app-launch vertical slice; no broad refactor or new process framework.


## Current code and validation

- **Validated product candidate:** `a459a61d1587cb1608e0c5775e454625265057a6`.
- **PR #1:** open, Draft, not merged. Validation success does not authorize merging; keep it in Draft.
- **Android CI #369** (run ID `51681531201`): **success** for the exact candidate SHA. The validation job passed shell checks, KernelSU module metadata/ZIP layout validation, Android Lint, JVM unit tests, Debug build and APK/module artifact uploads. Release-publication steps were skipped as expected for this PR event.
- **Android Instrumentation #53** (run ID `51681531202`): **success** for the exact same candidate SHA. The API 35 AOSP ATD emulator instrumentation step and test-report upload both completed successfully.
- These are separate, independently completed workflow results; neither is inferred from the other.
- **Device boundary:** no OnePlus 9 Pro / crDroid Android 17 runtime result is claimed. Emulator success does not replace physical-device validation.
- **End-to-end boundary:** the app-launch path is not yet proven as a complete user-visible flow from chat UI through AI review, authorization, real Intent dispatch, UsageEvents evidence, final UI feedback and process recovery. The JVM pipeline tests and API 35 adapter instrumentation cover bounded portions, not the entire real-device journey.

## Product priority

The next product milestone remains one narrow workflow: the user asks JARVIS to open one specifically named installed app.

Acceptance boundary:
- Resolve only an unambiguous installed app target.
- AI-originated proposals require explicit review before execution.
- A direct user command must remain bounded to the explicitly named app; no guessed target.
- Report foreground entry only after independent, package-filtered evidence for the current launch attempt.
- If Usage Access is unavailable/declined, resolution is ambiguous, or observation is inconclusive, report the limitation honestly and hand off. Do not claim that foreground entry proves an in-app task completed.
- No Root or Accessibility automation is needed for this first slice; no automatic replay after process death.

## Architecture audit — in progress

Confirmed strengths:
- Local and AI planning converge on the shared `LocalTaskCommand.InvokeCapability` / `executeCapability` path after AI review.
- Capability definitions and argument validation are code-owned; model proposals cannot supply route, risk, permission or task identity.
- Authorization is bound to task, step, capability and arguments, and grants are consumed once with canonical route revalidation.
- Task lifecycle persistence and verification are separate from Android platform adapters; evidence is bound to the authorized invocation.
- `TaskRuntime` is a reasonable process-scope composition root and should not be split merely to reduce file size.

Confirmed maintainability concern:
- `MainActivity.kt` is approximately 1,750 lines and mixes view construction/presentation with AI review, task-flow coordination, Usage Access setup, execution callbacks and recovery presentation. This is a cohesion risk, not proof of a current runtime defect. Prefer extracting one cohesive use-case coordinator around the app-launch vertical slice rather than a broad rewrite.

Confirmed flow-ordering discrepancy — corrected and validated on the current candidate:
- `MainActivity.executeCapability()` now performs non-dispatching exact installed-app resolution before the first-use Usage Access prompt. Unknown, ambiguous, missing-launch-intent and resolver-failure results stop without requesting Usage Access.
- The resolved `(label, packageName)` identity is held only alongside the in-memory command during consent/settings handoff; it is never persisted. Immediately before dispatch, the adapter resolves again and refuses to launch if the package identity changed.
- Both “continue without verification” and “return from settings and continue” paths carry the original target identity into the final dispatch check. Consent exit paths clear the in-memory target.
- A final adjacent-path review found that the “enable and open settings” choice could encounter Usage Access already granted and dispatch immediately without passing the original preflight target. The branch now forwards `expectedAppTarget = resolvedTarget`, preserving the same package-identity continuity in this already-authorized-permission case.
- API 35 instrumentation coverage verifies preflight does not dispatch and a mismatched package identity is rejected without dispatch. Exact-SHA Android CI #369 and Instrumentation #53 both passed for candidate `a459a61d1587cb1608e0c5775e454625265057a6`.

Open audit questions:
- Clarify capability-risk semantics for low-impact navigation such as `app.launch`. `ExecutionPolicy` treats `READ_ONLY` as immediately executable once capability/permission are available and confidence is at least 85; `app.launch` still dispatches an external Android Intent, although it does not perform an in-app transaction. The current behavior may be appropriate for an explicitly requested, uniquely resolved app launch, but the `READ_ONLY` label is semantically imprecise. Candidate future taxonomy: distinguish `LOW_IMPACT_NAVIGATION` from genuinely read-only observation while preserving exact target resolution, explicit AI-plan review, authorization, and no in-app completion claims. This is a design review item, not a policy change; do not implement until the confirmation contract is agreed.
- Complete call/dependency review across task lifecycle, persistence/recovery, verification and Android adapters before proposing any wider refactor.
- Determine whether route revalidation at multiple boundaries is intentional defense-in-depth or unnecessary duplicated orchestration; preserve the security checks unless evidence supports a safe simplification.

## Engineering process and safety

- The 10-round engineering-efficiency foundation is complete. Do not add process machinery without a concrete delivery bottleneck.
- Keep the current modular-monolith approach. No new Gradle modules, global event bus, microservices, dashboard or generic multi-step planner for this milestone.
- Apply failure learning through the existing regression tests, CI and batch log. Do not create a separate incident-management system.
- Never weaken product assertions or safety boundaries to make tests pass.
- Exact-SHA CI and instrumentation results must be attributed to their actual head SHA and event. CI success, emulator success and device validation are distinct evidence.
- No expansion of Root, Accessibility, permissions, data collection, background sensing, signing or autonomous action authority without the required explicit approval.

## Immediate next actions

1. Trace the complete chat UI → AI review → authorization → exact target resolution → Usage Access choice → launch → foreground evidence → final chat result path, including task lifecycle state on preflight failures.
2. Add Activity-level regression coverage for suppressing the first-use Usage Access prompt on unknown/ambiguous targets only if it can be tested robustly without brittle UI coupling.
3. Validate the actual flow separately on OnePlus 9 Pro / crDroid Android 17; capture device evidence rather than inferring it from emulator runs.
4. Keep PR #1 Draft and unmerged. Do not make another build solely for documentation changes.
5. Continue the first app-launch vertical slice and validate on the OnePlus 9 Pro; do not broaden scope until the integrated journey is evidenced.

Do not restart the completed engineering-efficiency phase. Product delivery remains the priority.


## First-use Usage Access prompt interruption — regression closed on emulator (2026-12-25)

- Dedicated ActivityScenario test: `TaskRuntimeLifecycleInstrumentedTest.recreatedActivityReportsPendingFirstUsePromptAsInterruptedWithoutReplayingIt`.
- Exact code candidate: `8887b154d5e5a549f118a03d58298d73f791aff8`.
- Android CI #380 (run ID `51685521434`) passed for that exact SHA: shell/KernelSU checks, Android Lint, JVM tests, Debug build, APK and KernelSU module uploads.
- Android Instrumentation #64 (run ID `51685521401`) passed for the same exact SHA on API 35 AOSP ATD. The uploaded report artifact `android-instrumentation-results-51685521401` explicitly records the named ActivityScenario test as **PASSED**; the run executed 31 instrumentation tests.
- Disposition: `PREVENTION_CLOSED` for the Activity-recreation regression on the API 35 emulator. This is not evidence of actual process-kill recovery or OnePlus 9 Pro behavior; physical-device lifecycle validation and the full chat-to-launch-to-verification journey remain pending.
- PR #1 remains open, Draft and unmerged. Documentation updates do not authorize merge.


## Lifecycle regression test isolation follow-up — 2026-12-25

- Follow-up test-only commit: `3c3f7ea03857eee1b05969faecc1c49aab44cd02`. The prompt-interruption ActivityScenario test now clears the persisted marker before launching MainActivity, preventing stale preference state from a prior interrupted test from contaminating setup.
- Android CI #382 (run ID `51686434565`) passed for the exact SHA.
- Android Instrumentation #66 (run ID `51686434548`) passed for the exact SHA on API 35 AOSP ATD; report artifact `android-instrumentation-results-51686434548` explicitly marks the regression test **passed**. Instrumentation suite: 31 tests, zero failures/errors/skips.
- Regression status remains `PREVENTION_CLOSED` for Activity recreation on the emulator. This follow-up improves test isolation; it does not add evidence for process-kill behavior or OnePlus 9 Pro.


## Usage Access settings-handoff durability — 2026-12-25

- Review found that `appForegroundVerificationSetupPending` and `appForegroundVerificationLaunchPending` were written with asynchronous SharedPreferences `apply()` immediately before launching Android Usage Access settings. A process stop in that interval could lose the recovery markers even though the command was intentionally not persisted.
- Both boolean-only handoff markers now use synchronous `commit()`, matching the existing first-use prompt interruption marker. This guarantees the handoff decision is persisted before leaving the app; it does not persist a command, app label or package identity.
- Exact code candidate: `b104f354f0d927eaf873aa9a35591cdb25773d64`.
- Android CI #384 (run ID `51687017102`) passed for the exact SHA.
- Android Instrumentation #68 (run ID `51687017051`) passed for the same SHA on API 35 AOSP ATD. The uploaded report records 31 tests, zero failures/errors/skips, including the first-use prompt interruption, settings-handoff interruption and settings-only return regression tests.
- This closes the asynchronous-marker durability gap at the code level. Real process-kill and OnePlus 9 Pro validation remain pending; no test here simulates abrupt process termination at the exact disk-write boundary.


## Process-restart-after-dispatch persistence regression — 2026-12-25

- Added JVM repository-level regression test `TaskLifecyclePersistenceTest.processRestartAfterDispatchMarksVerifyingTaskNeedsAttentionWithoutReplay`. It records an `app.launch` task as `VERIFYING / DISPATCHED`, creates a fresh repository over the same durable-store test double, and verifies recovery to `NEEDS_ATTENTION` while preserving the dispatch timestamp, incrementing revision exactly once, and never returning to `RUNNING` or `VERIFYING`. Re-initialization is idempotent.
- Test initially failed compilation because `assertTrue` was used without its JUnit import. Corrected with a test-only import; no assertion or production behavior was weakened.
- Corrected exact candidate: `cd9450a54ef34583bbba687e6e12f77988db5f85`.
- Android CI #389 (run ID `51759736825`) passed for this exact SHA, including Android Lint, all JVM unit tests, Debug build, APK and KernelSU module artifact uploads.
- Android Instrumentation #73 (run ID `51759736850`) passed for the same SHA on API 35 AOSP ATD. Artifact `android-instrumentation-results-51759736850` records 31 instrumentation tests, zero failures/errors/skips. The new regression itself is a JVM test and is covered by the CI unit-test step, not by the instrumentation report.
- **Disposition:** `PREVENTION_CLOSED` for the durable-store restart classification contract under the repository test double and the exact-SHA CI/emulator suites. This does not simulate an actual Android process kill or prove OnePlus 9 Pro behavior.
- Process improvement: after adding a test, validate the test in its owning source set as well as the full CI pipeline; instrumentation success alone cannot establish JVM test compilation. The missing JUnit import was a test-source compile issue, not a product-code defect.
- PR #1 remains open, Draft and unmerged.


## App-launch vertical-slice source review — 2026-12-25

- Traced the current MainActivity path from local chat planning and AI proposal review through capability routing, exact app preflight, first-use Usage Access consent, one-shot authorization, Intent dispatch, foreground observation and task closure.
- Ordering confirmed: app target resolution is non-dispatching and occurs before first-use Usage Access consent and before task authorization. Unknown, ambiguous, missing-launch-intent and resolution-failure cases stop without requesting Usage Access or dispatching an Intent. A resolved package identity is retained only in Activity memory across consent/settings handoff and revalidated immediately before dispatch.
- Task lifecycle: authorization persists the RUNNING boundary before the platform call. When foreground verification is enabled and available, VERIFYING / DISPATCHED is durably recorded before UsageEvents observation. Otherwise, dispatch completion is recorded and classified as NEEDS_ATTENTION unless independent foreground evidence exists. Adapter failures and invalid targets close as FAILED; durable closure failures produce an explicit warning and prohibit blind retry.
- User feedback distinguishes launch requested from target observed in foreground and explicitly states that foreground evidence does not prove an in-app operation completed.
- No source change was justified by this review. The remaining gap is integrated UI/device evidence, not a confirmed defect. Avoid adding brittle Activity tests solely to mirror private orchestration; add coverage only when a stable seam protects a meaningful boundary.
- Next proof step: OnePlus 9 Pro LE2120 / crDroid Android 17 validation of exact app resolution, consent choices, foreground verification, process interruption and honest final feedback. Emulator results do not substitute for this.
- Docs-only branch head 8cffbdc67a0efb2e5787cd20317c65e3aaa0d861: Android CI #390 (run ID 51760326164) passed its change-detection job and correctly skipped the expensive validation job; Instrumentation #74 (run ID 51760326143) passed change detection and correctly skipped emulator execution. Full code validation remains attributed to exact code SHA cd9450a54ef34583bbba687e6e12f77988db5f85 (CI #389 / Instrumentation #73).

## Terminal history test fixture correction — 2026-12-25

- Exact candidate `995b21da8bd02cd11bf9438ca59bd6f80dead397` failed Android CI unit tests: 274 tests completed, one failure in `TaskRecoveryPresentationTest.recentTerminalHistoryShowsOnlyTrueTerminalStatesNewestFirstAndIsBounded` at line 104. API 35 instrumentation on the same candidate passed; it did not cover this JVM-only failure.
- Root cause: the test helper created snapshots with `createdAtMillis=100` and dispatch evidence at `150`, then copied one successful snapshot to `updatedAtMillis=100`. This violated the snapshot constructor invariant that dispatch time must fall within the task lifetime. The production invariant is correct; the fixture was invalid.
- Minimal correction: test-only fixture now uses creation time `0` and dispatch time `50`, keeping every overridden update time (100, 200, 300, 400, 500) valid. No production behavior or lifecycle invariant was weakened.
- Prevention: when test cases vary snapshot timestamps, validate the full timeline (creation <= dispatch <= update) after every `copy`; do not treat Kotlin data-class `copy` as bypassing constructor invariants.
- Status: `CORRECTED_PENDING`. New exact-SHA CI and instrumentation results are required before closure. The earlier instrumentation pass does not clear the JVM failure.
- PR #1 remains open, Draft and unmerged.


## Terminal history fixture correction — exact-SHA validation closure — 2026-12-25

- The earlier Android CI #402 failure (run `51764009728`) belonged to the pre-correction candidate `995b21da8bd02cd11bf9438ca59bd6f80dead397`; its JVM test failed in `TaskRecoveryPresentationTest.recentTerminalHistoryShowsOnlyTrueTerminalStatesNewestFirstAndIsBounded`. Instrumentation #86 passing on that older SHA did not clear the unit-test failure.
- Test-only correction commit: `8d58abe7ebc21db1528194ab2e9236c0cb28a326`. The fixture now uses `createdAtMillis=0`, dispatch evidence at `50`, and later update times, satisfying `createdAt <= dispatchAt <= updatedAt` for every snapshot copy.
- **Android CI #403** (run `51764569701`) passed for exact code SHA `8d58abe7ebc21db1528194ab2e9236c0cb28a326`: change detection and full validation both succeeded, including shell/KernelSU checks, Android Lint, all JVM unit tests, Debug build and artifact uploads.
- **Android Instrumentation #87** (run `51764569684`) passed for the same exact code SHA on API 35 AOSP ATD; both change detection and instrumentation job succeeded.
- Documentation-only branch HEAD `50fb0d8f19ee7fca872b8b4d79079de9087cd4a4` was subsequently checked: Android CI #404 (run `51764603243`) and Instrumentation #88 (run `51764603222`) both passed lightweight change detection and correctly skipped expensive build/emulator jobs.
- **Disposition: `PREVENTION_CLOSED`** for the test-fixture timestamp invariant. No production lifecycle invariant or assertion was weakened. The full exact-SHA code validation is the `8d58abe` pair; docs-only HEAD checks are not represented as a replacement full build.
- Remaining independent validation: integrated OnePlus 9 Pro / crDroid Android 17 device journey and abrupt physical process-kill behavior. PR #1 remains open, Draft and unmerged.

## Task-history retention capacity review — 2026-12-25

- Reviewed `TaskSnapshotRepository`, `TaskSnapshotStorage`, `TaskRuntime`, `TaskOrchestrator` and `RecoveryReviewStorage` after adding the read-only recent terminal history projection.
- Confirmed the primary task snapshot store is bounded at 100 entries; the in-memory `TaskOrchestrator` default is also 100. Active/non-terminal snapshots are not evicted. Oldest `PROPOSED` or eligible terminal snapshots may be evicted.
- Found a potential long-run capacity stall: `TaskRuntime` supplies every persisted recovery-review record ID as `protectedSnapshotTaskIds`. Those IDs remain protected even after their task leaves `NEEDS_ATTENTION` and becomes terminal. The secondary review store is also bounded at 100 and intentionally refuses to evict existing review records. If enough tasks accumulate review records, all retained snapshots can become non-evictable; a later task creation can fail with `Task snapshot capacity reached; active tasks cannot be evicted`. A full review store can also reject new review writes.
- This is a retention-policy / availability concern, not evidence of data corruption or unsafe execution. Fail-closed behavior preserves review metadata and avoids silently deleting user review history.
- No code or stored data was changed in this review. Do not silently prune review records or weaken snapshot protection: that changes user-visible retention semantics. Next design step should define whether completed/terminal tasks may release their review metadata, and whether a small bounded recent history can be pruned in tandem with snapshots. Preserve all `NEEDS_ATTENTION` tasks and their review state; never evict active work.
- Suggested regression coverage once retention policy is approved: fill the snapshot store with terminal tasks carrying review records, add a new task, verify the chosen pruning rule; ensure unresolved tasks remain protected; verify primary/review stores stay referentially consistent after write failures and process restart.
- Status: `UNRESOLVED` — confirmed by source inspection, no implementation change made pending explicit retention semantics. Existing task history remains capped at 100.

## Retention audit refinement — review-state semantics and reachable capacity pressure — 2026-12-25

- Follow-up source inspection covered `TaskStateMachine`, `TaskRuntime.recordRecoveryReview`, `MainActivity.showRecoveredTaskDetail`, `RecoveryReviewRepositoryTest`, and `TaskSnapshotRepositoryTest`.
- User feedback is explicitly an annotation: `USER_REPORTED_COMPLETED` / `USER_REPORTED_NOT_COMPLETED` never changes the authoritative task snapshot, never proves platform completion, and never authorizes retry. The UI says this directly. This is the correct safety boundary and must be preserved.
- `recordRecoveryReview` accepts feedback only while the authoritative snapshot is `NEEDS_ATTENTION`. The state machine permits a later transition from `NEEDS_ATTENTION` to `FAILED` or `CANCELLED`, so review records can legitimately outlive the unresolved state and continue protecting a now-terminal snapshot. Existing tests explicitly permit a persisted review record to reference a terminal task and verify that it remains retained.
- Therefore the previously recorded capacity concern is real but should be described precisely: a finite set of reviewed tasks (including tasks later moved to terminal states) can remain protected indefinitely; once all 100 snapshot slots are active or protected, new task creation fails closed. Separately, after 100 distinct review records, further feedback writes fail closed. This preserves history but can reduce availability after prolonged use.
- Existing coverage verifies the individual policies (snapshot eviction protects referenced IDs; review history is bounded and never evicted; store failures do not publish memory state), but lacks an end-to-end saturation test exercising both repositories and the `TaskRuntime` callback together. This is the next useful regression test once a retention policy is chosen.
- No code or data was changed. Do not automatically delete or rewrite user feedback. Keep the authoritative execution state separate from user-reported status. Status remains `UNRESOLVED` as a product-retention decision, not a current data-integrity failure.


## Cross-repository retention capacity regression — 2026-12-25

- Added `TaskRetentionCoordinationTest.fullReviewAndSnapshotCapacityFailClosedWithoutPartialTaskCreationOrHistoryLoss` as a JVM regression exercising the interaction between `TaskSnapshotRepository`, `RecoveryReviewRepository`, and `TaskLifecycleCoordinator`.
- The test fills a one-record review store, verifies a rejected second review write leaves both repositories unchanged, then fills a two-snapshot store with one review-protected terminal task and one active `NEEDS_ATTENTION` task. A third task creation must fail closed before partial in-memory publication.
- Reopening both repositories over the same stores preserves both authoritative task states and the existing review reference. No eviction, pruning, review rewrite, or new persistent field was introduced.
- Exact code candidate: `8109f33fcb413cbb8e1ebc6b0fdbf77924306f02`.
- Android CI #411 (run `51766519853`) passed for the exact SHA, including the owning JVM unit-test step, Android Lint, Debug build, shell/KernelSU validation, and APK/KernelSU artifact uploads.
- Android Instrumentation #95 (run `51766519794`) passed for the same SHA on API 35 AOSP ATD; instrumentation report upload succeeded. This is complementary emulator validation; the new test itself is a JVM unit test covered by Android CI.
- **Disposition:** `PREVENTION_CLOSED` for cross-repository fail-closed capacity coordination and preservation of existing review/snapshot data under the tested saturation scenario. The broader product retention policy remains `UNRESOLVED`: reviewed terminal snapshots may remain protected indefinitely, and full stores can reduce long-run availability.
- No production behavior or user data changed. Preserve the existing policy until retention semantics are explicitly decided; do not silently prune review history or weaken protection for active / `NEEDS_ATTENTION` tasks.
- OnePlus 9 Pro / crDroid Android 17 and physical process-kill timing remain separate, unverified device checks. PR #1 remains open, Draft, and unmerged.


## Recovery / feedback architecture review — 2026-12-25

- Reviewed the live source at branch HEAD `06f28849f01b055d86912c03e866397319209528`: `TaskRuntime`, `TaskLifecycleCoordinator`, `TaskSnapshotRepository`, `TaskRecoveryPolicy`, `TaskRecoveryPresentation`, `RecoveryReviewStorage`, `AndroidCapabilityCompletionMailbox`, and the corresponding `MainActivity` lifecycle integration.
- **No architectural rewrite is justified.** The responsibilities are distinct and the data boundaries are coherent:
  - `TaskSnapshotRepository` is the authoritative, bounded execution-history source; lifecycle transitions are validated and persisted before in-memory publication.
  - `TaskRecoveryPolicy` only classifies interrupted work; it never resumes or replays it.
  - `RecoveryReviewRepository` stores bounded user annotations separately; user-reported completion never changes authoritative task state or authorizes execution.
  - `AndroidCapabilityCompletionMailbox` is process-local UI delivery only; it carries a completed result, not an executable command. Acknowledgement removes the pending event after presentation.
  - `TaskRecoveryPresentation` and Home history are read-only projections of retained snapshots.
- `TaskRuntime` is a reasonable process-scope composition root. Its initialization order is intentional: the review repository is initialized against known snapshot IDs before review IDs can influence snapshot eviction. A failed review-store initialization returns a null protection set, which conservatively prevents terminal eviction. Do not split it merely to reduce file size.
- `MainActivity` remains a large lifecycle/UI integration point, but this audit found no reason for a broad extraction. Extract only a cohesive app-launch interaction when the next feature or a stable test seam benefits from it.
- The diagnostic and Android-capability completion mailboxes share a delivery pattern but have different payload and consumer contracts. Do not introduce a generic event bus or unify them pre-emptively.
- Minor maintainability observation: Activity-local handled-completion ID sets are retained for the Activity lifetime. This is not a correctness blocker; revisit only if long-lived sessions or measured growth justify a bounded/in-flight deduplication change. No speculative patch was made.
- **Decision:** stop adding lifecycle/persistence scaffolding for now. Preserve current fail-closed behavior, no-replay guarantees, data minimization and unresolved retention policy. Resume product progress on the first real app-launch workflow; complete OnePlus 9 Pro / crDroid Android 17 integrated validation when the device is available.
- The read-only recent-terminal-history projection remains the chosen alternative to a new persistent acknowledgement store. Any earlier historical suggestion to add such a store is superseded by this decision; no new persisted fields or retention changes are authorized.
- No source code, runtime behavior, permission, persistent schema, or user data changed in this audit. Documentation-only update; PR #1 remains open, Draft and unmerged.


## Local-first chat planning — 2026-12-25

- Code candidate: `a74ca5b3ec4b7e5be1daf3a72320d8a554babced`.
- Changed chat routing so deterministic local commands already recognized by `LocalTaskPlanner` / `LocalTaskDispatcher` are handled on-device before checking whether a remote AI credential is configured. Only locally unsupported requests enter the remote planning path.
- Preserved the process-scoped AI single-flight and pending-review gate before the local fast path. A local command cannot bypass an unresolved AI request or an unreviewed proposal. The exact local plan/command is reused rather than recomputed.
- Existing capability validation, explicit AI proposal review, app-target preflight, authorization, Usage Access consent, package identity revalidation and foreground verification are unchanged.
- Expected benefits: fewer unnecessary API calls, lower latency/cost for known commands, and less task text sent off-device. No new permission, persisted field, telemetry, or provider context was added.
- Existing JVM coverage for deterministic local planning/dispatch and AI single-flight/pending-review behavior remains applicable. The new MainActivity routing composition has no dedicated UI-level test yet; treat that integration seam as pending until CI and device validation.
- Android CI #417 (run `51769611818`) and Android Instrumentation #101 (run `51769611850`) were triggered for this exact SHA. At documentation time both runs were pending after their `changes` jobs succeeded; no build/test success is claimed yet.
- **Disposition:** `CORRECTED_PENDING` — code change committed, exact-SHA validation pending. If validation fails, diagnose and correct without weakening existing tests.
- No app-launch security boundary or execution authority was relaxed. PR #1 remains Draft, open and unmerged.


## App display-name punctuation and apostrophe matching — 2026-12-25

- Exact code candidate: `ffd04129cf259cf47f78bd7e803f763776bfe530`.
- Corrected app-target extraction to use the original user input rather than globally normalized command text. Only command-edge punctuation is trimmed; internal punctuation and repeated spaces are preserved for exact Android launcher-label matching.
- Added JVM regressions for hyphens, commas, periods, parentheses, repeated internal spaces, and natural-language polite prefixes. Added apostrophe cases: `O'Reilly` and `Foo'Bar` are accepted as ordinary app-name characters, while a genuinely quoted target remains rejected as unsafe context.
- A prior explanation incorrectly suggested hyphens were normalized away. Source inspection corrected that claim: hyphens already survived; the actual mismatch involved punctuation such as commas/periods and internal spacing.
- Engineering failures caught before closure:
  - Initial apostrophe implementation `aa3c815753f11791e4e7e5fcec527d1c50bdf0af` used malformed Kotlin character escaping; Android CI #422 and Instrumentation #106 failed. The implementation was corrected to compare the apostrophe character code (39), without weakening tests.
  - Intermediate syntax correction `85a9e1bb61454fddb26025d9ef9aa71fe7ab5b3b` was constructed from an outdated Git tree and unintentionally omitted the new regression test. Diff review caught this before accepting its validation; the test was restored in `ffd04129`. Prevention: when creating Git trees/commits manually, always use the exact latest parent tree and inspect the full resulting diff, not only the intended file patch.
- Android CI #424 (run `51776642124`) passed for exact SHA `ffd04129cf259cf47f78bd7e803f763776bfe530`: shell/KernelSU validation, Android Lint, JVM unit tests, Debug build, APK and KernelSU module artifact uploads all succeeded.
- Android Instrumentation #108 (run `51776642176`) passed for the same exact SHA on API 35 AOSP ATD; instrumentation test execution and report upload succeeded. The new app-name planner regressions are JVM tests covered by Android CI; do not misattribute them to the instrumentation report.
- **Disposition:** `PREVENTION_CLOSED` for the app-label punctuation/apostrophe planner behavior covered by the exact-SHA JVM and emulator suites. OnePlus 9 Pro / crDroid Android 17 validation remains pending.
- No permissions, persistence fields, Root/Accessibility authority, execution routing, or automatic replay behavior changed. PR #1 remains open, Draft and unmerged.
- Follow-up review identified a separate deterministic test gap: duplicate installed-app labels are safely rejected as ambiguous in `AndroidCapabilityAdapter`, but the branch lacks stable synthetic coverage of zero/one/multiple candidate resolution. Next bounded improvement: extract only the pure candidate-selection rule for JVM tests; do not add an app picker or relax exact-match safety without a demonstrated product need.


## Deterministic installed-app ambiguity resolution — 2026-12-25

- Exact code candidate: `6c8c06971f7e87feed24340a2622f8547b27b9b9`.
- Extracted the installed-app candidate-selection rule into pure `InstalledAppTargetResolver`; Android package discovery and launch-intent lookup remain in the platform adapter.
- Resolution is exact-label, case-insensitive and package-deduplicated: zero matches → NotFound; one candidate with a launch intent → Resolved; one candidate without a launch intent → MissingLaunchIntent; multiple distinct packages sharing the same label → Ambiguous. Ambiguous candidates are rejected before launch-intent checks.
- Added six JVM tests covering no match, unique case-insensitive match, duplicate launcher activities for one package, same label across different packages, missing launch intent, and unrelated near-match candidates.
- Android CI #426 (run `51777734273`) passed for the exact SHA, including Android Lint, JVM unit tests, Debug build, Shell/KernelSU validation and APK/KernelSU artifact uploads.
- Android Instrumentation #110 (run `51777734113`) passed for the same SHA on API 35 AOSP ATD; test execution and report upload succeeded. The six resolver tests are JVM tests covered by Android CI, not tests in the instrumentation report.
- **Disposition: `PREVENTION_CLOSED`** for deterministic exact-label candidate resolution and ambiguity rejection under the tested cases. Real OnePlus 9 Pro / crDroid Android 17 behavior remains unverified.
- No app picker, fuzzy matching, new permission, persisted data, Root/Accessibility authority, or automatic replay was introduced. Existing fail-closed behavior remains intact.
- PR #1 remains open, Draft and unmerged; green checks do not authorize merge.


## App-launch preflight ordering — 2026-12-25

- Exact code candidate: `1bc10086837113021c70251be0a54924471cde39`.
- Extracted the narrow `AppLaunchPreflightCoordinator` production seam so exact installed-app resolution and staged package-identity validation happen before the optional first-use Usage Access prompt decision or authorization/task-creation entry point.
- Rejected outcomes (not found, ambiguous, missing launch intent, resolver failure, or changed expected package identity) return through the rejection callback without checking the first-use prompt policy, showing a prompt, or entering authorized execution.
- A unique target may either show the first-use prompt or proceed to authorization. When a staged target is supplied after consent/settings handoff, the coordinator passes the re-resolved target with the verified package identity forward, preserving identity continuity.
- Added five JVM tests in `AppLaunchPreflightCoordinatorTest`: ambiguous target blocks prompt and authorization; missing target blocks both; unique target can prompt; unique target without prompt enters authorization with the resolved identity; changed expected package blocks prompt and authorization.
- Android CI #430 (run `51779318896`) passed for the exact SHA, including JVM unit tests, Android Lint, Debug build, Shell/KernelSU checks and artifact uploads.
- Android Instrumentation #114 (run `51779318908`) passed for the same SHA on API 35 AOSP ATD. The five coordinator tests are JVM tests covered by Android CI, not instrumentation-report tests.
- **Disposition: `PREVENTION_CLOSED`** for preflight ordering and rejection-before-authorization behavior under the tested JVM/emulator conditions. This does not replace OnePlus 9 Pro / crDroid Android 17 validation or prove the complete chat-to-real-launch journey end-to-end.
- No permission policy, task persistence semantics, user-facing interaction, Root/Accessibility authority, or replay behavior changed. PR #1 remains open, Draft and unmerged.


## Chat-to-app-launch unknown-target rejection — validated (2026-12-25)

- Exact code candidate: `3d3dc70853061d914ba79e90a6f5a3f8d2635e9b`.
- Added instrumentation test `chatComposerRoutesUnknownAppLaunchLocallyAndReportsExactNotFoundWithoutPrompt`. It launches MainActivity, submits an unknown app name through the real chat composer, verifies the rendered exact not-found feedback, and verifies that neither first-use Usage Access prompt nor settings-handoff marker was set.
- The test exercises chat UI → local-first routing/planning → local capability dispatch → exact installed-app resolution → user-visible rejection. It does not launch an app and does not prove the successful app-launch journey.
- Android CI #436 (run `51783055789`) passed for the exact code SHA, including JVM unit tests, Android Lint, Debug build, Shell/KernelSU checks and artifact uploads.
- Android Instrumentation #121 (run `51783055790`) passed on API 35 AOSP ATD. The emulator executed 32 instrumentation tests and Gradle reported `BUILD SUCCESSFUL`; the instrumentation result artifact was uploaded (artifact ID `17847409503`). This chat-composer regression is an instrumentation test, not a JVM test.
- Two earlier test attempts exposed incorrect test expectations, not product defects: first the expected feedback text did not match the actual product wording; then the test expected uppercase app text although the planner normalizes the target to lowercase. The final test expectation now matches the actual user-visible normalized output. No production behavior was weakened to make the test pass.
- **Disposition: `PREVENTION_CLOSED`** for the tested unknown-target rejection route: no extra permission prompt and no launch. Successful unique-target flow, real app launch, full chat-to-foreground verification, process-death boundaries, and OnePlus 9 Pro / crDroid Android 17 remain unverified.
- No permission policy, persistent data, Root/Accessibility authority, execution authority, or replay behavior changed. PR #1 remains open, Draft and unmerged.


## Multi-AI collaboration protocol

- Added `docs/process/AI_COLLABORATION_PROTOCOL.md` as the single operating agreement for ChatGPT coordination and Grok's independent engineering contributions.
- ChatGPT owns project-wide coordination, task boundaries, integration, validation and state synchronization. Grok begins with a read-only repository onboarding/audit; no code changes in the first assignment.
- User retains approval authority for consequential product, security, permission, privacy, persistence, retention and autonomy decisions. Existing no-replay and least-privilege boundaries remain unchanged.
- Grok's initial copy-ready prompt is provided in the current ChatGPT conversation. The repository protocol defines its role, scope, evidence standards and handoff format.
- This is a documentation/process change only; it does not alter application code, permissions, data handling or execution behavior.


## Chat UI first-use app-launch privacy prompt — validated (2026-12-25)

- Exact code candidate: `756bc88fe6c27f53984e784705a68adbc12350a8`.
- Added instrumentation test `chatComposerShowsFirstUsePrivacyPromptForAnExactInstalledAppWithoutAuthorizingOrLaunching`. It submits the current app's exact installed launcher label through the real chat composer, verifies the first-use privacy dialog title and Usage Access explanation in the active accessibility tree, and confirms the prompt-pending marker is set while the settings-handoff marker remains clear. The test does not press any consent button.
- Android CI #438 (run `51783876502`) passed exact SHA, including JVM unit tests, Android Lint, Debug build, Shell/KernelSU checks and artifact uploads.
- Android Instrumentation #122 (run `51783876522`) passed exact SHA on API 35 AOSP ATD. The emulator completed 33 instrumentation tests; Gradle reported `BUILD SUCCESSFUL`; result artifact ID `17847729253` was uploaded.
- Combined with the unknown-target rejection test, this adds UI-level coverage for both the fail-closed unknown-name route and the unique exact-name first-use explanation route. It does not validate the user's subsequent choice, authorization grant, actual launch, foreground observation, or full end-to-end success.
- Disposition: `PREVENTION_CLOSED` for the tested prompt-entry behavior only. Successful authorized app launch and OnePlus 9 Pro / crDroid Android 17 validation remain pending.
- The collaboration protocol was added in `docs/process/AI_COLLABORATION_PROTOCOL.md`; Grok's initial task is read-only onboarding and independent audit. Documentation/process changes do not alter application behavior.
- PR #1 remains open, Draft and unmerged.


## First-use Usage Access cancellation test seam — pending validation (2026-12-25)

- Instrumentation #130 (run `51807970781`) failed the new cancellation test at the test helper's discovery assertion: the neutral-button label could not be found/clicked after three strategies (active-window root, parent traversal, then all accessibility windows). The other 33 instrumentation tests completed; Android CI #446 (run `51807970802`) passed Lint, JVM tests, Debug build, Shell/KernelSU checks and APK/module uploads for exact code SHA `c5a2834f9583467d1f35658dc087e75651c69531`.
- The failure is in the test's UI-discovery mechanism, before the cancellation-state assertions. It does not establish that the product cancellation callback is broken or correct.
- Stop iterating accessibility-tree traversal strategies for this AlertDialog. The next test seam retains the actual visible AlertDialog within MainActivity (internal read-only accessor) and clicks its real neutral Button via `getButton(BUTTON_NEUTRAL).performClick()`. This exercises the production listener and cancellation callback rather than a mock callback or duplicated state transition.
- The dialog reference is cleared on dismissal. No public API, user-visible UI, permission policy, execution authority, persisted state, Root/Accessibility permission or replay behavior is added or changed.
- Exact follow-up candidate is pending CI and API 35 instrumentation validation. Do not mark the cancellation behavior validated until the test passes. PR #1 remains Draft, open and unmerged.


## First-use Usage Access dialog instrumentation follow-up — pending validation (2026-12-26)

- Android Instrumentation #132 (run `51811821433`) executed all 34 tests on API 35 AOSP ATD. The new real-button cancellation test `cancellingFirstUseForegroundVerificationDoesNotLaunchOrRecordAConsentChoice` **passed**, including its cancellation-state assertions.
- The run failed in the pre-existing prompt-entry test `chatComposerShowsFirstUsePrivacyPromptForAnExactInstalledAppWithoutAuthorizingOrLaunching`, at its first accessibility-tree title assertion (test source line 168). The XML report identifies this exact assertion; it is not a cancellation callback failure.
- The prompt is a real AlertDialog retained by MainActivity. To avoid coupling this test to which accessibility window happens to be active, the test now checks the retained visible dialog itself: `isShowing`, the actual `android.R.id.alertTitle` TextView, and the actual `android.R.id.message` TextView containing the Usage Access explanation. This directly verifies the content presented to the user and does not synthesize product state.
- Exact test adjustment commit: `307b945560864f04de89bf97716bf23fcb92823b`. Android CI #448 (run `51811821443`) passed the preceding code state; this follow-up test change still requires fresh CI and API 35 instrumentation.
- **Disposition:** cancellation test is individually passed on the #132 candidate; the overall first-use prompt/cancellation suite remains `CORRECTED_PENDING` until the updated prompt-entry test and full instrumentation suite pass. Do not claim end-to-end app launch or real-device validation.
- No production behavior, user-facing dialog wording, permission policy, execution authority, persisted state, Root/Accessibility permission, or replay behavior changed. PR #1 remains open, Draft and unmerged.


## Instrumentation dialog assertion compile correction — pending validation (2026-12-26)

- Follow-up candidate `307b945560864f04de89bf97716bf23fcb92823b` was correctly selected for both workflows, but Android CI #449 and Instrumentation #133 both failed before emulator execution because the test referenced `android.R.id.alertTitle`, which is not a public SDK resource symbol (`Unresolved reference 'alertTitle'`, test line 171).
- The failure is a test-source compile error, not a product defect and not an assertion/runtime result. The separate cancellation test was not rerun in #133 because compilation failed before tests could execute.
- Corrected the prompt-entry test to use the public `AlertDialog.title` API and the public `android.R.id.message` view for the visible explanation. It still checks the actual retained, showing dialog; no accessibility traversal or production state simulation is involved.
- Correction commit: `726d964cf3727912e74dffd163752b92cc094378`. Both workflows must pass this exact code state before the prompt/cancellation suite can be closed.
- Prevention note: instrumentation code must use public SDK APIs; avoid relying on framework-internal resource IDs even if they are familiar from platform source.
- No production behavior, permissions, persistence, authority, or replay semantics changed. PR #1 remains Draft, open and unmerged.


## CI relevance detection hardened to the full PR diff — pending validation (2026-12-26)

- Root cause confirmed in both workflows: their `changes` jobs compared only `HEAD^..HEAD`. A documentation-only commit appended after an unvalidated test/code commit could therefore skip the expensive validation jobs, even though the PR still contained unvalidated Android changes.
- Updated `.github/workflows/android-ci.yml` and `.github/workflows/android-instrumentation.yml` to fetch full history and compare the PR base SHA to the PR head SHA (`base...head`) when handling PR synchronize events. Non-PR/manual dispatch behavior remains unchanged.
- This keeps docs-only follow-up pushes cheap only when the entire PR contains no relevant unvalidated source/build changes; it prevents a later docs commit from masking earlier source changes in the same PR.
- The new workflow definitions are under validation in Android CI #? and Instrumentation #? for head `807dc63f4789768837994a6b8ed2cb1601b59bd3`. Do not consider the fix closed until the changes jobs demonstrably select the downstream jobs and those jobs complete.
- The test compile correction using `AlertDialog.title` was committed at `726d964cf3727912e74dffd163752b92cc094378`; its exact-SHA workflows also started. The later full-PR-diff workflow change ensures the documentation commits that follow cannot hide that test change.
- PR #1 remains Draft, open and unmerged. No product permissions, runtime behavior, persisted data, execution authority or replay semantics changed.


## Dialog-title assertion public-API correction — validation pending (2026-12-26)

- Exact candidate `726d964cf3727912e74dffd163752b92cc094378` failed both Android CI #? (run `51815300229`) and Instrumentation #? (run `51815300224`) during `compileDebugAndroidTestKotlin`: `AlertDialog.title` is not available on this Android SDK AlertDialog API (`Unresolved reference 'title'`, test line 172). The emulator tests did not execute; this is a test-source compile failure, not a product failure.
- Replaced the title-property access with a public-view assertion: traverse the retained dialog's actual `window.decorView` using the test's existing `findViews` helper and compare the visible `TextView` text to the expected localized title. Kept the public `android.R.id.message` assertion for the Usage Access explanation.
- Correction commit: `d4fba8fe1b34525f0e3eeb499e65b590f45d7271`. Fresh exact-SHA CI and API 35 instrumentation validation are required; no result is claimed yet.
- The full-PR-diff workflow fix is now demonstrably selecting real downstream jobs: on head `a2a10dcbdf69a1ab1b50f92f51eb0fef38a8e37d`, changes jobs succeeded and both `validate` and `instrumentation` entered `in_progress`. Those jobs are for the pre-correction SHA and do not validate `d4fba8f`.
- PR #1 remains Draft, open and unmerged. No production behavior, permissions, persistence, execution authority, or replay semantics changed.


## First-use Usage Access prompt and cancellation suite — validated (2026-12-26)

- Exact validated branch head: `da32783e290775e64f3099b317b0e2a93975a229`.
- Android CI run `51815771475`: all jobs completed successfully; `validate` passed.
- API 35 AOSP ATD Instrumentation run `51815771455`: all jobs completed successfully; `connectedDebugAndroidTest` reported **34 tests, 0 failures, 0 errors, 0 skipped**. The archived JUnit XML confirms both `cancellingFirstUseForegroundVerificationDoesNotLaunchOrRecordAConsentChoice` and `chatComposerShowsFirstUsePrivacyPromptForAnExactInstalledAppWithoutAuthorizingOrLaunching` passed on the same candidate.
- The suite also passed related exact-app dispatch, unknown-app non-dispatch, Usage Access denial/revocation, settings-only return, Activity recreation and no-replay recovery tests. This closes the test-source compilation/assertion regression and validates these emulator scenarios.
- Scope limitation: API 35 emulator evidence is not a real-device test on the OnePlus 9 Pro, and does not establish that a third-party target app's internal task completed. Real-device permission/settings behavior and foreground observation remain to be checked when the device is available.
- Workflow full-PR-diff detection is validated operationally: both changes jobs selected and ran their downstream validation jobs for the PR source changes.
- PR #1 remains Draft, open and unmerged. No elevated permissions or new autonomous execution authority were introduced.


## Next validation target — post-Usage-Access settings confirmation UI

- The policy unit test `postSettingsConfirmationRequiresPendingLaunchAndRestoredCommand` covers the decision predicate, and the production `onResume` path presents a second confirmation before dispatching the previously approved app launch.
- Current API 35 Instrumentation coverage validates the first-use privacy prompt and cancellation, but does not yet exercise the post-settings return dialog's real Cancel / Continue buttons or assert that dispatch remains zero until Continue is pressed.
- Next test target: cover the return path with Usage Access absent (Cancel and Continue-without-verification), and, where reliably controllable in emulator tests, the granted path (Cancel and Continue). Assert no launch before the second confirmation; Cancel never dispatches; Continue dispatches exactly once; stale/recreated Activity state never replays the old command.
- Prefer a narrow test seam or a small extracted decision/presentation boundary only if needed. Do not introduce broad dependency injection, new permission authority, persistent command replay, or a generic workflow abstraction merely to test this path.
- Real OnePlus 9 Pro validation remains a separate later step. PR #1 remains Draft/open/unmerged.


## First-use and post-settings dialog lifecycle cleanup — validated (2026-12-26)

- Exact validated code candidate: `022d6899dafb8283f90c7fbe274a36c9156e35c0`.
- Android CI run `51824650177`: success. The complete PR diff selected the `validate` job; Android Lint, JVM tests, Debug build, shell-script checks, KernelSU module metadata/ZIP validation and APK/module artifact uploads all completed successfully.
- API 35 AOSP ATD Instrumentation run `51824650203`: success. Archived JUnit XML reports **37 tests, 0 failures, 0 errors, 0 skipped**. It includes the first-use privacy prompt test, post-settings Cancel/Continue tests, and Activity-recreation/no-replay coverage.
- The first-use prompt test now explicitly asserts that its retained dialog is no longer showing after ActivityScenario closes. Production `MainActivity.onDestroy()` dismisses and clears both first-use and post-settings confirmation dialogs.
- Inspected every per-test Logcat text file in artifact `17864410062`; no `WindowLeaked` / leaked-window signature was present. This is supporting emulator evidence, not proof that all lifecycle leaks are impossible.
- **Disposition: `PREVENTION_CLOSED`** for the tested dialog cleanup and confirmation/cancellation paths on API 35 AOSP ATD. The older “Next validation target — post-Usage-Access settings confirmation UI” section above is superseded: real Cancel/Continue instrumentation now exists and passed.
- Scope remains limited: no OnePlus 9 Pro / crDroid Android 17 device test has occurred; no claim is made that a target app's internal task completed. PR #1 remains Draft, open and unmerged.


## First-use continue-without-verification path — validated (2026-12-26)

- Exact code candidate: `ccde9fd5c4c25c73220f53ba5dab836021e2479d`.
- Android CI run `51826122742`: completed successfully for this PR head. The full-PR-diff changes job selected validation; Android Lint, JVM unit tests, Debug build, shell/KernelSU checks and APK/module artifact uploads passed.
- API 35 AOSP ATD Instrumentation run `51826122696`: completed successfully for the same head. JUnit XML in artifact `17864557174` reports **38 tests, 0 failures, 0 errors, 0 skipped**.
- The new real-chat/UI test `continuingFirstUsePromptWithoutVerificationDispatchesOnceAndReportsUnverifiedLaunch` is present and passed. It confirms no dispatch before the user chooses, exactly one dispatch after choosing “Continue, but don't verify”, the expected package identity, verification disabled, consent state recorded, and explicit final feedback that foreground entry has not been independently confirmed.
- Inspected all 40 per-test output/logcat text files in the artifact; no `WindowLeaked` / leaked-window signature was found. This is bounded evidence for this emulator run, not a universal leak-free guarantee.
- **Disposition: `PREVENTION_CLOSED`** for the tested first-use “continue without verification” branch on API 35 AOSP ATD. It does not prove Usage Access grant flow, independently verified foreground entry, OnePlus 9 Pro / crDroid Android 17 behavior, or completion of any task inside the launched target app.
- No new permission authority, Root/Accessibility execution, persistent command storage, or replay behavior was introduced. PR #1 remains Draft, open and unmerged.


## First positive foreground observation on granted Usage Access — validated (2026-12-26)

- Exact code candidate: 60c6309211c4fd0955b1f7c19d22a38e6ae44693.
- The preceding candidate c034abfbd87575521dd7c7ba6261ffdb0b292df6 had one instrumentation failure because API 35 AOSP ATD did not expose a resolvable Settings activity; the test failed at environment setup, before exercising the observer's positive event assertion. This was a test-environment assumption, not evidence of an observer logic failure.
- Corrected only the instrumentation fixture: use the system HOME activity/package as the real foreground target, retain actual Usage Access app-op grant, query UsageEvents through AppForegroundObserver, and require an Observed result with event timestamp no earlier than dispatch start. No assertion was weakened and no production behavior changed.
- Android CI run 51828578965: success. Shell/KernelSU checks, Lint, JVM unit tests, Debug build and APK/KernelSU artifact uploads passed.
- API 35 AOSP ATD Instrumentation run 51828579000: success. JUnit artifact 17865297277 reports 39 tests, 0 failures, 0 errors, 0 skipped. The positive test grantedUsageAccessObservesTheRealForegroundHomePackage is explicitly present and passed.
- Inspected all 41 per-test Logcat text files in the artifact; no WindowLeaked signature was found.
- Disposition: PREVENTION_CLOSED for the tested real UsageEvents positive-observation path on API 35 AOSP ATD. This demonstrates observation of the HOME package after it enters foreground, not yet the integrated chat → consent → target-app launch → foreground verification flow on the target phone.
- OnePlus 9 Pro / crDroid Android 17 permission/settings and integrated foreground verification remain pending. Foreground entry still does not prove completion of a task inside the target app. PR #1 remains Draft, open and unmerged.


## Capability risk taxonomy review — unresolved design finding (2026-12-26)

- Read-only source review found that android.settings.open and app.launch are both registered with CapabilityRisk.READ_ONLY even though their routes dispatch Android intents that change the visible device/app state. The authorization broker issues grants for READ_ONLY definitions without its separate sensitive-action confirmation challenge.
- This is not yet established as an authorization bypass: app launch has its own first-use Usage Access/privacy interaction and explicit user command context, while opening Settings is itself a user-requested navigation action. The concern is semantic consistency and future policy safety: downstream policy/consent code may incorrectly infer that these routes have no side effect.
- No code or authorization behavior was changed. Before changing risk values, trace every consumer of CapabilityRisk and ExecutionPolicy, map the intended user-confirmation contract for app.launch and android.settings.open, then add focused tests. Do not simply change the enum values: that may introduce an unintended confirmation flow or block the current first real workflow.
- Status: UNRESOLVED, security/policy review required. Keep the existing first-use prompt, post-settings confirmation, exact-target validation and no-replay behavior unchanged. PR #1 remains Draft, open and unmerged.


## Capability risk taxonomy — end-to-end trace (2026-12-26)

Read-only trace at this candidate confirms the mismatch and its coupling to consent plumbing:

1. `CapabilityRegistry` assigns `READ_ONLY` to both `android.settings.open` (`ANDROID_SETTINGS_INTENT`) and `app.launch` (`INSTALLED_APP_LAUNCHER`). These routes dispatch Android intents; they are externally visible state transitions, not pure reads. `CapabilityRegistryTest.registryContainsOnlyExplicitTypedCapabilities` currently asserts that every registered capability except `system.logcat.capture` is `READ_ONLY`, so the test currently codifies the broad classification.
2. `ExecutionAuthorizationBroker.requestAuthorization` immediately issues a one-shot grant for every `READ_ONLY` capability. `ExecutionPolicy` also returns `EXECUTE` for `READ_ONLY` once capability/permission/confidence checks pass. The broker and policy therefore both inherit the same semantic assumption.
3. `AuthorizedTaskCoordinator.createAndAuthorize` always calls `authorizeExisting(... approveSensitiveAction = false)`. If either intent capability were simply reclassified to `REVERSIBLE_CHANGE` or `SENSITIVE_ACTION`, the broker would return `RequiresUserConfirmation`; the coordinator would reject with `EXPLICIT_CONFIRMATION_REQUIRED` and cancel the validating task. The execution policy would also require `userApproved=true` for `REVERSIBLE_CHANGE` / `SENSITIVE_ACTION`.
4. `MainActivity.showAiPlanReview` does present an explicit “Approve and continue” step for validated AI proposals, but its call to `executeCapability(plan.toCommandAfterUserReview(...))` does not pass an approval-provenance value into `AuthorizedTaskCoordinator`. Ordinary direct user commands and AI-approved proposals currently converge on the same coordinator API. App-launch first-use Usage Access prompt is a separate privacy/verification choice, not a substitute for action approval.
5. The existing low-confidence handoff and one-shot grant tests cover parts of this flow, but there is no end-to-end test proving approval provenance from direct user intent / AI proposal UI through broker challenge, policy decision and final dispatch.

**Conclusion:** the classification is inaccurate, but changing only the two enum values would break the current dispatch path. The next safe engineering change is to model explicit approval provenance at the task boundary (e.g. direct user-issued command versus an acknowledged AI proposal), define which reversible navigation actions require a separate confirmation, pass that provenance through coordinator → broker/policy, and add end-to-end tests before changing registry risk levels. Do not use a bare boolean that conflates privacy consent, action approval, and user takeover. No production code or authorization behavior changed in this audit pass. Treat this as an unresolved security/policy design decision, not a closed defect.

**Additional dependency found during call-site review:** `AiPlanValidator` rejects every capability whose registry risk is not `READ_ONLY` (`NON_READ_ONLY_CAPABILITY`). Therefore, reclassifying `android.settings.open` / `app.launch` without revising this validator would prevent AI proposals from reaching their explicit review UI. Any future change must replace this broad risk-based gate with an explicit allowlist of proposal-eligible low-impact navigation capabilities; it must not broaden AI proposals to sensitive or destructive capabilities. This is a design dependency only; no production behavior changed.

### Authorization challenge lifecycle cleanup — implementation candidate (2026-12-26)

Read-only review confirmed that a coordinator rejection could leave a Broker challenge pending for its 60-second TTL. This affected both the no-approval branch and the approved-but-failed-Root-preflight branch: Broker intentionally retains a challenge after failed Root evidence so a caller can retry, but this coordinator cancels its task and has no retry path.

Implementation candidate `28953c1cf7dc66ebdc9f6ecd2e6971ef033ed9d3`:
- Added synchronized `ExecutionAuthorizationBroker.cancelChallenge`, forwarded by `AuthorizedCapabilityGate`.
- `AuthorizedTaskCoordinator` cancels the challenge whenever it abandons confirmation and rejects/cancels the task.
- Preserved Broker's direct retry semantics: a Root preflight failure alone does not consume the challenge; only the coordinator's explicit abandonment revokes it.
- Added Broker and coordinator regressions, including 130 repeated denied tasks (above the 128-challenge cap), explicit cancellation/confirmation rejection, and Root-preflight failure followed by enough requests to prove the abandoned challenge no longer occupies capacity.
- No capability risk, approval provenance, UI confirmation, permission or dispatch policy changed.

**Validation status: pending.** No exact-SHA Android CI or instrumentation result has yet been confirmed. Do not describe this candidate as passed or closed.


### Exact-SHA validation closure — 2026-12-26

The authorization-challenge cleanup candidate was validated after the missing JUnit `assertTrue` import was corrected in commit `691544e9e0478f10d1bf9a406e3e87274c13b9c3` (this supersedes the earlier pending-validation statements for candidate `28953c1cf7dc66ebdc9f6ecd2e6971ef033ed9d3`):

- Android CI run `51840826030`: completed successfully; both `changes` and `validate` jobs succeeded. The validation job includes shell/module checks, Android Lint, unit tests, and debug build.
- Android Instrumentation run `51840826034`: completed successfully; emulator instrumentation job succeeded on API 35 AOSP ATD.
- Downloaded instrumentation artifact `17870386813`: JUnit XML reports 39 tests, 0 failures, 0 errors, 0 skipped. The first-use continuation-without-verification regression is present in the report.
- Reviewed all 39 per-test Logcat files in the artifact: no `WindowLeaked` matches.
- These are CI/emulator results only; OnePlus 9 Pro / crDroid Android 17 real-device validation remains pending. They do not establish completion of an in-app task after app launch.
- PR #1 remains Draft, open, and unmerged. No risk taxonomy, approval provenance, UI confirmation, permission, or dispatch policy was changed by this validation-only correction.


### Approval-provenance audit — 2026-12-26 (static review, no policy change)

Reviewed `TaskExecutionCore.kt`, `ExecutionAuthorizationBroker.kt`, `AuthorizedTaskCoordinator.kt`, `AuthorizedCapabilityGate.kt`, `AiTaskPlanning.kt`, `AiPlanValidatorTest.kt`, `AuthorizedTaskCoordinatorTest.kt`, and the relevant `MainActivity.kt` call sites.

Confirmed current safe boundary:

- AI proposals are restricted by an application-owned capability ID allowlist to `android.settings.open` and `app.launch`; registry validation enforces canonical arguments, no Root, and currently `READ_ONLY` risk. Model-supplied risk/confidence/route/task identity are absent from the proposal schema.
- The review card explicitly separates proposal presentation from execution; cancel acknowledges and discards the pending proposal. The positive callback is the user-visible approval point.
- Broker grants are one-shot and bound to task ID, step ID, capability ID, canonical argument digest, risk, Root requirement and expiry; consumption revalidates those values.
- Current settings/app-launch registry entries are `READ_ONLY`, so their execution does not currently depend on a sensitive-action confirmation challenge.

Confirmed integration gap to resolve before any capability is reclassified above `READ_ONLY` or AI allowlist is expanded:

- `ValidatedAiPlan.toCommandAfterUserReview(true)` only creates an ordinary `LocalTaskCommand.InvokeCapability`; the Boolean is not retained as trusted approval provenance.
- The AI review callback invokes `executeCapability(...)` without a typed approval object. The Android path then calls `AuthorizedTaskCoordinator.createAndAuthorize(...)`, which unconditionally calls `authorizeExisting(... approveSensitiveAction=false)`.
- The coordinator currently accepts a Boolean `approveSensitiveAction`; tests can set it directly, but production Android intent dispatch does not carry a review-origin credential through this boundary. The UI's approval event and the coordinator's sensitive-action approval are therefore not cryptographically/structurally linked.
- The same command shape can represent direct user intent or an AI-reviewed proposal. The existing `explicitUserConfirmation` parameter is used by diagnostic flow and is not passed to Android capability authorization; it must not be repurposed as a generic provenance signal.

Disposition: architectural gap / future-enablement blocker, not evidence of a currently exploitable bypass for the two allowlisted read-only capabilities. Do not change capability risk classifications, AI allowlist, or dispatch behavior in this slice.

Required design before implementation: introduce an app-issued, task-scoped typed approval context (not a model field or Boolean), issued only from the exact review callback for the exact pending proposal; bind it to task/capability/canonical arguments and short expiry; consume once; reject stale, mismatched, replayed, cancelled, replaced, or process-restored contexts. Direct user intent, AI proposal review, explicit sensitive-action confirmation, Usage Access privacy consent, and post-handoff user takeover must remain distinct origins. AI proposal eligibility remains a separate explicit allowlist from risk classification. Add end-to-end tests across review callback -> command -> coordinator -> broker -> policy -> dispatch, including cancellation, stale proposal replacement, Activity recreation/process death, argument substitution, replay, and user takeover. Keep current read-only behavior unchanged until this is implemented and validated.


### Task lifecycle, recovery and user-handoff audit — 2026-12-26 (static review, no code change)

Reviewed `TaskLifecycleCoordinator.kt`, `TaskOrchestrator.kt`, `TaskRecoveryPolicy.kt`, `TaskSnapshotRepository.kt`, `TaskSnapshotStorage.kt`, `TaskRuntime.kt`, `TaskExecutionCore.kt`, `AuthorizedTaskCoordinator.kt`, `AndroidCapabilityTaskCompletionHandler.kt`, the lifecycle/recovery unit tests, and relevant `MainActivity.kt` lifecycle and app-launch call sites.

Confirmed safeguards:

- The durable snapshot schema contains only task ID, capability ID, state/outcome, revision and timestamps. It has no fields for command arguments, conversation text, Root output, execution identity, approval provenance, authorization challenge IDs or grants.
- Snapshot writes are ordered and validated: initial state must be `PROPOSED`; every update must preserve task/capability identity, advance revision exactly once, follow a legal state transition, and preserve write-ahead dispatch evidence. The repository publishes an in-memory update only after the store save succeeds.
- The `RUNNING` write-ahead boundary is committed before the task is published as running or platform dispatch can begin. A failed durable write prevents the transition; closure-write failures preserve the last durable state and produce a runtime fault instead of claiming success.
- Recovery never resumes or replays work: `PROPOSED` and pre-dispatch `VALIDATING` tasks are cancelled; approval, handoff, running and verification states become `NEEDS_ATTENTION`; terminal history is preserved. Repeated initialization does not recover the same task twice.
- `TaskRuntime` is Application/process-owned, so Activity recreation preserves the current process runtime. Process restart creates a new runtime, new authorization gate and new in-memory orchestrator; recovered snapshots are not repopulated as executable tasks. Broker grants/challenges are process-local and are not serialized.
- User handoff is one-way for the old task: `AWAITING_USER` cannot transition back to `VALIDATING` or `RUNNING`; recovery converts it to `NEEDS_ATTENTION`. The app tells the user to restate the instruction and validates that as a completely new task. No old execution identity or authorization grant is reused.
- Returning from Usage Access settings is a separate, explicit second-confirmation flow. The retained command is only in process memory; Activity/process recreation clears it and reports interruption rather than replaying it. A successful second confirmation routes through normal resolution and creates fresh authorization.

Limitations / follow-up controls:

- Activity recreation does not destroy the Application-owned authorization gate. Any future pending confirmation challenge therefore remains process-local until consumed, explicitly cancelled, or expired; it is not restored after process death. The current production Android capability path passes `approveSensitiveAction=false` and cancels unapproved challenges, so this is not presently an active user-confirmation replay path. When typed approval provenance is implemented, proposal replacement/cancellation and loss of its review UI must explicitly revoke its scoped challenge/context; do not rely only on TTL.
- Existing recovery tests prove conservative state conversion and no replay at repository level, but there is not yet one integrated regression test proving that a recovered task ID cannot be re-authorized through the fresh runtime/gate and that a user takeover always creates a distinct task identity. Add these to the approval-provenance end-to-end test matrix before enabling higher-risk AI capabilities.
- A `NEEDS_ATTENTION` task may retain its old execution identity in the current in-memory history object, but state-machine transitions prohibit it from returning to execution; the durable snapshot does not persist that identity. Do not interpret retained identity as a reusable authorization ticket.

Disposition: no immediate lifecycle/recovery code change justified by this static pass. Preserve current no-replay behavior. Next implementation work should first build typed, task-scoped approval provenance and explicit invalidation hooks, then add the integrated recovery/user-takeover tests; do not change risk classifications or expand the AI allowlist ahead of those controls. PR #1 remains Draft/open/unmerged.


### Approval-provenance implementation contract — 2026-12-26 (design locked, production behavior unchanged)

A second pass traced the actual proposal mailbox and Activity review lifecycle through `AiPlanningCoordinator.kt` and `MainActivity.kt`.

Observed lifecycle facts:

- `AiPlanningCoordinator` owns a process-local completion mailbox. A completed proposal remains pending until the Activity acknowledges its exact request ID; a recreated Activity can receive that pending event again.
- `MainActivity` reconstructs a validated plan from the mailbox event and only invokes the positive review callback after the user presses the review card's explicit approve button. The negative button acknowledges and discards the proposal.
- The proposal's request ID is a correlation identifier, not a security credential. The Activity's local `pendingAiPlan` is not persisted; after process death the process session changes and unresolved proposals are reconciled as interrupted, not restored for execution.
- The `userConfirmed` Boolean in `ValidatedAiPlan.toCommandAfterUserReview` is a local guard only. It is not passed as authorization provenance to the coordinator or broker.

Required approval-context design before higher-risk capability enablement:

1. **Separate intent from approval.** Record the request origin (direct user instruction, AI proposal, post-handoff restatement) independently from approval. A direct instruction expresses user intent but must not silently satisfy a sensitive-action confirmation requirement. Usage Access is privacy consent for observation only and must never satisfy action approval.
2. **Use app-issued opaque context, not a Boolean.** The exact UI approval callback may request a short-lived, process-local approval ticket from an application-owned issuer. Its internal record binds the current process-session ID, exact proposal request ID, capability ID, canonical argument digest and expiry. Model output cannot construct or modify it. The ticket is not Parcelable, persisted, serialized into task snapshots, or exposed as a user-editable value.
3. **Bind to the actual task at authorization time.** The coordinator creates a fresh task and binds/consumes the ticket to that task ID and step ID before broker authorization. It rejects expired, already-consumed, wrong-session, wrong-request, wrong-capability, changed-argument, cancelled, replaced or unknown tickets. A successful bind is one-shot. No approval object is accepted from a restored task.
4. **Keep explicit confirmation separate.** For a broker challenge, the app must obtain a fresh explicit confirmation event for that exact challenge and exact operation, then pass a typed confirmation proof to the coordinator/broker. The broker challenge ID alone is not proof that the user approved it. Never infer approval from Usage Access, a generic `explicitUserConfirmation` flag, or a previous task.
5. **Invalidate at every ownership boundary.** Revoke pending proposal tickets on Cancel, proposal replacement, mailbox acknowledgement without approval, review dismissal/Activity loss where the review cannot be reconstructed, task cancellation, task rejection, timeout, or process-session change. If the Activity is recreated and the same mailbox proposal is reconstructed, require the user to click Approve again; do not carry an already-issued ticket across Activity instances. Process death invalidates all tickets by construction.
6. **Treat takeover as a new authorization episode.** A task in `AWAITING_USER` remains non-resumable. A user restatement creates a new task ID, new step/attempt identity, and fresh intent/approval evaluation. Never attach the old task's approval context to the replacement task.
7. **Keep eligibility separate from risk.** AI proposal capability allowlisting remains an explicit application-owned allowlist. Raising a capability's risk must not implicitly make it AI-eligible; expanding AI eligibility must not lower its risk.

Required regression matrix before enabling any capability above `READ_ONLY` or expanding the AI allowlist:

- exact proposal approved -> exactly one ticket bind and at most one dispatch;
- proposal cancelled / replaced / acknowledged without approval -> no ticket and no dispatch;
- wrong request ID, capability, canonical arguments, task ID or step ID -> rejected;
- expired, replayed, revoked or unknown ticket -> rejected;
- Activity recreation -> proposal may be reconstructed from mailbox, but approval must be clicked again;
- process death/restart -> old ticket cannot be restored or consumed;
- task cancellation/rejection and coordinator handoff -> pending ticket/challenge revoked;
- user takeover -> new task identity and fresh authorization; old task remains non-executable;
- Usage Access consent alone -> never satisfies action approval;
- explicit challenge approval -> bound to that challenge and exact task/capability/arguments, consumed once;
- dispatch is impossible before authorization proof is validated and consumed.

Implementation sequencing: first introduce and unit-test the ephemeral issuer/registry and typed provenance model; next thread typed provenance through the real review callback -> `executeCapability` -> coordinator -> broker -> policy path; then add integrated Activity/recovery/takeover tests. Only after those tests pass should registry risk levels or AI eligibility change. Until then, keep the current `READ_ONLY` classification, allowlist and dispatch behavior unchanged. No production code or authorization behavior was changed in this design pass.


## AI approval ticket implementation slice 1 (2026-12-26)

Implemented an isolated, process-local approval registry in `AiTaskPlanning.kt` with unit coverage in `AiPlanValidatorTest.kt`.

- Opaque approval tickets are created only by an explicit caller of the registry; the planner receives no ticket.
- Tickets are short-lived and bind the exact proposal request ID, capability ID and SHA-256 digest of deterministically ordered, length-prefixed arguments.
- Binding consumes the ticket and creates an opaque proof scoped to one fresh task ID and step ID; proof consumption is one-shot and validates the exact capability and argument digest.
- Both handles carry the process-session identity and reject cross-session use, including a deterministic token-collision regression test.
- Expiry cleanup, explicit ticket/proof revocation, request/task revocation, bounded pending-ticket capacity, and fail-closed capacity behavior are covered.
- Tests cover exact binding, replay, request/capability/argument/task/step mismatch, expiry, revocation, capacity and map-order-independent argument hashing.

Validation for exact head `f3bc89f0195733659bc4ce7e37df98dfb7e2266d`:
- Android CI run `51853734361`: success (Lint, JVM unit tests, debug build and repository/module checks).
- API 35 AOSP ATD instrumentation run `51853728183`: success.
- An earlier process-session test fixture failed due to its deterministic token factory reusing a token within the same registry; the fixture was corrected and the final exact-head CI/instrumentation runs both passed.

Scope boundary: this is the isolated issuer/registry layer only. It is not yet owned by `TaskRuntime`, issued by the real AI review callback, or consumed by `AuthorizedTaskCoordinator` / broker / policy. Therefore it is not yet an end-to-end authorization fix. Do not change capability risk levels, AI eligibility, or dispatch behavior until the provenance is wired through the complete path and integrated tests pass. PR #1 remains Draft, open and unmerged.


## AI proposal approval integration slice 2 (2026-12-26)

The process-local ticket registry is now connected to the real proposal-review and task-authorization path.

- `TaskRuntime` owns the registry and scopes it to `JarvisApplication.processSessionId`; no ticket/proof is persisted.
- A ticket is issued only inside the explicit **Approve and continue** click callback. Proposal display alone does not issue approval.
- The typed approval context is threaded through `executeCapability`, including the first-use Usage Access prompt and the post-settings second-confirmation path. Cancelling, failing setup, replacing a proposal, or destroying the owning Activity revokes the pending ticket. Activity/process recovery still never replays the old command.
- `AuthorizedTaskCoordinator` creates a fresh durable task first, binds the ticket to that exact task ID, `step-1`, capability and canonical arguments, then consumes the resulting one-shot proof before authorization proceeds.
- The policy receives `userApproved=true` only when that exact proposal proof was successfully consumed (or through the existing separate explicit-confirmation path). Invalid, expired, replayed or mismatched proofs cancel the task before dispatch.
- Regression tests cover successful task binding, request-ID tampering, and replay against a second task. Existing direct-command and sensitive Root confirmation tests remain in the suite.

Validation for exact code head `9881508f6b3b4e4fd1dde7e0fe1a28f9e58de8e2`:
- Android CI run `51854907799`: success (Lint, JVM unit tests, Debug build, module checks and APK/module artifacts).
- API 35 AOSP ATD instrumentation run `51854907795`: success.
- PR #1 remains Draft, open and unmerged.

Security boundary still intentionally retained:
- The proposal proof is consumed by the task coordinator; it is **not** treated as Usage Access consent or as a broker challenge approval.
- If the broker requests a separate explicit challenge confirmation, the existing challenge path remains independently enforced. An AI proposal click cannot silently approve a future sensitive/destructive broker challenge.
- AI eligibility and capability risk classifications remain unchanged. This is a coordinator/UI integration slice, not permission to expand the AI allowlist or reclassify current capabilities. Full integrated UI lifecycle/recovery/takeover regression coverage and explicit broker-challenge provenance remain follow-up work; no claim of complete end-to-end sensitive-action authorization is made.


## Broker challenge provenance audit (2026-12-26)

A focused static trace of `ExecutionAuthorizationBroker`, `AuthorizedCapabilityGate`, `AuthorizedTaskCoordinator`, `MainActivity`, and `DiagnosticTaskRunner` identified the remaining sensitive-challenge approval boundary:

- `ExecutionAuthorizationBroker.requestAuthorization` creates a pending challenge for every accepted capability whose risk is not `READ_ONLY`; the challenge record binds the request (task, step, capability, canonical arguments digest), risk, Root requirement and expiry.
- `ExecutionAuthorizationBroker.confirm(challengeId, approved, rootEvidence)` still accepts a raw Boolean. The challenge ID is a correlation handle, not proof that the user approved that exact operation.
- `AuthorizedTaskCoordinator.authorizeExisting` still accepts `approveSensitiveAction: Boolean`. When true, it immediately calls `gate.confirm(challengeId, true, confirmationEvidence)`, then passes the same Boolean to `ExecutionPolicy` as `userApproved`.
- The production `system.logcat.capture` path currently gets that Boolean from the explicit **Capture Android system log?** positive dialog callback. However, the dialog is shown before task creation, Root preflight and challenge creation. The subsequent challenge is therefore not bound to the actual UI confirmation event, task identity or challenge identity by an opaque one-shot credential.
- Root preflight failure currently preserves the Broker challenge for a standalone retry, while coordinator-owned task abandonment cancels it. Preserve this distinction.
- AI proposal approval is already a separate process-local ticket/proof flow. It must never satisfy a Broker challenge. Usage Access consent is also unrelated to action approval.

No production code or authorization behavior changed in this audit slice. This is a provenance precision gap, not evidence that the current user-facing confirmation dialog is absent. Do not claim sensitive-action authorization is complete.

Required next implementation: add a distinct process-local sensitive-action approval issuer. Issue its short-lived opaque ticket only from the explicit positive confirmation callback; bind it to process session, exact capability and canonical argument digest; after the coordinator creates the fresh task and Broker challenge, bind/consume it against exact task ID, step ID and challenge ID. Change Broker confirmation and coordinator APIs to accept the typed proof rather than a raw approval Boolean. Reject expiry, replay, cancellation, mismatch, process restart and unknown proofs. Keep AI proposal proof and Usage Access consent separate. A failed Root preflight may retain the Broker challenge for a documented retry only while the owning task remains active; when the coordinator abandons the task, revoke both challenge and any associated proof. Add tests for exact binding, all mismatch dimensions, replay, expiry, cancellation, Root retry, task abandonment and policy approval provenance before changing any risk classification.

The existing lifecycle instrumentation proves Activity recreation preserves the process-owned runtime and that pending app-launch/first-use prompts are interrupted rather than replayed. It does not yet prove that an unresolved restored task ID cannot be reauthorized through a fresh runtime, nor that user takeover always receives a distinct task ID. Add those regressions before declaring lifecycle/takeover coverage complete.


## Typed Broker challenge approval integration (2026-12-26)

Implemented on the working branch through `d46c02116fbb8f7e041642103be24a6ff4951a59`:

- Added `SensitiveActionApprovalRegistry`, a process-local issuer/registry with separate opaque ticket and challenge-bound proof types. Tickets bind capability + canonical arguments digest; proofs additionally bind process session, exact Broker challenge ID, task ID, step ID, expiry and one-shot consumption. Expiry, capacity, session isolation and explicit revocation are fail-closed.
- `TaskRuntime` owns the registry and shares one process session ID with AI proposal approval, while keeping the credential types/registries independent.
- The positive **Capture Android system log** dialog callback is now the only production issuer for this sensitive action. It creates the ticket after the user taps Capture and passes it through `MainActivity` to `DiagnosticTaskRunner`.
- `AuthorizedTaskCoordinator` binds the ticket after the fresh task and Broker challenge exist. The Broker now requires a `BrokerChallengeApprovalProof`; its injected verifier consumes the exact proof against the challenge's stored `AuthorizationRequest`. A challenge ID by itself is no longer sufficient. `ExecutionPolicy.userApproved` is true only after the Broker successfully consumes the proof or the separate AI proposal proof.
- Root preflight is checked before proof consumption in Broker confirmation, preserving standalone retry with the same proof and fresh Root evidence. Coordinator-owned task abandonment cancels the challenge and revokes challenge/task proofs; exceptional paths also clean pending challenge state.
- AI proposal approval remains a different type/flow. Usage Access remains privacy/observation consent only. Capability risk levels and AI eligibility have not been changed.
- Added unit coverage for exact challenge/task/step/capability/argument binding, expiry, replay, process-session isolation, revocation, capacity, Root retry, and coordinator-level second-task replay rejection.
- Strengthened task identity with a random UUID component because timestamp + process-local sequence could theoretically collide after process restart. Added instrumentation coverage: a recovered RUNNING task becomes NEEDS_ATTENTION, is absent from the new runtime's in-memory executable tasks, cannot be reauthorized by its old ID, and a fresh takeover gets a distinct task ID.

**Validation status:** workflow run `51856714900` tested earlier commit `267c7c8fdc218044c0ff06f4bfa85b4aa35eb76d` and failed one unit test (`AuthorizedCapabilityGateTest.sensitiveLogCaptureRequiresOperationBoundApprovalProof`) because that test constructed the Broker with the real elapsed-realtime clock while supplying synthetic test-clock Root evidence. Production Kotlin compilation completed; the failure was a test-fixture clock mismatch. The fixture was corrected to use the test clock in later commits. Do not count this old run as validation of current head. Instrumentation run `51856714924` also targets the older `267c7c8` head and was still in progress at the last check. Current head `d46c021...` requires fresh CI + instrumentation results before claiming success.

PR #1 remains Draft/open/unmerged. No OnePlus 9 Pro real-device validation has been performed. Sensitive-action approval and full lifecycle/takeover validation remain incomplete until current-head workflows pass and the remaining UI/lifecycle cases are reviewed.
