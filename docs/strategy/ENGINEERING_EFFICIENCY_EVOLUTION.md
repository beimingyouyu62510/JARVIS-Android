# Engineering Efficiency Evolution System

- Adopted: 2026-12-25
- Status: Active process policy
- Owner: JARVIS project maintainers; the AI development assistant may operate the routine loop within the guardrails below.
- Purpose: continuously improve how JARVIS is planned, implemented, reviewed, tested, handed off and released—not merely optimize code output speed.

## 1. Operating principle

Treat the engineering process as an improvable system. Improvements must be evidence-led, low-risk, reversible where practical, and measured against product delivery and reliability. Do not optimize a proxy metric at the expense of safe, useful JARVIS capabilities.

The loop is:

1. **Observe:** collect facts from commits, CI runs, test reports, issue/defect history, handoffs and completed work batches.
2. **Diagnose:** identify repeated friction, waiting, rework, avoidable context loss, duplicated checks, unclear ownership or process drift.
3. **Propose:** state the observed evidence, likely root cause, proposed smallest change, expected benefit, cost, risk and success measure.
4. **Experiment:** trial the change in a bounded scope or one development batch.
5. **Evaluate:** compare the outcome with the baseline; include negative effects and uncertainty.
6. **Standardize or revert:** successful changes become documented policy, scripts, templates or automation; unsuccessful changes are reverted or explicitly parked.
7. **Revisit:** review whether adopted optimizations remain useful and whether new bottlenecks have appeared.

## 2. What to observe

Use a small set of decision-useful indicators. Avoid collecting metrics merely because they are easy to count.

| Dimension | Signals | Interpretation |
|---|---|---|
| Delivery flow | completed acceptance items per work batch; blocked items; age of blockers | Are we delivering useful capability? |
| CI efficiency | full CI runs per batch; queue/runtime; cancelled or redundant runs; failure causes | Are validation cycles consolidated without losing confidence? |
| Rework | reopened tasks; repeated fixes; regressions; changes superseded soon after landing | Are planning and implementation improving? |
| Handoff/context | time or steps needed to resume; missing/contradictory handoff facts | Can work continue without rediscovery? |
| Quality and safety | defects by severity; test gaps; unsafe or unverified claims; recovery failures | Is speed being purchased at unacceptable risk? |
| Product alignment | progress on the smallest useful end-to-end assistant capability; scope drift | Does the work move JARVIS toward its actual purpose? |

Record numeric values only when the source makes them reliable. Otherwise record a qualitative observation and mark it as an estimate. Never invent baselines or precision.

## 3. Work-batch and build policy

- Default to a development batch of approximately **five work sessions** before one consolidated full Android CI run.
- A session is a meaningful work/resume cycle, not a user message count. Several short messages in one uninterrupted task do not automatically count as separate sessions.
- During the batch, continue code review, diff inspection, static reasoning, focused local checks when available, documentation and test design. Do not trigger full CI after every small change.
- At the batch boundary, consolidate related changes, inspect the complete diff, check dependencies and regression risks, then run the appropriate validation suite once against the exact resulting code SHA.
- Build earlier when a coherent vertical slice is ready, when integration risk is rising, or when a real blocker requires compiler/test feedback. Do not wait mechanically for five sessions.
- Security, authorization, data-integrity, persistence/recovery and release-signing risks trigger immediate focused validation; they are exempt from batching.
- Never suppress or weaken required tests simply to reduce CI time. Group compatible checks into one workflow where practical.
- Do not push a new commit while a valuable validation run is active if doing so would cancel it; wait for its result unless a critical fix is required.

## 4. Optimization proposal format

Every non-trivial process improvement proposal must contain:

- **Observation:** what happened, with links/SHA/run IDs or a concrete example.
- **Root-cause hypothesis:** why it happened; distinguish confirmed cause from guess.
- **Change:** the smallest process/tooling change that addresses it.
- **Expected benefit:** time, reduced rework, better quality or clearer handoff.
- **Cost and risk:** maintenance burden, complexity, security and failure modes.
- **Experiment scope:** where and for how long to trial it.
- **Success criteria:** observable evidence that would justify adoption.
- **Rollback:** how to undo it if it makes work worse.
- **Decision:** adopt, revise, reject or defer, with date and evidence.

## 5. Autonomy and guardrails

