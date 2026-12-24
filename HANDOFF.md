# JARVIS-Android — session handoff

> Read this file first. It is the short continuation guide, not a second project history. For current implementation and validation facts, use the authoritative checkpoint in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).

## Live continuation state — 2026-12-25

- **Repository:** `beimingyouyu62510/JARVIS-Android`.
- **Branch:** `work/ai-transcript-process-recovery`.
- **Current code candidate:** `c48b1203e57b5a3455b29584d852d54866ad9b77`.
- **PR #1:** [Validate AI transcript process recovery](https://github.com/beimingyouyu62510/JARVIS-Android/pull/1), open, draft, mergeable and not merged.
- **Android CI #358:** passed for the exact code candidate.
- **Android Instrumentation #42:** still running for the exact code candidate at the last checkpoint. Do not infer success before checking the run and report.
- **Device validation:** OnePlus 9 Pro is still pending; do not infer device behavior from emulator results.
- **Current product phase:** complete the first app-launch vertical slice. The 10-round engineering-efficiency foundation is complete; do not reopen it without a concrete bottleneck.

## Next safe actions

1. Check Instrumentation #42 result for exact code SHA `c48b1203e57b5a3455b29584d852d54866ad9b77`.
2. Fix the confirmed ordering issue: exact installed-app resolution must happen before the optional first-use Usage Access prompt. Revalidate the same package/label before dispatch.
3. Add focused regression coverage for unknown/ambiguous targets, multi-word labels, consent choices, dispatch and uncertain verification.
4. Extract Activity orchestration only where it directly supports this workflow. Avoid broad MainActivity rewrites, new Gradle modules, global event bus or generic automation framework.
5. Validate the exact resulting code SHA. Keep Android CI, emulator instrumentation and OnePlus 9 Pro device evidence distinct.

## Source-of-truth rules

- **Current implementation, blockers and validation:** [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).
- **Architecture contracts:** [ARCHITECTURE.md](ARCHITECTURE.md), plus the actual source and relevant ADRs.
- **Durable engineering rules:** [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md) and the existing strategy documents.
- **Process decisions and failure learning:** [Autonomous Evolution Batch Log](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md).
- **Historical notes:** archived handoff history and dated audits are historical only.
- Before any code change, fetch the live branch and verify its exact head SHA. Attribute every CI result to the workflow event and exact head SHA. Do not merge the product PR merely because Actions passed; validation and merge authorization are separate.
