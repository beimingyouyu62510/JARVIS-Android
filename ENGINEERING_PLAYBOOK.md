# JARVIS Engineering Playbook
# JARVIS 工程效率与研发统筹手册

> Purpose: increase the rate of **verified user value**, not the volume of code or commits.
>
> 目标：提高**经过验证的用户价值交付速度**，而不是单纯增加代码量或提交数量。

> **Authority / 权威来源：** this file is the concise bilingual engineering overview and decision entry point, not a competing copy of every operating rule. Current detailed process rules live in [Engineering Efficiency Evolution](docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md) and [Autonomous Evolution Operating Protocol](docs/strategy/AUTONOMOUS_EVOLUTION_OPERATING_PROTOCOL.md); current implementation and validation state lives only in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md); durable architecture decisions live in [docs/decisions/](docs/decisions/). If this overview conflicts with those current sources, follow the current source and update this overview.

This playbook adapts proven software-delivery and reliability practices to JARVIS's actual scale: one accountable product owner, AI-assisted implementation, a GitHub repository, CI, and a small number of physical Android test devices. It is intentionally lightweight. It is a working policy, not a ceremony checklist.

本手册根据 JARVIS 的实际规模裁剪成熟工程实践：单一产品负责人、AI 辅助开发、GitHub 仓库、CI 和少量 Android 真机。它是一套轻量执行规则，不是形式主义流程。

## 1. Operating principles / 核心原则

1. **Outcome before output / 结果优先：** a feature is valuable only when it solves a real user problem and its behavior is verified.
2. **One source of truth / 单一事实来源：** product vision lives in `PROJECT_VISION.md`; roadmap and gaps in `PRODUCT_GAPS.md`; audit findings in `PROJECT_AUDIT.md`; durable design decisions in `docs/decisions/`; current handoff and exact status in `DEVELOPMENT_STATE.md`.
3. **Small batches / 小批量交付：** each change should be independently understandable, testable, reversible where possible, and small enough to diagnose quickly.
4. **Fast feedback / 快速反馈：** run the cheapest useful checks early; every code-validation claim must be tied to the exact candidate SHA and its actual CI result. Documentation-only commits do not inherit code validation.
5. **Reliability is a feature / 可靠性就是功能：** never trade authorization, verification, data safety or recoverability for apparent speed.
6. **Automate toil / 自动消除重复劳动：** if a manual check is repeated, evaluate whether it can be made deterministic and automated.
7. **Measure the bottleneck / 先解决瓶颈：** improve the slowest or riskiest stage in the delivery path, not whichever task looks most exciting.
8. **Learn, do not blame / 复盘而非归责：** failures should improve tests, tools, architecture or documentation.

## 2. Strategy and portfolio management / 战略与任务统筹

Every work item must map to at least one of these outcomes:

- **User value:** a user can complete a meaningful task more easily.
- **Trust and safety:** fewer unintended actions, privilege mistakes, data leaks or false success reports.
- **Reliability:** fewer crashes, duplicate side effects, stuck tasks and unrecoverable states.
- **Developer throughput:** less repeated manual work, shorter feedback loops and easier diagnosis.
- **Compatibility and release confidence:** stronger evidence across Android versions, ROMs and Root environments.

Prioritize in this order:

1. P0 security/data-loss/build blockers.
2. P1 correctness, authorization, task integrity, concurrency and recovery.
3. Work that unblocks the next roadmap milestone.
4. High-value user-facing vertical slices.
5. P2 maintainability, performance and tooling improvements.
6. Experiments and speculative features.

For work at the same priority level, compare user value, risk reduction, dependency leverage, uncertainty and total cost in plain language (for example high / medium / low). Do not calculate numerical scores or create a dashboard. Safety and data-integrity blockers take precedence. The detailed current priority gate is in [Engineering Efficiency Evolution §10](docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md).

**Portfolio balance:** keep reliability and user-visible capability work in view together. Do not spend indefinitely polishing infrastructure without producing a usable task, but do not build AI/voice/Accessibility on top of an unsafe task engine.

## 3. Flow management / 工作流管理

### Work in progress

