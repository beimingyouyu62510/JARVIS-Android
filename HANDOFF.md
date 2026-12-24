# JARVIS-Android — session handoff

> **Read this file first.** It is the short continuation guide, not a second project history. For current implementation and validation facts, use the latest **Authoritative current checkpoint** at the top of [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md). For decisions and process-round evidence, use the [Autonomous Evolution Batch Log](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md). Older handoff notes are preserved verbatim in [HANDOFF_HISTORY_2026-12-25.md](docs/archive/HANDOFF_HISTORY_2026-12-25.md) and are historical only.

## Live continuation state — 2026-12-25 (product delivery resumed)

- **Repository:** `beimingyouyu62510/JARVIS-Android`, branch `main`.
- **Repository sync:** fetch live `main` before any change; the authoritative implementation and validation checkpoint is the top of `DEVELOPMENT_STATE.md`.
- **Last code-bearing main baseline before the lifecycle documentation updates:** `eef59b8a5e6555857f7cdf60f5b9458e795185f8`. Latest code-bearing candidate: `1162485ce12ea5c2da5de559bfec2c80aa31a10e` (async AI transcript-placeholder cleanup plus three JVM regression tests).
- **Validation:** the three new JVM tests have not yet been executed; no exact-SHA consolidated CI is recorded for `1162485`. Latest successful Android CI #349 tested older SHA `de878fb463d390939d77e1979674af91cb417609`. Do not call this candidate build-verified. OnePlus 9 Pro runtime checks remain separate and pending.
- **Current phase:** the 10-round engineering-efficiency foundation is complete. No further process-improvement phase is planned unless a concrete delivery bottleneck justifies one.
- **Product batch:** the separate unvalidated branch `work/ai-transcript-process-recovery` is at `7b74a01cc49fd9a9c4f8e37744bea0afdacd3cfa`. It contains request-ID-idempotent proposal presentation, process-session-aware stale transcript reconciliation, first-use Usage Access explanation/choice, and safe recovery when the app Activity/process is recreated during the system-settings visit. Three consent-policy JVM tests were added; together with the eight transcript tests, eleven focused tests are pending. No build, test run, PR or CI has been triggered.
- **Validation:** the branch's eleven focused JVM tests (eight ChatTranscriptMessages and three consent-policy cases) are not yet executed. Do not merge or claim validation until focused tests and exact-SHA Android CI pass. Keep OnePlus 9 Pro device evidence separate.
- **Safety:** no expansion of Root, Accessibility, permissions, data collection, background sensing, release/signing or autonomous action authority without the required explicit approval.

## Next safe action

1. Review the complete branch diff and close any static-review issues; then run the eight focused JVM tests and exact-SHA consolidated Android CI at the next agreed batch boundary. Do not trigger a build just for documentation changes.
2. After fast CI, validate Activity recreation and process-death behavior on API 35 instrumentation where feasible; keep emulator and OnePlus 9 Pro evidence distinct.
3. Review and test the first-use consent flow, especially grant/deny/return, Activity recreation, and process death. A pending app-launch command is never replayed after Activity/process recreation; the user is told to issue it again. Declining Usage Access must not block app launch, but the outcome remains explicitly unverified.
4. Complete the narrow app-launch vertical slice: exact installed-app resolution, explicit review/authorization, launch, then independent package-filtered foreground evidence.
5. Ambiguous app resolution blocks launch. Missing/revoked access or inconclusive evidence must never be reported as verified success. Do not substitute Root, Accessibility automation or a generic multi-step agent.

## Source-of-truth rules

- **Current code, implementation status, blockers and validation:** latest authoritative checkpoint in `DEVELOPMENT_STATE.md`.
- **Meaningful process decisions and 10-round evidence:** `docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md`.
- **Bilingual engineering overview:** `ENGINEERING_PLAYBOOK.md`. It is a concise entry point, not a competing detailed policy.
- **Durable engineering rules:** `docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md` and `docs/strategy/AUTONOMOUS_EVOLUTION_OPERATING_PROTOCOL.md`.
- **Durable technical decisions:** numbered ADRs in `docs/decisions/`.
- **Historical notes:** archived handoff history and dated audits. Never treat an old checkpoint as live merely because it appears later in an old chronological note.
- If these sources conflict, re-fetch live `main`, inspect the latest DEVELOPMENT_STATE checkpoint and relevant exact-SHA evidence; do not guess or silently reconcile contradictory facts.
