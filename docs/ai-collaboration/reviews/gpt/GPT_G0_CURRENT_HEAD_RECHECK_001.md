# GPT G0 Current-Head Recheck — Reliability Findings 001–006

**Status:** Completed static source recheck; implementation not started  
**Review date:** 2026-12-26  
**Repository:** `beimingyouyu62510/JARVIS-Android`  
**PR:** [#1](https://github.com/beimingyouyu62510/JARVIS-Android/pull/1)  
**Exact source branch:** `work/ai-transcript-process-recovery`  
**Exact audited source SHA:** `7564244c6e3369510d211aa45e550d16e6e61434`  
**Previous review baseline:** `7c4d09ace2aab20b3b7e71683b975952daee2124`  
**Method:** GitHub source inspection at the exact current branch ref. No source code was changed and no dynamic behavior is claimed.

## Executive result

All six earlier Mistral/GPT reliability concerns were rechecked against the current PR #1 head. Findings 001, 002, 003, 004 and 006 remain source-confirmed. Finding 005 remains an evidence-semantics limitation, but the existing user-facing wording is already appropriately conservative; do not add architecture merely to eliminate the review item. No finding was upgraded based on this static recheck. No demonstrated authorization bypass or P0/P1 issue was established.

The only code change since the prior review baseline is the test-fixture clock injection in `AuthorizedCapabilityGateTest`; it does not resolve these production-source findings.

## Current-head disposition

| ID | Current disposition | Source evidence at SHA `7564244...` | Recommended next action |
|---|---|---|---|
| 001 | **Source-confirmed; remains P2** | `AiTaskPlanning.kt:155-160, 186-196`: approval registry still defaults to `System.currentTimeMillis`; ticket/proof TTLs remain 60s/30s. | Batch 1: use monotonic elapsed time; retain injectable clock and existing TTL/binding semantics; add expiry/clock tests. |
| 002 | **Source-confirmed; remains P2** | `AuthorizedTaskCoordinator.kt:142-146` cancels the Broker challenge and revokes the challenge proof when Broker returns `RootPermissionRequired`. `ExecutionAuthorizationBroker.kt:128-131` explicitly returns that result while preserving the challenge for a fresh-evidence retry. | Batch 1: align Coordinator with Broker's retry contract. Retry the same challenge and already-bound opaque proof using fresh evidence, bounded by original TTLs; do not repeat initial request/bind. |
| 003 | **Source-confirmed; remains P2** | `MainActivity.kt:45-51, 852-875, 941-949, 1895-1921`: AI approval ticket is issued before the settings handoff, retained in Activity memory, and passed to execution after the user returns and confirms. There is no expiry refresh/reissue path. `AiTaskPlanning.kt:159-160` keeps the ticket/proof TTL short. | Batch 3: revoke the old ticket before leaving for Settings; on return revalidate request/target, show a fresh summary/confirmation and issue a new ticket. Preserve no-persist/no-replay on Activity/process recreation. |
| 004 | **Source-confirmed; remains P2** | `RootDiagnosticExecutor.kt:113-116, 164-177, 201-215`: unconfirmed termination is logged but cleanup uncertainty is not propagated into the returned cancellation/timeout/failure classification. `RootProcessLifecycle.kt:11-35, 38-58` can report false when direct process/reader termination is not confirmed. `DiagnosticTaskRunner.kt` can map a cancelled result to ordinary task cancellation. | Batch 2: propagate typed cleanup uncertainty into an attention-required task outcome. Do not claim descendant containment or add process-tree behavior without separate evidence. |
| 005 | **Evidence limitation remains; conservative UX already present** | `AppForegroundObserver.kt:37-41, 65-88` queries same-package `ACTIVITY_RESUMED` events at/after dispatch. `AppForegroundEvidence.kt:11-20` checks package and timestamp, not causal identity. `MainActivity.kt` already says the target was observed entering foreground and explicitly says this does not prove an in-app task completed. | Do not expand permissions or introduce causal instrumentation in this batch. Add/retain tests for unrelated same-package events, pre-dispatch events, missing access and timeout; document the observation's limits. |
| 006 | **Source-confirmed; remains P2** | `MainActivity.kt` calls `AuthorizedTaskCoordinator.createAndAuthorize` synchronously from the UI execution path. That calls `TaskLifecycleCoordinator.createForAuthorization`, which performs repository writes; `TaskSnapshotStorage.kt` calls `FileDescriptor.sync()`. `MainActivity.kt` also creates a new daemon `jarvis-android-task-closure` Thread for each Android task. | Batch 2: move the complete create/authorize/persist sequence off-main while preserving durable RUNNING-before-side-effect ordering; replace thread-per-task with a process-owned bounded executor and explicit saturation/rejection behavior. Do not block observation behind the Root diagnostic worker. |

## Important clarifications

### Finding 002 — proof identity and TTL

The retry must not create a second challenge or re-bind the consumed UI ticket. The sensitive-action approval proof is already bound to the existing challenge/task/step/capability/arguments. Broker freshness checks must happen before the one-shot proof consumer is invoked. A retry uses newly collected Root evidence, the same still-live challenge and proof, and the original expiry deadlines. If either expires, revoke and require a new explicit user approval. Explicit cancellation, denial and abandonment remain terminal.

### Finding 004 — scope of cleanup certainty

The source supports uncertainty about the directly owned process and output-reader cleanup. `RootProcessLifecycle` explicitly does not claim control of shell/`su` descendants. Do not describe this as a demonstrated surviving descendant or destructive command. The immediate fix is truthful task-state classification when cleanup is not confirmed.

### Finding 005 — no false completion claim

The source can establish that a same-package foreground event was observed after dispatch time; it cannot prove that this event was caused by this exact dispatch. The current UI does not claim in-app completion. Treat this as an evidence-quality limitation and test it, not as justification to expand Usage Access or add a new observation subsystem.

### Finding 006 — ordering constraints

The complete authorization path—not just the final file write—must move off the main thread. The durable `RUNNING` transition must still commit before any platform side effect. Failure to persist any required transition must fail closed. Concurrency must be bounded and observable; do not silently queue an unbounded backlog or create one thread per task.

## Validation evidence and limitations

- Android CI run [51922255971](https://github.com/beimingyouyu62510/JARVIS-Android/actions/runs/51922255971) succeeded for exact PR #1 head `7564244...`.
- API 35 AOSP ATD Instrumentation run [51922255968](https://github.com/beimingyouyu62510/JARVIS-Android/actions/runs/51922255968) succeeded for the same exact head.
- These runs validate the existing test/build scope; they do **not** dynamically reproduce or close the six reliability findings.
- No physical-device test was performed in this recheck. OnePlus 9 Pro LE2120 / crDroid Android 17 / KernelSU Next validation remains pending.
- This report is a static source recheck, not an independent Claude or Mistral review. The next design gate remains independent review of the fix plan by Claude and Mistral before production implementation.

## Gate decision

**G0: complete.** The current head has been reconciled against the six findings. Keep all five source-confirmed issues in the bounded fix plan. Preserve finding 005 as a documented/tested evidence limitation unless future evidence demonstrates a user-visible false claim. Proceed to G1: independent design review by Claude and Mistral. Do not start the three production implementation batches until that gate is complete.