The AI development assistant is expected to proactively identify and propose routine improvements, update project process documentation, maintain handoff notes, group work into coherent batches and implement low-risk reversible process improvements when repository access and validation permit.

The assistant must not silently:
- weaken security checks, tests, branch protections or release gates;
- change authorization, Root, Accessibility, privacy or data-retention boundaries under the guise of efficiency;
- delete user data, secrets, history or validation evidence;
- introduce paid services, external accounts or new recurring costs;
- claim an optimization succeeded without comparing evidence;
- rewrite project priorities or product direction in a way that conflicts with user-approved goals.

Changes with material security, privacy, data-integrity, recurring-cost, release or product-direction impact require explicit user approval. Routine documentation, task sequencing, batching and reversible workflow improvements do not require repeated approval, but must be recorded.

## 6. Review cadence

- **Every work session:** capture meaningful friction and update the active handoff only when the next action, blocker or evidence changes. Avoid status noise.
- **Review procedure:** follow [Autonomous Evolution Operating Protocol §10](AUTONOMOUS_EVOLUTION_OPERATING_PROTOCOL.md). The actual 7-day / 14-day schedule is owned by [Project Health Review Cadence](PROJECT_HEALTH_REVIEW_CADENCE.md); do not maintain a second schedule here.
- **At milestones:** review whether the process helped deliver the user outcome and whether its validation evidence was sufficient.
- **Immediately:** investigate process failures that contributed to a P0/P1 security, data-integrity, authorization or release incident.

## 7. Batch retrospective template

```markdown
## Engineering batch retrospective — YYYY-MM-DD
- Batch / code SHA:
- Sessions included:
- User-visible outcomes completed:
- Validation evidence:
- CI runs: planned / actual / cancelled / redundant
- Main friction observed:
- Rework or regressions:
- Process experiment:
- Result versus baseline:
- Decision: adopt / revise / revert / defer
- Next process improvement:
```

## 8. Initial experiments and priorities

1. **Consolidated validation batches:** apply the approximately five-session cadence; measure redundant/cancelled runs and time-to-feedback.
2. **Single authoritative handoff:** keep immediate next actions, exact code SHA, CI status, blockers and unverified device checks in HANDOFF.md; avoid contradictory duplicate status.
3. **Evidence-linked status:** distinguish implemented, static-reviewed, CI-verified, emulator-tested and physical-device-verified.
4. **Batch-level diff review:** inspect the aggregate diff and affected interfaces before full CI, rather than discovering related issues one commit at a time.
5. **Reusable failure playbooks:** when a CI or device issue repeats, record its root cause and proven diagnostic steps once, then reuse them.

The consolidated validation policy remains provisional. Its two-batch pilot is not complete (only Batch 1 is recorded as active); evaluate it only after comparable product batches close. Do not claim measured improvement without before/after evidence.


## Consolidated CI trigger policy

- Pull requests targeting `main` continue to run Android CI automatically.
- Direct updates to `main` no longer start a full build for every small change. Run the workflow manually once the planned work batch is integrated and reviewed.
- A manual dispatch on `main` also publishes the installable APK and KernelSU ZIP as prerelease assets; PR validation only uploads workflow artifacts.
- This changes scheduling, not validation coverage. Keep lint, JVM tests, instrumentation-source compilation, APK build and KernelSU ZIP checks intact. Security, authorization, persistence/recovery and release-signing risks still require immediate focused validation.


## 9. Project-level continuous improvement mechanisms

The engineering loop should optimize the whole delivery system, not just individual coding steps. Apply the following mechanisms incrementally; do not introduce a heavyweight process or a dashboard that costs more effort than it saves.

### 9.1 Bottleneck radar

At the start of each meaningful work batch, identify the single largest current constraint to reliable user-visible progress. Consider:
- implementation throughput;
- unclear requirements or architecture;
- build/test feedback latency;
- physical-device access and verification;
- integration and regression risk;
- handoff/context rediscovery;
- repeated manual operations.

Record the evidence and choose one primary bottleneck for the batch. A secondary concern may be tracked, but avoid spreading the batch across many unrelated process experiments. Reassess the bottleneck at the next batch boundary; do not assume last batch's constraint remains current.

### 9.2 Outcome-first task prioritization

