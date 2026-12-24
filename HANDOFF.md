# JARVIS-Android — session handoff

> Read this file first. For the complete current implementation, architecture findings and historical checkpoints, use [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).

## Live continuation state — 2026-12-25

- **Repository:** `beimingyouyu62510/JARVIS-Android`.
- **Branch:** `work/ai-transcript-process-recovery`.
- **Latest branch HEAD:** `98699627d3c144bb06808d707308f823610e0615` (workflow-only changes after the validated product candidate).
- **Validated product code candidate:** `e4aa93b1877f4267e6ae44278535eb67b29b4b90`.
- **Android CI #373** (run ID `51683213533`): success for exact product candidate `e4aa93b...`.
- **Android Instrumentation #57** (run ID `51683213517`): success for the same exact product candidate on API 35 AOSP ATD; instrumentation report upload succeeded.
- **Instrumentation #55** (run ID `51683137165`): also passed for source-equivalent product commit `e8f55b7...`; later `e4aa93b` changed workflow filtering only.
- **Workflow-only validation:** Android CI #375 (run ID `51684289871`) and Instrumentation #59 (run ID `51684289921`) both completed successfully for `98699627d3c144bb06808d707308f823610e0615`. Each lightweight `changes` job passed and its expensive `validate` / `instrumentation` job was skipped as intended.
- **PR #1:** [Validate AI transcript process recovery](https://github.com/beimingyouyu62510/JARVIS-Android/pull/1), open, Draft and not merged. Passing checks do not imply merge approval.
- **Device validation:** OnePlus 9 Pro / crDroid Android 17 remains pending; do not infer device behavior from emulator results.
- **Product phase:** finish the first app-launch vertical slice. The full chat-to-platform-to-evidence-to-user-feedback journey is not yet proven. The ten-round engineering-efficiency foundation is complete; do not reopen it without a concrete bottleneck.

## Recent completed changes

- First-use Usage Access cancellation now explicitly tells the user that the operation was cancelled, the app was not launched and Usage Access permissions were not changed; it returns to the home view.
- Exact installed-app preflight, in-memory target identity retention and package revalidation before dispatch remain in place.
- CI and instrumentation change detectors now force full validation for PR actions other than `synchronize` and for manual dispatches. For subsequent synchronize commits, only the latest commit is inspected.
- Expensive-job concurrency is scoped to the actual `validate` / `instrumentation` jobs, with `cancel-in-progress: false`. Workflow-only commits do not enter those concurrency groups and do not cancel or replace code validation.
- Workflow-only configuration changes are excluded from the expensive-job relevance regex while remaining included in PR workflow path filters, so the lightweight detector itself is exercised.

## Next safe actions

1. Trace the full chat → AI review → authorization → exact target resolution → Usage Access choice → Intent launch → foreground evidence → user feedback flow, especially task lifecycle state when preflight rejects a target.
2. Add Activity-level tests for suppressing the Usage Access prompt on unknown/ambiguous targets only if stable and non-brittle.
3. Plan and perform separate OnePlus 9 Pro / crDroid Android 17 validation; capture actual device evidence.
4. Keep PR #1 Draft and unmerged. Do not make another build solely for documentation changes.
5. Do not claim full end-to-end completion until real launch, independent foreground evidence and final user feedback are verified together.

## Source-of-truth rules

- **Current implementation, blockers and validation:** [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).
- **Architecture contracts:** [ARCHITECTURE.md](ARCHITECTURE.md), actual source and relevant ADRs.
- **Durable engineering rules:** [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md) and existing strategy documents.
- **Process decisions and failure learning:** [Autonomous Evolution Batch Log](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md).
- Before code changes, fetch the live branch and verify its exact head SHA. Attribute every CI result to its actual event and exact head SHA. Validation and merge authorization are separate.
