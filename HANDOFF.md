# JARVIS-Android — session handoff

> Read this file first. For the complete current implementation, architecture findings and historical checkpoints, use [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).

## Live continuation state — 2026-12-25

- **Repository / branch:** `beimingyouyu62510/JARVIS-Android` / `work/ai-transcript-process-recovery`.
- **Latest validated product/test candidate:** `3c3f7ea03857eee1b05969faecc1c49aab44cd02` (test-isolation-only follow-up).
- **Android CI #380** (run ID `51685521434`): **success** for exact candidate SHA. Shell/KernelSU checks, Android Lint, JVM tests, Debug build, APK and KernelSU module uploads passed.
- **Android Instrumentation #64** (run ID `51685521401`): **success** for the same exact SHA on API 35 AOSP ATD; 31 instrumentation tests passed and report upload succeeded. The artifact explicitly confirms `TaskRuntimeLifecycleInstrumentedTest.recreatedActivityReportsPendingFirstUsePromptAsInterruptedWithoutReplayingIt` passed.
- Prior candidate `caaf311...` passed CI #377 and Instrumentation #61; workflow-only runs #375/#59 and #378/#379/#63 verified lightweight change detection.
- **PR #1:** open, Draft, not merged. Keep Draft unless the user explicitly authorizes a merge.
- **Device validation:** OnePlus 9 Pro / crDroid Android 17 remains pending. Emulator success is not physical-device evidence.
- **End-to-end boundary:** the full chat UI → review → authorization → real Intent → foreground evidence → user feedback / process recovery journey is not yet validated as one integrated real-device flow.

## Recent completed work

- Exact installed-app preflight, in-memory target identity retention and package revalidation before dispatch remain in place.
- First-use Usage Access cancellation now explicitly says the operation was cancelled, no app was launched and no permission changed.
- A new persistent boolean `app_foreground_verification_prompt_pending` records only that the first-use consent dialog was open. It is synchronously committed before display, cleared on every explicit/cancel exit, and checked on Activity creation. If Activity/process recreation interrupts the prompt, JARVIS reports that the old request was interrupted, the app was not launched and the request will not be replayed.
- The pending command and resolved app target are **not** persisted. This is an interruption notice, not an execution queue.
- The dedicated ActivityScenario recreation regression test is now present and passed in Instrumentation #64 and #66 on API 35 AOSP ATD. Its setup was further isolated before Activity launch in `3c3f7ea`; CI #382 and Instrumentation #66 both passed for that exact SHA. The #66 report records 31 tests, zero failures/errors/skips. Emulator Activity-recreation regression status: `PREVENTION_CLOSED`; real process-kill and OnePlus device behavior remain pending.
- CI change detection forces full validation for PR actions other than `synchronize` and for manual dispatch. Subsequent synchronize commits inspect the latest commit.
- Expensive-job concurrency is scoped to `validate` / `instrumentation`, with `cancel-in-progress: false`; docs/workflow-only commits do not cancel code validation.

## Next safe actions

1. Continue reviewing lifecycle boundaries around the consent dialog and system-settings handoff; do not persist executable commands or app targets.
2. Validate process death, permission denial and inconclusive foreground observation remain distinguishable and never replay actions.
3. Plan and perform OnePlus 9 Pro / crDroid Android 17 validation, recording actual device evidence.
4. Finish the first app-launch vertical slice before broadening to other tasks.
5. Keep PR #1 Draft and unmerged. Documentation-only checkpoints do not need full builds.

## Source-of-truth rules

- **Current implementation, blockers and validation:** [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).
- **Architecture contracts:** [ARCHITECTURE.md](ARCHITECTURE.md), actual source and relevant ADRs.
- **Durable engineering rules:** [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md).
- **Process decisions and failure learning:** [Autonomous Evolution Batch Log](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md).
- Before code changes, fetch the live branch and verify its exact head SHA. Attribute every validation result to its exact SHA. Validation and merge authorization are separate.


## Latest test-isolation follow-up

- Commit `3c3f7ea03857eee1b05969faecc1c49aab44cd02` clears the persisted prompt marker before ActivityScenario launch to isolate the lifecycle regression test from stale state.
- Android CI #382 (`51686434565`) and Instrumentation #66 (`51686434548`) passed for the exact SHA. The uploaded API 35 report explicitly marks the prompt-interruption test passed; 31 tests, zero failures/errors/skips.


## Latest Usage Access handoff durability fix

- Commit `b104f354f0d927eaf873aa9a35591cdb25773d64` changes the two boolean-only system-settings handoff markers (`appForegroundVerificationSetupPending` and `appForegroundVerificationLaunchPending`) from asynchronous `apply()` to synchronous `commit()`, so recovery state is persisted before launching Android settings.
- No executable command or app target is stored. The pending request is still never replayed after process loss.
- Android CI #384 (`51687017102`) and Instrumentation #68 (`51687017051`) passed for the exact SHA. API 35 report: 31 tests, zero failures/errors/skips; all three relevant lifecycle/settings-handoff tests passed.
- Abrupt process-kill timing and OnePlus 9 Pro / crDroid Android 17 remain pending.


## Open policy semantics question

- `app.launch` is currently classified `READ_ONLY`, and `ExecutionPolicy` therefore allows execution at confidence >=85 without a separate capability-risk confirmation. It does dispatch an external Android Intent, but only opens a uniquely resolved app and does not perform an in-app transaction.
- Review whether the taxonomy should distinguish `LOW_IMPACT_NAVIGATION` from genuinely read-only observation. Do not change execution behavior or confirmation requirements until this contract is explicitly settled.
