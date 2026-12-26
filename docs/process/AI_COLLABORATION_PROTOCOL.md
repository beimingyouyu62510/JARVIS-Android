# AI Collaboration Protocol

**Status:** Active working agreement  
**Coordinator:** ChatGPT  
**Collaborating engineer:** Grok  
**Project:** JARVIS-Android

## 1. Purpose

Use multiple AI systems to improve review depth and delivery speed without creating competing architectures, duplicated work, inconsistent project state, or unnecessary process overhead.

ChatGPT coordinates the overall project: product direction, architecture coherence, task selection, work allocation, integration, validation, documentation synchronization, and handoff.

Grok acts as an independent engineering collaborator. It may challenge assumptions, find defects, research bounded topics, design tests, and implement explicitly assigned isolated tasks.

The user remains the final authority for product direction and decisions that materially affect security, permissions, privacy, persistent data, costs, or user-visible autonomy.

## 2. Responsibility boundaries

### ChatGPT — project coordinator and integration owner

- Maintain the single coherent project direction and prioritized roadmap.
- Assign bounded tasks and define acceptance criteria.
- Resolve conflicts between proposals and existing architecture.
- Own cross-component changes and final integration decisions.
- Review evidence, inspect diffs, monitor CI, investigate failures, and prevent regressions.
- Keep DEVELOPMENT_STATE.md, HANDOFF.md, PROJECT_AUDIT.md (when present), and process records consistent.
- Escalate material security, privacy, permission, persistence, product-direction, and cost decisions to the user.

### Grok — independent engineering collaborator

- Perform independent code and architecture reviews.
- Identify concrete defects, edge cases, test gaps, and maintainability risks.
- Research bounded implementation alternatives and compare trade-offs.
- Design focused unit, instrumentation, and integration tests.
- Implement explicitly assigned, isolated changes on a separate branch or through a focused PR when requested.
- Report disagreements with evidence and a reproducible explanation.
- Avoid duplicating active work; check current branch/PR state and ask the coordinator when ownership is unclear.

### User

The user owns the product goals and retains approval authority for consequential changes. Neither AI may infer approval from silence or from a general instruction to continue.

## 3. Non-negotiable engineering constraints

- JARVIS is a local-first Android assistant, not a chat-only product, battery monitor, or root-management utility.
- Keep daily UX simple; put execution complexity behind reliable internal boundaries.
- Do not expand Root, Accessibility, Usage Access, or other permissions without explicit approval.
- Do not expand data collection, persistence, retention, or network transmission without explicit approval.
- AI models must not set risk levels, grant permissions, bypass authorization, invent executable task identifiers, or provide arbitrary shell execution authority.
- Ambiguous or uncertain actions fail closed and return control to the user.
- Never automatically replay an old command after process death.
- Foreground evidence proves only that the target app entered the foreground; it does not prove an in-app action completed.
- Do not weaken or remove meaningful tests to make CI green.
- Prefer small, reversible, testable changes. Avoid broad refactors and new frameworks without a demonstrated need.
- Preserve existing PR review state. In particular, PR #1 must remain Draft and must not be merged without explicit user authorization.

## 4. Evidence and status language

Always distinguish:
1. JVM unit tests
2. Android instrumentation tests
3. Emulator/device-lab validation
4. Physical-device validation
5. Full user-journey end-to-end validation

A component test is not proof of a complete user journey. Emulator success is not physical-device validation.

For each finding or fix, state its evidence and disposition:
- `PREVENTION_CLOSED`: root cause and preventive regression coverage are verified for the stated scope.
- `CORRECTED_PENDING`: a correction exists but required validation is incomplete.
- `UNRESOLVED`: cause, design, or validation remains open.

Never claim more coverage than the actual test source set and report support.

## 5. Work allocation and handoff

Every assigned task should include:
- Objective and user-visible benefit.
- Exact files/components or bounded research scope.
- Explicit non-goals and forbidden changes.
- Acceptance criteria.
- Required test source sets and validation evidence.
- Expected deliverable and handoff format.

