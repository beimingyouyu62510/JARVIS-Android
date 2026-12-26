# JARVIS-Android — Current Product Gaps

> Live gap register. Exact implementation and validation evidence is maintained in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md) and [HANDOFF.md](HANDOFF.md). This file intentionally separates validated emulator behavior from real-device and product-level completion.

## P0 — First real user workflow: app launch

- [~] **Deterministic app target resolution and safe rejection:** exact launcher-label resolution, package deduplication, ambiguous/missing-launch-intent rejection, and package-identity revalidation are covered by JVM and API 35 tests. This does not prove behavior on the target phone.
- [~] **First-use Usage Access explanation and user choice:** real chat/UI tests cover prompt entry, cancel/no consent, and “Continue, but don't verify”. The latter dispatches exactly once after the explicit choice and clearly reports that foreground entry was not independently confirmed. Exact candidate `ccde9fd5c4c25c73220f53ba5dab836021e2479d`; CI `51826122742` and API 35 AOSP ATD Instrumentation `51826122696` passed (38 tests, 0 failures/errors/skips).
- [~] **Post-settings handoff:** API 35 instrumentation covers second confirmation, cancel/no dispatch, continue/exactly-once dispatch, and Activity recreation without replay. Usage Access settings return is not itself treated as authorization to launch.
- [~] **Positive foreground observation (emulator):** granted Usage Access plus a real UsageEvents foreground event is now verified by AppForegroundObserver on API 35 AOSP ATD (39 instrumentation tests, 0 failures/errors/skips; run 51828579000; exact candidate 60c6309211c4fd0955b1f7c19d22a38e6ae44693). This uses the system HOME package as the target, not the integrated user-selected app launch. OnePlus 9 Pro / crDroid Android 17 integrated target-package verification remains pending. Do not infer verification from successful intent dispatch.
- [ ] **OnePlus 9 Pro / crDroid Android 17 integrated run:** exercise actual settings, permission, launch and foreground-observation behavior on the target device. API 35 AOSP ATD results are not a substitute.
- [ ] **End-to-end target-app task completion:** opening an app is not completing a task inside it. Any future in-app action needs its own explicit authorization, evidence and truthful completion boundary; do not expand into Accessibility automation prematurely.

## P1 — Authorization policy consistency

- [ ] **Approval provenance + risk taxonomy:** `android.settings.open` and `app.launch` dispatch external Android intents but are registered `READ_ONLY`; both broker and ExecutionPolicy therefore allow them without the sensitive/reversible confirmation path. Do not merely change their risk enum: `createAndAuthorize` hardcodes `approveSensitiveAction=false`, and AI proposal approval is not propagated into that coordinator API, so a risk change would reject/cancel these tasks. First model distinct approval provenance (direct user-issued command vs acknowledged AI proposal; separate from Usage Access privacy consent/user takeover), wire it through coordinator → broker/policy, and add end-to-end dispatch tests. Audit evidence and exact call chain are in DEVELOPMENT_STATE.md. No production authorization behavior changed. Further dependency found: `AiPlanValidator` currently rejects every capability whose risk is not `READ_ONLY` (`NON_READ_ONLY_CAPABILITY`), so reclassifying navigation would also disable AI proposals before the review UI is reached. The provenance/risk change must update this validation contract and its tests in the same coherent change; it must not broaden AI proposals to arbitrary sensitive capabilities.

## P1 — Transcript and process lifecycle consistency

- [x] Process-session-aware transcript recovery and idempotent proposal summaries have regression coverage and were previously validated by exact-SHA CI. Executable proposals/commands are not persisted or replayed.
- [x] Interrupted in-flight request recovery preserves older completed proposal summaries; pending-review cleanup is limited to the latest matching pending summary.
- [x] Activity recreation, pending consent/settings interruption, task lifecycle recovery and no-replay behavior have JVM/API 35 regression coverage. Abrupt physical process-kill timing on the target phone remains a separate device-validation item.

## P2 — UI acceptance and maintainability

