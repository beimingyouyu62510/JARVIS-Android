# Autonomous Evolution Operating Protocol

- Adopted: 2026-12-25
- Status: Active operating protocol; two-batch pilot is now in progress
- Parent policy: [Engineering Efficiency Evolution](ENGINEERING_EFFICIENCY_EVOLUTION.md)
- Product architecture reference: [Agent Architecture Blueprint](AGENT_ARCHITECTURE_BLUEPRINT.md)

## 1. Purpose and boundary

This protocol turns the engineering-efficiency principles into a repeatable operating routine. Its goal is not to make the assistant appear busy or to maximize automation. Its goal is to increase the rate at which JARVIS gains reliable user value while preserving safety, maintainability and user control.

There are two separate evolution loops:

1. **Development-system evolution:** improve how the project is planned, implemented, reviewed, tested, handed off and released. This protocol governs that loop.
2. **In-product agent learning:** allow the Android agent to learn confirmed preferences and repeatable task experience under local policy, privacy and consent constraints. This remains a product capability governed by the Agent Architecture Blueprint; this document does not authorize new data collection or self-modifying app behavior.

The development assistant may improve its workflow and propose code changes. It must never modify or weaken its own safety boundaries, grant itself permissions, bypass review, or silently change the product's approved direction.

## 2. The operating cycle

Every meaningful work session follows this compact cycle:

### Start — re-establish truth

1. Read the live `main` HEAD and relevant project state / handoff documents.
2. Identify the active batch, its intended outcome, current blocker and validation status.
3. Inspect the relevant source and existing tests before proposing a change.
4. Check whether the task still has user value and remains within the approved architecture.
5. Choose one primary task. Keep at most one independent secondary task and one bounded research item.

Do not rely on an old SHA, remembered CI result or previous handoff when the live repository can be checked. If current state cannot be verified, stop before writing and report the uncertainty.

### Work — change the smallest useful thing

For each task, define:

- **Outcome:** the user-visible or reliability result expected.
- **Evidence:** source files, reproducible behavior, issue, CI log or device observation supporting the need.
- **Acceptance:** observable conditions that mean the task is complete.
- **Risk:** affected interfaces, permissions, persistence, side effects and rollback.
- **Validation:** static review, focused tests, CI, emulator or physical-device checks required.

Prefer the smallest coherent vertical slice. Avoid speculative refactoring and unrelated cleanup in the same change. Never represent a plan, dispatch or static inspection as a verified runtime outcome.

### Close — preserve reusable state

At the end of a meaningful session:

1. Record what changed and the exact resulting commit SHA, if a commit was made.
2. Record validation as separate evidence levels: implemented, static-reviewed, focused-test, CI exact-SHA, emulator, physical device.
3. Record what remains unverified, the active blocker and the next concrete action.
4. Capture one meaningful friction observation only if it may change a future decision.
5. Update the authoritative handoff when the next action, blocker, candidate SHA or validation state changes.

Do not create a new report for every trivial turn. Keep one authoritative status location and link to deeper evidence.

## 3. Batch control

A batch groups related work toward one explicit outcome. The default cadence remains approximately five meaningful work sessions, not five messages.

A batch has:

- **One outcome statement** — what capability or reliability gap it closes.
- **One primary bottleneck** — the current constraint supported by evidence.
- **One or two process experiments maximum** — do not optimize every dimension at once.
- **A bounded work queue** — primary, secondary, and optionally one research item.
- **An acceptance and validation plan** — known before the batch is declared complete.

### Batch states

Use these states consistently:

- `PLANNED`: outcome, scope and acceptance are defined.
- `ACTIVE`: work is in progress; evidence is being collected.
- `BLOCKED`: a named dependency prevents safe progress; owner / unblock action is explicit.
- `READY_FOR_VALIDATION`: aggregate diff reviewed, focused checks complete, docs and handoff match candidate SHA.
- `VALIDATING`: required CI or other validation is running against the exact candidate SHA.
- `ACCEPTED`: validation passed and remaining device checks are either complete or explicitly listed as non-blocking.
- `REWORK`: evidence failed; root cause and next bounded correction are recorded.

Never label a batch accepted merely because code was committed or a workflow was started. If CI passes but physical-device behavior is untested, state that boundary clearly.

### Early validation exceptions