- Limit active implementation to **one code-changing batch** on main at a time.
- Research and design for later batches may proceed, but do not let concurrent agents edit the same files or race main updates.
- Keep a short ordered queue: current batch, next two dependencies, then the remaining roadmap. Reorder only when evidence changes.
- A blocked item must state the blocker and the exact condition that unblocks it.

This is more efficient for this repository than imitating a large team's parallel sprint structure. Parallelize independent research or test review, not conflicting mainline mutations.

### Small-batch rules

- Prefer one coherent behavior change plus its tests and required docs per commit.
- Avoid giant commits that combine unrelated refactors, features and formatting.
- Keep interfaces stable and changes reversible.
- If a task cannot be verified independently, split it at a meaningful contract boundary.
- Merge/integrate frequently; do not maintain long-lived speculative branches without a concrete reason.

## 4. Definition of Ready and Definition of Done / 开工与完成标准

### Ready

A task is ready only when it has:

- a user or engineering problem statement;
- expected behavior and explicit non-goals;
- affected modules/contracts identified;
- risk level and required authorization assumptions;
- a test/verification plan;
- known dependencies and rollback/recovery approach for risky changes.

If any item is unknown, research first or mark the uncertainty. Do not fill gaps with invented assumptions.

### Done

A task is done only when:

- implementation and tests agree with the intended contract;
- existing behavior and regression cases are checked;
- lint/unit/build checks pass for the exact commit SHA;
- relevant documentation and status records are updated;
- no new security boundary is left implicit;
- device-only checks are either completed with evidence or clearly marked pending;
- the change is committed and the remote main HEAD is verified.

A green CI run is not proof of physical-device compatibility. Never label a task device-verified without device evidence.

## 5. AI-assisted implementation protocol / AI 辅助开发协议

For every implementation batch:

1. **Sync:** read live main HEAD, current source and blob SHAs, latest CI, and the relevant state/decision docs.
2. **Frame:** identify the invariant being changed, callers, dependencies, failure modes and explicit non-goals.
3. **Test:** add or update deterministic tests for the expected behavior and important negative cases.
4. **Implement:** make the smallest safe change; preserve existing behavior unless the task explicitly changes it.
5. **Review:** inspect the complete diff for API drift, accidental scope expansion, unsafe defaults, logging/privacy leaks, concurrency races and missing cleanup.
6. **Validate:** run relevant local checks when available, then CI; inspect failures and fix them before moving on.
7. **Record:** update roadmap/state/ADR only where the actual status or a durable decision changed.
8. **Verify:** confirm commit SHA, main HEAD, CI run conclusion and generated artifact identity.

Never claim that a tool action, test, CI run, device operation or release succeeded unless its result was observed. If remote execution is asynchronous, report the exact pending state.

## 6. Risk-tiered quality gates / 风险分级质量门禁

| Tier | Examples | Required gate |
|---|---|---|
| R0 — Documentation | Typo, wording, non-normative docs | Link/consistency check; CI if repository workflow runs |
| R1 — Pure logic | Planner, formatting, state mapping | Unit tests including negative/boundary cases; lint |
| R2 — Lifecycle/concurrency/storage | Task state, persistence, cancellation, Root process | Contract tests, failure injection, race/cancel tests, lint and full JVM suite |
| R3 — Privilege/security/data | Grants, Root capability, data export, memory permissions | Threat review, fail-closed tests, identity/replay tests, audit/log review, CI; physical-device gate before release |
| R4 — Platform integration/release | Accessibility, services, WindowInsets, module lifecycle, signed release | Instrumentation where feasible, target-device matrix, upgrade/rollback and privacy/resource checks |

Higher tiers inherit all lower-tier gates. If a required gate is unavailable, record it as a release blocker or explicit risk; do not silently downgrade the requirement.

## 7. Testing strategy / 测试策略

Use a testing pyramid with contracts at the center:

1. **Pure unit tests:** fast, deterministic logic; planners, state machines, policies, codecs.
2. **Contract tests:** capability schemas, adapter outcomes, task/step/attempt identity, verifier evidence, snapshot invariants.
3. **Integration tests:** Android adapters, AtomicFile, process execution, settings and logging.
4. **Instrumentation/device tests:** permissions, Root manager behavior, process death, ROM/API differences, edge-to-edge, battery/thermal and long-running behavior.
5. **Exploratory user tests:** real task completion, clarity of handoff, recovery and truthful reporting.

