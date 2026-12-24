# JARVIS-Android — Current Product Gaps

> This is the live gap register, not a chronological work log. Current implementation and validation facts are owned by [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).

## P0 — First real user workflow is not yet proven end to end

- [ ] Complete the narrow app-launch vertical slice: user names one installed app; JARVIS resolves it unambiguously; presents the exact target; receives explicit user review; launches only that app; independently confirms target-package foreground entry before reporting verified success.
- [ ] First-use Usage Access explanation/choice and safe interrupted-settings recovery are implemented on the isolated, unvalidated branch `work/ai-transcript-process-recovery` at `50856fa3115ce3c3236ed451ad29bf716444575e`. The command is never persisted or replayed after Activity/process recreation.
- [~] Added three deterministic JVM pipeline tests for local planning/dispatch, canonical authorization, task completion and foreground-evidence outcomes. They cover verified success, dispatch-only NEEDS_ATTENTION, and ambiguous-target failure. They do not cover the full chat/AI proposal/review/UI-to-platform path. The previous candidate passed JVM/CI; API 35 instrumentation had two test-fixture failures, corrected in the current candidate but not yet rerun.
- [ ] Run exact-SHA Android CI and API 35 instrumentation for current candidate `50856fa3115ce3c3236ed451ad29bf716444575e` before merging. The previous candidate's JVM/CI passed; two instrumentation test-fixture failures were corrected and await rerun. Keep OnePlus 9 Pro / crDroid Android 17 validation separate.
- [ ] If the user declines Usage Access, app launch remains available as dispatch-only and the result must clearly say foreground entry was not independently confirmed. If access is revoked or evidence is unavailable/inconclusive, never claim verified success; leave the task NEEDS_ATTENTION and hand off the uncertainty.
- [ ] Add integration-level coverage across chat input → AI proposal → review → consent → authorization → launch → foreground evidence.
- [ ] Perform separate OnePlus 9 Pro / crDroid Android 17 validation. API 35 AOSP emulator evidence is not a substitute for target-device behavior.

## P1 — AI transcript and process lifecycle consistency

- [~] Implemented on the isolated, unvalidated branch `work/ai-transcript-process-recovery` (head `50856fa3115ce3c3236ed451ad29bf716444575e`): request-ID-idempotent proposal summaries while rebuilding the review card; process-session-aware interruption of stale pending/review transcript state; no proposal persistence or replay.
- [x] Added five additional deterministic JVM regression cases alongside the three existing transcript-placeholder tests (eight focused tests total). Source-level review only; tests have not run.
- [ ] Run all eight focused transcript tests and exact-SHA Android CI before merging.

## P2 — UI acceptance and maintainability

- [ ] Verify the implemented 115% first-install typography default and 90–140% scale range with exact-SHA CI and physical-device review; check Chinese/English clipping, row collisions, composer overlap, navigation truncation and keyboard behavior.
- [ ] Review the Liquid Glass-inspired UI, contrast, scrolling, insets and adaptive launcher icon on OnePlus 9 Pro. Current implementation is not device-accepted.
- [ ] Keep MainActivity.kt maintainability debt visible (approximately 1,400 lines). Defer broad extraction until the first workflow is stable; then split along demonstrated responsibilities with focused tests.

## P3 — Deferred product/release work (not blockers for the first slice)

- [ ] Decide the repository LICENSE with the user; do not select a license or imply permissions on the user's behalf.
- [ ] Plan a second real daily workflow only after app launch is stable. Do not start generic multi-step cross-app automation or Accessibility execution prematurely.
- [ ] General semantic completion verification remains unsolved: app foreground entry proves only that the app entered foreground, not that an in-app task completed.
- [ ] Review GitHub Actions Node.js/action deprecation warnings during a deliberate workflow-maintenance batch; they are maintenance warnings, not evidence of current build failure.
- [ ] Consider separating manual validation from prerelease publication and preventing overlapping manual runs from cancelling each other when the CI workflow is next intentionally changed.

## Explicit non-goals for this batch

- No broad MainActivity rewrite, framework migration, dashboard, extra process tracker, generic agent abstraction, Root expansion, Accessibility automation, background sensing expansion, or permission broadening.
- No build/CI run is implied by editing this register. Validation status must come from the exact code SHA and observed run result.


- [~] Post-settings confirmation now requires a still-pending launch, a live in-memory command, and no already-visible confirmation. Explicit continue/cancel/dismissal closes the handoff; a command lost during Activity recreation is reported, never replayed. One policy regression test and two Activity instrumentation cases were added. All remain unexecuted.


- [ ] Static review correction on candidate `b9e1ce0dce79c94b0d40141b8fa071de84246510`: the post-settings confirmation now captures a non-null command before callback use, avoiding the nullable-to-non-null Kotlin type mismatch. This source correction is not build-verified; exact-SHA CI remains required.


## Latest validation correction — 2026-12-25

- Previous candidate `b9e1ce0dce79c94b0d40141b8fa071de84246510` passed Android CI #350, including the JVM suite and AndroidTest compilation.
- API 35 instrumentation #35 executed 29 tests: 27 passed; two `AndroidCapabilityAdapterInstrumentedTest` cases failed because they assumed the app label was `JARVIS Android`, while the manifest installs it as `JARVIS`.
- Both tests now obtain the actual installed label from PackageManager. Current candidate `50856fa3115ce3c3236ed451ad29bf716444575e`; rerun exact-SHA CI/instrumentation before treating the correction as validated.