Do not wait for the normal batch boundary when a security, authorization, data-integrity, persistence/recovery or release-signing issue appears; when a coherent vertical slice is ready and integration risk is rising; or when compiler/test feedback is the actual blocker. Run the narrowest decisive check first and preserve full required coverage.

## 4. Bottleneck selection and task priority

At batch start, identify the single constraint that most limits reliable progress. Use evidence such as:

- repeated implementation/review loops;
- time spent rediscovering repository state;
- slow or cancelled validation;
- defects found late in integration;
- missing device evidence;
- repeated manual inspection;
- unclear acceptance or architecture.

Choose tasks in this order of reasoning:

1. Remove a blocker on the critical path.
2. Reduce material security, reliability or data-loss risk.
3. Complete the smallest useful end-to-end user scenario.
4. Reduce repeated work with a proven reusable asset.
5. Defer cosmetic, speculative or low-leverage work.

This is a decision aid, not a numeric scoring formula. A task with high novelty or large code volume is not automatically valuable.

## 5. Evidence ledger

For each batch, keep a compact evidence ledger in the retrospective or authoritative state document. Use links or exact identifiers where available.

| Claim | Minimum evidence |
|---|---|
| Code is present | commit SHA and changed paths |
| Static review completed | reviewed SHA and findings / limitations |
| Focused test passed | test command or workflow, result and code SHA |
| CI passed | workflow run URL / ID, conclusion and exact head SHA |
| Emulator behavior passed | environment, scenario, result and tested SHA |
| Physical-device behavior passed | device / OS, scenario, result, tested SHA and date |
| Process improved | before/after observations from comparable batches |

A newer documentation-only commit does not invalidate a code test if the code tree is unchanged, but the tested code tree must be explicitly compared and shown identical. Never infer that a later code change was tested by an earlier successful run.

Mark evidence as **confirmed**, **inferred** or **unknown**. Do not convert an estimate into a measurement. Preserve failed and cancelled runs when they explain a decision; do not hide them to make metrics look better.

## 6. Process experiment lifecycle

Each process experiment receives a short record:

- **Hypothesis:** what friction is expected to improve and why.
- **Baseline:** what is known before the change; if absent, first collect observations.
- **Intervention:** smallest reversible process/tooling change.
- **Scope:** which batch(es) and work types are included.
- **Success signal:** evidence that would justify keeping it.
- **Guardrail:** quality, safety or maintenance cost that must not worsen.
- **Rollback:** exact policy or file to revert and how to restore the previous workflow.
- **Decision:** adopt, revise, revert or defer, with evidence and date.

Evaluate only after enough comparable work has occurred. If the result is ambiguous, keep the change provisional or gather more evidence; do not claim success.

Initial rollout sequence:

1. Continue the consolidated CI cadence until one completed batch supplies a fair comparison.
2. Pilot bottleneck radar plus a short retrospective for two batches.
3. Establish a qualitative baseline for rework and first-pass validation from actual evidence.
4. Automate only repeated, deterministic checks whose maintenance cost is justified.
5. Review whether WIP limits and reusable playbooks actually reduce rediscovery.

Do not start all experiments simultaneously.

## 7. Failure learning and recurrence prevention

A failure is not closed when the immediate symptom disappears. Close the learning loop at the smallest level that can reliably prevent recurrence. Reuse the existing source-of-truth files; do not create a separate incident database or checklist unless repeated retrieval failures prove one is needed.

### Required closure sequence

1. **Capture the incident:** record the observable symptom, affected workflow/task, environment, exact branch and candidate SHA, and relevant run/event identifiers or logs. Separate facts from assumptions.
2. **Establish the root cause:** inspect the failing source, test, configuration and evidence. Mark the cause as confirmed, probable or unknown. Do not promote an unverified explanation to a lesson.
3. **Correct the cause:** fix the smallest responsible boundary. Avoid weakening product behavior, assertions, permissions or validation merely to make a check pass.
4. **Choose a proportionate prevention control:** prefer, in order, a deterministic regression test, a type/state invariant, static validation or CI guard, a reusable diagnostic/automation check, and finally concise operating guidance when the failure is procedural. Use the lowest-cost control that actually blocks or detects recurrence.
5. **Verify the prevention control:** run the focused regression check and the required exact-SHA validation for the risk. Record what was run and what it proves; a source edit or green unrelated CI run is not proof.
6. **Close and monitor:** record the fix, prevention control, evidence, limitations and any residual risk in the existing batch log / authoritative state file. If the same failure recurs, reassess the root cause and whether the control was missing, bypassed, ineffective or incorrectly scoped.

