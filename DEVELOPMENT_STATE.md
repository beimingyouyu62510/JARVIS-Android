# Authoritative current checkpoint — 2026-12-25

## Current code and validation

- **Last fully validated candidate:** `c48b1203e57b5a3455b29584d852d54866ad9b77` (Android CI #358 and Android Instrumentation #42 both succeeded).
- **Current unvalidated candidate:** `4fd4c19f5d08e20ec372518ac96904e181c901c1`; app-target preflight and package revalidation are implemented but still require exact-SHA CI/instrumentation.
- **PR #1:** open, draft, mergeable and not merged. This branch is a review candidate, not the production baseline.
- **Android CI #358** (`51678529184`): **success** for the exact code candidate. Lint, JVM tests, debug build, AndroidTest Kotlin compilation and artifact uploads completed.
- **Android Instrumentation #42** (`51678529061`): **success** for exact code SHA `c48b1203e57b5a3455b29584d852d54866ad9b77`.
- **Previous integrated candidate:** Android Instrumentation #39 succeeded for `a80f2315449446d891e5198f6ebb3ae7cf3513de`. It does not test the later multi-word planner change.
- **Device boundary:** no OnePlus 9 Pro runtime result is claimed. Emulator success does not replace device validation.
- **Current planner change:** deterministic local app-launch parsing now accepts multi-word launcher labels and uses word-boundary compound-action checks to avoid rejecting ordinary names such as “Candy Crush”. Regression cases cover multi-word labels and explicit compound requests. This does not introduce app-name guessing or expand execution authority.
- **Full end-to-end boundary:** the app-launch workflow is not yet proven as a complete user-visible end-to-end flow. JVM integration tests exercise the typed planning/dispatch/authorization/completion/verification/lifecycle chain with controlled adapter outcomes. Adapter instrumentation checks Android intent construction, but does not yet prove the real chat UI, first-use Usage Access consent, Intent dispatch, UsageEvents observation and final user feedback together on a device.

## Product priority

The next product milestone remains one narrow workflow: the user asks JARVIS to open one specifically named installed app.

Acceptance boundary:
- Resolve only an unambiguous installed app target.
- AI-originated proposals require explicit review before execution.
- A direct user command must remain bounded to the explicitly named app; no guessed target.
- Report foreground entry only after independent, package-filtered evidence for the current launch attempt.
- If Usage Access is unavailable/declined, resolution is ambiguous, or observation is inconclusive, report the limitation honestly and hand off. Do not claim that foreground entry proves an in-app task completed.
- No Root or Accessibility automation is needed for this first slice; no automatic replay after process death.

## Architecture audit — in progress

Confirmed strengths:
- Local and AI planning converge on the shared `LocalTaskCommand.InvokeCapability` / `executeCapability` path after AI review.
- Capability definitions and argument validation are code-owned; model proposals cannot supply route, risk, permission or task identity.
- Authorization is bound to task, step, capability and arguments, and grants are consumed once with canonical route revalidation.
- Task lifecycle persistence and verification are separate from Android platform adapters; evidence is bound to the authorized invocation.
- `TaskRuntime` is a reasonable process-scope composition root and should not be split merely to reduce file size.

Confirmed maintainability concern:
- `MainActivity.kt` is approximately 1,750 lines and mixes view construction/presentation with AI review, task-flow coordination, Usage Access setup, execution callbacks and recovery presentation. This is a cohesion risk, not proof of a current runtime defect. Prefer extracting one cohesive use-case coordinator around the app-launch vertical slice rather than a broad rewrite.

Confirmed flow-ordering discrepancy — corrected in the current candidate, pending validation:
- `MainActivity.executeCapability()` now performs non-dispatching exact installed-app resolution before the first-use Usage Access prompt. Unknown, ambiguous, missing-launch-intent and resolver-failure results stop without requesting Usage Access.
- The resolved `(label, packageName)` identity is held only alongside the in-memory command during consent/settings handoff; it is never persisted. Immediately before dispatch, the adapter resolves again and refuses to launch if the package identity changed.
- Both “continue without verification” and “return from settings and continue” paths carry the original target identity into the final dispatch check. Consent exit paths clear the in-memory target.
- API 35 instrumentation coverage verifies preflight does not dispatch and a mismatched package identity is rejected without dispatch. Exact-SHA validation of this candidate remains pending.

Open audit questions:
- Clarify capability-risk semantics for low-risk navigation such as `app.launch`; the current registry labels it `READ_ONLY`. Do not change policy behavior until the intended meaning and confirmation contract are reconciled.
- Complete call/dependency review across task lifecycle, persistence/recovery, verification and Android adapters before proposing any wider refactor.
- Determine whether route revalidation at multiple boundaries is intentional defense-in-depth or unnecessary duplicated orchestration; preserve the security checks unless evidence supports a safe simplification.

## Engineering process and safety

- The 10-round engineering-efficiency foundation is complete. Do not add process machinery without a concrete delivery bottleneck.
- Keep the current modular-monolith approach. No new Gradle modules, global event bus, microservices, dashboard or generic multi-step planner for this milestone.
- Apply failure learning through the existing regression tests, CI and batch log. Do not create a separate incident-management system.
- Never weaken product assertions or safety boundaries to make tests pass.
- Exact-SHA CI and instrumentation results must be attributed to their actual head SHA and event. CI success, emulator success and device validation are distinct evidence.
- No expansion of Root, Accessibility, permissions, data collection, background sensing, signing or autonomous action authority without the required explicit approval.

## Immediate next actions

1. Run consolidated Android CI and API 35 instrumentation against the exact current candidate; inspect failing reports before changing code.
2. Add an Activity-level regression proving unknown/ambiguous app targets do not show the first-use Usage Access prompt, if this can be tested without brittle UI coupling.
3. Complete the real chat → AI review → authorization → Intent → foreground evidence → user feedback integration audit.
4. Validate separately on OnePlus 9 Pro / crDroid Android 17; emulator evidence is not device evidence.

Do not restart the completed engineering-efficiency phase. Product delivery remains the priority.
