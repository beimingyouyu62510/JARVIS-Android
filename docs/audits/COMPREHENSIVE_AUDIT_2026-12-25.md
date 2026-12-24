# JARVIS-Android Comprehensive Project Audit

- Date: 2026-12-25
- Latest code-bearing SHA: `f87cc78696fec015b8c5f20471fdb290414f6f34`
- Exact-SHA fast CI: Android CI #338, run `51635534416` — **success**
- API 35 full Instrumentation: Run #34, `51637273422`, head `b1397b8164adeeff3af775834c8acce2ce85d95c` (direct descendant of `f87cc78`) — **success**; inspected XML: 27 tests, 0 failures, 0 errors, 0 skipped.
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
| Android CI #338 / `51635534416` | `f87cc78696fec015b8c5f20471fdb290414f6f34` | Passed |
| API 35 Instrumentation #34 / `51637273422` | `b1397b8164adeeff3af775834c8acce2ce85d95c` (descendant of `f87cc78`) | 27 passed; 0 failures/errors/skips |

Run #336 passed Shell validation, KernelSU ZIP validation, Android Lint, JVM tests, Instrumentation-source compilation, Debug APK build and APK/module artifact uploads.

API 35 AOSP ATD Run #34 / `51637273422` ran on commit `b1397b8164adeeff3af775834c8acce2ce85d95c`, a direct descendant of code SHA `f87cc78696fec015b8c5f20471fdb290414f6f34`. The downloaded XML artifact was inspected: **27 tests, 0 failures, 0 errors, 0 skipped**. Coverage included AI parser/Keystore, Android capability adapters, foreground observer permission/revocation behavior, AtomicFile review/task stores, real Android process/pipe lifecycle, and TaskRuntime/Activity/recovery-review lifecycle.

Limitations: this run predates later Accessibility ticket/receipt and current Android lifecycle/verifier changes; foreground tests inject the query function and do not prove a positive real UsageEvents event; AI tests do not make a real OpenAI request; Root process tests do not invoke KernelSU `su`; TaskRuntime recreation is not an OS process kill/relaunch; ZIP validation is not module installation.

OnePlus 9 Pro / crDroid Android 17 / KernelSU Next validation remains **not performed**.

## 4. Findings

### Resolved P1 — Recovery-review cross-store retention

Fixed in `a337bb2bf62fbfbbcda362e48b58dd7e38f7d10e`: snapshots referenced by retained review records are protected from eviction, including terminal snapshots; an unavailable/corrupt review store fails closed by preventing terminal snapshot eviction. JVM regression coverage and an API 35 runtime-restart test were added. Exact-SHA fast CI Run `51633143468` passed. API 35 Run #34 also passed the relevant task/review lifecycle suite. Physical-device behavior remains part of the broader device gate.

### Resolved P1 — Root logcat output budget mismatch

Fixed in `f87cc78696fec015b8c5f20471fdb290414f6f34`: `system.logcat.capture` now has a dedicated 192 Ki-character bounded output budget, while ordinary Root diagnostics retain 14,000 characters. Registry regression assertions cover the capability-specific budget and unchanged defaults. Exact-SHA fast CI Run `51635534416` passed, and API 35 Run #34 passed the current instrumentation suite. This remains a bounded capture: unusually verbose devices can exceed 192 Ki characters and truncate; target-device output volume must be observed before claiming all 500 lines are always retained.

### Resolved P1 — API 35 full instrumentation

Run #34 (`51637273422`) completed successfully on API 35 AOSP ATD. Its head SHA is `b1397b8164adeeff3af775834c8acce2ce85d95c`, a direct descendant of code-bearing `f87cc78`. The artifact XML was downloaded and inspected: 27 tests, 0 failures, 0 errors, 0 skipped. This closes the emulator evidence gap for the `f87cc78` code state; it does not validate physical OEM behavior.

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

1. Perform OnePlus 9 Pro checks for Root prompt/authorization, app foreground event, module install/boot/uninstall, cancellation and process cleanup; observe real-device logcat volume/truncation.
2. Select one app-specific, reversible, independently verifiable task. Do not request Accessibility permission until the target app and workflow are selected.
3. Complete that single end-to-end task before adding multi-step planning, memory, voice or proactive behavior.
4. Decide the license, add Gradle Wrapper, protect main and update deprecated CI actions.

## 7. Release-readiness conclusion

**Not production-release ready.** The repository is buildable and fast CI is green, and its security/recovery foundations are stronger than a typical early prototype. However, current-SHA full emulator evidence, physical-device evidence, a real cross-app vertical slice, cross-store retention closure, reliable log capture sizing, a license decision and signed release pipeline remain outstanding.

The correct next milestone is one narrow daily-use task that JARVIS can plan, authorize, execute, independently verify and recover honestly on the target phone.
