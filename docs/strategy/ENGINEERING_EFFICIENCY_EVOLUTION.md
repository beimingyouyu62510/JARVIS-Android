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

- **Every work session:** capture meaningful friction and update the active handoff if next steps or blockers changed. Do not create noise for trivial observations.
- **At each batch boundary (normally ~5 sessions):** review accumulated observations, choose at most one or two high-value process experiments, and record a short batch retrospective alongside the code validation plan.
- **Every 7 days:** include process health in the lightweight project health check.
- **Every 14 days:** include an explicit efficiency-system review in the comprehensive project audit.
- **At milestones:** review whether the process helped deliver the milestone and whether its validation evidence was sufficient.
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

The first experiment is the consolidated validation batch policy. Its first evaluation occurs at the next completed batch. Do not claim measured improvement until the before/after evidence exists.


## Consolidated CI trigger policy

- Pull requests targeting `main` continue to run Android CI automatically.
- Direct updates to `main` no longer start a full build for every small change. Run the workflow manually once the planned work batch is integrated and reviewed.
- A manual dispatch on `main` also publishes the installable APK and KernelSU ZIP as prerelease assets; PR validation only uploads workflow artifacts.
- This changes scheduling, not validation coverage. Keep lint, JVM tests, instrumentation-source compilation, APK build and KernelSU ZIP checks intact. Security, authorization, persistence/recovery and release-signing risks still require immediate focused validation.
