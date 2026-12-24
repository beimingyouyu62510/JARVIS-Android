# Authoritative current checkpoint — 2026-12-25

## Current code and validation

- **Validated product candidate:** `a459a61d1587cb1608e0c5775e454625265057a6`.
- **PR #1:** open, Draft, not merged. Validation success does not authorize merging; keep it in Draft.
- **Android CI #369** (run ID `51681531201`): **success** for the exact candidate SHA. The validation job passed shell checks, KernelSU module metadata/ZIP layout validation, Android Lint, JVM unit tests, Debug build and APK/module artifact uploads. Release-publication steps were skipped as expected for this PR event.
- **Android Instrumentation #53** (run ID `51681531202`): **success** for the exact same candidate SHA. The API 35 AOSP ATD emulator instrumentation step and test-report upload both completed successfully.
- These are separate, independently completed workflow results; neither is inferred from the other.
- **Device boundary:** no OnePlus 9 Pro / crDroid Android 17 runtime result is claimed. Emulator success does not replace physical-device validation.
- **End-to-end boundary:** the app-launch path is not yet proven as a complete user-visible flow from chat UI through AI review, authorization, real Intent dispatch, UsageEvents evidence, final UI feedback and process recovery. The JVM pipeline tests and API 35 adapter instrumentation cover bounded portions, not the entire real-device journey.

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

Confirmed flow-ordering discrepancy — corrected and validated on the current candidate:
- `MainActivity.executeCapability()` now performs non-dispatching exact installed-app resolution before the first-use Usage Access prompt. Unknown, ambiguous, missing-launch-intent and resolver-failure results stop without requesting Usage Access.
- The resolved `(label, packageName)` identity is held only alongside the in-memory command during consent/settings handoff; it is never persisted. Immediately before dispatch, the adapter resolves again and refuses to launch if the package identity changed.
- Both “continue without verification” and “return from settings and continue” paths carry the original target identity into the final dispatch check. Consent exit paths clear the in-memory target.
- A final adjacent-path review found that the “enable and open settings” choice could encounter Usage Access already granted and dispatch immediately without passing the original preflight target. The branch now forwards `expectedAppTarget = resolvedTarget`, preserving the same package-identity continuity in this already-authorized-permission case.
- API 35 instrumentation coverage verifies preflight does not dispatch and a mismatched package identity is rejected without dispatch. Exact-SHA Android CI #369 and Instrumentation #53 both passed for candidate `a459a61d1587cb1608e0c5775e454625265057a6`.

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

1. Trace the complete chat UI → AI review → authorization → exact target resolution → Usage Access choice → launch → foreground evidence → final chat result path, including task lifecycle state on preflight failures.
2. Add Activity-level regression coverage for suppressing the first-use Usage Access prompt on unknown/ambiguous targets only if it can be tested robustly without brittle UI coupling.
3. Validate the actual flow separately on OnePlus 9 Pro / crDroid Android 17; capture device evidence rather than inferring it from emulator runs.
4. Keep PR #1 Draft and unmerged. Do not make another build solely for documentation changes.
5. Close the small UX gap in the first-use Usage Access dialog: selecting “Cancel this operation” should provide an explicit chat acknowledgement that nothing was launched and no additional permission was enabled.

Do not restart the completed engineering-efficiency phase. Product delivery remains the priority.
