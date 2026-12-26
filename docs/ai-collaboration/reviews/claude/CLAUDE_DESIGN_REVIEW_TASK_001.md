# Claude Task 001 — Independent Review of GPT Reliability Fix Plan

**Assignment type:** Read-only design review  
**Coordinator:** GPT  
**Role:** Claude — independent technical reviewer  
**Repository:** `https://github.com/beimingyouyu62510/JARVIS-Android`  
**Source branch:** `work/ai-transcript-process-recovery`  
**Exact source SHA to audit:** `7564244c6e3369510d211aa45e550d16e6e61434`  
**Design branch:** `ai-review/gpt-crosscheck-001`  
**Design file:** `docs/ai-collaboration/reviews/gpt/GPT_RELIABILITY_FIX_PLAN_001.md`  
**Design file blob SHA:** `275b42a17ed2a8d8ad02bc5822f5cdddc9ccf90c`  
**Current-head recheck:** `docs/ai-collaboration/reviews/gpt/GPT_G0_CURRENT_HEAD_RECHECK_001.md`  
**Role charter:** `docs/ai-collaboration/AI_ROLE_CHARTER.md`

## Required onboarding

Before starting, read:
1. `docs/ai-collaboration/AI_ROLE_CHARTER.md` and follow the Claude prompt as the role boundary.
2. `docs/ai-collaboration/README.md`.
3. `docs/process/AI_COLLABORATION_PROTOCOL.md`.
4. `docs/ai-collaboration/CURRENT_STATE.md` and `REVIEW_REGISTER.md`.
5. The design file and exact source files/tests relevant to each finding.

The exact source SHA is the review baseline. Do not silently substitute a different commit. If you cannot resolve or check out the SHA, stop and report that limitation.

## Objective

Independently assess whether GPT's three-batch reliability fix plan is technically correct, complete, minimal and safe for the current source baseline. Verify the plan against source and tests, not merely GPT's explanations.

Review:
- 001: monotonic approval TTL and boundary tests.
- 002: same-challenge/same-proof retry after fresh Root evidence, preserving one-shot proof semantics and original TTLs.
- 003: Usage Access settings round-trip, revocation of old ticket, revalidation and fresh explicit confirmation, with no persistence/replay.
- 004: truthful cleanup-uncertain task state without claiming descendant-process containment.
- 005: foreground evidence semantics and whether tests/documentation suffice without unnecessary architecture.
- 006: moving the complete blocking authorization/persistence sequence off main while preserving durable RUNNING-before-side-effect ordering, bounded concurrency and overload behavior.

Also inspect cross-batch dependencies, state-machine legality, cancellation races, proof-consumption ordering, error handling, migration/schema impact, user-facing messaging and missing/over-scoped tests.

## Non-goals and prohibited actions

- Do not edit production code or implement fixes.
- Do not change permissions, allowlists, risk classifications, authorization policy, persistence scope or user autonomy.
- Do not modify GPT's design document or Mistral's report.
- Do not merge, retarget or close PRs.
- Do not read Mistral's review report or coordinate conclusions with Mistral before your independent report is committed.
- Do not expand the plan into a broad refactor or new framework without concrete necessity.

## Evidence standard

For each material concern state severity, confidence, exact source SHA, file/class/function and stable line references, design clause affected, reasoning, user impact, bounded correction and regression-test proposal. Separate confirmed design defects, source-confirmed constraints, plausible risks, missing evidence and optional preferences. State unavailable toolchain/build/device checks. Do not call static concerns reproduced.

## Deliverable

Create only `docs/ai-collaboration/reviews/claude/CLAUDE_DESIGN_REVIEW_001.md` on a dedicated Claude branch (preferred: `ai-review/claude-design-review-001`). Send GPT the exact report commit SHA and path. Update the register only if a non-conflicting reviewer-owned entry is permitted; otherwise leave it to GPT.

**Acceptance:** an independent evidence-based design review that approves the plan, approves it with bounded changes, or rejects specific clauses with reasons. Repeating GPT's findings is insufficient.