- [ ] Review typography (115% first-install default; 90–140% range), Chinese/English clipping, row collisions, composer overlap, navigation truncation and keyboard behavior on OnePlus 9 Pro.
- [ ] Review visual hierarchy, contrast, scrolling, insets and adaptive launcher icon on the target device. Emulator pass is not device acceptance.
- [ ] MainActivity maintainability debt remains; defer broad extraction until the first app-launch workflow is stable, then split only along demonstrated responsibilities with focused tests.

## P3 — Deferred product/release work

- [ ] Decide repository LICENSE with the user; do not choose a license on the user's behalf.
- [ ] Plan a second real daily workflow only after app launch and its foreground-evidence boundary are stable.
- [ ] General semantic completion verification remains unsolved: app foreground entry proves only that the app entered foreground, not that an in-app task completed.
- [ ] Review GitHub Actions Node.js/action deprecation warnings in a deliberate maintenance batch; they are warnings, not current build failures.
- [ ] Consider separating manual validation from prerelease publication and preventing overlapping manual runs from cancelling each other when CI is next intentionally changed.

## Explicit non-goals

- No broad MainActivity rewrite, framework migration, dashboard, generic agent abstraction, Root expansion, Accessibility automation, background sensing expansion, permission broadening, or persistent executable-command replay.
- No real-device validation is implied by emulator CI. No successful target-app internal task completion is claimed.
- PR #1 remains Draft, open and unmerged; green checks do not authorize merge.

### Proposed approval-provenance contract (design only; awaiting product rule confirmation)

- Carry a typed, task-scoped approval origin with the command from its trusted creation boundary. Candidate origins: `DIRECT_USER_INTENT`, `AI_PROPOSAL_REVIEW`, and a distinct `EXPLICIT_SENSITIVE_ACTION_CONFIRMATION`. Do not derive any origin from model output, confidence, Usage Access consent, or a persisted/recovered task snapshot.
- Bind any approval grant to the task identity, capability ID, canonical validated arguments, and a short expiry; make it one-shot and consume it at authorization/dispatch. A grant for one app/package or settings route must not authorize a different target or later task.
- AI approval is minted only by the positive UI review callback after the exact validated proposal is displayed. It must not be inferred from calling a public command factory with a boolean. AI proposal eligibility remains an independent explicit allowlist (currently only `android.settings.open` and `app.launch`), not a blanket “all non-Root capabilities” or a risk-enum shortcut.
- Usage Access is privacy/observation consent only. It cannot satisfy action approval. Returning from Settings remains a separate post-settings confirmation; cancellation or process recreation cannot mint or replay approval. User takeover ends the prior task scope; a replacement action needs fresh provenance.
- Broker and ExecutionPolicy must independently enforce the same typed contract. Tests should cover direct user navigation, AI proposal before/after review, tampered capability/arguments, expired/reused grant, Usage Access consent without action approval, user takeover, sensitive-action challenge, and process-death/no-replay.
- Recommended usability rule: a clear direct user instruction may authorize low-impact navigation without a redundant second prompt; AI-suggested navigation still requires explicit review. This rule is not implemented and remains pending user confirmation. No production authorization behavior changed.

**Additional cleanup requirement from coordinator tests:** when the broker returns `RequiresConfirmation` but the coordinator has no valid approval to complete that challenge, the coordinator rejects/cancels the task but currently leaves the broker's pending challenge alive until its 60-second TTL. The broker exposes no challenge-revocation method. This is not currently reachable through the registered Android-intent routes while they remain `READ_ONLY`, and the Root log-capture path uses a separate diagnostic runner; treat it as a latent capacity/cleanup issue, not an active user-facing bypass. Any future provenance/risk refactor must revoke abandoned challenges on rejection/cancellation and test repeated denied attempts without exhausting the 128-entry pending-challenge limit.

