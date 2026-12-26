# GPT Independent Cross-check 002 — Mistral Review 001

## Metadata

- Reviewer: GPT (project coordinator's independent source verification)
- Date: 2026-12-26
- Repository: https://github.com/beimingyouyu62510/JARVIS-Android
- Exact source audited: `7c4d09ace2aab20b3b7e71683b975952daee2124`
- Primary report: [MISTRAL_REVIEW_001.md](../mistral/MISTRAL_REVIEW_001.md)
- Previous independent review: [GPT_CROSSCHECK_001.md](GPT_CROSSCHECK_001.md) (Claude review)
- Scope: independently verify all six P2 findings in Mistral Review 001 against the exact pinned source. This is a static source cross-check, not a new full-repository audit.

## Executive result

**All six findings are supported by the pinned source as real reliability, lifecycle, evidence-semantics, or resource-management issues.** No P0/P1 issue or demonstrated authorization bypass was established by this cross-check.

The six findings do not have identical evidence strength:
- Findings 001, 002, 003, 005 and 006 have direct source-level control-flow evidence.
- Finding 004 has a confirmed gap between direct-process cleanup confirmation and the task's terminal cancellation result; whether a descendant process actually remains alive on a target device is not established by static review.

No Gradle, JVM, instrumentation, emulator, or physical-device tests were run as part of this GPT cross-check. Do not interpret source confirmation as dynamic reproduction.

## Finding-by-finding disposition

### MISTRAL-001 — AI proposal approval expiry uses wall-clock time

**Disposition: CONFIRMED — P2.**

At the pinned source:
- `AiTaskPlanning.kt` defines `AiProposalApprovalRegistry` with a default clock based on `System.currentTimeMillis`.
- The proposal ticket TTL is 60 seconds and the proof TTL is 30 seconds.
- Ticket issuance, expiry checks, and cleanup all use that injected clock.
- In contrast, `SensitiveActionApprovalRegistry` uses Android's monotonic `SystemClock.elapsedRealtime`.

A wall-clock rollback can therefore make an already elapsed approval appear unexpired; a forward adjustment can expire a valid approval early. This is a real expiry-semantics defect. It does not establish a model-origin bypass or Root privilege escalation.

**Recommendation:** use a monotonic clock consistently, retain clock injection for tests, and cover rollback, forward movement, expiry boundaries, and overflow-safe expiry arithmetic. Keep the existing short TTL and one-shot binding semantics; do not weaken approval requirements.

### MISTRAL-002 — Root evidence can become stale while the coordinator cancels a retryable challenge

**Disposition: CONFIRMED — P2.**

The source has a 5,000 ms freshness limit for Root evidence. The diagnostic runner obtains request, confirmation, and consumption evidence before the coordinator completes the authorization sequence. The broker explicitly documents that a failed or stale Root preflight should leave the challenge available for a retry with fresh evidence. However, the coordinator handles `RootPermissionRequired` by cancelling the challenge and revoking its proof.

The broker-level retry contract and coordinator-level cancellation behavior therefore conflict. Existing tests cover each layer's local behavior but do not reconcile the combined end-to-end behavior.

**Impact:** a slow Root probe or delayed authorization step can cause a user-confirmed operation to be rejected and require a fresh user interaction. This is a reliability/UX failure, not evidence of unauthorized execution.

**Recommendation:** obtain fresh Root evidence at the point it is needed, or permit a narrowly bounded retry while the challenge remains valid. Continue to revoke on explicit denial, user cancellation, or genuine expiry. Add a coordinator-level test proving the intended retry lifecycle.

### MISTRAL-003 — Usage Access settings round-trip can outlive the AI approval ticket

**Disposition: CONFIRMED, conditional on the Activity remaining alive — P2.**

The AI proposal ticket has a 60-second TTL. In the first-use foreground-verification flow, the user can approve the proposal, then leave JARVIS to visit Android's Usage Access settings. The Activity retains the approval context and, on return, can pass the original ticket into the capability execution path. If the user spends longer than the ticket TTL in Settings, binding the old ticket fails.

This is not an automatic replay vulnerability. If the Activity/process is recreated or the process dies, the interrupted request is not automatically restored and dispatched; the app asks the user to submit it again. That fail-safe behavior must remain intact.

**Recommendation:** after returning from Settings, explain the prior approval's status and present the exact operation summary for a fresh explicit confirmation. Issue a new short-lived ticket only after that confirmation, and revoke/retire the old ticket. Do not silently extend the TTL or reuse the previous approval.

### MISTRAL-004 — Root child-process cleanup is not proven, but task state can be recorded as ordinary CANCELLED

**Disposition: CONFIRMED as a state-truthfulness/reliability gap — P2; device impact unverified.**

The Root process lifecycle code owns and attempts to terminate the directly launched `Process` and its output-reader threads. Its documented contract does not guarantee termination of shell/`su` descendants. The termination routine can return `false` when shutdown is not confirmed, but the executor's cleanup-failure path logs a warning rather than carrying an explicit “process tree not confirmed stopped” outcome into the task result. The cancellation result can subsequently be mapped to the ordinary `CANCELLED` task state.

The code therefore does not establish that all work has stopped before reporting an ordinary cancellation. This does **not** prove that a harmful child process survives on the target OnePlus/KernelSU environment. The currently registered Root diagnostic scripts are read-only, and this review did not establish a destructive-command escape.

**Recommendation:** distinguish “cancellation requested” from “execution termination confirmed.” If direct-process or descendant cleanup cannot be confirmed, record a state such as `NEEDS_ATTENTION` and surface the uncertainty. Evaluate a reliable process-group/descendant strategy for the supported Android and KernelSU environments, with instrumentation/fault-injection tests. Do not automatically retry the operation.

### MISTRAL-005 — Usage Events cannot prove that this launch request caused the foreground event

**Disposition: CONFIRMED — P2 evidence-semantics limitation.**

The foreground observer queries Usage Events for the target package and an `ACTIVITY_RESUMED` event. The matcher requires the package to match and the event timestamp to be no earlier than the dispatch start time. This supports the statement “the target package was observed entering the foreground after the request.”

It does not establish a unique causal link to the particular `startActivity()` call. A user or another process could bring the same package to the foreground after the dispatch timestamp, and the event could satisfy the matcher. The UI's existing wording is appropriately cautious: it says the target app was observed in the foreground and does not claim an in-app task completed.

**Recommendation:** preserve Usage Events as observational evidence, not proof of causality. Keep separate result semantics for “launch request dispatched” and “target app foreground observed.” Do not expand permissions or introduce a complex tracking subsystem solely to imply stronger certainty.

### MISTRAL-006 — UI-thread synchronous fsync and per-task closure threads

**Disposition: CONFIRMED — P2, with two separate sub-findings.**

**A. Synchronous durable writes on the authorization call path**

The Android capability path in `MainActivity` synchronously calls `AuthorizedTaskCoordinator.createAndAuthorize()`. The UI entry points include composer submission, direct capability buttons, and the AI proposal approval callback. The coordinator calls `TaskLifecycleCoordinator.createForAuthorization()` and, after authorization, `beginAuthorizedExecution()`.

Those lifecycle transitions call `TaskSnapshotRepository.put()`, which synchronously calls `TaskSnapshotStore.save()`. The concrete `AtomicFileTaskSnapshotStore.save()` implementation writes the encoded snapshot, flushes it, calls `stream.fd.sync()`, and then finishes the AtomicFile write. Thus the authorization path can perform multiple synchronous disk writes, including fsync, on the UI callback thread.

This can cause visible UI stalls on slow or heavily loaded storage. Static evidence alone does not prove that an ANR occurs or that a particular device crosses the ANR threshold.

**B. One new closure thread per Android capability task**

After dispatch, `MainActivity.executeAndroidCapabilityWithTask()` creates and starts a new daemon thread named `jarvis-android-task-closure` for each task. This thread performs lifecycle persistence and, when enabled, foreground observation (bounded to approximately four seconds by the observer). There is no executor, queue capacity, concurrency cap, or reuse mechanism on this path.

The process runtime does contain a single-thread `worker`, but this Android-capability closure path does not use it. The separate `busy` guard belongs to the Root diagnostic flow and does not provide a demonstrated concurrency bound for Android capability closures. The snapshot-history limit is not a concurrency limit.

Rapid repeated tasks can therefore create overlapping closure threads. Resource exhaustion is not demonstrated, but the lack of bounded scheduling is real.

**Recommendation:** move durable lifecycle I/O off the UI thread while preserving the write-ahead invariant that `RUNNING` must be durably committed before the platform side effect. Use a process-owned bounded executor for closure/observation work, with an explicit queue and rejection/backpressure policy. Do not blindly reuse the existing single-thread diagnostic worker if a four-second observer can block unrelated work. Add tests for main-thread execution policy, write ordering, executor saturation, and safe failure handling.

## Consolidated priority and recommended implementation order

All six items remain P2. Suggested order:

1. **001 + 002 — authorization time and retry semantics.** These directly affect approval validity and Root authorization continuity.
2. **004 + 006 — task termination truthfulness and asynchronous execution discipline.** Preserve fail-closed behavior and write-ahead persistence while correcting status reporting and scheduling.
3. **003 + 005 — settings-return reapproval and evidence wording/model.** These improve continuity and prevent overclaiming what Android Usage Events prove.

This is an implementation order, not permission to change security policy. Any change to approval TTL, confirmation requirements, Root authorization semantics, permission scope, or automatic replay behavior requires explicit product/security review.

## Verification status and limitations

- Audited source SHA: `7c4d09ace2aab20b3b7e71683b975952daee2124`.
- Mistral report and this cross-check refer to the same pinned source revision.
- GPT independently read the relevant source files and traced the six reported paths.
- No production code was changed by this review.
- No Gradle/JVM/instrumentation/device tests were run during this cross-check.
- Root descendant-process behavior, real-world probe staleness frequency, UI stall duration, ANR occurrence, and thread accumulation remain dynamic validation items.
- The review does not authorize merging PR #1 or any other product-code PR.

## Overall conclusion

Mistral's first review produced six actionable findings, and GPT's independent source check supports all six at P2. The strongest value is not six isolated patches but the shared architectural themes: consistent authorization lifecycle semantics, truthful task/process state, and bounded asynchronous execution. Fixes should be made in small, test-backed batches without weakening approval, permission, or recovery boundaries.
