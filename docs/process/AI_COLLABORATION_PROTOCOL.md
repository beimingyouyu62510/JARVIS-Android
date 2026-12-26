# AI Collaboration Protocol

**Status:** Active working agreement  
**Canonical role definition:** [`docs/ai-collaboration/AI_ROLE_CHARTER.md`](../ai-collaboration/AI_ROLE_CHARTER.md)  
**Project:** JARVIS-Android

## 1. Purpose and authority

Use complementary AI capabilities to improve engineering quality and delivery speed without competing project managers, duplicated work, inconsistent project state or unnecessary process overhead.

The canonical role charter is authoritative for role-specific prompts and boundaries. Every participating AI must read it before working. If this protocol and the role charter appear inconsistent, follow the role charter and ask GPT to reconcile the documents.

The user owns product goals and retains approval authority for consequential decisions involving product direction, security, permissions, privacy, persistence/retention, cost or user-visible autonomy. No AI may infer approval from silence or from a general instruction to continue.

## 2. One coordinator, two independent reviewers

### GPT — sole coordinator and integration owner

GPT owns global coordination, architecture coherence, prioritization, task allocation, integration, cross-review, validation, regression prevention and synchronization of project records. GPT reconciles reviewer evidence against the exact source SHA, actual tests and CI results. GPT maintains one roadmap and one coherent engineering state.

### Claude — independent technical reviewer

Claude independently reviews technical correctness, architecture, authorization/security boundaries, privacy, API contracts, state consistency, maintainability and regression risks. Claude reports evidence and limitations to GPT; it does not act as a second project manager.

### Mistral — independent Android reliability reviewer

Mistral independently reviews Android runtime and platform reliability, especially Activity/process lifecycle, process death/recreation, permission/settings handoffs, Root/KernelSU interactions, cancellation and cleanup, concurrency, storage durability, clock/timeout behavior, device/ROM/API differences and instrumentation realism. Mistral reports evidence and limitations to GPT; it does not act as a second project manager.

Claude and Mistral should review independently before seeing each other's conclusions when the task requests independent review. Neither reviewer has veto power. GPT preserves and reconciles disagreements; it does not force consensus.

## 3. Non-negotiable engineering constraints

- JARVIS is a local-first Android assistant, not a chat-only product, battery monitor or Root-management utility.
- Keep daily UX simple; put execution complexity behind reliable internal boundaries.
- Do not expand Root, Accessibility, Usage Access or other permissions without required user approval.
- Do not expand data collection, persistence, retention or network transmission without required user approval.
- AI models must not set risk levels, grant permissions, bypass authorization, invent executable task identifiers or provide arbitrary shell execution authority.
- Ambiguous or uncertain actions fail closed and return control to the user.
- Never automatically replay an old command after process death or Activity recreation.
- Foreground evidence proves only that the target app entered the foreground; it does not prove an in-app action completed.
- Do not weaken or remove meaningful tests to make CI green.
- Prefer small, reversible, testable changes. Avoid broad refactors and new frameworks without a demonstrated need.
- Do not merge unverified PRs or bypass required checks. Preserve existing PR review state and branch protections.

## 4. Task assignment and handoff

Every task assigned to Claude or Mistral must include:

- Repository and branch/ref.
- Exact source commit SHA to inspect.
- Objective and bounded scope.
- Explicit non-goals and prohibited changes.
- Relevant project documents and source/test paths.
- Acceptance criteria and required evidence/tests.
- Toolchain/device access limitations, if known.
- Deliverable path, branch and whether writes are permitted.

If the source SHA is missing, ambiguous or unavailable, the reviewer must stop and ask GPT rather than guessing. Do not silently switch to a newer branch head.

Use one primary implementation task at a time, with at most one independent secondary task. Do not have two AIs edit the same files. Reviewers must not modify production code during a review-only assignment. No reviewer may overwrite another AI's report.

## 5. Evidence and status language

Always distinguish:

1. Static source inspection.
2. JVM unit tests.
3. Android instrumentation tests.
4. Emulator/device-lab validation.
5. Physical-device validation.
6. Full user-journey end-to-end validation.

A component test is not proof of a complete user journey. Emulator success is not physical-device validation. Static inspection is not dynamic reproduction. A test result applies only to the exact commit SHA that was tested.

For each finding or fix, record its lifecycle honestly:

- **Discovered:** concern raised; not yet confirmed.
- **Source-confirmed:** behavior supported by the cited source SHA; dynamic impact may remain unverified.
- **Corrected:** a code or documentation change exists on a named commit.
- **Automated validation passed:** required checks passed on that exact commit SHA.
- **Physical-device validation passed:** the stated scenario passed on a named device/ROM/Android/Root configuration.
- **Closed with limitation:** remaining unverified scope is documented and appropriately accepted.

A test-fixture correction is not a production fix. A documentation-only closure is not a code fix. Never claim more coverage than the actual test source set and report support.

## 6. Branch, PR and change controls

- Use dedicated branches and focused PRs for code changes.
- Do not push directly to the default branch unless GPT has explicitly authorized a narrowly scoped documentation action under the established workflow.
- Do not merge PRs.
- Report exact base/head SHAs, changed files, design decisions, tests run, CI run IDs, failures and known limitations.
- Do not change permission, security, privacy, persistence, retention or autonomy policy without user approval.
- If a task reveals a larger architectural or product decision, stop at that boundary and submit evidence rather than silently expanding scope.
- GPT independently reviews diffs and validation before accepting integration status.

## 7. Review finding quality

For each finding, separate confirmed defects from hypotheses, missing evidence, design trade-offs and optional improvements. Include:

- Severity and confidence.
- Exact audited source SHA.
- File and class/function/test references (line numbers where stable).
- Trigger conditions and a clear reasoning or reproduction chain.
- User-visible or system impact.
- A bounded remediation and regression-test proposal.
- What could not be verified.

Prioritize by severity, likelihood, user impact and repair cost. Avoid style-only feedback unless it materially affects correctness or maintainability.

## 8. Ongoing collaboration loop

1. GPT reads the current repository and project records, then selects and scopes the next valuable task.
2. GPT assigns independent review to Claude and/or Mistral with an exact SHA and explicit boundaries.
3. Reviewers return evidence-based reports or a focused assigned deliverable.
4. GPT independently checks claims and diffs, reconciles disagreements, and runs or monitors required validation.
5. GPT updates project state, audit, roadmap and handoff documents only when evidence supports the recorded status.
6. Consequential decisions are presented to the user before implementation.

The objective is complementary expertise and reliable delivery—not three project managers, duplicated roadmaps, extra dashboards or process for its own sake.