The coordinator/Broker cleanup gap is now addressed in code, pending exact-SHA CI validation:
- Broker exposes synchronized one-shot challenge cancellation; Gate forwards it.
- Coordinator revokes a challenge whenever it abandons the authorization attempt: no approval was supplied, or confirmation cannot proceed because Root evidence is unavailable/stale, or another non-granted confirmation result is returned.
- Broker still retains a challenge after a Root preflight failure when called directly, preserving its documented retry behavior. The coordinator explicitly cancels only because it terminates that task and does not offer a retry path.
- Regression coverage: 130 consecutive coordinator denials must not exhaust the 128 pending-challenge capacity; failed Root confirmation must also release its challenge; broker cancellation must make later confirmation fail and permit a fresh full set of challenges.
- Candidate: `28953c1cf7dc66ebdc9f6ecd2e6971ef033ed9d3`. No CI result has yet been observed for this exact SHA. Do not mark this closed until Android CI and instrumentation/change-detection status are checked.
- This cleanup does not change capability risk classifications, approval provenance, UI confirmation rules, or production authorization policy. PR #1 remains Draft/open/unmerged.


### Exact-SHA validation closure — 2026-12-26

The authorization-challenge cleanup candidate was validated after the missing JUnit `assertTrue` import was corrected in commit `691544e9e0478f10d1bf9a406e3e87274c13b9c3` (this supersedes the earlier pending-validation statements for candidate `28953c1cf7dc66ebdc9f6ecd2e6971ef033ed9d3`):

- Android CI run `51840826030`: completed successfully; both `changes` and `validate` jobs succeeded. The validation job includes shell/module checks, Android Lint, unit tests, and debug build.
- Android Instrumentation run `51840826034`: completed successfully; emulator instrumentation job succeeded on API 35 AOSP ATD.
- Downloaded instrumentation artifact `17870386813`: JUnit XML reports 39 tests, 0 failures, 0 errors, 0 skipped. The first-use continuation-without-verification regression is present in the report.
- Reviewed all 39 per-test Logcat files in the artifact: no `WindowLeaked` matches.
- These are CI/emulator results only; OnePlus 9 Pro / crDroid Android 17 real-device validation remains pending. They do not establish completion of an in-app task after app launch.
- PR #1 remains Draft, open, and unmerged. No risk taxonomy, approval provenance, UI confirmation, permission, or dispatch policy was changed by this validation-only correction.


### Approval-provenance audit — 2026-12-26 (static review, no policy change)

Reviewed `TaskExecutionCore.kt`, `ExecutionAuthorizationBroker.kt`, `AuthorizedTaskCoordinator.kt`, `AuthorizedCapabilityGate.kt`, `AiTaskPlanning.kt`, `AiPlanValidatorTest.kt`, `AuthorizedTaskCoordinatorTest.kt`, and the relevant `MainActivity.kt` call sites.

Confirmed current safe boundary:

- AI proposals are restricted by an application-owned capability ID allowlist to `android.settings.open` and `app.launch`; registry validation enforces canonical arguments, no Root, and currently `READ_ONLY` risk. Model-supplied risk/confidence/route/task identity are absent from the proposal schema.
- The review card explicitly separates proposal presentation from execution; cancel acknowledges and discards the pending proposal. The positive callback is the user-visible approval point.
- Broker grants are one-shot and bound to task ID, step ID, capability ID, canonical argument digest, risk, Root requirement and expiry; consumption revalidates those values.
- Current settings/app-launch registry entries are `READ_ONLY`, so their execution does not currently depend on a sensitive-action confirmation challenge.

Confirmed integration gap to resolve before any capability is reclassified above `READ_ONLY` or AI allowlist is expanded:

- `ValidatedAiPlan.toCommandAfterUserReview(true)` only creates an ordinary `LocalTaskCommand.InvokeCapability`; the Boolean is not retained as trusted approval provenance.
- The AI review callback invokes `executeCapability(...)` without a typed approval object. The Android path then calls `AuthorizedTaskCoordinator.createAndAuthorize(...)`, which unconditionally calls `authorizeExisting(... approveSensitiveAction=false)`.
- The coordinator currently accepts a Boolean `approveSensitiveAction`; tests can set it directly, but production Android intent dispatch does not carry a review-origin credential through this boundary. The UI's approval event and the coordinator's sensitive-action approval are therefore not cryptographically/structurally linked.
- The same command shape can represent direct user intent or an AI-reviewed proposal. The existing `explicitUserConfirmation` parameter is used by diagnostic flow and is not passed to Android capability authorization; it must not be repurposed as a generic provenance signal.

Disposition: architectural gap / future-enablement blocker, not evidence of a currently exploitable bypass for the two allowlisted read-only capabilities. Do not change capability risk classifications, AI allowlist, or dispatch behavior in this slice.

