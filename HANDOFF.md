# JARVIS-Android — session handoff

> Read this file first. It is the short continuation guide, not a second project history. For current implementation and validation facts, use the authoritative checkpoint in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).

## Live continuation state — 2026-12-25

- **Repository:** `beimingyouyu62510/JARVIS-Android`.
- **Current candidate branch:** `work/ai-transcript-process-recovery`.
- **Code candidate validated:** `50856fa3115ce3c3236ed451ad29bf716444575e`.
- **PR #1:** [Validate AI transcript process recovery](https://github.com/beimingyouyu62510/JARVIS-Android/pull/1), still open and draft; not merged.
- **Exact-SHA validation:** Android CI #354 succeeded; Android Instrumentation #38 succeeded on the API 35 emulator. See DEVELOPMENT_STATE.md for the evidence boundary and run IDs.
- **Device validation:** OnePlus 9 Pro is still pending; do not infer device behavior from emulator results.
- **Current phase:** finish the module dependency/contract audit, then continue the first real app-launch vertical slice. The 10-round engineering-efficiency foundation is complete; do not reopen it without a concrete bottleneck.

## Next safe actions

1. Continue the architecture audit from the actual code, not from stale historical notes. Confirm module ownership, call direction, task identity contracts, lifecycle/persistence boundaries, and execution/evidence separation.
2. Resolve the documented open question around the meaning and authorization contract of the `app.launch` capability before changing policy behavior.
3. Keep the first workflow narrow: user names one installed app; JARVIS resolves it unambiguously, obtains the required review/authorization, launches only that target, and reports foreground entry only with independent package-filtered evidence.
4. Extract Activity orchestration only where it directly supports this vertical slice. Avoid a broad MainActivity rewrite, new Gradle modules, global event bus or generic automation framework.
5. Validate the exact resulting SHA. Keep Android CI, emulator instrumentation and OnePlus 9 Pro device evidence distinct.

## Source-of-truth rules

- **Current implementation, blockers and validation:** [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).
- **Architecture contracts:** [ARCHITECTURE.md](ARCHITECTURE.md), plus the actual source and relevant ADRs.
- **Durable engineering rules:** [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md) and the existing strategy documents.
- **Process decisions and failure learning:** [Autonomous Evolution Batch Log](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md).
- **Historical notes:** archived handoff history and dated audits are historical only.
- Before any code change, fetch the live branch and verify its exact head SHA. Attribute every CI result to the workflow event and exact head SHA. Do not merge the product PR merely because Actions passed; validation and merge authorization are separate.