Prioritize work using four qualitative dimensions:
1. **User value:** how much does this move a real JARVIS scenario forward?
2. **Risk reduction:** does it reduce security, reliability, data-loss or regression risk?
3. **Unblocking leverage:** does it unlock several dependent tasks or shorten a critical path?
4. **Cost and uncertainty:** implementation, review, validation and maintenance effort.

Prefer small tasks that unblock a critical path or close a useful end-to-end slice. Do not treat novelty, code volume or apparent activity as priority. Keep the scoring lightweight; avoid false numerical precision.

### 9.3 Rework and first-pass quality

Track a small number of observable signals across batches:
- tasks reopened or materially revised after review;
- repeated occurrences of the same defect/root cause;
- CI first-pass result and failure category;
- regressions introduced by recent changes;
- handoff facts that had to be rediscovered or corrected.

Interpret these with context. A justified change in understanding is not automatically waste, and one unusually difficult task should not distort the baseline. Establish a baseline before setting numeric targets. The goal is fewer avoidable loops, not fewer reviews or weaker tests.

### 9.4 Knowledge compounding

When a problem has been solved, decide whether its verified solution should become a reusable asset:
- a short troubleshooting playbook;
- a test or static validation script;
- a code-review checklist;
- a documented architectural invariant;
- a handoff template or CI diagnostic procedure.

Capture the symptom, confirmed root cause, proven remedy, verification evidence and known limits. Clearly label hypotheses and device-specific observations. Search existing documentation before creating another overlapping guide. Prefer one authoritative location and link to it from other documents.

### 9.5 Automation trigger

When the same manual operation recurs around three times, assess whether automation is worthwhile. Automate only when expected saved effort and error reduction exceed implementation, maintenance and failure-recovery costs. Prefer deterministic, read-only checks first (for example repository-tree integrity, stale SHA references, artifact structure and batch diff summaries). Any automation that writes, deletes, grants permissions, publishes releases or touches user data must have explicit safeguards and appropriate approval.

### 9.6 Work-in-progress limits

Default active work-in-progress:
- one primary implementation or integration task;
- one secondary task that can proceed without destabilizing the primary task;
- one bounded research item only when it informs a near-term decision.

Do not start more work merely to avoid waiting. When the primary task is blocked, either resolve the blocker, perform a clearly independent secondary task, or record the dependency and stop. Reduce context switching and half-finished branches of work.

### 9.7 Decision and learning record

For consequential technical/process decisions, record a concise decision note:
- context and problem;
- chosen approach and alternatives considered;
- reason for the choice;
- evidence available at decision time;
- consequences, trade-offs and conditions that would trigger reconsideration.

Do not create a separate formal record for every trivial implementation detail. Revisit decisions when assumptions change, new evidence contradicts them, or a scheduled project audit finds them stale.

### 9.8 Batch exit criteria

A batch is ready for consolidated validation when:
- its intended user-visible or architectural outcome is explicit;
- related changes are integrated and the aggregate diff is reviewed;
- changed interfaces and likely regressions are identified;
- required focused checks are complete;
- documentation and handoff reflect the exact candidate SHA;
- CI is run against that exact SHA, with results recorded before calling the batch validated.

If any criterion is not met, mark the batch as incomplete or blocked rather than silently declaring it done.

### 9.9 Guard against process bloat

- Do not create a metric, script, meeting, document or approval step without a concrete decision it will improve.
- Review whether each new process mechanism is still used and useful during the 14-day efficiency review.
- Prefer deleting or simplifying redundant process over adding another layer.
- Preserve security, test depth, independent verification and user control even when they increase short-term effort.

## 10. Next improvement experiments

After the consolidated CI cadence has enough evidence for its first evaluation:
1. Pilot the bottleneck radar and batch retrospective together for two batches.
2. Establish a qualitative rework/first-pass baseline from actual batch evidence.
3. Apply the automation trigger only to repeated, deterministic manual checks.
4. Review WIP limits and knowledge-playbook usefulness during the next 14-day audit.

Do not launch all experiments at once. Choose at most one or two per batch, and compare outcomes before standardizing.


## 11. Operational protocol

The repeatable session, batch, evidence, autonomy-level and rollback procedures are defined in [Autonomous Evolution Operating Protocol](AUTONOMOUS_EVOLUTION_OPERATING_PROTOCOL.md). Treat that document as the execution procedure for this policy. It does not grant new product permissions or authorize self-modification of safety boundaries.