Required design before implementation: introduce an app-issued, task-scoped typed approval context (not a model field or Boolean), issued only from the exact review callback for the exact pending proposal; bind it to task/capability/canonical arguments and short expiry; consume once; reject stale, mismatched, replayed, cancelled, replaced, or process-restored contexts. Direct user intent, AI proposal review, explicit sensitive-action confirmation, Usage Access privacy consent, and post-handoff user takeover must remain distinct origins. AI proposal eligibility remains a separate explicit allowlist from risk classification. Add end-to-end tests across review callback -> command -> coordinator -> broker -> policy -> dispatch, including cancellation, stale proposal replacement, Activity recreation/process death, argument substitution, replay, and user takeover. Keep current read-only behavior unchanged until this is implemented and validated.


### Task lifecycle, recovery and user-handoff audit — 2026-12-26 (static review, no code change)

Reviewed `TaskLifecycleCoordinator.kt`, `TaskOrchestrator.kt`, `TaskRecoveryPolicy.kt`, `TaskSnapshotRepository.kt`, `TaskSnapshotStorage.kt`, `TaskRuntime.kt`, `TaskExecutionCore.kt`, `AuthorizedTaskCoordinator.kt`, `AndroidCapabilityTaskCompletionHandler.kt`, the lifecycle/recovery unit tests, and relevant `MainActivity.kt` lifecycle and app-launch call sites.

Confirmed safeguards:

- The durable snapshot schema contains only task ID, capability ID, state/outcome, revision and timestamps. It has no fields for command arguments, conversation text, Root output, execution identity, approval provenance, authorization challenge IDs or grants.
- Snapshot writes are ordered and validated: initial state must be `PROPOSED`; every update must preserve task/capability identity, advance revision exactly once, follow a legal state transition, and preserve write-ahead dispatch evidence. The repository publishes an in-memory update only after the store save succeeds.
- The `RUNNING` write-ahead boundary is committed before the task is published as running or platform dispatch can begin. A failed durable write prevents the transition; closure-write failures preserve the last durable state and produce a runtime fault instead of claiming success.
- Recovery never resumes or replays work: `PROPOSED` and pre-dispatch `VALIDATING` tasks are cancelled; approval, handoff, running and verification states become `NEEDS_ATTENTION`; terminal history is preserved. Repeated initialization does not recover the same task twice.
- `TaskRuntime` is Application/process-owned, so Activity recreation preserves the current process runtime. Process restart creates a new runtime, new authorization gate and new in-memory orchestrator; recovered snapshots are not repopulated as executable tasks. Broker grants/challenges are process-local and are not serialized.
- User handoff is one-way for the old task: `AWAITING_USER` cannot transition back to `VALIDATING` or `RUNNING`; recovery converts it to `NEEDS_ATTENTION`. The app tells the user to restate the instruction and validates that as a completely new task. No old execution identity or authorization grant is reused.
- Returning from Usage Access settings is a separate, explicit second-confirmation flow. The retained command is only in process memory; Activity/process recreation clears it and reports interruption rather than replaying it. A successful second confirmation routes through normal resolution and creates fresh authorization.

Limitations / follow-up controls:

- Activity recreation does not destroy the Application-owned authorization gate. Any future pending confirmation challenge therefore remains process-local until consumed, explicitly cancelled, or expired; it is not restored after process death. The current production Android capability path passes `approveSensitiveAction=false` and cancels unapproved challenges, so this is not presently an active user-confirmation replay path. When typed approval provenance is implemented, proposal replacement/cancellation and loss of its review UI must explicitly revoke its scoped challenge/context; do not rely only on TTL.
- Existing recovery tests prove conservative state conversion and no replay at repository level, but there is not yet one integrated regression test proving that a recovered task ID cannot be re-authorized through the fresh runtime/gate and that a user takeover always creates a distinct task identity. Add these to the approval-provenance end-to-end test matrix before enabling higher-risk AI capabilities.
- A `NEEDS_ATTENTION` task may retain its old execution identity in the current in-memory history object, but state-machine transitions prohibit it from returning to execution; the durable snapshot does not persist that identity. Do not interpret retained identity as a reusable authorization ticket.

