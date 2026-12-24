# JARVIS-Android — session handoff

> **Read this file first.** This is the short continuation guide, not a second project history. For current implementation and validation facts, use [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md). For process decisions, use the [Autonomous Evolution Batch Log](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md).

## Live continuation state — 2026-12-25

- **Repository:** `beimingyouyu62510/JARVIS-Android`.
- **Main:** documentation checkpoint; product candidate remains isolated and unmerged.
- **Active product branch:** `work/ai-transcript-process-recovery`, latest candidate `b9e1ce0dce79c94b0d40141b8fa071de84246510`; baseline `b7ced66d1f721c32a0b80ae1a0247caddcbce6be`.
- **Branch contents:** idempotent AI proposal transcript presentation, process-session-aware interruption recovery, first-use Usage Access explanation/choice, safe settings-return lifecycle handling, three deterministic app-launch pipeline tests, and Activity recreation regression coverage.
- **Validation:** 15 focused JVM tests are present (8 transcript, 4 consent policy, 3 app-launch pipeline) plus 2 Activity instrumentation tests; none have run for this candidate. A nullable-command compile-risk in the post-settings dialog callbacks was corrected by capturing a checked non-null command; this correction has not been compiled. No build, consolidated CI, Android 15 instrumentation, or OnePlus 9 Pro device validation has been performed. Do not describe the branch as build-verified.
- **Current phase:** complete the first narrow app-launch vertical slice. The ten-round engineering-efficiency phase is finished; do not add process overhead without evidence of a delivery bottleneck.
- **Safety:** no expansion of Root, Accessibility, permissions, data collection, background sensing, release/signing or autonomous action authority without the required explicit approval.

## Next safe action

1. Run the 15 focused JVM tests and consolidated Android CI against exact candidate SHA `b9e1ce0dce79c94b0d40141b8fa071de84246510`; verify the nullable-command correction compiles.
2. After CI, validate API 35 Usage Access/foreground observer behavior and run the two new Activity lifecycle tests. First-use dialog interaction and actual system-settings handoff still need emulator/device exercise.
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