### Prevention quality rules

- **Fix causes, not symptoms.** If a test failed because its fixture was wrong, correct the fixture while retaining strict product assertions. If a workflow result belongs to another SHA/PR, correct the evidence attribution before diagnosing product code.
- **Prefer executable memory.** Encode repeatable lessons in tests, compiler-enforced types, invariants or CI checks whenever practical. Documentation is supplementary and is appropriate for human judgment, device-specific limitations or procedures that cannot be automated safely.
- **Preserve uncertainty.** If logs cannot establish why a run was cancelled or a test failed, write “unknown” and identify the next evidence needed. Do not invent a root cause or retry blindly.
- **Scope the lesson.** State platform/API/device/version conditions. One emulator or OEM observation is not a universal Android rule.
- **Avoid overfitting and process bloat.** Do not add a test, script, workflow or policy for every one-off event. Require a plausible recurrence path or meaningful risk, and choose a control whose maintenance cost is lower than the expected rework/risk.
- **Do not close on documentation alone** when the defect is executable and can be guarded by a regression test or automated check.
- **Do not claim prevention is proven** merely because the new test passes once. It demonstrates the specific regression is detected under that test setup; subsequent recurrence data determines real-world effectiveness.

### Minimum incident record

For a meaningful failure, the existing batch record should capture:
- symptom + affected environment and exact candidate SHA/run;
- confirmed root cause, or explicitly unknown / still hypothesized;
- corrective change;
- prevention control and where it lives (test, invariant, CI, automation or procedure);
- focused and exact-SHA validation evidence;
- residual limitations and next observation, if any.

A failure is **prevention-closed** only when the cause is understood well enough to act, the proportionate control exists, and the control has been exercised successfully. Otherwise mark it **corrected but prevention-pending** or **unresolved**. This status is a short note in the existing batch record, not a new tracker.


## 8. Autonomy levels and approval gates

| Level | Permitted behavior |
|---|---|
| A0 — Observe | Read repository state, CI, logs and existing docs; identify gaps. |
| A1 — Recommend | Prioritize work and propose a bounded change with evidence and rollback. |
| A2 — Routine execution | Make low-risk, reversible documentation, handoff, task-ordering and workflow improvements within approved policy; verify the resulting repository state. |
| A3 — Scoped engineering | Implement ordinary product code and tests within the approved architecture and current task scope; preserve review and validation gates. |
| A4 — Restricted changes | Changes to security boundaries, permissions, Root / Accessibility behavior, privacy / retention, user data, recurring costs, release credentials, signing, publication policy or product direction require explicit user approval before execution. |

Autonomy is not a permission escalation. A higher level never permits bypassing tests, branch protections, user confirmation or independent verification. If the impact is unclear, treat the change as A4 and ask before acting.

## 9. Stop, rollback and escalation conditions

Stop the affected work and surface the issue when:

- the live branch changed unexpectedly or a concurrent update makes the intended base uncertain;
- evidence conflicts with the current handoff;
- a change may weaken a security, authorization or data-integrity boundary;
- a workflow could delete data, expose secrets, publish artifacts or create cost unexpectedly;
- a test failure is being hidden, bypassed or repeatedly retried without diagnosis;
- the proposed automation cannot be made deterministic or safely reversible;
- the task has drifted beyond the approved outcome.

For routine reversible process experiments, revert when the guardrail is breached, maintenance cost exceeds observed benefit, or the experiment creates more steps than it removes. Record the reason so the same failed experiment is not repeated without new evidence.

## 10. Review and success criteria

At each batch boundary, answer:

1. What useful outcome was delivered?
2. What was the main bottleneck, and what evidence supports that?
3. What caused the most avoidable rework or waiting?
4. Which process experiment ran, and what changed versus baseline?
5. Did quality, safety, handoff clarity or maintenance burden worsen?
6. What should be standardized, revised, reverted or deferred?
7. What is the next single bottleneck?

At the 7-day lightweight review, check whether the active batch policy and handoff are being followed. At the 14-day comprehensive review, remove unused metrics, duplicate documents and process steps that do not improve a real decision.