Disposition: no immediate lifecycle/recovery code change justified by this static pass. Preserve current no-replay behavior. Next implementation work should first build typed, task-scoped approval provenance and explicit invalidation hooks, then add the integrated recovery/user-takeover tests; do not change risk classifications or expand the AI allowlist ahead of those controls. PR #1 remains Draft/open/unmerged.


### Approval-provenance implementation contract — 2026-12-26 (design locked, production behavior unchanged)

A second pass traced the actual proposal mailbox and Activity review lifecycle through `AiPlanningCoordinator.kt` and `MainActivity.kt`.

Observed lifecycle facts:

- `AiPlanningCoordinator` owns a process-local completion mailbox. A completed proposal remains pending until the Activity acknowledges its exact request ID; a recreated Activity can receive that pending event again.
- `MainActivity` reconstructs a validated plan from the mailbox event and only invokes the positive review callback after the user presses the review card's explicit approve button. The negative button acknowledges and discards the proposal.
- The proposal's request ID is a correlation identifier, not a security credential. The Activity's local `pendingAiPlan` is not persisted; after process death the process session changes and unresolved proposals are reconciled as interrupted, not restored for execution.
- The `userConfirmed` Boolean in `ValidatedAiPlan.toCommandAfterUserReview` is a local guard only. It is not passed as authorization provenance to the coordinator or broker.

Required approval-context design before higher-risk capability enablement:

1. **Separate intent from approval.** Record the request origin (direct user instruction, AI proposal, post-handoff restatement) independently from approval. A direct instruction expresses user intent but must not silently satisfy a sensitive-action confirmation requirement. Usage Access is privacy consent for observation only and must never satisfy action approval.
2. **Use app-issued opaque context, not a Boolean.** The exact UI approval callback may request a short-lived, process-local approval ticket from an application-owned issuer. Its internal record binds the current process-session ID, exact proposal request ID, capability ID, canonical argument digest and expiry. Model output cannot construct or modify it. The ticket is not Parcelable, persisted, serialized into task snapshots, or exposed as a user-editable value.
3. **Bind to the actual task at authorization time.** The coordinator creates a fresh task and binds/consumes the ticket to that task ID and step ID before broker authorization. It rejects expired, already-consumed, wrong-session, wrong-request, wrong-capability, changed-argument, cancelled, replaced or unknown tickets. A successful bind is one-shot. No approval object is accepted from a restored task.
4. **Keep explicit confirmation separate.** For a broker challenge, the app must obtain a fresh explicit confirmation event for that exact challenge and exact operation, then pass a typed confirmation proof to the coordinator/broker. The broker challenge ID alone is not proof that the user approved it. Never infer approval from Usage Access, a generic `explicitUserConfirmation` flag, or a previous task.
5. **Invalidate at every ownership boundary.** Revoke pending proposal tickets on Cancel, proposal replacement, mailbox acknowledgement without approval, review dismissal/Activity loss where the review cannot be reconstructed, task cancellation, task rejection, timeout, or process-session change. If the Activity is recreated and the same mailbox proposal is reconstructed, require the user to click Approve again; do not carry an already-issued ticket across Activity instances. Process death invalidates all tickets by construction.
6. **Treat takeover as a new authorization episode.** A task in `AWAITING_USER` remains non-resumable. A user restatement creates a new task ID, new step/attempt identity, and fresh intent/approval evaluation. Never attach the old task's approval context to the replacement task.
7. **Keep eligibility separate from risk.** AI proposal capability allowlisting remains an explicit application-owned allowlist. Raising a capability's risk must not implicitly make it AI-eligible; expanding AI eligibility must not lower its risk.

Required regression matrix before enabling any capability above `READ_ONLY` or expanding the AI allowlist:

