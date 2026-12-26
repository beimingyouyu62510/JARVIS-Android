# GPT Reliability Fix Plan 001 — Authorization and Task Execution

**Status:** Draft design for independent review; no production changes authorized or made.  
**Design baseline:** `7c4d09ace2aab20b3b7e71683b975952daee2124`  
**Scope:** Six P2 findings independently reviewed in `GPT_CROSSCHECK_002.md`.  
**Owner:** ChatGPT integration coordinator.  
**Next gate:** Claude and Mistral review this design independently before implementation.

## 1. Executive decision

Do not fix the six findings as six unrelated patches. They expose three connected lifecycle boundaries:

1. **Authorization lifetime:** AI approval expiry, Root evidence freshness, challenge retry and revocation.
2. **Task/process lifetime:** cancellation, child-process cleanup certainty and durable task-state truthfulness.
3. **Execution scheduling:** synchronous durable writes on the UI path and unbounded per-task closure threads.

The implementation should remain small and local to the existing architecture. Do not introduce a new workflow framework, agent manager, permission, persistence format, background service, or network dependency for this work.

The work is split into three independently reviewable batches. Batch 1 must land before Batch 2; Batch 3 follows once the first two have stable contracts. Each batch gets its own focused PR and exact-SHA validation.

## 2. Non-negotiable invariants

### Authorization and approval
- AI proposals remain limited to the existing allowlist and risk classifications.
- An approval ticket/proof is process-local, short-lived, single-use, bound to the exact request/task/step/capability/arguments, and never persisted.
- Use monotonic elapsed time for in-process TTLs. Wall-clock changes must not extend an approval.
- A stale Root preflight is not a user denial. It must not silently consume a still-valid challenge/proof if the Broker contract explicitly permits retry.
- Retry is bounded and occurs only with newly collected Root evidence. Explicit user cancellation, explicit denial, task abandonment, expiry, or a terminal authorization failure revokes pending state.
- AI proposal approval, sensitive-action confirmation, and Usage Access consent remain separate proof/consent types.

### Task and side-effect ordering
- A platform side effect may begin only after the corresponding `RUNNING` state is durably committed.
- If durable state cannot be written, fail closed: do not dispatch the platform action.
- Never replay a command after process death or Activity recreation.
- `CANCELLED` must not imply that all owned processes and descendants are confirmed stopped unless that is actually established.
- Uncertain cleanup must be represented explicitly and surfaced for attention; do not claim success.

### Scheduling and UI
- No unbounded thread-per-task creation.
- Task admission, concurrency, queue capacity and overload behavior must be explicit and bounded.
- Storage fsync and potentially blocking authorization work must not execute on the Android main thread.
- Moving work off-main must preserve serialized state transitions and the write-ahead invariant above.
- User-facing language remains concise and truthful; no new diagnostic dashboard is required.

## 3. Batch 1 — Approval clock and Root-preflight retry (findings 001 + 002)

### 3.1 Monotonic AI proposal approval expiry
**Observed issue:** `AiProposalApprovalRegistry` in `AiTaskPlanning.kt` defaults to `System.currentTimeMillis`, unlike the sensitive-action approval registry's monotonic clock.

**Design:**
- Change the AI proposal registry's default clock to Android's monotonic elapsed clock (or a platform-neutral monotonic abstraction already used by the project).
- Keep the clock injectable for deterministic JVM tests.
- Keep existing TTL values and binding semantics unchanged in this batch. Do not lengthen ticket/proof TTLs.
- Ensure elapsed-time comparisons are overflow-safe or use a well-defined elapsed-time subtraction strategy.

**Required tests:**
- Ticket and proof expire at the existing boundary.
- Advancing elapsed time expires them.
- Simulated wall-clock rollback/forward has no effect because wall time is not consulted.
- Expired, replayed, mismatched and cross-session proofs remain rejected.
- Existing token capacity and revocation tests remain intact.