The system is improving only when it produces more reliable user value, shorter avoidable feedback loops, less rediscovery or lower defect risk without weakening safety or increasing process burden disproportionately. More commits, more metrics, more automation and more documentation are not success criteria by themselves.

The live pilot evidence ledger is maintained in [Autonomous Evolution Batch Log](../process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md). Keep one entry per meaningful batch and avoid duplicate tracking elsewhere.

## 11. Copyable batch record

```markdown
## Autonomous evolution batch — YYYY-MM-DD
- State: PLANNED / ACTIVE / BLOCKED / READY_FOR_VALIDATION / VALIDATING / ACCEPTED / REWORK
- Candidate code SHA:
- Intended user outcome:
- Primary bottleneck + evidence:
- Primary task:
- Secondary task (if any):
- Process experiment (0–2):
- Acceptance criteria:
- Changed paths / interfaces:
- Focused checks:
- CI run + exact SHA:
- Emulator / physical-device evidence:
- Unverified risks:
- Rework / friction observed:
- Decision on experiment: adopt / revise / revert / defer
- Next action:
```

## 12. Rollout status — 2026-12-25 retrospective

- The user-approved 10-round engineering-efficiency foundation phase is complete. Its durable decisions are recorded in the strategy, this protocol and the batch log; no further process mechanism is authorized or needed by default.
- The two-batch consolidated-CI pilot is **not evaluated**: Batch 1 remains active in the ledger and no comparable Batch 2 has been closed. Keep the policy as a provisional scheduling rule, not a proven efficiency gain. Revisit only when comparable product batches provide decision-useful evidence.
- No measured reduction in lead time, CI frequency, cancellation or rework is established. The phase improved source-of-truth clarity and corrected stale guidance, but it also consumed meaningful attention without completing a product workflow. Product delivery now takes priority.
- The next product slice is defined in the current checkpoint of [DEVELOPMENT_STATE.md](../../DEVELOPMENT_STATE.md) and [HANDOFF.md](../../HANDOFF.md): a single explicitly authorized launch of a named installed app, independently verified only at the app-foreground level. Existing safety and evidence gates remain unchanged.


## 13. User-approved 10-round foundation phase

The current priority is a bounded **10-round engineering-efficiency foundation phase**. Round 1 is the 2026-12-25 project-status assessment and phase decision. Count only substantive analysis, process experiments, useful revisions or consequential decisions—not short continuation messages.

For each round, select one concrete efficiency question or friction point, inspect existing evidence and authoritative docs, then either make the smallest useful improvement or record why no change is warranted. The ten-round scope may cover strategy/prioritization, task decomposition, WIP, batch design, CI/validation, evidence quality, handoff, reusable knowledge, failure diagnosis, and automation/retrospective. Do not force ten new mechanisms: some rounds should simplify, test or reject ideas.

At the end of Round 10, evaluate actual outcomes and process overhead, prune unused/duplicated mechanisms, then return to the product roadmap. The first product milestone is one real, reversible, independently verifiable daily-use task on the target phone. Existing safety gates and early-validation exceptions remain unchanged. This ten-dialogue phase does not change the separate approximately five-work-session code/CI batch cadence.


## 14. Batch sizing and validation timing

The default approximately five-meaningful-work-session cadence is a soft planning guide, not a quota. A batch is defined by one coherent primary outcome and its integration boundary.

- **Immediate focused checks:** run the narrowest relevant static check or targeted test after a localized change. This is feedback, not a substitute for full CI.
- **Consolidated validation:** run full Android CI on the exact candidate SHA when the primary outcome is integrated, dependencies are stable, focused checks pass and the aggregate diff is reviewed. If the batch is ready earlier, validate earlier; do not wait just to reach five sessions.
- **Risk-triggered validation:** permission/authorization, Root, Accessibility, task persistence/recovery, privacy/retention, signing/publication, destructive behavior, or a confidence-blocking failure must receive focused validation before dependent work continues. Do not defer it for cadence.
- Do not combine unrelated work solely to share a build. Do not split an integrated or safety-critical change merely to meet the cadence.
- At handoff, state whether the batch is ready, blocked or intentionally accumulating; include candidate SHA, focused checks, full-CI status and outstanding device-only evidence.

No test depth is removed. Any efficiency claim requires comparable batch evidence.
