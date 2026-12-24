# JARVIS-Android — Current Product Gaps

> This is the live gap register, not a chronological work log. Historical gap snapshots are preserved in [PRODUCT_GAPS_HISTORY_2026-12-25.md](docs/archive/PRODUCT_GAPS_HISTORY_2026-12-25.md). Current implementation and validation facts are owned by [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).

## P0 — First real user workflow is not yet proven end to end

- [ ] Complete the narrow app-launch vertical slice: user names one installed app; JARVIS resolves it unambiguously; presents the exact target; receives explicit user review; launches only that app; independently confirms target-package foreground entry before reporting verified success.
- [ ] First-use Usage Access consent explanation/choice and safe interrupted-settings recovery are implemented on the isolated, unvalidated branch `work/ai-transcript-process-recovery` at `7b74a01cc49fd9a9c4f8e37744bea0afdacd3cfa`. Eleven focused JVM tests are added but not yet run; review and exact-SHA validation are required before merge.
- [ ] If the user declines Usage Access, app launch remains available as dispatch-only and the result must clearly say foreground entry was not independently confirmed. If access is revoked or evidence is unavailable/inconclusive, never claim verified success; leave the task NEEDS_ATTENTION and hand off the uncertainty.
- [ ] Add integration-level coverage across chat input → AI proposal → review → authorization → launch → foreground evidence. Existing component tests do not establish this end-to-end behavior.
- [ ] Perform separate OnePlus 9 Pro / crDroid Android 17 validation. API 35 AOSP emulator evidence is not a substitute for target-device behavior.

## P1 — AI transcript and process lifecycle consistency

- [~] Implemented on the isolated, unvalidated branch `work/ai-transcript-process-recovery` (head `7b74a01cc49fd9a9c4f8e37744bea0afdacd3cfa`): request-ID-idempotent proposal summaries while rebuilding the review card; process-session-aware interruption of stale pending/review transcript state; no proposal persistence or replay.
- [x] Added five additional deterministic JVM regression cases alongside the three existing transcript-placeholder tests (eight focused tests total). Source-level review only; tests have not run.
- [ ] Run all eight focused JVM tests and exact-SHA Android CI before merging. Main's existing code candidate `1162485ce12ea5c2da5de559bfec2c80aa31a10e` still has no exact-SHA CI evidence; CI #349 tested older SHA `de878fb463d390939d77e1979674af91cb417609`.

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
