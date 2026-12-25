# JARVIS-Android — session handoff

> Read this file first. For the complete implementation, architecture findings and historical checkpoints, use [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).

## Live continuation state — 2026-12-25

- **Repository / branch:** `beimingyouyu62510/JARVIS-Android` / `work/ai-transcript-process-recovery`.
- **Latest validated product/test candidate:** `cd9450a54ef34583bbba687e6e12f77988db5f85`.
- **Android CI #389** (run ID `51759736825`): **success** for the exact candidate SHA, including Lint, JVM unit tests, Debug build and APK/module artifacts.
- **Android Instrumentation #73** (run ID `51759736850`): **success** for the same SHA on API 35 AOSP ATD. Report: 31 instrumentation tests, zero failures/errors/skips. The newly added process-restart-after-dispatch regression is a JVM test, covered by Android CI's unit-test step rather than the instrumentation report.
- The new JVM regression verifies a persisted `VERIFYING / DISPATCHED` task is recovered as `NEEDS_ATTENTION` by a fresh repository instance, without replay, with dispatch timestamp preserved and recovery idempotent. A missing JUnit `assertTrue` import was corrected in a test-only follow-up; no assertions were weakened.
- **PR #1:** open, Draft and unmerged. Keep it Draft; passing checks do not authorize merge.
- **Device validation:** OnePlus 9 Pro LE2120 / crDroid Android 17 remains pending. Emulator evidence is not physical-device evidence.
- **End-to-end boundary:** the complete chat UI → AI review → authorization → real Intent dispatch → foreground observation → final user feedback / process recovery journey is not yet proven as one integrated real-device flow.

## Product behavior and safety boundaries

- First milestone: open one explicitly named, uniquely resolved installed app.
- AI-originated proposals require explicit user review. Capability definitions, risk, permissions, route and task identity remain code-owned; the model cannot supply or override them.
- Exact app identity is pre-resolved before first-use Usage Access consent, held in memory through the consent/settings handoff, then revalidated immediately before dispatch. A changed package identity is rejected.
- Usage Access is optional foreground verification, not task authorization. If unavailable or declined, do not claim foreground verification.
- Foreground evidence proves only that the target app entered the foreground; it does not prove an in-app action completed.
- Boolean-only interruption markers may be persisted. Executable commands, proposals, app labels and package identities are not persisted; interrupted commands are never replayed.
- No Root or Accessibility automation is required for this first slice. Do not expand permissions, background sensing, data retention or autonomous authority without explicit approval.

## Recent validated lifecycle work

- First-use Usage Access prompt cancellation now clearly tells the user that the operation was cancelled, no app was launched and permissions were unchanged.
- Activity recreation while the first-use prompt is pending reports interruption and does not replay the command.
- The prompt-marker ActivityScenario test clears stale persisted state before launching the Activity, preventing cross-test contamination.
- The two boolean-only system-settings handoff markers now use synchronous `commit()` before leaving the app, avoiding loss of the recovery marker due to an asynchronous write.
- Exact candidate `b104f354f0d927eaf873aa9a35591cdb25773d64` passed Android CI #384 and Instrumentation #68. These tests do not simulate abrupt process termination at the exact disk-write boundary and do not replace OnePlus device validation.

## Architecture and design constraints

- Keep the modular-monolith / ports-and-adapters approach. `TaskRuntime` is a reasonable process-scope composition root; do not split it merely for appearance.
- `MainActivity.kt` is large and has a cohesion risk, but this is not proof of a runtime defect. Extract only a cohesive app-launch use case when it materially improves the active slice or testability; avoid broad rewrites.
- `app.launch` is currently labelled `READ_ONLY`, although it dispatches an external Intent. A possible future `LOW_IMPACT_NAVIGATION` category is documented for review. Do not change risk or confirmation behavior until the contract is explicitly agreed.
- Do not introduce a generic multi-step planner, extra Gradle modules, global event bus, dashboard or unrelated feature work for this milestone.