**Acceptance:** approval lifetime is governed only by monotonic time; no approval policy or user confirmation behavior is relaxed.

### 3.2 Preserve retryable Root challenge on stale evidence
**Observed issue:** the Broker's Root-preflight path is designed to leave a challenge retryable when evidence is stale, but `AuthorizedTaskCoordinator` currently cancels the challenge and rejects the task on `RootPermissionRequired`.

**Design:**
- Align the Coordinator with the Broker's documented retry contract.
- A stale/failed freshness preflight must return a typed retryable outcome, not be collapsed into terminal rejection.
- Keep the pending task/challenge/proof in process memory only while the same authorization attempt remains active.
- The retry must resume the *same* Broker challenge with its already-bound opaque proof. Do not call the initial request/bind path again, because the UI ticket has already been consumed to create that proof.
- Collect fresh Root evidence immediately before retry; never reuse the stale evidence object.
- Bound automatic retry attempts (initial proposal: one fresh re-probe/retry). If the fresh attempt still fails, stop and return a clear user-action-required result.
- The existing challenge and proof TTLs continue to run during retry; do not extend either deadline. If the proof expires before a fresh confirmation can complete, revoke the pending challenge/proof and require a new explicit user confirmation before creating a new authorization attempt.
- Explicit cancellation, user denial, expiry, task abandonment and unexpected authorization errors remain terminal and revoke challenge/proof state.
- The Broker must continue checking challenge expiry and fresh Root evidence before invoking the one-shot proof consumer. The proof is consumed only when the Broker can proceed to grant; a successful grant remains single-use.
- Do not add Root permission, weaken the evidence TTL, or change the capability allowlist.

**Required tests:**
- Broker stale preflight preserves the challenge and proof for retry.
- Coordinator receives retryable result and does not cancel/reject the task prematurely.
- Retry uses a newly obtained evidence value and succeeds when fresh.
- Repeated stale evidence reaches the bounded stop condition and revokes pending state.
- Explicit cancellation/denial/expiry still revokes challenge and proof.
- No dispatch occurs before successful authorization and durable `RUNNING`.

**Acceptance:** Broker and Coordinator tests express one consistent lifecycle; retry cannot become an authorization bypass or indefinite loop.

## 4. Batch 2 — Cleanup truth and bounded execution (findings 004 + 006)

### 4.1 Propagate cleanup uncertainty into task outcome
**Observed issue:** `RootProcessLifecycle.terminate()` can report that termination was not confirmed, but the executor currently logs this and may still return a normal cancellation result that is persisted as `CANCELLED`.

**Design:**
- Replace the ambiguous Boolean cleanup result with a small typed result (for example, confirmed termination vs termination unconfirmed), unless an equivalent type already exists.
- Propagate cleanup uncertainty through `RootDiagnosticExecutor`, `DiagnosticTaskRunner` and task verification.
- If termination cannot be confirmed, persist a non-success terminal state such as `NEEDS_ATTENTION` with an explicit cleanup-uncertain outcome/reason. Do not label it ordinary `CANCELLED`.
- Keep normal `CANCELLED` for cases where cancellation completed and the owned process lifecycle is confirmed stopped.
- Do not claim descendant-process containment until the implementation and tests demonstrate it. First make the state truthful; then assess the safest Android/KernelSU-compatible process-tree strategy.
- Existing read-only diagnostic scripts remain read-only; no broader shell capability is introduced.

**Required tests:**
- Direct process termination confirmed -> normal cancellation.
- Termination timeout/force-stop still unconfirmed -> attention-required outcome.
- Cleanup exception -> attention-required outcome, not an uncaught UI crash or false cancellation.
- No task is automatically retried or replayed after uncertain cleanup.
- Recovery presentation explains that cleanup could not be confirmed without overstating what may still be running.

**Acceptance:** durable state accurately represents cleanup certainty; no destructive process-management expansion is included.

