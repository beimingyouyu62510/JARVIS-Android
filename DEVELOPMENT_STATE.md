# Development state

> **Checkpoint (2026-12-24):** latest code-bearing `main` checkpoint is `5349c5c74521be3ba67f3251465d9f7c737e948f`. Exact-SHA Android CI #51491634077 passed. API 35 instrumentation #51491634092 also passed: five tests completed, zero failed and zero skipped. The preceding code SHA `8fbdfbbff185e2258e94e4c26ec2fd38b63e5cfb` passed CI and five API 35 instrumentation tests. Fetch live `main` and exact-SHA runs before every new edit.

## Product contract

- JARVIS is a practical, goal-driven Android assistant, not a Root command launcher.
- Architecture: hybrid; local deterministic capabilities first, AI provider later.
- Custom wake word is a long-term option, not a prerequisite for task-engine reliability.
- Full autonomy is the long-term ambition, but every capability remains code-defined, schema-validated, least-privilege, risk-checked, authorized and independently verified.
- Model output is untrusted; never execute model-generated shell text or let a model authorize its own capability calls.
- Hide advanced permission/execution/recovery complexity; keep the user experience simple.
- Reliability, privacy, low resource use and offline usefulness take precedence over feature count.

## Implemented foundation

- Typed capability registry, argument validation and deterministic routing.
- One-shot grants bound to task, step, capability and normalized arguments, with fresh Root preflight evidence where required.
- Sensitive system-log capture requires explicit user confirmation.
- `AuthorizedExecutionHandle` is issued only after grant consumption, policy approval and durable transition to RUNNING. It binds task/step/capability/attempt and canonical route.
- Root and Android adapters complete the handle once; a private completion token prevents forged evidence and the verifier accepts a handle's evidence only once. See ADR-0006.
- Process-scoped `JarvisApplication` / `TaskRuntime`; Activity recreation does not recreate the worker or task/auth/verification coordinators.
- `TaskSnapshotRepository` is wired to live lifecycle transitions. Durable writes precede in-memory publication; RUNNING is persisted before platform side effects.
- Startup recovery never replays potentially side-effecting tasks. Uncertain dispatched tasks become `NEEDS_ATTENTION`.
- Snapshot initialization failure degrades safely: no empty-history substitution, no silent overwrite/reset, capability execution is blocked and the UI warns the user.
- Root process execution has a single invocation gate, bounded chunked output, timeout/cancellation cleanup and typed outcomes. Ordinary reader exceptions now produce incomplete output; fatal reader Errors are rethrown on the command thread after cleanup.
- Diagnostic completion is delivered through a process mailbox with weak Activity listeners and acknowledgement after resumed-Activity presentation. If durable task closure fails after execution stops, a bounded process-local runtime fault preserves the last durable state and the displayed result carries an explicit history warning.
- Android Intent acceptance remains explicitly unverified; destination-state observation is not yet implemented.

## Verification and test coverage

- Exact current HEAD has not yet completed its workflows. The previous stable baseline `b9a7c98323453f30e5d9c695a5061e4d5fa0c13b` passed Android CI #51481861632.
- JVM tests cover lifecycle transitions, authorization/replay/expiry, evidence binding, snapshot invariants/codec/repository, recovery policy and completion mailbox behavior.
- New Android instrumentation tests cover AtomicFile round-trip, failed-write rollback, corruption preservation and process runtime survival across Activity recreation. The first successful emulator result remains pending.
- API 35 emulator workflow and regular Android CI were queued for code checkpoint `1d376b0f5ac9372f77bf6b80971ec07d3e0db148`; the docs-only follow-up has its own fresh runs.
- Physical OnePlus 9 Pro / crDroid / Android 17 / KernelSU Next testing remains pending. CI/emulator success is not physical-device evidence.

## Remaining priorities

1. **P1 — Platform validation:** obtain green exact-HEAD Android CI and API 35 instrumentation runs. Fix any failures before expanding scope.
2. **P1 — Lifecycle instrumentation:** extend Activity tests to background/foreground completion delivery, pending mailbox acknowledgement, and process-death recovery without replay.
3. **P1 — Adapter validation:** add targeted Android adapter and Root process instrumentation; test on the user's OnePlus 9 Pro only after emulator checks are green.
4. **P2 — Reliability hardening:** streamed log capture/truncation semantics, Android edge-to-edge/WindowInsets, KernelSU stale-marker handling, APK signer continuity and supply-chain checks.
5. **P2 — Product progress:** once the reliability foundation is validated, prioritize one genuine end-to-end assistant task before broad Accessibility, voice or AI-provider expansion.

## Session protocol

- Every continuation begins by reading `HANDOFF.md`, then fetching live main HEAD and all workflows for that exact SHA.
- Read the actual source/tests/ADR before editing; never infer current implementation from old chat summaries.
- Make small, reviewable commits with source, tests and docs synchronized.
- A red CI run is stop-the-line. A queued/in-progress run is not green.
- Clearly distinguish source implementation, JVM CI, emulator instrumentation and physical-device validation.
- The user has authorized autonomous continuation when they say “继续”; pause only for material risk, irreversible action, missing user-only device validation or a genuinely ambiguous decision.

