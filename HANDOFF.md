# JARVIS-Android — session handoff

> Read this file first. It is the short continuation guide, not a second project history. For current implementation and validation facts, use the authoritative checkpoint in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).

## Live continuation state — 2026-12-25

- **Repository:** `beimingyouyu62510/JARVIS-Android`.
- **Branch:** `work/ai-transcript-process-recovery`.
- **Last validated candidate:** `c48b1203e57b5a3455b29584d852d54866ad9b77` (Android CI #358 and API 35 Instrumentation #42 passed).
- **Current product code:** `4fd4c19f5d08e20ec372518ac96904e181c901c1`; exact app-target preflight now precedes Usage Access consent and package identity is revalidated before dispatch.
- **PR #1:** [Validate AI transcript process recovery](https://github.com/beimingyouyu62510/JARVIS-Android/pull/1), open, draft, mergeable and not merged.
- **Android CI #358:** passed for the exact code candidate.
- **Android Instrumentation #42:** passed for exact code SHA `c48b1203e57b5a3455b29584d852d54866ad9b77`; the newer code still needs its own instrumentation run.
- **Device validation:** OnePlus 9 Pro is still pending; do not infer device behavior from emulator results.
- **Current product phase:** complete the first app-launch vertical slice. The 10-round engineering-efficiency foundation is complete; do not reopen it without a concrete bottleneck.

## Next safe actions

1. Inspect Android CI #363 and API 35 Instrumentation #47 for exact code SHA `4fd4c19f5d08e20ec372518ac96904e181c901c1`; fix any evidenced failure before proceeding.
2. Add Activity-level coverage for no Usage Access prompt on unknown/ambiguous targets if it can be done without brittle UI coupling.
3. Complete the real chat-to-platform app-launch integration audit and keep OnePlus 9 Pro validation separate.
4. Avoid broad MainActivity rewrites, new Gradle modules, global event bus or generic automation framework.

## Source-of-truth rules

- **Current implementation, blockers and validation:** [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).
- **Architecture contracts:** [ARCHITECTURE.md](ARCHITECTURE.md), plus the actual source and relevant ADRs.
- **Durable engineering rules:** [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md) and the existing strategy documents.
- **Process decisions and failure learning:** [Autonomous Evolution Batch Log](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md).
- **Historical notes:** archived handoff history and dated audits are historical only.
- Before any code change, fetch the live branch and verify its exact head SHA. Attribute every CI result to the workflow event and exact head SHA. Do not merge the product PR merely because Actions passed; validation and merge authorization are separate.