### 4.2 Move durable task transitions off the main thread
**Observed issue:** task creation/authorization transitions synchronously save snapshots; AtomicFile storage calls `fd.sync()`. The UI entry path can therefore perform multiple synchronous fsync operations.

**Design:**
- Move the complete blocking create/authorize/persist sequence to a process-owned worker, not just the final write.
- Keep all lifecycle transitions for a task serialized.
- Persist `RUNNING` successfully before invoking any Android platform side effect.
- Return typed completion/rejection to the UI thread; the UI must not assume authorization or dispatch succeeded before receiving it.
- If any required persistence write fails, do not dispatch. Surface a concise recoverable error and preserve enough diagnostic detail for logs.
- Avoid a broad storage rewrite or new database in this batch.

**Required tests:**
- Main-thread guard proves disk persistence does not execute on the main thread.
- Event-order test proves durable `RUNNING` precedes platform dispatch.
- Injected storage failure at `PROPOSED`, `VALIDATING`, and `RUNNING` prevents dispatch.
- Concurrent transitions remain serialized and revisions remain monotonic.
- Activity recreation/process restart still never replays commands.

### 4.3 Replace thread-per-task with bounded admission
**Design:**
- Replace the per-task `jarvis-android-task-closure` thread creation with a process-owned bounded executor.
- Define worker count, queue capacity, rejection behavior and shutdown/process-lifecycle behavior explicitly.
- Prefer immediate, user-understandable backpressure over silently accumulating stale launch requests.
- Reject overload before a task is made executable, or ensure any already-created task is safely and durably moved to a truthful terminal/attention state.
- Do not reuse the diagnostic single-thread worker blindly if doing so can let a long foreground-observation wait block unrelated critical work.
- Keep foreground observation cancellable and bounded.

**Required tests:**
- Repeated submissions never create an unbounded number of threads.
- Saturation rejects or defers work according to the documented policy; no orphan `VALIDATING` task remains.
- Cancellation and Activity lifecycle changes do not leak worker tasks.
- Existing exactly-once dispatch and no-replay tests continue to pass.

**Acceptance:** bounded resource use and predictable overload behavior, with no change to capability authorization policy.

## 5. Batch 3 — Settings handoff and evidence semantics (findings 003 + 005)

### 5.1 Reconfirm after Usage Access settings handoff
**Observed issue:** while the Activity survives, a proposal ticket issued before the system-settings trip can expire during the trip. Process/activity recreation correctly interrupts and does not replay.

**Design:**
- Preserve the existing no-persist/no-replay behavior after process death or Activity recreation.
- For a surviving Activity, treat the return from Settings as a new consent boundary: revalidate the app target and request context, show the exact action summary again, and require a fresh explicit user confirmation.
- Issue a new short-lived approval ticket only from that second positive confirmation callback.
- Revoke the old ticket before/when entering the settings handoff; never silently refresh or extend it.
- If the command context or installed-app target changed, stop and ask the user to submit/review the task again.

**Required tests:**
- Settings round-trip under 60 seconds and over 60 seconds.
- Old ticket is not reused; fresh second confirmation issues a new ticket.
- User cancels second confirmation -> no dispatch and no retained approval.
- Activity/process recreation -> interrupted message, no command replay.
- Package identity revalidation failure -> no dispatch.

**Acceptance:** normal settings delay no longer causes a confusing stale-ticket failure, while a fresh confirmation—not a longer TTL—authorizes continuation.

### 5.2 Keep foreground evidence semantically precise
**Observed issue:** Usage Events can show that the target package entered the foreground after dispatch began, but cannot cryptographically or causally attribute that event to this exact `startActivity()` call.

