# Authoritative current checkpoint — 2026-12-25

## Current code and validation

- **Product candidate:** `50856fa3115ce3c3236ed451ad29bf716444575e` on `work/ai-transcript-process-recovery`.
- **Review status:** PR #1 remains open and draft. The candidate is not merged to `main`; do not treat it as the production baseline.
- **Android CI:** run #354 (`51675318553`) completed successfully for the exact candidate SHA. Lint, JVM tests, debug build, AndroidTest Kotlin compilation, APK upload and KernelSU module upload succeeded. Release-asset publication steps were skipped in PR context as expected.
- **Android instrumentation:** run #38 (`51675318576`) completed successfully for the exact candidate SHA. The API 35 emulator instrumentation job and report upload succeeded.
- **Device boundary:** no OnePlus 9 Pro runtime result is claimed. Emulator success does not replace device validation.
- **Candidate changes:** AI transcript proposal-summary idempotency and process-session-aware recovery; dynamic launcher-label fixture in the Android capability adapter tests; app-launch pipeline and lifecycle regression coverage.
- **The app-launch workflow is not yet proven as a complete user-visible end-to-end flow.** Existing JVM integration tests exercise the typed planning/dispatch/authorization/completion/verification/lifecycle chain with controlled adapter outcomes. They do not prove the real chat UI, Android Intent, UsageEvents observation and user feedback together on a device.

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

1. Finish the dependency/contract audit with exact source references; classify findings as confirmed, potential or unproven.
2. Resolve the app-launch authorization/risk semantics before changing execution behavior.
3. Use the smallest useful extraction to reduce Activity orchestration only if it directly improves the first end-to-end workflow.
4. Add/retain integration tests that cover the shared path and failure handoff; then validate the exact resulting SHA through consolidated CI and instrumentation.
5. Keep OnePlus 9 Pro device validation separate and record the actual observed result when performed.

Do not restart the completed engineering-efficiency phase. Product delivery remains the priority.