Test both success and refusal/failure paths. Prefer injected clocks, fake stores, fake process boundaries and deterministic schedulers over sleep-based tests. Quarantine flaky tests only with an owner and removal condition; never hide a real regression by repeatedly rerunning CI.

## 8. Continuous integration and release discipline / CI 与发布纪律

- Pull requests targeting `main` trigger Android CI automatically.
- Direct updates to `main` are validated by one manual consolidated CI run after the coherent batch is integrated and reviewed; documentation-only changes do not trigger Android builds merely because they were committed.
- A red required validation is a **stop-the-line** event for affected code: diagnose and fix or revert before unrelated implementation continues.
- Use exact commit SHA to associate CI status and artifacts; do not infer that the latest run belongs to the current HEAD.
- This is scheduling, not a reduction in test coverage. Risk-triggered early validation and exact-SHA evidence rules remain mandatory. See [Engineering Efficiency Evolution](docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md).
- Keep fast deterministic checks early. Add slow integration/device suites as separate gates when the project has the infrastructure to run them.
- Keep build artifacts traceable to commit SHA, version and signer identity.
- Before a release, require a reproducible build path, signing continuity, install/upgrade/rollback checks, target-device evidence, privacy/security review and a known rollback path.

Do not optimize CI time blindly. First measure where time is spent; parallelize independent tasks only when it does not reduce reliability or make failures harder to diagnose.

## 9. Architecture and decision governance / 架构治理

- Capability contracts are the stable boundary between intent/planning and execution.
- Models and external content are untrusted; they cannot grant permission, invent capabilities or assert verification.
- Keep policy, authorization, dispatch and verification separate.
- Prefer modular boundaries over premature microservices or plugin frameworks.
- Add an Architecture Decision Record (ADR) when a decision changes a durable interface, security model, persistence format, execution model, dependency direction or roadmap sequencing.
- An ADR records context, decision, alternatives, consequences, migration and status. Supersede old decisions explicitly; do not silently rewrite history.
- Avoid creating a new abstraction for a single call site unless it protects a meaningful invariant or enables independent testing.
- Apply the long-term complexity-governance principle in [ADR-0002](docs/decisions/ADR-0002-lightweight-engineering-operating-system.md): continuously control accumulated complexity across docs/knowledge, code/architecture, tests, dependencies, permissions/execution safety, runtime data, AI collaboration and product scope. Keep one canonical home for current facts; preserve historical evidence; turn confirmed recurring failures into preventive tests or invariants.
- Prefer deterministic checks in existing CI. Heuristic duplication/drift signals should report for review, not auto-delete or rewrite. Do not introduce a new management layer or automation service without evidence that its maintenance cost is lower than the complexity it prevents.

### Capability contract onboarding gate / 能力契约准入规则

The current implementation uses one code-owned `CapabilityRegistry` as the canonical definition source. The router revalidates that definition before dispatch, the authorization gate consumes a matching one-shot grant, and task recovery deliberately never replays a capability. Preserve these boundaries; do not replace them with a second registry or combine authorization, dispatch and verification into one component.

A source review of code baseline `7564244c6e3369510d211aa45e550d16e6e61434` found that verification still contains capability-ID-specific result mapping outside the registry. This is a **bounded maintainability gap**, not evidence of a current authorization bypass: the presently registered capabilities are narrow, and invocation identity/route checks remain in place. Do not claim the contract is already fully unified.

Before registering a new capability with a state-changing or externally visible side effect, its implementation and tests must explicitly identify:

- data read, data written, and any data sent off-device;
- required Android/Root permissions and the user-consent point;
- argument schema and trusted preconditions;
- risk and side-effect class, including idempotency and duplicate-dispatch behavior;
- timeout, cancellation and concurrency behavior;
- independent success evidence and the distinction between dispatched, verified and uncertain;
- failure recovery or compensation (or an explicit statement that the effect cannot be reversed);
- supported Android/API/ROM environment and required validation.