**Design:**
- Keep Usage Events as an observation signal; do not expand permissions or collect broader history.
- Ensure internal state distinguishes dispatch request accepted/issued from target foreground observed.
- Keep user-facing copy limited to “target app observed in foreground”; do not claim that JARVIS proved causation or completed an in-app task.
- Add/retain tests for unrelated same-package foreground events, events before dispatch, missing permission, timeout and successful observation.
- If the current model/UI already meets these semantics, record the finding as documentation/test closure rather than adding unnecessary architecture.

**Acceptance:** no false causal claim, no additional permission, and no unnecessary telemetry.

## 6. Implementation sequence and gates

| Gate | Work | Required reviewers/evidence | Stop condition |
|---|---|---|---|
| G0 | Reconfirm findings against exact current PR #1 head | GPT source diff; verify no newer branch drift | Any finding already fixed or materially changed |
| G1 | Review this design | Claude and Mistral independent read-only review | Any unresolved security/lifecycle disagreement |
| G2 | Implement Batch 1 | Focused unit tests; Android CI; GPT diff review | Retry semantics unclear or proof can be reused |
| G3 | Implement Batch 2 | Unit + instrumentation tests; injected storage/process failures; bounded-executor saturation tests | Dispatch can occur without durable RUNNING |
| G4 | Implement Batch 3 | UI/instrumentation lifecycle tests; no-replay tests | Old approval can be reused or task can replay |
| G5 | Device validation | OnePlus 9 Pro / crDroid Android 17: Root probe timing, cleanup behavior, UI responsiveness and real app foreground observation | Device behavior contradicts assumptions or cleanup cannot be bounded |

Each implementation batch must be a separate branch/PR, with exact base/head SHA, changed-file list, test commands, CI run IDs and unresolved limitations. Do not merge automatically. PR #1 remains Draft until the user explicitly authorizes the next release/merge decision.

## 7. Current evidence limitations

- The six findings were statically cross-checked against the exact design baseline above.
- Static confirmation does not establish real-device frequency or severity.
- Root descendant cleanup, probe freshness timing, UI stall/ANR risk and executor saturation require fault-injection/instrumentation/device evidence.
- API 35 emulator evidence does not substitute for OnePlus 9 Pro / crDroid Android 17 validation.
- No production code was changed as part of this design artifact.

## 8. Review questions for Claude and Mistral

Review independently against the pinned source and this design. Do not edit code.

1. Does Batch 1 preserve the Broker's intended retry semantics without retaining or reusing approval after cancellation, expiry or task abandonment?
2. Is the proposed bounded retry safe, and where exactly should the retry boundary live?
3. Does Batch 2 preserve write-ahead ordering under asynchronous execution, storage failures, Activity recreation and process death?
4. Is the cleanup-uncertain state mapping truthful and compatible with the existing task state machine/recovery presentation?
5. What executor bounds/backpressure policy best fits the current single-user assistant without introducing unnecessary complexity?
6. Does Batch 3 correctly separate fresh user confirmation from Usage Access consent and foreground observation?
7. Identify any design omission, unnecessary abstraction, or test that could pass while the security invariant is still broken.

Required response: findings tagged as blocking / important / optional, with exact source symbols, trigger conditions, consequences, proposed correction and tests. Explicitly state what was not verified.

## 9. Baseline CI correction discovered during plan preparation

The actual PR #1 head at the start of this plan was the audited SHA `7c4d09ace2aab20b3b7e71683b975952daee2124`. Its Android CI run `51857333312` failed one JVM test: `AuthorizedCapabilityGateTest.sensitiveLogCaptureRequiresOperationBoundApprovalProof`. The fixture created `SensitiveActionApprovalRegistry` with its default Android `SystemClock`, while the Broker used the test's fake clock; the JVM test therefore invoked an unmocked Android API. The test-only correction injects the same fake clock into the registry. It does not change production code or weaken assertions.

The correction is commit `7564244c6e3369510d211aa45e550d16e6e61434`. CI run `51922255971` and API 35 instrumentation run `51922255968` target this exact head and must be checked before declaring the fixture issue closed.