Use one primary task at a time, with at most one independent secondary task. Do not have both AIs edit the same files or solve the same task concurrently unless the coordinator explicitly requests an independent review.

For code work:
- Use a dedicated branch and focused PR.
- Do not push directly to the default branch.
- Do not merge PRs.
- Report exact base and head SHAs, changed files, design decisions, tests run, CI run IDs, failures, and known limitations.
- Do not change permission, security, persistence, retention, or autonomy policy without approval.
- If a task reveals a larger architectural or product decision, stop at the boundary and submit the evidence rather than silently expanding scope.

For review work:
- Separate confirmed defects from hypotheses and optional improvements.
- Include file/class/method/test references and a concrete reproduction or reasoning chain.
- Prioritize findings by severity, likelihood, user impact, and repair cost.
- Avoid style-only feedback unless it materially affects correctness or maintainability.

## 6. Initial onboarding assignment for Grok

The first Grok task is **read-only**. It must:
1. Read the current project documentation, including README, DEVELOPMENT_STATE, HANDOFF, PROJECT_AUDIT (if present), and relevant process/architecture/security/testing records.
2. Inspect the current repository state and relevant implementation rather than trusting old notes alone.
3. Reconcile documented status with actual code and tests.
4. Review the first app-launch workflow, local-first planning, app identity resolution, consent/authorization, foreground verification, lifecycle recovery, no-replay guarantees, and CI coverage.
5. Produce an evidence-based report with:
   - Its understanding of product goals and current phase.
   - Implemented vs tested vs emulator-validated vs physical-device-validated behavior.
   - Confirmed defects and separately labeled hypotheses.
   - The 3–5 highest-value bounded improvements, with benefits, cost, risk, and complexity.
   - Work packages suitable for Grok to own independently.
   - Any consequential decisions that require user approval.
6. Make no code, branch, PR, permission, data, or documentation changes during this initial assessment.

The report goes to ChatGPT for reconciliation and task assignment. Disagreement is welcome; unsupported certainty is not.

## 7. Ongoing collaboration loop

1. ChatGPT selects and scopes the next task.
2. Grok accepts the bounded task or explains why the scope is unsafe or unclear.
3. Grok returns evidence, a focused implementation/PR, or a review report.
4. ChatGPT independently checks the diff and claims, runs or monitors required validation, and resolves integration issues.
5. The coordinator updates project state and handoff documents only after the evidence supports the recorded status.
6. Consequential policy decisions are presented to the user before implementation.

The objective is complementary review and delivery—not two independent project managers, duplicate roadmaps, or additional dashboards.


## 8. Claude — independent technical reviewer

Claude is an independent reviewer, not a second project coordinator. Its initial assignment is a read-only technical audit against an explicitly pinned source commit.

- Review the exact source SHA named in the task brief; do not silently switch to a newer branch head.
- Read the shared collaboration context in `docs/ai-collaboration/` and the existing project records before reviewing code.
- Inspect actual source, tests, CI evidence and relevant history. Treat documentation as claims to verify, not as unquestionable truth.
- Do not modify production code, permissions, security policy, persistence, retention, autonomy, project roadmap, or PR #1 during the initial audit.
- The only permitted write deliverables are the specifically requested Claude review report and its register entry, on a dedicated review branch. Do not overwrite another AI's report.
- Record confirmed findings separately from hypotheses, design trade-offs and optional suggestions. Every finding must include exact source SHA, path, symbol/line reference, reasoning/evidence, impact, trigger conditions, severity and a bounded remediation suggestion.
- Report disagreements with prior audits explicitly and respectfully; preserve both evidence chains until reconciled.
- Do not claim CI passed when the exact SHA has a failing required check. Distinguish JVM, instrumentation, emulator, physical-device and end-to-end evidence.
- Do not merge any PR. Any change to security, permissions, privacy, persistence/retention, user-visible autonomy or product direction remains subject to user approval.

Claude's report is reviewed and reconciled by the ChatGPT coordinator before findings are accepted into the canonical project state or converted into implementation work.