Keep the initial registry small. Add contract fields only when a real capability needs them, then make authorization, adapter dispatch and verification consume the same canonical definition where practical. Add a contract test proving the definition, route, authorization requirement and verifier agree. Do not add speculative fields, a generic workflow engine, or a second abstraction for capabilities that have no real implementation yet.

## 10. Continuous improvement loop / 持续改进闭环

At the end of each meaningful milestone, ask:

1. Where did work wait the longest?
2. What caused rework or a failed CI run?
3. Which manual step repeated and can be automated?
4. Which test failed to detect a regression or gave a false alarm?
5. What is the highest-risk unverified assumption?
6. What single change would improve the next batch most?

Choose **one bottleneck improvement** and add it to the queue. Do not launch a process-improvement project for every minor inconvenience.

### Project-level metrics

The detailed current policy is in [Engineering Efficiency Evolution](docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md). Treat the following as candidate diagnostic signals, not a second mandatory reporting system. Start with reliable evidence; do not set arbitrary targets before measuring.

- **Change lead time:** first implementation commit to exact-SHA green CI.
- **First-pass CI rate:** percentage of batches green without a code-fix follow-up.
- **Rework rate:** batches requiring corrective commits because of missed requirements or regressions.
- **Feedback latency:** time from a commit to actionable test/CI feedback.
- **Batch size:** files/lines and independent behaviors per commit, interpreted qualitatively.
- **Automation leverage:** recurring manual checks eliminated by reliable automation.
- **Open release blockers:** P0/P1 issues and required device tests not yet passed.
- **User-value evidence:** number of meaningful end-to-end tasks actually completed and verified on a target device.

Do not use commit count, lines of code, raw test count or story points as individual productivity scores. Metrics are for finding system bottlenecks, not judging a person or encouraging gaming.

## 11. Lightweight operating cadence / 轻量运行节奏

- **Every batch:** sync → define → test → implement → review → CI → record.
- **At each milestone:** reassess dependencies, product value, security risks and device evidence.
- **Periodic review:** follow [Project Health Review Cadence](docs/strategy/PROJECT_HEALTH_REVIEW_CADENCE.md) and the current efficiency strategy; inspect only evidence that informs a decision, not metrics for their own sake.
- **Before release:** run the complete release checklist and require explicit evidence for every platform claim.

No mandatory daily standups, story-point estimation, complex approval chains or artificial sprint deadlines are required for this project.

## 12. Practices intentionally not copied / 明确不照搬的做法

- No microservices or distributed platform architecture before there is a real scaling need.
- No heavyweight Scrum ceremonies, story points or role simulation.
- No parallel editing of mainline code that creates merge races.
- No arbitrary coverage percentage or test-count target detached from risk.
- No velocity/commit-count leaderboard.
- No feature acceleration that bypasses security, privacy or device validation.
- No blanket adoption of enterprise tooling that creates more maintenance than value.

## 13. First improvements to automate / 下一步优先自动化

1. Make CI summaries expose the exact commit SHA, test count, artifact names and signer fingerprint.
2. Add focused deterministic tests for Root execution and snapshot-to-live lifecycle integration.
3. Add a repeatable instrumentation/device smoke-test checklist and capture evidence in release records.
4. Track task completion as end-to-end user outcomes, not only successful low-level dispatch.
5. Only after a stable baseline, optimize CI duration and introduce additional automation.

These are candidate improvements, not claims that the automation already exists.

## References / 参考资料

- DORA, [Continuous delivery](https://dora.dev/capabilities/continuous-delivery/): CI, automated testing, trunk-based development, maintainability and value-stream analysis.
- DORA, [Continuous integration](https://dora.dev/capabilities/continuous-integration/): small changes, rapid feedback and fixing broken builds immediately.
- DORA, [Working in small batches](https://dora.dev/capabilities/working-in-small-batches/): independently testable increments and reduced recovery cost.
- DORA, [Software delivery performance metrics](https://dora.dev/guides/dora-metrics/): use metrics to identify bottlenecks and improve the delivery system.
- Google SRE, [Eliminating toil](https://sre.google/sre-book/eliminating-toil/): automate repetitive operational work to free capacity for engineering improvements.