## 12. Ten-round engineering-efficiency foundation phase — 2026-12-25

User-approved decision: complete **10 substantive dialogue/work rounds** focused on strengthening engineering efficiency before returning to the product-capability roadmap. This is a bounded foundation phase, not an indefinite pause on product delivery.

- Round 1/10 is this project assessment and explicit phase decision.
- Count only meaningful analysis, a process improvement, a reviewed/tested experiment or a consequential decision. Do not count each short “continue” message separately.
- Scope: planning/prioritization, task decomposition, WIP/batch control, evidence and validation flow, CI scheduling, handoff/context continuity, knowledge reuse, failure diagnosis, automation selection and retrospectives.
- Each round must produce a useful outcome or conclude that no change is justified. Prefer refining existing authoritative docs/workflows over parallel documents, metrics or dashboards. Do not force ten new mechanisms.
- Do not claim time savings or quality gains without comparable evidence. Do not create CI runs, permissions, data collection or costs merely for this phase.
- Preserve all security, test, review and approval gates. Process improvements must serve reliable JARVIS delivery.
- After Round 10, evaluate and prune the process, then resume product delivery with the first real, independently verifiable daily-use task workflow.
- This phase is separate from the approximately five meaningful work-session code/CI batch cadence; the two counts do not replace one another.


## 13. Lightweight priority decision gate

Use this gate when selecting the next meaningful task. It complements the qualitative dimensions in §9.2; it is not a numeric scoring system.

1. **Safety / integrity gate:** security, authorization, privacy, data-loss, recovery or release-blocking defects take precedence and receive focused validation. Do not trade these for feature throughput.
2. **Current-path blocker:** fix the smallest issue preventing the active user-visible path from being built, exercised or trusted. Confirm the blocker with evidence; do not promote speculative cleanup.
3. **Vertical-slice progress:** prefer work that advances one concrete user task through understanding, authorization, execution, independent verification and safe recovery.
4. **Enabling foundation:** implement architecture or refactoring only when the selected vertical slice demonstrably needs it, or when it removes a verified recurring bottleneck. Prefer the smallest reusable boundary.
5. **Polish / expansion:** defer unrelated UI polish, broad abstractions, extra integrations and future-platform work unless they directly support the active slice or fix a demonstrated usability problem.

For candidates at the same gate, compare user-visible value, dependency leverage, risk reduction, uncertainty and total cost (implementation + review + validation + maintenance). Use plain-language judgments such as high/medium/low and explain the deciding trade-off; do not calculate pseudo-precise scores.

Every primary task must have a one-sentence user outcome and acceptance evidence:
- **Outcome:** what the user can do that they could not reliably do before.
- **Preconditions / authority:** required app/device state and explicit permission or confirmation.
- **Success evidence:** an observable postcondition independent of the model's claim.
- **Failure / recovery:** timeout, denial, interruption and uncertain outcome behavior.
- **Validation:** focused tests, exact-SHA CI and device evidence as applicable.

Limit each batch to one primary outcome. A secondary task is allowed only if independent and does not delay or complicate the primary validation. If a task cannot be connected to a user outcome, a verified risk reduction or a concrete dependency, park it in the backlog.

Re-evaluate priorities when evidence changes. A user-reported usability blocker, new security finding or failed validation can legitimately supersede the planned order; record why rather than preserving the plan mechanically.


## 14. Task decomposition and dependency control

Keep the existing WIP limit (§9.6): one primary task, one genuinely independent secondary task, and at most one bounded research item. Do not increase WIP to create the appearance of parallelism.

Before splitting a multi-step task, write a small dependency map:
- **Outcome / work package:** the user-visible result or bounded enabling deliverable.
- **Depends on:** prerequisite decision, interface, code or evidence.
- **Can run in parallel with:** only work that does not edit the same unstable boundary or require unfinished outputs.
- **Integration gate:** what must be agreed or reviewed before dependent work starts.
- **Acceptance evidence:** the test, observable postcondition or review that closes the package.

