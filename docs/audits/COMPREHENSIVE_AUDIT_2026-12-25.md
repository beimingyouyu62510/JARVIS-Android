# JARVIS-Android Comprehensive Project Audit

- Date: 2026-12-25
- Latest code-bearing SHA: `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486`
- Exact-SHA fast CI: Android CI #336, run `51631074949` — **success**
- Scope: repository, source, architecture, security/privacy, test evidence, workflow and documentation review
- Limitation: no physical phone was connected; no real Root grant, Usage Access grant, app UI automation or OpenAI network request was exercised.

## Executive verdict

JARVIS is a substantial safety-oriented Android assistant prototype. Its strongest work is the controlled capability registry, one-shot authorization, durable task snapshots, conservative recovery, privacy boundaries around remote planning and Usage Access, and refusal to treat dispatch as success.

It is **not yet a general-purpose intelligent phone assistant**. The user-visible AI path supports one proposed action at a time, cross-app Accessibility is only preparatory security scaffolding, and no voice, wake-word, memory engine, multi-step planner or semantic in-app workflow exists. There is no signed production release and no target-device validation.

The immediate priority is to close a small number of real correctness and evidence gaps, then deliver one useful end-to-end workflow. Do not expand generic infrastructure or add a broad Accessibility service before selecting a concrete reversible workflow.

## 1. Repository and build baseline

- Android app version `0.5.0`, versionCode 7; minSdk 26; compileSdk/targetSdk 35.
- Kotlin/JVM 17, Gradle 8.9, AGP 8.7.3.
- Fast CI builds a Debug APK and optional KernelSU helper ZIP.
- Only `main` branch exists; branch protection is disabled.
- No open issues, pull requests or published GitHub releases were found.
- No root `LICENSE` file exists. README now discloses this and avoids claiming licensed open-source reuse.
- No Gradle Wrapper is committed; local builds require separately installed Gradle 8.9.
- `MainActivity.kt` is approximately 1,406 lines and owns substantial UI, task dispatch and lifecycle glue. This is maintainability debt, not a reason for a broad refactor before the first end-to-end workflow.

## 2. Implemented capabilities

- Conversational Home UI, settings, local event logs and limited Chinese/English deterministic planning.
- Optional user-configured OpenAI planning. The current proposal allowlist is one non-Root action: open Android Settings or launch an exact-name installed app. Plans are untrusted, schema-validated and require explicit review.
- Code-owned capability registry, argument validation, one-shot authorization and task/step/capability/argument binding.
- Fixed-script, read-only Root diagnostics; no arbitrary shell execution. Sensitive system-log capture requires confirmation.
- Durable AtomicFile task snapshots, persist-before-side-effect boundaries, conservative recovery, fresh-task handoff and separate recovery-review metadata.
- Optional API 35+ foreground observation with in-app opt-in, Usage Access, exact-package/event filtering and no event-history persistence.
- Accessibility session/ticket/claim/receipt/postcondition scaffolding only. Production catalog is empty; no AccessibilityService, manifest service/permission or UI workflow exists.

Not implemented: multi-step AI plans, general agent loop, semantic in-app verification, persistent memory/learning, voice/wake word, production cross-app workflows, scheduled/proactive tasks, signed release.

## 3. Verification evidence

| Run | Code SHA | Result |
|---|---|---|
| Android CI #334 / `51629205917` | `6013fc79737bcbe112d05fd8df85f9fb6aa679ac` | Passed |
| Android CI #335 / `51630586076` | `92a4ece431c09a134ec89d1d80794642d3625e2f` | Passed |
| Android CI #336 / `51631074949` | `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486` | Passed |

Run #336 passed Shell validation, KernelSU ZIP validation, Android Lint, JVM tests, Instrumentation-source compilation, Debug APK build and APK/module artifact uploads.

The latest successful full API 35 AOSP ATD run is #33 / `51624367968`, on older SHA `ec74b7df90438c347d8b88098beae03d6995f76d`. Its inspected XML report showed **26 tests, 0 failures, 0 errors, 0 skipped**: AI parser/Keystore (3), Android capability adapter (4), foreground observer permission/revocation/unavailable behavior (3), AtomicFile review store (3), AtomicFile task snapshots (5), direct Android process/pipe lifecycle (2), and TaskRuntime/Activity/recovery-review lifecycle (6).

Limitations: this run predates later Accessibility ticket/receipt and current Android lifecycle/verifier changes; foreground tests inject the query function and do not prove a positive real UsageEvents event; AI tests do not make a real OpenAI request; Root process tests do not invoke KernelSU `su`; TaskRuntime recreation is not an OS process kill/relaunch; ZIP validation is not module installation.

