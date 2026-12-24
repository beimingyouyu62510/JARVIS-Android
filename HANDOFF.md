# JARVIS-Android — session handoff

> **Read this file first.** This is the short continuation guide, not a second project history. For current implementation and validation facts, use [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md). For process decisions, use the [Autonomous Evolution Batch Log](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md).

## Live continuation state — 2026-12-25

- **Repository:** `beimingyouyu62510/JARVIS-Android`.
- **Main:** documentation checkpoint; product candidate remains isolated and unmerged.
- **Active product branch:** `work/ai-transcript-process-recovery`, latest candidate `50856fa3115ce3c3236ed451ad29bf716444575e`; baseline `b7ced66d1f721c32a0b80ae1a0247caddcbce6be`.
- **Branch contents:** idempotent AI proposal transcript presentation, process-session-aware interruption recovery, first-use Usage Access explanation/choice, safe settings-return lifecycle handling, three deterministic app-launch pipeline tests, and Activity recreation regression coverage.
- **Validation:** previous candidate `b9e1ce0` passed Android CI #350, including all JVM tests, lint, Debug build, AndroidTest compilation and artifacts. API 35 instrumentation #35 ran 29 tests: 27 passed, 2 failed because tests hard-coded an app label that differs from the installed manifest label. Current candidate `50856fa` fixes the test fixture by reading the installed label dynamically; rerun CI/instrumentation for this SHA. OnePlus 9 Pro device validation remains pending.
- **Current phase:** complete the first narrow app-launch vertical slice. The ten-round engineering-efficiency phase is finished; do not add process overhead without evidence of a delivery bottleneck.
- **Safety:** no expansion of Root, Accessibility, permissions, data collection, background sensing, release/signing or autonomous action authority without the required explicit approval.

## Next safe action

1. Run Android CI and API 35 instrumentation against exact candidate SHA `50856fa3115ce3c3236ed451ad29bf716444575e`; the previous SHA already passed JVM/CI validation.
2. After instrumentation passes, exercise first-use dialog interaction and actual system-settings handoff.
3. Finish integration coverage from chat/AI proposal and explicit review through authorization, platform launch, and independent foreground evidence. The new JVM pipeline tests cover planner/dispatcher → authorization → task completion only; they are not full UI-to-platform E2E tests.
4. Validate separately on OnePlus 9 Pro / crDroid Android 17. AOSP instrumentation does not prove OEM event delivery.
5. Keep no-access, denied/revoked access, ambiguous target, launch failure, timeout, and process interruption on conservative non-success paths. Never replay a command lost during settings handoff.

## Source-of-truth rules

- **Current code, implementation status, blockers and validation:** [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).
- **Current product gaps:** [PRODUCT_GAPS.md](PRODUCT_GAPS.md).
- **Meaningful process decisions:** [docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md).
- **Durable technical decisions:** numbered ADRs in [docs/decisions/](docs/decisions/).
- **Historical notes:** archived handoff history and dated audits. Never treat an old checkpoint as live merely because it appears later in an old chronological note.
- If sources conflict, fetch live repository state and exact-SHA evidence; do not guess or silently reconcile contradictory facts.


## Latest validation handoff — 2026-12-25

- Android CI #350 (`51668395541`) passed for `b9e1ce0dce79c94b0d40141b8fa071de84246510`.
- API 35 instrumentation #35 (`51668594041`) ran 29 tests: 27 passed, 2 failed due to a hard-coded test app label (`JARVIS Android`) not matching the installed app label (`JARVIS`). The test now reads the actual installed label.
- Current branch head is `50856fa3115ce3c3236ed451ad29bf716444575e`. The test-only correction is not yet validated. No PR/merge; physical OnePlus 9 Pro validation remains pending.
