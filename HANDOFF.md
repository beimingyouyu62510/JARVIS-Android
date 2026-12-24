# JARVIS-Android — session handoff

> Read this file first. It is the short continuation guide, not a second project history. For current implementation and validation facts, use [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).

## Live continuation state — 2026-12-25

- **Repository:** `beimingyouyu62510/JARVIS-Android`.
- **Branch:** `work/ai-transcript-process-recovery`.
- **Current validated product code:** `a459a61d1587cb1608e0c5775e454625265057a6`.
- **Android CI #369** (run ID `51681531201`): passed for the exact SHA.
- **Android Instrumentation #53** (run ID `51681531202`): passed for the exact same SHA on API 35 AOSP ATD emulator; test-report upload also passed.
- **PR #1:** [Validate AI transcript process recovery](https://github.com/beimingyouyu62510/JARVIS-Android/pull/1), open, Draft and not merged. Passing checks do not imply merge approval.
- **Device validation:** OnePlus 9 Pro / crDroid Android 17 remains pending; do not infer device behavior from emulator results.
- **Current product phase:** complete the first app-launch vertical slice. The full chat-to-platform-to-evidence-to-user-feedback journey is not yet proven. The 10-round engineering-efficiency foundation is complete; do not reopen it without a concrete bottleneck.

## Next safe actions

1. Trace the full chat → AI review → authorization → exact target resolution → Usage Access choice → Intent launch → foreground evidence → user feedback flow, especially lifecycle state when preflight rejects a target.
2. Add Activity-level tests for suppressing the Usage Access prompt on unknown/ambiguous targets only if stable and non-brittle.
3. Close the small first-use Usage Access cancellation-feedback gap, then perform separate OnePlus 9 Pro validation and record actual device evidence.
4. Avoid broad MainActivity rewrites, new Gradle modules, global event bus or generic automation framework.

## Source-of-truth rules

- **Current implementation, blockers and validation:** [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).
- **Architecture contracts:** [ARCHITECTURE.md](ARCHITECTURE.md), plus the actual source and relevant ADRs.
- **Durable engineering rules:** [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md) and the existing strategy documents.
- **Process decisions and failure learning:** [Autonomous Evolution Batch Log](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md).
- **Historical notes:** archived handoff history and dated audits are historical only.
- Before any code change, fetch the live branch and verify its exact head SHA. Attribute every CI result to its actual event and exact head SHA. Do not merge the product PR merely because Actions passed; validation and merge authorization are separate.
