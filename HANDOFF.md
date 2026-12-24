# Development handoff

> **Purpose:** Make every development session restartable from repository evidence, without depending on chat history or an individual assistant's memory.
>
> **Start here:** Read this file first, then [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md), [PRODUCT_GAPS.md](PRODUCT_GAPS.md), and the relevant source/tests. The live GitHub branch and exact-SHA CI results always override copied status text.

## 1. Current verified checkpoint

- Branch: `main`
- Verified HEAD: `21901c20c415a7a0268ac71e5691d32beff07239`
- Commit: `Reject compound app intents and preserve app labels`
- Android CI: [run #231](https://github.com/beimingyouyu62510/JARVIS-Android/actions/runs/51473984147) — completed successfully for this exact SHA.
- The immediately preceding intermediate commit `921838a0a47241ddd760f2a6f01a231c4cd37fdb` had CI #230 fail; the current follow-up commit above passed CI #231. Do not treat the intermediate failure as a current-HEAD failure.
- This confirms configured automated checks only. It does **not** establish physical-device, ROM, Root-manager, battery, thermal, AtomicFile or process-death validation.
- Product version remains V0.5.0; internal architecture commits do not imply a user-facing release.

**Mandatory freshness check:** Before any code edit, fetch `main` and confirm its HEAD. Fetch the workflow run associated with that exact SHA; never assume the checkpoint above is still current. If HEAD has moved, inspect the intervening commits and use the new state.

## 2. Product and engineering invariants

1. JARVIS is a practical goal-driven Android assistant, not a Root command launcher.
2. The intended loop is Understand → Plan → Act → Verify → Learn. Do not claim a task succeeded merely because an API accepted a request.
3. Local deterministic capabilities are the first execution layer; AI is a later proposal/planning layer.
4. Model output is untrusted. Never execute model-generated shell text or let a model authorize its own capability calls.
5. Every capability is code-defined, schema-validated, least-privilege, risk-checked, authorized and independently verified.
6. Fail closed on uncertain authorization, invalid state, persistence failure, stale evidence or ambiguous intent.
7. Never automatically replay a possibly side-effecting task after process death.
8. Keep advanced permission/execution/recovery complexity internal; keep the user experience simple.
9. Reliability, privacy, low resource use and offline usefulness take precedence over feature count.
10. Do not begin broad Accessibility, always-on wake word, skill learning or provider expansion while task ownership, persistence and recovery remain incomplete.

## 3. What is implemented — and what is not

### Implemented foundation (source and tests exist)

- Typed capability registry, argument validation and execution routing.
- One-shot grants bound to task, step, capability and normalized arguments.
- Fresh Root preflight checks and explicit sensitive-log confirmation.
- Task lifecycle and authorized task coordination.
- Root invocation isolation, bounded chunked output, timeout/cancellation cleanup.
- Unified route-bound verification; Android Intent acceptance remains unverified.
- Immutable in-memory `TaskExecutionIdentity(taskId, stepId, capabilityId, attemptId)`, checked by verifier and lifecycle coordinator.
- Snapshot codec/repository/storage foundation with PROPOSED-only creation, legal transitions, state/outcome consistency, write-once dispatch evidence and strict UTF-8 decoding.
- Pure Kotlin crash-recovery policy that does not replay potentially side-effecting operations.
- Planner guards against common negation/quotation/conditional false positives; exact phrase boundaries now feed code-owned route confidence into the live execution policy.

### Explicitly incomplete (do not describe as implemented)

- Snapshot repository is not yet wired into live task execution or process startup.
- Task coordinator and worker ownership are not yet moved out of Activity scope.
- Identity is in-memory and single-step (`step-1`); it is not yet a persisted multi-step execution record or cryptographic proof.
- Execution confidence policy is now integrated into the live authorization path: exact local grammar matches carry code-owned confidence, explicit UI actions carry explicit-origin confidence, canonical registry risk and consumed authorization feed the policy, and non-EXECUTE decisions never dispatch.
- No complete Accessibility observation, destination-state verification or multi-app task closure.
- No AI provider, voice pipeline, custom wake-word engine or persistent user-memory engine.
- No instrumentation/UI/emulator/device regression suite or signed production release pipeline is claimed.
- OnePlus 9 Pro / crDroid / Android 17 / KernelSU Next real-device validation remains pending.

When status is uncertain, inspect code and tests; do not promote a design document or TODO into an implementation claim.

## 4. Next execution queue

Work in this dependency order. Finish and verify one coherent batch before starting the next.

### Completed — Trusted confidence policy in the live execution path
- Exact local command grammar matches receive a code-owned route-confidence score; ambiguous/compound requests remain UNKNOWN.
- The model/user text cannot set its own confidence field. Direct capability UI actions and explicitly confirmed system-log capture use distinct code-owned explicit-origin scores.
- After the one-shot authorization grant is consumed, the live coordinator evaluates `ExecutionPolicy` using the canonical registry risk, trusted confidence, capability availability, confirmed permission and explicit approval.
- Any non-EXECUTE decision transitions to confirmation, user handoff or blocked state before the platform side effect. Low-confidence handoff carries no execution identity and cannot dispatch.
- Regression tests cover exact command boundaries, confidence propagation, low-confidence handoff and sensitive-action approval.
- See [ADR-0004](docs/decisions/ADR-0004-live-trusted-execution-policy.md).

### P1 — Process-level task ownership and durable task closure
- [x] Introduce a small process-level runtime owner; Activity recreation no longer shuts down the task worker or recreates the task/auth/verification coordinators.
- [x] Wire the hardened snapshot repository to live lifecycle transitions, with durable state changes committed before the in-memory lifecycle is published.
- [x] Persist the RUNNING write-ahead boundary before any capability side effect; if persistence fails, authorization fails closed and dispatch is not reached.
- Keep grants, challenges, raw arguments, conversations and Root output out of snapshots.
- Restore state on startup without replay. Any task that may have dispatched becomes needs-attention/unknown until safely reconciled.
- [x] Add JVM coverage for durable RUNNING boundary, persist-failure fail-closed behavior, dispatch/verification persistence and conservative process-restart recovery.
- [ ] Add instrumentation coverage for actual Activity recreation/background execution, stale UI completion and Android AtomicFile behavior; JVM tests do not replace these device/platform checks.
- Evaluate Service/WorkManager only if task duration/background execution requirements justify them; do not add infrastructure speculatively.

### P2 — Evidence binding at the adapter boundary
- Move identity binding as close as possible to the adapter invocation/result creation boundary.
- Ensure stale results cannot be relabelled with a newer attempt identity.
- Replace the placeholder single-step identity with real step/attempt records as multi-step orchestration is introduced.
- Persist only the minimum safe provenance needed for recovery and audit.

### P3 — Focused reliability and device validation
- Add real AtomicFile tests and targeted Root process, logger and Android adapter tests.
- Resolve streamed log capture/truncation semantics, Android edge-to-edge/WindowInsets, KernelSU stale marker behavior, debug APK signer continuity and supply-chain hardening.
- Build a repeatable manual test matrix for the user's OnePlus 9 Pro / current ROM / Android version / KernelSU Next, recording device, build SHA, steps, expected and actual results.
- Distinguish CI, emulator, instrumentation and physical-device evidence.

The detailed product priority order remains in [PRODUCT_GAPS.md](PRODUCT_GAPS.md); this queue is the immediate engineering handoff, not a competing roadmap.

## 5. Session start protocol

Every new development session must:

1. Read this file and the latest [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).
2. Fetch the live `main` ref and latest commit; compare it with the checkpoint above.
3. Fetch the Android CI run for the exact live HEAD. Record status and conclusion separately; an in-progress run is not green.
4. Inspect commits since the last verified checkpoint and any changed files relevant to the next task.
5. Read the actual source, tests and related ADR before editing. Do not rely on old chat summaries for current implementation details.
6. Select the highest-priority unblocked task in Section 4; identify its acceptance criteria and regression risks before changing code.
7. If a critical ambiguity or destructive/irreversible decision exists, stop and ask the user. Otherwise proceed autonomously within the agreed product contract.

## 6. Definition of Ready and Done

A change is **Ready** only when:
- The user-visible/product problem is clear.
- The affected module and current behavior are identified from source.
- Dependencies, security/privacy impact and failure modes are understood.
- Acceptance criteria and tests are specified.

A change is **Done** only when:
- Implementation, focused tests and necessary regression tests are committed together.
- Lint and relevant test/build checks pass.
- The exact commit SHA is known and the workflow for that exact SHA is completed successfully.
- Documentation, roadmap, audit findings and ADRs are updated when the change alters architecture, behavior, risk or project direction.
- Unverified device behavior is explicitly marked pending.
- No unsupported success claim, hidden failing check or known regression is left behind.

A green CI run is necessary evidence, not proof of physical-device correctness.

## 7. Commit, CI and failure protocol

- Work on the current mainline in one active code batch; avoid parallel edits to the same files.
- Keep commits small, coherent, reviewable and revertible. Include source + tests + docs for the same change where practical.
- Read the latest file/blob SHAs before creating replacements. Update `main` with expected-HEAD protection; if rejected, fetch and reconcile rather than force-pushing.
- After a commit, verify the new branch HEAD equals the intended commit and fetch its exact workflow run.
- If CI is red: stop feature work, inspect the failing job/step/log, fix the cause, add a regression test where appropriate, commit the fix and verify the new exact SHA.
- Do not call a run successful while it is queued/in-progress, and do not infer success from only one job.
- Never overwrite a user's intervening changes or rewrite shared history.

## 8. Evidence and reporting vocabulary

Use these labels consistently:

- **Implemented:** present in source and supported by relevant tests.
- **CI-verified:** the exact commit's full required workflow completed successfully.
- **Device-verified:** tested on a named physical device, OS/ROM and build.
- **Designed / planned:** documented but not implemented.
- **Pending:** evidence or user action is still required.
- **Blocked:** a concrete dependency or unresolved decision prevents safe progress.

For each milestone, record: date, commit SHA, changed areas, tests, exact CI run/result, device validation state, known limitations and next action.

Do not report every small operation to the user. Report milestone outcomes, meaningful risks, CI status, and only the device actions or decisions the user must perform.

## 9. Session end / handoff update protocol

Before ending a work session:

1. Ensure all intended changes are committed, or clearly identify any uncommitted/unfinished work (prefer not to leave partial repository edits).
2. Update this file's checkpoint, implementation status and next execution queue if they changed.
3. Append a concise dated entry to [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md) containing commit SHA, exact CI run/result and any caveats.
4. Update [PROJECT_AUDIT.md](PROJECT_AUDIT.md), [PRODUCT_GAPS.md](PRODUCT_GAPS.md) or an ADR when the change affects audit status, roadmap priority or architecture decisions.
5. Verify that links and filenames are correct and that the live branch HEAD matches the handoff checkpoint.
6. Leave one clear next action, not a vague instruction such as "continue improving."

## 10. User interaction contract

The user has authorized autonomous continuation when they say **“继续”**. Continue with the highest-priority unfinished task in this handoff and the live repository; do not ask for routine approval or repeat known context. Pause only for material risk, irreversible action, missing user-only device validation, or a genuinely ambiguous product decision. Keep progress reports concise.