## Latest continuation record — 2026-12-24 (instrumentation runner)

- On `9d18979e73367af700aad7d1ff45973a8493c1a2`, Android CI #51483728646 passed; instrumentation #51483728760 failed before tests because Android Emulator 37.3.10 rejected `-accel off` without `ANDROID_I_WANT_MY_TCG=yes`.
- The first attempted workflow correction accidentally mapped the three file contents to the wrong paths. This was detected through live file and job verification; the recovery commit restores each file from the known-good parent and applies the intended workflow change with path-to-content mapping checked explicitly.
- No app instrumentation test has run successfully yet. Verify the next exact-SHA emulator boot and `connectedDebugAndroidTest` execution before expanding test scope.


## Latest continuation record — 2026-12-24 (background completion instrumentation)

- Added `completionPublishedWhileActivityStoppedIsDeliveredAfterResume` to Android instrumentation coverage.
- The test verifies pending completion delivery across Activity stop/resume, including acknowledgement side effects (busy released) and runtime result update.
- This test has not yet executed on an Android emulator. It is not counted as passing until an exact-SHA API 35 instrumentation workflow completes successfully.
- Previous exact-SHA Android CI for `15fd66a32fd872e9e43c3ee16f197e7b397f3c14` passed. Its API 35 instrumentation run was still in progress at the last check; an older attempt failed at emulator startup before app tests.
- Next gate: API 35 emulator startup and full `connectedDebugAndroidTest` on the new commit.


## Hosted emulator strategy update — 2026-12-24

- Changed API 35 instrumentation from `google_apis` to `aosp_atd`; Play services are not required by the current test suite.
- Explicitly configured TCG software acceleration, 2 cores, 2048 MB RAM, disabled snapshots and a 900-second boot allowance.
- Workflow change: `95d9a1a1714c062f512d2859f7b11a8211b752a4`. This is a mitigation hypothesis, not a verified fix until the exact-SHA emulator job completes and runs the test suite.
- Background/foreground completion-delivery instrumentation was added in `83e9a4aa09bb8be4b953e6bf6700490857349764`; it remains unverified until emulator execution.


## Reliability follow-up — task closure faults and Root output

- Do not publish FAILED in memory if persisting FAILED failed. Preserve the last committed snapshot and expose a process-local runtime fault that says execution stopped but durable closure is unresolved.
- Diagnostic output must not look like an ordinary completed result when task-history persistence failed; append a clear warning independent of the command's own output.
- Root output-reader IOException is a partial/incomplete result, never silently complete output. Fatal Errors must not be swallowed on the reader thread; propagate them to the command thread after cleanup.
- New fault-injection and output-capture JVM tests are included in the next code batch and require exact-SHA CI confirmation.
- Hosted emulator baseline: five API 35 instrumentation tests passed on `95d9a1a...`; current workflow revision `b73bb59...` passed its instrumentation step and was awaiting final job cleanup at this checkpoint.


### Root reader finalization correction

- Final source review found a stale truncation flag reference after output capture was extracted. The follow-up uses `RootOutputCapture.markIncomplete()` and propagates remembered fatal reader Errors from the executor's `finally` block.
- This correction is not validated until the next exact-SHA CI and emulator runs pass.


### Root output-reader failure containment

- Ordinary reader IOException is a typed `OutputReaderFailure`, not a successful command with only an output-truncated warning.
- The executor polls reader failure during process wait and stops the child promptly to avoid pipe backpressure stalls.
- Fatal reader Errors cross the thread boundary and are rethrown after process/reader cleanup.
- Process-stop interruption restores the interrupt flag.
- New tests cover reader-failure classification and fatal propagation; exact-SHA CI/emulator validation is pending.


### Android Intent lifecycle closure and Root reader containment

- `AndroidCapabilityTaskCompletionHandler` contains exceptions from durable dispatch/verification closure and reports the last durable state without throwing onto the UI thread.
- Three JVM tests cover dispatch persistence failure, verification persistence failure, and the accepted-Intent NEEDS_ATTENTION classification.
- Root reader IOException is polled by the command thread, terminates the child promptly and returns typed OutputReaderFailure.
- Fatal reader Errors are recorded by the reader thread and rethrown only by the command thread after cleanup; the reader thread itself does not throw uncaught Errors.
- Exact-SHA Android CI #51490877673 and API 35 instrumentation #51490877676 passed; five emulator tests completed successfully.


### Partial task creation recovery

- If the durable PROPOSED→VALIDATING transition fails, remove the task only from the in-memory orchestrator; keep the last durable PROPOSED snapshot unchanged.
- PROPOSED snapshots are safe to evict under bounded history because they contain no dispatch evidence. Active nonterminal tasks remain protected.
- Fault-injection tests verify durable-state preservation, in-memory orphan removal and subsequent creation under a one-record capacity.
- Exact-SHA Android CI #51491634077 and API 35 instrumentation #51491634092 passed; five emulator tests completed successfully.