Use these ordering rules:
1. **Serial by default for shared mutable boundaries.** Changes to the same core file/region, public contract, task-state model, permission policy or workflow configuration are one integrated work package unless the interface is frozen first.
2. **Parallelize independent outputs, not people or message streams.** Research, documentation review, test-case design and disjoint adapters may proceed in parallel when inputs and ownership are clear.
3. **Contract before implementation.** When two packages need to integrate, agree on the smallest typed interface, state transitions and error semantics first; then implement against that contract.
4. **Integrate early, validate at the batch boundary.** Bring dependent work together as soon as its contract is satisfied. Run focused checks during development; retain exact-SHA consolidated CI and device gates at the planned boundary, with earlier validation for blockers or risk.
5. **One critical path.** Identify the longest dependency chain that determines delivery. Prioritize its blockers; do not let optional parallel work delay it.
6. **Stop splitting when coordination costs exceed independence.** If packages repeatedly touch the same files, need each other's unfinished outputs, or create merge/review overhead, recombine them into one serial task.

A dependency map can be a few bullets in the task brief or batch record; do not create a separate graph, board or tracker for routine work. At handoff, state what is complete, what is blocked, the exact dependency, and the next safe action. Do not label work "parallel" merely because it can be discussed at the same time.


## 15. Batch sizing and validation timing

Size a batch around one coherent outcome and its dependency boundary, not a target number of commits. The default cadence remains approximately five meaningful work sessions, but it is a planning guide—not a quota or a reason to delay a ready integration.

Use three validation levels:
1. **Immediate focused checks:** after a localized change, run the narrowest relevant deterministic check (for example, targeted JVM tests, static validation, diff review or documentation/link checks). These checks do not replace full CI.
2. **Consolidated batch validation:** when the primary outcome is integrated, dependencies are stable, focused checks pass and the aggregate diff is reviewed, run the existing full Android CI against the exact candidate SHA. Do not wait for five sessions if the coherent batch is already ready; do not force a build at five sessions if the work is still an incomplete, safely separable investigation.
3. **Risk-triggered validation:** do not defer focused or required validation for changes involving authorization, permission boundaries, Root, Accessibility, task persistence/recovery, privacy/retention, release/signing/publication, destructive behavior, or a failure that blocks confidence in the active path. Validate the affected boundary before continuing dependent work; perform full integration validation when the affected batch is ready.

Batch close conditions:
- one primary user outcome is integrated (or the batch is explicitly closed as blocked/rejected);
- dependency contracts and changed interfaces are stable;
- focused checks and aggregate diff review are complete;
- exact candidate SHA and CI evidence are recorded, or the reason validation is pending is explicit;
- device-only evidence is separately identified and never inferred from CI.

Keep unrelated changes out of a batch merely to amortize a build. Combine changes only when they share the same outcome, dependency chain or integration boundary. If a batch grows beyond the approximate five-session guide, split only at a stable interface or record why a single integrated outcome requires more work. Never split a safety-critical change merely to meet the cadence.

The aim is to reduce redundant full builds while catching local defects early. Preserve the existing tests and validation depth; do not claim savings until comparable batches provide evidence.


## 16. Failure prevention as a permanent efficiency capability

The 10-round foundation phase is complete, but recurrence prevention is a permanent part of engineering efficiency—not a reason to reopen a broad process-improvement phase.

A failure is not fully resolved merely because the immediate symptom is fixed. Apply the closure sequence in the [Operating Protocol §7](AUTONOMOUS_EVOLUTION_OPERATING_PROTOCOL.md): capture exact evidence, establish and label root-cause certainty, correct the responsible boundary, add the lowest-cost effective prevention control, exercise that control, and record residual limitations.

Prefer executable safeguards (regression tests, type/state invariants, static checks and CI guards) over documentation-only reminders when the failure can be reproduced deterministically. Use concise guidance for human decisions, device-specific caveats and non-automatable procedures. Never weaken product assertions or safety boundaries to silence a failure; never attribute a run to a candidate without matching its event and exact SHA; preserve unknown causes as unknown.

Use the existing batch log and DEVELOPMENT_STATE/HANDOFF source-of-truth roles. Do not create a separate incident tracker, dashboard or mandatory form. Classify each meaningful incident as **prevention-closed**, **corrected but prevention-pending**, or **unresolved**. A passing regression check demonstrates that the specific test detects the regression; only subsequent evidence can show whether recurrence is actually reduced.

This capability does not authorize delaying the active product vertical slice for speculative process work. Apply it when a real failure occurs, and prioritize it immediately when the failure threatens safety, data integrity, authorization, recovery or confidence in the active path.