OnePlus 9 Pro / crDroid Android 17 / KernelSU Next validation remains **not performed**.

## 4. Findings

### P1 — Recovery-review cross-store retention

Startup derives the review repository's known-task set from snapshots currently in `NEEDS_ATTENTION`. The state machine also permits `NEEDS_ATTENTION -> CANCELLED` and `NEEDS_ATTENTION -> FAILED`. If a reviewed task becomes terminal, its review record remains in the secondary store but is no longer in the startup known-ID set; the review store can fail closed as containing an unknown reference. No current UI action performs this transition, so this is a latent contract gap. Before adding cancellation/dismissal or changing retention, coordinate snapshot and review-record retention and add restart tests.

### P1 — Root logcat output budget mismatch

The registered capture script requests up to 500 logcat lines, while `RootCommandExecutor` defaults to a 14,000-character output cap. The snapshot is saved only for a successful, non-truncated result. Normal threadtime lines can exceed this budget well before 500 lines, so busy devices can produce truncated results and no saved snapshot. Add a deterministic output-bound test and either lower the line count or assign this capability a larger separately bounded output budget below the snapshot storage cap.

### P1 — Exact-SHA API 35 instrumentation pending

Fast CI #336 compiles Instrumentation sources but does not run them on an emulator. Run #33 is on `ec74b7df90438c347d8b88098beae03d6995f76d`, not current SHA `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486`. Manually run the API 35 workflow for the current code-bearing SHA and inspect the XML artifact.

### P1 — Target-device behavior unverified

AOSP emulator results cannot validate KernelSU Next prompts, OEM UsageEvents behavior, Root process cleanup on crDroid, module installation or Android 17 background behavior. OnePlus 9 Pro testing remains a release gate.

### P2 — Documentation drift

Several authoritative files reported stale code SHAs, outdated test evidence or features as not implemented after they were wired into TaskRuntime. The current documentation batch corrects those statements; historical checkpoints remain historical.

### P2 — MainActivity integration monolith

At approximately 1,406 lines, `MainActivity` mixes UI rendering, authorization handoff, platform dispatch, background observation and lifecycle closure. Split only along stable boundaries after the first vertical slice.

### P2 — License, build reproducibility and branch governance

No LICENSE file exists; maintainer must explicitly choose one. No Gradle Wrapper is committed. The only branch, `main`, is unprotected. Consider adding a wrapper and requiring CI checks / disallowing force pushes as separate maintenance tasks.

### P2 — CI deprecation warnings

CI #336 reports `actions/setup-java@v4` deprecated in favor of v5, Node 20 action deprecation warnings, and Kotlin deprecations for `AppOpsManager.checkOpNoThrow` and legacy system-bar flags. These did not fail CI; schedule an isolated maintenance batch.

## 5. Fixes completed during this audit

1. **Foreground verification lifecycle ordering** — commit `92a4ece431c09a134ec89d1d80794642d3625e2f`, CI #335 passed. The task is durably moved to `VERIFYING` before bounded foreground observation; lifecycle closure runs off the UI thread.
2. **Canonical Android verifier binding** — commit `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486`, CI #336 passed. The verifier checks invocation route, capability ID and result type. An app-launch foreground event cannot verify an Android Settings task; malformed package/label/timestamp evidence is rejected.
3. **Documentation synchronization** — current-state docs now distinguish exact-SHA fast CI, older API 35 emulator evidence and pending physical-device checks.

## 6. Prioritized next work

1. Resolve review metadata/snapshot cross-store retention and add restart/failure tests.
2. Fix Root logcat capture sizing and test when a snapshot is saved.
3. Run current-SHA API 35 instrumentation and inspect XML results.
4. Perform OnePlus 9 Pro checks for Root prompt/authorization, app foreground event, module install/boot/uninstall, cancellation and process cleanup.
5. Select one app-specific, reversible, independently verifiable task. Do not request Accessibility permission until the target app and workflow are selected.
6. Complete that single end-to-end task before adding multi-step planning, memory, voice or proactive behavior.
7. Decide the license, add Gradle Wrapper, protect main and update deprecated CI actions.

## 7. Release-readiness conclusion

**Not production-release ready.** The repository is buildable and fast CI is green, and its security/recovery foundations are stronger than a typical early prototype. However, current-SHA full emulator evidence, physical-device evidence, a real cross-app vertical slice, cross-store retention closure, reliable log capture sizing, a license decision and signed release pipeline remain outstanding.

The correct next milestone is one narrow daily-use task that JARVIS can plan, authorize, execute, independently verify and recover honestly on the target phone.
