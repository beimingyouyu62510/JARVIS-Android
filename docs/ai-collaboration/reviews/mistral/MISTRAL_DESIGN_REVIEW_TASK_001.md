# Mistral Task 001 — Independent Android Reliability Review of GPT Fix Plan

**Assignment type:** Read-only Android reliability design review  
**Coordinator:** GPT  
**Role:** Mistral — independent Android reliability reviewer  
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
1. `docs/ai-collaboration/AI_ROLE_CHARTER.md` and follow the Mistral prompt as the role boundary.
2. `docs/ai-collaboration/README.md`.
3. `docs/process/AI_COLLABORATION_PROTOCOL.md`.
4. `docs/ai-collaboration/CURRENT_STATE.md` and `REVIEW_REGISTER.md`.
5. The design file and exact Android source/tests relevant to each finding.

Audit only the exact source SHA above. Do not silently substitute another branch head. If you cannot resolve it or lack Android tooling, clearly report that limitation; do not pretend to have run tests.

## Objective

Independently assess whether the three-batch plan will behave reliably on real Android devices and whether its tests represent Android lifecycle/platform failure modes.

Prioritize:
- 001: monotonic time source behavior on Android and robust TTL boundaries.
- 002: Root/KernelSU evidence refresh, challenge/proof identity, one-shot consumption order, retry bounds, cancellation and timing races.
- 003: Activity recreation/process death, system Settings handoff, elapsed time, target identity revalidation and safe re-confirmation.
- 004: Android Process API behavior, su wrapper/process termination, output-reader cleanup, interruption and what can honestly be claimed about child/descendant processes.
- 005: UsageEvents timing, event ordering, same-package unrelated foreground events, permission revocation, API-level support and instrumentation realism.
- 006: main-thread disk I/O/AtomicFile sync, executor lifecycle, bounded queue/admission/rejection, cancellation, Activity/process lifetime, and avoiding starvation of the Root diagnostic worker.

Evaluate whether each regression test can reproduce the claimed platform condition. Distinguish JVM fake-clock tests, mocked process tests, Android instrumentation, emulator evidence and physical-device evidence. Identify OnePlus/KernelSU/crDroid questions requiring device validation, but do not claim they were reproduced.

## Non-goals and prohibited actions

- Do not edit production code or implement fixes.
- Do not add permissions, services, dependencies, process-tree management or new persistent state.
- Do not modify GPT's plan or Claude's report.
- Do not merge, retarget or close PRs.
- Do not read Claude's review report or coordinate conclusions with Claude before your independent report is committed.
- Do not duplicate general style/architecture review unless it materially affects Android runtime reliability.

## Evidence standard

For every material concern include severity, confidence, exact source SHA, Android trigger conditions, relevant source/test references, failure path, user-visible/system impact, bounded design correction and regression-test proposal. Classify each statement as source-confirmed, dynamically reproduced, device-dependent hypothesis, missing coverage or optional recommendation. List which JVM, instrumentation, emulator and physical-device tests you actually ran. If no device is available, state that explicitly.

## Deliverable

Create only `docs/ai-collaboration/reviews/mistral/MISTRAL_DESIGN_REVIEW_001.md` on a dedicated Mistral branch (preferred: `ai-review/mistral-design-review-001`). Send GPT the exact report commit SHA and path. Update the register only if a non-conflicting reviewer-owned entry is permitted; otherwise leave it to GPT.

**Acceptance:** an independent Android reliability review that validates or challenges platform assumptions, lifecycle handling, concurrency and test realism. Do not maximize issue count; prioritize demonstrable and actionable risks.