- exact proposal approved -> exactly one ticket bind and at most one dispatch;
- proposal cancelled / replaced / acknowledged without approval -> no ticket and no dispatch;
- wrong request ID, capability, canonical arguments, task ID or step ID -> rejected;
- expired, replayed, revoked or unknown ticket -> rejected;
- Activity recreation -> proposal may be reconstructed from mailbox, but approval must be clicked again;
- process death/restart -> old ticket cannot be restored or consumed;
- task cancellation/rejection and coordinator handoff -> pending ticket/challenge revoked;
- user takeover -> new task identity and fresh authorization; old task remains non-executable;
- Usage Access consent alone -> never satisfies action approval;
- explicit challenge approval -> bound to that challenge and exact task/capability/arguments, consumed once;
- dispatch is impossible before authorization proof is validated and consumed.

Implementation sequencing: first introduce and unit-test the ephemeral issuer/registry and typed provenance model; next thread typed provenance through the real review callback -> `executeCapability` -> coordinator -> broker -> policy path; then add integrated Activity/recovery/takeover tests. Only after those tests pass should registry risk levels or AI eligibility change. Until then, keep the current `READ_ONLY` classification, allowlist and dispatch behavior unchanged. No production code or authorization behavior was changed in this design pass.


## AI approval ticket implementation slice 1 (2026-12-26)

Implemented an isolated, process-local approval registry in `AiTaskPlanning.kt` with unit coverage in `AiPlanValidatorTest.kt`.

- Opaque approval tickets are created only by an explicit caller of the registry; the planner receives no ticket.
- Tickets are short-lived and bind the exact proposal request ID, capability ID and SHA-256 digest of deterministically ordered, length-prefixed arguments.
- Binding consumes the ticket and creates an opaque proof scoped to one fresh task ID and step ID; proof consumption is one-shot and validates the exact capability and argument digest.
- Both handles carry the process-session identity and reject cross-session use, including a deterministic token-collision regression test.
- Expiry cleanup, explicit ticket/proof revocation, request/task revocation, bounded pending-ticket capacity, and fail-closed capacity behavior are covered.
- Tests cover exact binding, replay, request/capability/argument/task/step mismatch, expiry, revocation, capacity and map-order-independent argument hashing.

Validation for exact head `f3bc89f0195733659bc4ce7e37df98dfb7e2266d`:
- Android CI run `51853734361`: success (Lint, JVM unit tests, debug build and repository/module checks).
- API 35 AOSP ATD instrumentation run `51853728183`: success.
- An earlier process-session test fixture failed due to its deterministic token factory reusing a token within the same registry; the fixture was corrected and the final exact-head CI/instrumentation runs both passed.

Scope boundary: this is the isolated issuer/registry layer only. It is not yet owned by `TaskRuntime`, issued by the real AI review callback, or consumed by `AuthorizedTaskCoordinator` / broker / policy. Therefore it is not yet an end-to-end authorization fix. Do not change capability risk levels, AI eligibility, or dispatch behavior until the provenance is wired through the complete path and integrated tests pass. PR #1 remains Draft, open and unmerged.


## AI proposal approval integration slice 2 (2026-12-26)

The process-local ticket registry is now connected to the real proposal-review and task-authorization path.

- `TaskRuntime` owns the registry and scopes it to `JarvisApplication.processSessionId`; no ticket/proof is persisted.
- A ticket is issued only inside the explicit **Approve and continue** click callback. Proposal display alone does not issue approval.
- The typed approval context is threaded through `executeCapability`, including the first-use Usage Access prompt and the post-settings second-confirmation path. Cancelling, failing setup, replacing a proposal, or destroying the owning Activity revokes the pending ticket. Activity/process recovery still never replays the old command.
- `AuthorizedTaskCoordinator` creates a fresh durable task first, binds the ticket to that exact task ID, `step-1`, capability and canonical arguments, then consumes the resulting one-shot proof before authorization proceeds.
- The policy receives `userApproved=true` only when that exact proposal proof was successfully consumed (or through the existing separate explicit-confirmation path). Invalid, expired, replayed or mismatched proofs cancel the task before dispatch.
- Regression tests cover successful task binding, request-ID tampering, and replay against a second task. Existing direct-command and sensitive Root confirmation tests remain in the suite.

Validation for exact code head `9881508f6b3b4e4fd1dde7e0fe1a28f9e58de8e2`:
- Android CI run `51854907799`: success (Lint, JVM unit tests, Debug build, module checks and APK/module artifacts).
- API 35 AOSP ATD instrumentation run `51854907795`: success.
- PR #1 remains Draft, open and unmerged.