## Next actions

1. Trace the full chat-to-launch path and verify task lifecycle outcomes for unknown/ambiguous targets, consent cancellation, permission denial, settings return, dispatch failure and inconclusive foreground observation.
2. Add only stable Activity-level regression coverage where it protects a real boundary; avoid brittle UI tests.
3. Validate the actual flow on OnePlus 9 Pro / crDroid Android 17 and record device evidence.
4. Keep PR #1 Draft and unmerged. Do not trigger builds for documentation-only edits.

## Source-of-truth rules

- **Current implementation, blockers and validation:** [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).
- **Architecture contracts:** [ARCHITECTURE.md](ARCHITECTURE.md), actual source and relevant ADRs.
- **Durable engineering rules:** [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md).
- **Process decisions and failure learning:** [Autonomous Evolution Batch Log](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md).
- Before code changes, fetch the live branch and verify its exact head SHA. Attribute every validation result to its exact SHA. Keep code validation, device validation and merge authorization separate.


Latest validated exact SHA: `cd9450a54ef34583bbba687e6e12f77988db5f85` (CI #389 / Instrumentation #73). The emulator suite is not evidence of a real process kill or physical-device behavior. Continue with the integrated app-launch path review and prepare a minimal OnePlus 9 Pro validation checklist.




## App-launch source review checkpoint — 2026-12-25

The current source path was reviewed end-to-end at code level. Preflight target resolution happens before Usage Access consent and task authorization; unknown/ambiguous targets do not prompt or dispatch. Package identity is retained only in Activity memory and revalidated before dispatch. RUNNING is persisted before platform execution; VERIFYING / DISPATCHED is persisted before foreground queries when verification is enabled. Without independent foreground evidence, the task is not marked successful. Dispatch failures close as failed; persistence closure failures warn against blind retry. No additional code change was justified. The remaining milestone is actual integrated flow evidence on OnePlus 9 Pro / crDroid Android 17.

## Latest validated checkpoint — 2026-12-25

- Latest exact code SHA: `2d67b94aaf2a9b4152050333ec75c0f66bb6e2f3`.
- Fixed process-restart chat reconciliation so an ordinary interrupted AI request no longer deletes older, completed proposal summaries. If a review itself was pending, only its latest matching summary is removed.
- Added two JVM regression tests for both cases.
- Android CI #393 (run `51761318787`) and Instrumentation #77 (run `51761318796`) both passed for the exact SHA. CI included Lint, JVM tests, Debug build and APK/KernelSU artifact uploads; emulator instrumentation and report upload passed.
- Only a boolean indicating whether a proposal review was pending is saved in Activity state. Executable proposals and commands are not persisted or replayed.
- **Next:** continue code-level lifecycle and transcript review while physical-device testing is unavailable. Preserve exact-SHA validation and avoid broad refactors.
- **Device boundary:** OnePlus 9 Pro / crDroid Android 17 integrated-flow validation remains pending.
- PR #1 remains Draft, open and unmerged.



## Current continuation — Android completion feedback delivery (2026-12-25)

- Lifecycle review found that Android capability task closure persisted its result, but final chat feedback was sent only to the originating Activity. Activity recreation could therefore leave the user seeing an old "checking" message despite a durable terminal task state.
- Added a process-local completion mailbox in `TaskRuntime`; Activity re-subscribes while resumed and receives unacknowledged feedback. Results are acknowledged after presentation. No command or execution is replayed.
- Added JVM mailbox tests. Candidate: `cacdec004a90f974e54ccbc07711ea40da4d6068`.
- Exact candidate Android CI #? run `51762171740` and Instrumentation #? run `51762171732` were pending/in progress when this handoff was written. Poll both before treating the change as validated.
- An earlier intermediate candidate failed compilation due public/internal Kotlin type exposure; the latest candidate corrects the listener API to pass only a task ID.
- Process death remains distinct: mailbox events are not persisted. Durable task snapshots remain authoritative, and no old operation is replayed. Review how already-terminal outcomes should be presented after a full process restart as a separate item.
- PR #1 remains Draft, open and unmerged; no real-device test has been performed.



## Next review finding — terminal feedback after full process death (2026-12-25)

- Confirmed separate gap beyond Activity recreation: durable terminal task snapshots survive process death, but Home recovery presentation filters only `NEEDS_ATTENTION`. A terminal result committed just before process death can therefore remain correct in storage yet never be surfaced if its final chat feedback was not delivered.
- Existing process-local mailbox fixes Activity replacement only; it cannot cross process death. No replay is performed.
- Recommended next slice: dedicated bounded acknowledgement keyed by task ID + terminal revision; persist only after final feedback is presented. On startup show compact read-only summaries for unacknowledged terminal results. Failed acknowledgement means safe at-least-once presentation. Keep this distinct from unresolved-task user-review metadata.
- No production changes made yet. Status: `UNRESOLVED`; next implementation should add JVM persistence/restart tests before UI wiring.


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



## Terminal history test fixture correction — 2026-12-25

- Exact candidate `995b21da8bd02cd11bf9438ca59bd6f80dead397` failed Android CI unit tests: 274 tests completed, one failure in `TaskRecoveryPresentationTest.recentTerminalHistoryShowsOnlyTrueTerminalStatesNewestFirstAndIsBounded` at line 104. API 35 instrumentation on the same candidate passed; it did not cover this JVM-only failure.
- Root cause: the test helper created snapshots with `createdAtMillis=100` and dispatch evidence at `150`, then copied one successful snapshot to `updatedAtMillis=100`. This violated the snapshot constructor invariant that dispatch time must fall within the task lifetime. The production invariant is correct; the fixture was invalid.
- Minimal correction: test-only fixture now uses creation time `0` and dispatch time `50`, keeping every overridden update time (100, 200, 300, 400, 500) valid. No production behavior or lifecycle invariant was weakened.
- Prevention: when test cases vary snapshot timestamps, validate the full timeline (creation <= dispatch <= update) after every `copy`; do not treat Kotlin data-class `copy` as bypassing constructor invariants.
- Status: `CORRECTED_PENDING`. New exact-SHA CI and instrumentation results are required before closure. The earlier instrumentation pass does not clear the JVM failure.
- PR #1 remains open, Draft and unmerged.


## Handoff — terminal history fixture validation closed — 2026-12-25

- Current branch HEAD at this handoff: `50fb0d8f19ee7fca872b8b4d79079de9087cd4a4` (documentation-only commits follow the validated code candidate).
- Corrected code candidate: `8d58abe7ebc21db1528194ab2e9236c0cb28a326`.
- Android CI #403 / run `51764569701`: **success** for exact code SHA; full validation passed, including JVM tests, lint, Debug build, shell/KernelSU checks and APK/module artifact uploads.
- Android Instrumentation #87 / run `51764569684`: **success** for the same exact code SHA on API 35 AOSP ATD.
- Docs-only HEAD checks: Android CI #404 / run `51764603243` and Instrumentation #88 / run `51764603222`; both change-detection jobs passed and correctly skipped expensive jobs.
- Earlier CI #402 failure belongs to the pre-correction SHA `995b21d...`; do not attribute it to the corrected candidate. The failure was a test-fixture timestamp invariant violation. Correction changed only test fixture timestamps, not production code or assertions.
- Status: `PREVENTION_CLOSED` for the fixture regression. The recent terminal history remains a read-only projection of existing retained snapshots; no acknowledgement storage, command persistence, retry, replay or permission expansion was added.
- Still pending: OnePlus 9 Pro / crDroid Android 17 device validation, abrupt process-kill timing and the integrated chat-to-launch-to-foreground-verification journey. Do not ask the user to perform device steps while they are unavailable.
- PR #1 remains Draft, open and unmerged. Do not merge without explicit authorization.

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


## Multi-AI collaboration handoff

- Collaboration rules: `docs/process/AI_COLLABORATION_PROTOCOL.md`.
- ChatGPT is the single project coordinator and integration owner; Grok is an independent reviewer/implementer for explicitly bounded work packages.
- Grok's first assignment is read-only onboarding: reconcile current docs with code, audit the app-launch path and test evidence, and return a prioritized evidence-based report. No code/PR/doc changes in the first pass.
- Do not run parallel edits on the same files. Consequential changes to security, permissions, privacy, persistence/retention, product direction or autonomy require user approval.
- PR #1 remains Draft and must not be merged without explicit user authorization.


## Chat UI first-use app-launch privacy prompt — validated (2026-12-25)

- Exact code candidate: `756bc88fe6c27f53984e784705a68adbc12350a8`.
- Added instrumentation test `chatComposerShowsFirstUsePrivacyPromptForAnExactInstalledAppWithoutAuthorizingOrLaunching`. It submits the current app's exact installed launcher label through the real chat composer, verifies the first-use privacy dialog title and Usage Access explanation in the active accessibility tree, and confirms the prompt-pending marker is set while the settings-handoff marker remains clear. The test does not press any consent button.
- Android CI #438 (run `51783876502`) passed exact SHA, including JVM unit tests, Android Lint, Debug build, Shell/KernelSU checks and artifact uploads.
- Android Instrumentation #122 (run `51783876522`) passed exact SHA on API 35 AOSP ATD. The emulator completed 33 instrumentation tests; Gradle reported `BUILD SUCCESSFUL`; result artifact ID `17847729253` was uploaded.
- Combined with the unknown-target rejection test, this adds UI-level coverage for both the fail-closed unknown-name route and the unique exact-name first-use explanation route. It does not validate the user's subsequent choice, authorization grant, actual launch, foreground observation, or full end-to-end success.
- Disposition: `PREVENTION_CLOSED` for the tested prompt-entry behavior only. Successful authorized app launch and OnePlus 9 Pro / crDroid Android 17 validation remain pending.
- The collaboration protocol was added in `docs/process/AI_COLLABORATION_PROTOCOL.md`; Grok's initial task is read-only onboarding and independent audit. Documentation/process changes do not alter application behavior.
- PR #1 remains open, Draft and unmerged.


### 2026-12-26 — first-use dialog title assertion correction

The instrumentation candidate `726d964cf3727912e74dffd163752b92cc094378` did not compile: `AlertDialog.title` is not exposed by the SDK API used here. Both CI and instrumentation stopped at `compileDebugAndroidTestKotlin`; no emulator test result exists for that candidate. Corrected the test in `d4fba8fe1b34525f0e3eeb499e65b590f45d7271` to locate the visible title TextView in the retained dialog's public `window.decorView` using the existing test helper. The Usage Access message remains checked through public `android.R.id.message`. Exact-SHA validation is pending. Full-PR-diff change detection is confirmed to launch downstream validation jobs. Keep PR #1 Draft/open/unmerged.


### 2026-12-26 — first-use Usage Access suite passed

Exact head `da32783e290775e64f3099b317b0e2a93975a229` passed Android CI (`51815771475`) and API 35 AOSP ATD Instrumentation (`51815771455`). Instrumentation executed 34 tests with 0 failures, 0 errors and 0 skipped. JUnit confirms the real AlertDialog privacy-prompt test and the real neutral-button cancellation test both passed on this same candidate. Related app resolution/dispatch, Usage Access denial/revocation, settings-return, Activity-recreation and no-replay tests also passed. This closes the recent instrumentation compile/assertion regression. It is emulator evidence only: real OnePlus 9 Pro permission/settings behavior and foreground observation remain unverified until device access. Do not claim the target app's internal task is completed merely from launch/foreground evidence. PR #1 stays Draft/open/unmerged.


### Next focused test — post-settings confirmation

The post-settings confirmation predicate has unit coverage, and production `onResume` asks again before resuming the in-memory app-launch command. The current 34-test API 35 Instrumentation suite does not yet click the actual return-dialog Cancel / Continue buttons or prove dispatch remains zero until the second confirmation. Next, add narrow coverage for the no-Usage-Access return path first (Cancel and Continue without verification), then the granted path if emulator permission control is reliable. Verify cancel=zero dispatch, continue=exactly one dispatch, and recreation=never replay. Avoid broad test seams or architecture expansion. This remains distinct from later real-device validation.


### 2026-12-26 — first-use and post-settings dialog lifecycle cleanup passed

- Exact validated code candidate: `022d6899dafb8283f90c7fbe274a36c9156e35c0`.
- Android CI run `51824650177`: success; full-PR-diff detection selected validation, and lint, JVM tests, Debug build, shell checks, KernelSU module validation and artifact uploads passed.
- Android Instrumentation run `51824650203`: success on API 35 AOSP ATD; JUnit XML: **37 tests, 0 failures, 0 errors, 0 skipped**.
- Coverage includes real first-use privacy prompt entry, explicit dialog-dismissal assertion after ActivityScenario close, post-settings Cancel (zero dispatch), Continue (exactly one dispatch), and recreation without replay.
- Production `onDestroy()` now dismisses and clears both dialog references. Artifact `17864410062` was inspected across all per-test Logcat files; no `WindowLeaked` or leaked-window signature was found.
- This supersedes the earlier “Next focused test — post-settings confirmation” item: that UI coverage is now implemented and validated.
- Evidence is API 35 emulator-only. OnePlus 9 Pro / crDroid Android 17 behavior and successful completion of any task inside a launched target app remain unverified. PR #1 stays Draft/open/unmerged.


### 2026-12-26 — first-use Continue without verification passed

- Exact code head `ccde9fd5c4c25c73220f53ba5dab836021e2479d` passed Android CI run `51826122742` and API 35 AOSP ATD Instrumentation run `51826122696`.
- JUnit artifact `17864557174`: 38 tests, 0 failures, 0 errors, 0 skipped. The added `continuingFirstUsePromptWithoutVerificationDispatchesOnceAndReportsUnverifiedLaunch` test is explicitly present and passed.
- The real chat-composer path verifies no dispatch before choice, one dispatch after “Continue, but don't verify”, verification remains disabled, and final user feedback explicitly says foreground entry was not independently confirmed.
- All 40 per-test output/logcat text files were checked; no `WindowLeaked` signature was found.
- This closes only that first-use branch on API 35 AOSP ATD. It is not OnePlus 9 Pro validation, not proof of positive foreground observation, and not proof of an in-app task completing. PR #1 remains Draft/open/unmerged.


### 2026-12-26 — positive Usage Access foreground observation passed

- Exact candidate: 60c6309211c4fd0955b1f7c19d22a38e6ae44693.
- Android CI run 51828578965: success, including shell/KernelSU checks, Lint, JVM tests, Debug build and APK/module artifact uploads.
- API 35 AOSP ATD Instrumentation run 51828579000: success; JUnit artifact 17865297277 reports 39 tests, 0 failures, 0 errors, 0 skipped.
- The new positive test grantedUsageAccessObservesTheRealForegroundHomePackage passed. It grants Usage Access for the test, starts the system HOME activity, and requires the production AppForegroundObserver to observe the actual expected package's foreground event after the dispatch timestamp. The app-op is restored in cleanup.
- The earlier failure on c034abfbd87575521dd7c7ba6261ffdb0b292df6 was caused by assuming ATD had a resolvable Settings activity; the test never reached its positive observer assertion. The corrected fixture uses HOME without weakening the observer assertion.
- All 41 per-test Logcat text files were inspected; no WindowLeaked signature was found.
- This closes positive UsageEvents observation on API 35 AOSP ATD only. It does not establish OnePlus 9 Pro / crDroid Android 17 behavior or prove that an in-app target task completed. The integrated real-device workflow remains pending. PR #1 remains Draft/open/unmerged.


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

### 2026-12-26 — authorization challenge cleanup implementation candidate

- Found that `AuthorizedTaskCoordinator` could cancel a task while leaving its Broker confirmation challenge pending until the 60-second TTL.
- This also occurred when the user-approved confirmation was followed by a failed/stale Root preflight: Broker correctly retained the challenge for retry, but this coordinator terminates the task and has no retry path.
- Candidate `28953c1cf7dc66ebdc9f6ecd2e6971ef033ed9d3` adds synchronized Broker challenge cancellation, Gate forwarding, and coordinator cleanup on every abandoned/non-granted confirmation branch.
- Broker's direct retry behavior remains intact; a challenge is revoked only when the coordinator abandons the task.
- Added regressions for 130 repeated denials, cancellation invalidating a challenge, and Root-preflight failure not leaking capacity.
- No risk taxonomy, approval provenance, UI, permission or dispatch semantics changed.
- Exact-SHA Android CI and instrumentation status are not yet confirmed. This candidate remains unvalidated; PR #1 remains Draft/open/unmerged.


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


## Next handoff: Broker challenge approval provenance (2026-12-26)

Static audit found that Broker challenges are operation-bound internally, but approval is still represented at the call boundary by `approveSensitiveAction: Boolean` and `confirm(challengeId, approved: Boolean, ...)`. The production logcat capture dialog does require an explicit positive user click, but that click occurs before task creation, Root preflight and challenge creation; it is not represented by a one-shot credential bound to the resulting challenge/task/step/arguments.

Next work must introduce a separate process-local sensitive-action approval ticket/proof, issued only inside the positive confirmation callback, then bound to the fresh task, step and exact Broker challenge. Replace raw Boolean approval at coordinator/Broker boundaries with typed proof consumption. Do not reuse AI proposal tickets, and never treat Usage Access consent as action approval. Preserve the existing Broker standalone Root-preflight retry semantics and the coordinator's challenge cleanup when it abandons a task. Test mismatch, expiry, replay, cancellation, process-session isolation, Root retry and policy provenance. Also add instrumentation proving restored tasks cannot be reauthorized by a fresh runtime and takeover uses a new task identity.

No production code changed in this audit slice. Capability risk levels and AI eligibility remain unchanged; PR #1 must remain Draft/open/unmerged.


## Handoff: typed sensitive-action proof is wired; validate current head next (2026-12-26)

Working branch head at this note: `d46c02116fbb8f7e041642103be24a6ff4951a59`.

The system-log capture confirmation callback now issues a process-local `SensitiveActionApprovalTicket`. The coordinator binds it to the fresh task + step + Broker challenge; the Broker requires a `BrokerChallengeApprovalProof` and consumes it through the registry against the exact stored request. There is no longer a Boolean approval parameter at the coordinator/Broker call boundary. AI proposal approval remains a separate proof type. Usage Access remains unrelated to action approval. Root preflight is checked before proof consumption so standalone Broker retry remains possible; coordinator abandonment cancels challenges and revokes proofs.

Task IDs now include a UUID to prevent a timestamp/sequence collision across process restarts. Added a runtime-restart instrumentation test for old-task non-reauthorization and distinct takeover task identity.

**Important validation qualification:** Android CI run `51856714900` targeted older SHA `267c7c8...` and failed one unit test due to the test's synthetic Root evidence clock not matching the Broker's default elapsed-realtime clock. Production compilation completed. The test fixture was corrected afterward (`d46c021...` is later than the failing run); current-head CI must be observed before declaring the change validated. Instrumentation run `51856714924` targets the same old SHA and was still in progress at last check. PR #1 must remain Draft/open/unmerged.

Next: verify CI and emulator runs against the current PR head; fix any failures. Then review the new restored-task/takeover instrumentation and add/verify any missing Activity recreation/process-loss regression for pending approval credentials. Only after all tests pass should sensitive-action authorization be described as complete. Do not change capability risk levels or AI allowlist yet.
