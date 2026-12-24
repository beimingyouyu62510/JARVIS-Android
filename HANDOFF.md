# JARVIS-Android — session handoff

> **Read this file first.** It is the short continuation guide, not a second project history. For current implementation and validation facts, use the latest **Authoritative current checkpoint** at the top of [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md). For decisions and process-round evidence, use the [Autonomous Evolution Batch Log](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md). Older handoff notes are preserved verbatim in [HANDOFF_HISTORY_2026-12-25.md](docs/archive/HANDOFF_HISTORY_2026-12-25.md) and are historical only.

## Live continuation state — 2026-12-25 (product delivery resumed)

- **Repository:** `beimingyouyu62510/JARVIS-Android`, branch `main`.
- **Repository sync:** fetch live `main` before any change; the authoritative implementation and validation checkpoint is the top of `DEVELOPMENT_STATE.md`.
- **Last code-bearing main baseline before the lifecycle documentation updates:** `eef59b8a5e6555857f7cdf60f5b9458e795185f8`. Latest code-bearing candidate: `1162485ce12ea5c2da5de559bfec2c80aa31a10e` (async AI transcript-placeholder cleanup plus three JVM regression tests).
- **Validation:** the three new JVM tests have not yet been executed; no exact-SHA consolidated CI is recorded for `1162485`. Latest successful Android CI #349 tested older SHA `de878fb463d390939d77e1979674af91cb417609`. Do not call this candidate build-verified. OnePlus 9 Pro runtime checks remain separate and pending.
- **Current phase:** the 10-round engineering-efficiency foundation is complete. No further process-improvement phase is planned unless a concrete delivery bottleneck justifies one.
- **Product batch:** transcript-placeholder fix is committed but validation-pending. Preserve the existing consolidated-CI policy; run focused checks and exact-SHA CI when the coherent product batch is ready, or earlier if a real risk/blocker requires it.
- **Safety:** no expansion of Root, Accessibility, permissions, data collection, background sensing, release/signing or autonomous action authority without the required explicit approval.

## Next safe action

1. At the next coherent product-batch boundary, run the three focused JVM regression tests added in `1162485ce12ea5c2da5de559bfec2c80aa31a10e`, then consolidated Android CI against the exact resulting code SHA. Keep OnePlus 9 Pro device evidence separate.
2. Before the app-launch vertical slice, add process-session-aware transcript recovery: on OS process-death restoration only, replace stale AI planning/review messages; normal Activity recreation must retain the live process-owned request. Never persist or replay an executable proposal.
3. Implement one narrow vertical slice: user requests opening a specifically named installed app; JARVIS obtains explicit review/authorization, launches only that app, and reports foreground entry only after independent package-filtered evidence.
4. If Usage Access/opt-in is unavailable, the app cannot be resolved unambiguously, or foreground evidence is inconclusive, stop and hand control to the user. Do not substitute Root, Accessibility automation or a generic multi-step agent.

## Source-of-truth rules

- **Current code, implementation status, blockers and validation:** latest authoritative checkpoint in `DEVELOPMENT_STATE.md`.
- **Meaningful process decisions and 10-round evidence:** `docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md`.
- **Bilingual engineering overview:** `ENGINEERING_PLAYBOOK.md`. It is a concise entry point, not a competing detailed policy.
- **Durable engineering rules:** `docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md` and `docs/strategy/AUTONOMOUS_EVOLUTION_OPERATING_PROTOCOL.md`.
- **Durable technical decisions:** numbered ADRs in `docs/decisions/`.
- **Historical notes:** archived handoff history and dated audits. Never treat an old checkpoint as live merely because it appears later in an old chronological note.
- If these sources conflict, re-fetch live `main`, inspect the latest DEVELOPMENT_STATE checkpoint and relevant exact-SHA evidence; do not guess or silently reconcile contradictory facts.