Security boundary still intentionally retained:
- The proposal proof is consumed by the task coordinator; it is **not** treated as Usage Access consent or as a broker challenge approval.
- If the broker requests a separate explicit challenge confirmation, the existing challenge path remains independently enforced. An AI proposal click cannot silently approve a future sensitive/destructive broker challenge.
- AI eligibility and capability risk classifications remain unchanged. This is a coordinator/UI integration slice, not permission to expand the AI allowlist or reclassify current capabilities. Full integrated UI lifecycle/recovery/takeover regression coverage and explicit broker-challenge provenance remain follow-up work; no claim of complete end-to-end sensitive-action authorization is made.


## Gap: Broker challenge approval is still Boolean at the call boundary (2026-12-26)

`ExecutionAuthorizationBroker` stores a challenge bound to task ID, step ID, capability ID, canonical argument digest, risk, Root requirement and expiry. However, `confirm` still accepts `approved: Boolean`, and `AuthorizedTaskCoordinator.authorizeExisting` accepts `approveSensitiveAction: Boolean`. The coordinator uses that Boolean to confirm any challenge it just created and to set `ExecutionContext.userApproved`.

The current production sensitive path is system log capture: the user explicitly taps **Capture** in a confirmation dialog, then task creation and Root preflight occur, and only afterward does the coordinator create and immediately confirm the Broker challenge. This is an explicit UI step, but there is no opaque one-shot proof linking that event to the exact resulting challenge and task. Treat this as a provenance precision gap; do not overstate it as a missing confirmation dialog or a demonstrated bypass.

Required fix: a distinct process-local sensitive-action ticket/proof issued only from the positive UI callback and bound, after fresh task/challenge creation, to process session + challenge ID + task ID + step ID + capability ID + canonical argument digest + expiry. Consume once before Broker confirmation and policy execution. Reject expired/replayed/revoked/unknown/mismatched proofs. Keep AI proposal proof and Usage Access consent in separate types/flows. Preserve standalone Broker Root-preflight retry; coordinator task abandonment must revoke the challenge/proof. Add focused unit tests and end-to-end caller tests before changing capability risk classifications or AI allowlisting.

Related lifecycle coverage gap: existing instrumentation covers Activity recreation and interruption/no replay for pending launch and first-use prompts, but not yet fresh-runtime reauthorization of a restored task ID or distinct task identity on user takeover.


## Broker challenge approval proof integration and remaining validation gap (2026-12-26)

The former `approveSensitiveAction: Boolean` path has been replaced on the working branch with a typed, process-local proof flow:

- A positive system-log capture confirmation callback issues a short-lived opaque ticket bound to capability and canonical arguments.
- After a fresh task and Broker challenge are created, the coordinator binds the ticket to process session, challenge ID, task ID, step ID, capability ID and arguments digest.
- Broker confirmation requires the typed proof and consumes it once through the registry against the exact pending challenge request. A challenge ID alone cannot confirm an operation.
- Root evidence is checked before proof consumption, so a standalone Root preflight failure leaves the same challenge/proof retryable. If the owning coordinator abandons the task, it cancels the challenge and revokes proof state.
- AI proposal approval and Usage Access consent remain separate.

The registry, Broker, gate and coordinator have focused unit tests. A further instrumentation test covers runtime restart: old RUNNING task becomes NEEDS_ATTENTION, old ID is not in the fresh runtime's executable task set, reauthorization with that ID is rejected, and takeover creates a distinct task ID. Task IDs now include UUIDs to prevent cross-process timestamp/sequence collisions.

**Still not complete:** current-head CI and instrumentation have not yet been confirmed. The first run (`51856714900`, SHA `267c7c8...`) failed one gate-test fixture because the synthetic Root timestamp did not use the Broker's injected test clock; production Kotlin compilation succeeded, and the fixture was fixed afterward. The associated instrumentation run (`51856714924`) was still in progress and also targets the older SHA. Do not treat either run as validation of current head. Capability risk levels remain unchanged; AI eligibility remains separately allowlisted. Real-device testing on OnePlus 9 Pro remains pending.
