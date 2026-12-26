# JARVIS Android — Project Audit

> **Document role (clarified 2026-12-26):** This is the long-form chronological audit ledger. Its dated checkpoints preserve historical findings and evidence; they are not a live status dashboard. For the current operational baseline, exact active source SHA, current blockers and next actions, use [HANDOFF.md](HANDOFF.md). For the current documentation/complexity review, use [DOCUMENTATION_AUDIT_2026-12-26.md](docs/audits/DOCUMENTATION_AUDIT_2026-12-26.md). The [2026-12-25 comprehensive audit](docs/audits/COMPREHENSIVE_AUDIT_2026-12-25.md) is a dated snapshot, not a newer status source.
>
> **Current source evidence at this audit handoff (2026-12-26):** PR #1 source baseline `7564244c6e3369510d211aa45e550d16e6e61434`; Android CI run `51922255971` and API 35 AOSP ATD instrumentation run `51922255968` both succeeded for that exact SHA. This does not establish OnePlus 9 Pro / crDroid Android 17 physical-device validation. PR #1 remains Draft and unmerged.
>
> The following dated blocks are retained as historical audit checkpoints. Their status statements apply to the source SHA and date named in each block; do not interpret them as the current repository state.


> **Historical checkpoint (2026-12-25):** Latest code-bearing SHA is `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486`; exact-SHA Android CI #336 (run `51631074949`) passed. Full API 35 AOSP ATD run #33 passed 26 tests on older SHA `ec74b7df90438c347d8b88098beae03d6995f76d`; current-SHA emulator and OnePlus physical-device validation remain pending. Current implementation is an early assistant prototype with single-action OpenAI planning, bounded Root diagnostics, durable task/recovery foundations and optional API 35+ foreground observation. Accessibility remains preparatory only. See [the comprehensive audit](docs/audits/COMPREHENSIVE_AUDIT_2026-12-25.md).

> **Previous audit checkpoint:** Current `main` HEAD and latest code-bearing checkpoint are `05e09d05b3b68a2958ced6f2b706c623f55ffa5f`. Exact-SHA Android CI #51495461805 and API 35 instrumentation #51495461845 succeeded. Instrumentation used hardware acceleration, completed `connectedDebugAndroidTest` with `BUILD SUCCESSFUL`, and uploaded report artifact `17731816372`. Three Android adapter framework tests now cover exact app-label dispatch, unknown-app no-dispatch, and Settings Intent construction. Destination postcondition verification, physical-device testing and actual OS process-death testing remain pending.

> **Open at that historical checkpoint:** OnePlus 9 Pro / Android 17 / KernelSU Next validation; actual Root authorization and module behavior; process-death recovery under device lifecycle pressure; end-to-end verification of Android destinations; remaining P2 release hardening. Do not treat emulator success as device certification.

**Status: IN PROGRESS — first-pass architecture/product audit recorded; full audit not complete.**

- Audit baseline: `main` at `c3524832ed357e4689196d035614d1298ca027e6`
- Product version: V0.5.0
- Exact baseline CI: Android CI #209 — successful.
- Repository has no open GitHub issues at the time of this review.
- This document is a durable audit ledger. Continue from the remaining checklist in the next review session; do not treat this first pass as final approval.

## 1. Executive conclusion

The project has **not fundamentally drifted from its core theme**: a simple Android personal assistant that understands user goals, invokes phone capabilities safely, verifies outcomes and hands control back when needed.

There is, however, a clear **implementation balance problem**: the typed capability, authorization and task-policy foundation is becoming sophisticated while the user-visible intelligence and end-to-end task completion remain at prototype level. The current app is primarily a deterministic local command router plus read-only Root diagnostics, not yet an AI agent.

The foundational work is useful and should not be discarded. The correction is to stop adding architecture for its own sake, close the reliability gaps, then deliver a small but genuine end-to-end assistant capability.

## 2. Scope reviewed in this pass

- Repository tree and metadata; main branch and recent CI state.
- README, architecture, security, product gaps, device profile, recovery and development handoff documents.
- Gradle configuration, Android manifest and GitHub Actions workflow.
- Capability registry, typed router, authorization broker/gate/coordinator.
- Task state machine, orchestrator, verifier, recovery policy, snapshot codec/store/repository.
- Local planner and dispatcher.
- Android adapter, Root probe/executor/result handling.
- MainActivity UI/task lifecycle, settings, event logging and KernelSU helper module.
- Existing JVM tests and CI coverage.

This was a source/document audit. It was **not** a local build, static-analysis run outside CI, dynamic security test, APK installation, Android instrumentation run or target-device validation.

## 3. Product direction assessment

### Aligned with the intended product

- User describes a goal; JARVIS should hide internal automation complexity.
- Model output is not execution authority.
- Capabilities are code-owned and typed; arbitrary model-generated shell is not allowed.
- Root is narrowly scoped to fixed read-only diagnostic scripts at present.
- Sensitive log capture requires explicit confirmation.
- Android Intent acceptance is not falsely reported as task completion.
- Logs and recovery snapshots are separated from reusable memory.
- Resource-aware, local-first operation remains the stated direction.

### Product-level imbalance

The current usable product is still limited to opening Settings/apps and running read-only device/Root/KernelSU diagnostics. There is no AI provider, semantic UI observation, multi-step task planner, user handoff/resume UI, persistent memory engine, voice pipeline or cross-app completion loop.

This is acceptable for an early V0.5 foundation, but future work should be judged by whether it brings the assistant closer to completing a real user goal—not by the number of new abstractions or settings screens.

### Roadmap drift

The current PRODUCT_GAPS.md sequence puts Accessibility/human-in-the-loop UI at V0.6, experience storage at V0.7, voice at V0.8 and the hybrid orchestrator at V1.0. This differs from the previously agreed project sequence:

- V0.5: intelligent-agent core and unified capability system.
- V0.6: task orchestration, execution verification and failure recovery.
- V0.7: AI interface and intelligent intent understanding.
- V0.8: memory and skill experience.
- V0.9: cross-app control and enhanced perception.
- V1.0: reliable end-to-end task closure and stability/security.

This is a documentation/product-planning discrepancy, not proof that code has irreversibly gone off course. Reconcile it after the audit; do not let Accessibility or voice work jump ahead of the task and AI foundations without a deliberate decision.

## 4. Findings

Severity guide: **P1** = address before expanding autonomous behavior; **P2** = address before a stable public release or as part of planned cleanup. No confirmed arbitrary-shell execution path was found in this pass.

### P1 — Local planner can execute negated requests

File: `LocalTaskPlanner.kt`

The planner uses substring matching. Phrases such as “不要打开设置” contain “打开设置”; “不要检查 Root” contains “检查 Root”; English “don't open settings” contains “open settings”. These can be routed as positive commands. The current actions are mostly navigation/read-only diagnostics, but this violates the goal-first intent contract and could trigger an unexpected Root prompt.

**Required:** parse intent polarity and command boundaries conservatively; ambiguous, negated, quoted or hypothetical instructions must return UNKNOWN. Add Chinese and English regression tests before expanding the phrase catalogue.

### P1 — Confidence/uncertainty policy (resolved 2026-12-24)

Files: `TaskExecutionCore.kt`, `AuthorizedTaskCoordinator.kt`, `ExecutionAuthorizationBroker.kt`

This finding was valid in the earlier audited source but is now resolved in the live coordinator. The deterministic local planner assigns a code-owned route-confidence value only to exact recognized command forms; compound/ambiguous input remains UNKNOWN. Explicit UI entry points and explicitly confirmed log capture use distinct code-owned scores. The value is not read from user text or any model output.

After the one-shot grant is consumed, `AuthorizedTaskCoordinator` evaluates `ExecutionPolicy` before returning Authorized to the platform caller. Risk comes from the canonical `CapabilityRegistry` definition; availability is rechecked; permission is considered granted only after successful one-shot consumption; sensitive approval comes from the explicit confirmation path; destructive actions remain disabled. A non-EXECUTE decision updates the task to AWAITING_USER/AWAITING_APPROVAL/BLOCKED and returns Rejected, so the caller cannot dispatch. Low-confidence regression coverage verifies no execution identity is issued.

**Evidence:** exact command-boundary and confidence-propagation tests, low-confidence handoff test, sensitive approval test; rationale in [ADR-0004](docs/decisions/ADR-0004-live-trusted-execution-policy.md). This is a code-owned heuristic score for the current deterministic grammar, not a calibrated probability or an AI confidence score.

### P1 — Snapshot repository is not connected to task execution

Files: `TaskSnapshotRepository.kt`, `TaskSnapshotStorage.kt`, `TaskLifecycleCoordinator.kt`, `MainActivity.kt`

The codec, AtomicFile adapter and transactional repository exist, but current Activity code still constructs a fresh in-memory TaskLifecycleCoordinator. No task lifecycle change is persisted, and no process-start recovery is invoked. Thus task continuity/process-death recovery is not implemented in the running app.

Additional repository invariant gaps:
- A new snapshot can be inserted in any state (including RUNNING/SUCCEEDED) as long as revision is zero; initial PROPOSED/NONE should be enforced.
- Existing updates enforce identity and revision but do not enforce legal TaskStateMachine transitions or valid state/outcome combinations.
- Dispatch evidence can be cleared or rewritten by a later snapshot update.
- The real AtomicFile adapter has no Android instrumentation/process-death test yet; repository tests use a fake store.

**Required:** enforce snapshot invariants first; integrate at process scope; durably save RUNNING before any side effect; fail closed on write/corruption errors; never persist or restore grants/challenges; test real AtomicFile and process death.

### P1 — Task ownership and worker lifetime are Activity-scoped

Files: `MainActivity.kt`, `TaskLifecycleCoordinator.kt`

MainActivity constructs its own TaskLifecycleCoordinator, authorization gate, verifier and single-thread worker. `onDestroy()` calls `worker.shutdownNow()`. Activity recreation therefore destroys that Activity's worker and loses its in-memory task coordinator; a process-level task owner does not exist yet. The UI state and execution state are too tightly coupled.

**Required:** move task/process ownership to an application-scoped component or lifecycle-safe service/repository. Activity recreation must not silently cancel or orphan work. Define cancellation semantics separately from Activity destruction and test rotation, backgrounding, process death and return to foreground.

### P1 — Verification evidence is not bound to a task/attempt

File: `TaskVerificationCoordinator.kt`

The verifier receives a capability ID and evidence type, but the evidence has no task ID, step ID, capability ID or execution-attempt identity. Root evidence for one Root capability could be passed with another Root capability ID and still be accepted because both share a route. MainActivity currently passes the locally paired result, so this is a latent architectural flaw rather than a demonstrated current UI exploit.

**Required:** wrap evidence with immutable task/step/capability/attempt identity and reject any mismatch before changing lifecycle state.

### P1 — No Android instrumentation or target-device regression layer

The CI workflow runs shell checks, Lint, JVM unit tests and Debug APK build. There are no `androidTest` sources, UI tests, connected-device tests or automated Root/KernelSU integration tests. The primary OnePlus 9 Pro / Android 17 profile is documented as user-reported and still requires on-device verification.

The app targets SDK 35 while the documented device runs Android 17. MainActivity uses legacy system-bar color/visibility APIs and no visible WindowInsets handling was found in the reviewed source. Validate edge-to-edge layout and system-bar behavior on the target OS.

**Required:** add Android framework/storage/UI tests where feasible and a repeatable manual device test checklist; explicitly test target Android 17 edge-to-edge behavior.

### P2 — MainActivity is a large mixed-responsibility class

File: `MainActivity.kt` (about 51 KB)

It currently owns view construction, conversation state, command planning, authorization, Root worker management, task state changes, diagnostics presentation, settings and log export. This increases regression risk and makes Activity lifecycle behavior harder to reason about.

**Required:** extract conversation UI/state, task controller, Root work coordinator, settings UI and log UI incrementally. Do not introduce abstraction layers without a real ownership/testing benefit.

### P2 — Development handoff metadata was stale

At audit start, DEVELOPMENT_STATE.md still named commit `4c84fbb` and CI #207 while live main was `c352483` and CI #209.

**Required:** update the baseline at every meaningful handoff and keep this audit ledger linked from it.

### P2 — Placeholder settings can imply capabilities that do not exist

SettingsStore persists a memory mode although no memory engine is implemented; the UI explains this. Root confirmation is fixed/enforced and the stored preference is not a real toggle. These are clearly labelled in parts of the UI, but should remain visibly “planned/policy only” or be hidden until functional.

### P2 — Engineering/release hygiene gaps

- No Gradle Wrapper is committed; builds depend on a locally installed Gradle or CI setup action.
- No LICENSE file or repository license metadata is present. Do not invent a license; owner must choose one.
- CI produces Debug APK and optional module ZIP only; no signed Release build or release verification.
- Workflow action references use major tags rather than immutable commit SHAs.
- No automated dependency vulnerability/SBOM review was observed in the current workflow.
- KernelSU module status marker is not an IPC bridge and may be stale if the module is disabled without uninstalling; keep this clearly described and never treat it as proof of app Root authorization.

### P2 — Diagnostic privacy is consent-based but redaction is best-effort

System log capture is explicitly confirmed and stored privately, with manual export. Redaction patterns cover a few common token/password-like forms but cannot guarantee removal of IP addresses, account identifiers, app-specific secrets or arbitrary personal data in log messages. The existing warning to review before sharing is important and should remain prominent at export time too.

## 5. Positive controls confirmed

- No general-purpose shell capability is registered.
- Root scripts are fixed by capability ID; callers do not supply shell text.
- Capability definitions and argument schemas are code-owned and revalidated before routing.
- Authorization grants bind task, step, capability and normalized argument digest; grants are short-lived and one-shot.
- Root preflight evidence is checked for freshness at request and consumption.
- Sensitive system-log capture has a separate explicit confirmation.
- Snapshot schema is bounded and excludes arguments, conversation, Root output, grants and challenges.
- Recovery policy never resumes RUNNING/VERIFYING work automatically.
- Root output is bounded; timeout/cancellation are represented with typed results.
- Intent acceptance is correctly treated as unverified.

## 6. Audit continuation checklist

The next review must continue from these tasks; do not restart the audit from scratch.

### Phase 2 — Deep code-path and edge-case review
- [x] Trace every user action from UI entry to capability dispatch and result presentation.
- [x] Audit Root process concurrency, cancellation races, timeout cleanup, reader-thread lifecycle and output truncation.
- [x] Audit authorization challenge/grant expiry, replay, identity binding, clock behavior and exception paths.
- [x] Audit task state transitions, revision semantics, outcome consistency and cancellation races.
- [x] Audit snapshot codec malformed UTF-8, semantic consistency, AtomicFile rollback and concurrent access.
- [x] Audit log rotation, retention, redaction, snapshot export and exception-message leakage.
- [x] Audit Android 15+ / Android 17 edge-to-edge, activity recreation, background execution and package visibility.
- [x] Cross-check all README, PRODUCT_GAPS, ARCHITECTURE, SECURITY and version claims against source.

### Phase 2 — Findings from the continued deep review (2026-12-24)

The review resumed against commit `53314b69bade6523acfcc96feeb1ac78956465e6`. Android CI #210 for this exact commit completed successfully. All workflow steps passed: shell validation, KernelSU module metadata/ZIP validation, Android Lint, JVM unit tests, Debug APK build and both artifact uploads. Artifacts were present: Debug APK (926,841 bytes) and KernelSU ZIP (1,373 bytes). This is CI evidence only, not device validation.

#### Additional findings

**P1 — Root executor has process-global cancellation state and no invocation isolation (latent concurrency defect).**

File: `RootDiagnosticExecutor.kt`

`RootCommandExecutor` stores one global `activeProcess` and one global `cancellationRequested` flag. Starting a diagnostic resets the shared cancellation flag; every invocation overwrites the active process reference; every invocation's finally block clears both. If two calls overlap, one call can overwrite the other's process handle, clear its cancellation request, or clear the active handle while the other process is still running. The current MainActivity uses a single-thread worker and a busy guard, so the ordinary UI path serializes diagnostic work today. The executor itself does not enforce that invariant, and future callers/tests can violate it.

**Acceptance:** make execution state per invocation and cancellation target an invocation/task ID, or enforce a single-owner lock that rejects overlapping calls. Add deterministic overlap tests proving cancellation of A cannot stop or un-cancel B and that cleanup never clears another invocation's process handle.

**P2 — Root output cap does not bound the temporary size of an individual line.**

File: `RootDiagnosticExecutor.kt`

The reader calls `BufferedReader.readLine()`, which materializes a complete line before the code applies `maxOutputChars` to the shared output buffer. The retained result is bounded, but a very large single line can still cause a temporary memory spike. The fixed scripts reduce exposure, but logcat and module-status output are external/device-controlled data.

**Acceptance:** read fixed-size character chunks, stop retaining after the cap while continuing to drain safely (or terminate with an explicit truncation policy), and test a single oversized line as well as many short lines.

**P1 — Snapshot state/outcome and transition invariants remain unenforced at the persistence boundary.**

Files: `TaskRecoveryPolicy.kt`, `TaskSnapshotStorage.kt`, `TaskSnapshotRepository.kt`

`TaskRecoverySnapshot` validates identifiers, timestamps, non-negative revision and schema version, but does not validate state/outcome combinations or dispatch evidence consistency. `TaskSnapshotRepository.put()` allows a new revision-zero snapshot in any state, including RUNNING/SUCCEEDED; for updates it checks stable capability/creation time and monotonic revision/time, but not `TaskStateMachine.canTransition`, outcome consistency, or preservation of dispatch evidence. Existing tests currently create terminal and RUNNING snapshots directly, confirming this permissive contract is intentional in the current implementation rather than rejected by constructors.

**Acceptance:** define valid initial states and the allowed state/outcome/dispatch-evidence matrix; enforce legal transitions and immutable/monotonic dispatch evidence in the repository; add negative tests for every invalid combination and transition before wiring persistence into live execution.

**P2 — Snapshot decoder does not use a strict UTF-8 decoder.**

File: `TaskSnapshotStorage.kt`

The codec constructs text with `String(bytes, UTF_8)`, whose default behavior replaces malformed byte sequences rather than reporting decoding failure. Most fields are subsequently constrained to ASCII/Base64/enums/numbers, so malformed input is likely rejected later, but the format boundary should reject malformed UTF-8 explicitly instead of relying on downstream parse failures.

**Acceptance:** use a UTF-8 decoder configured with `CodingErrorAction.REPORT`; add malformed and truncated multibyte byte-sequence tests.

**P2 — Android 15+ edge-to-edge behavior is not explicitly handled.**

Files: `MainActivity.kt`, `app/src/main/AndroidManifest.xml`, `app/build.gradle.kts`

The app targets SDK 35 and sets status/navigation bar colors with legacy window APIs. The reviewed Activity has no visible WindowInsets handling or explicit edge-to-edge content inset policy. This is a compatibility/layout risk on Android 15+ when targeting 35 and must be checked on the Android 17 target ROM. Launcher-only package visibility is declared through the MAIN/LAUNCHER query and matches the current app-launch lookup scope; no broad package visibility permission was observed.

**Acceptance:** implement and test an explicit inset strategy for status/navigation bars, display cutouts and gesture navigation; verify dialogs, scrolling content and bottom controls on API 35+ and the target Android 17 ROM.

#### Paths traced in this pass

- User diagnostic entry: capability request → registry validation → task creation/VALIDATING → worker queue → Root preflight → authorization request/confirmation → fresh preflight → one-shot grant consumption → RUNNING → fixed Root process → dispatch/verification result → user-visible result.
- The MainActivity busy guard and single-thread executor serialize its current diagnostic UI path. Activity destruction still interrupts/shuts down that Activity-owned worker; task ownership remains Activity-scoped.
- Broker uses monotonic elapsed-realtime expiry, synchronized maps, one-shot grant removal and replay markers. Tests cover concurrent consumption, identity/argument mismatch, expiry boundaries, stale/future Root evidence, confirmation and capacity reclamation. Invocation-level Root executor concurrency is not covered.
- Logger review confirmed synchronized local JSONL writes, 512 KiB active-file rotation, three archives, seven-day startup pruning, bounded event fields and manual export. Redaction is explicitly best-effort; arbitrary IPs, account identifiers and app-specific secrets are not comprehensively removed. System snapshot export still requires human review.
- Snapshot codec checks size, row count, Base64 identifiers, enums, numeric fields and duplicate IDs. Real Android AtomicFile rollback/process-death behavior remains untested; repository tests use an in-memory fake store.
- README accurately labels the app as a V0.5 local prototype and describes missing AI/voice/Accessibility functionality. ARCHITECTURE and SECURITY accurately state that snapshot persistence is not wired to live lifecycle. PRODUCT_GAPS still has a different roadmap ordering and remains to be reconciled in Phase 4.

#### Further Phase 2 findings and completion notes

**P2 — The 500-line system log capture can be discarded when it exceeds the executor's default 14,000-character cap.**

Files: `MainActivity.kt`, `RootDiagnosticExecutor.kt`, `CapabilityRegistry.kt`

The logcat capability requests `logcat -b all -d -t 500 -v threadtime` and has a 120-second timeout, but `MainActivity.runDiagnostic()` calls `executeDiagnostic()` without overriding its default `maxOutputChars=14,000`. The UI saves the snapshot only when the result is complete and `outputTruncated == false`. Therefore any 500-line capture whose output exceeds 14,000 characters is deliberately not saved. This is a confirmed code-path limitation; whether it occurs on every target device depends on actual log volume and line lengths.

**Acceptance:** make the capture budget explicit and suitable for the intended 500-line payload, or stream directly to a bounded private file while preserving a strict storage ceiling. Present a clear truncated/not-saved result and test short, typical and oversized logcat fixtures.

**P2 — KernelSU module status marker can become stale after module disable.**

Files: `ksu-module/service.sh`, `ksu-module/uninstall.sh`, `RootDiagnosticExecutor.kt`

The service writes `/data/adb/jarvis/module-status.txt` at boot. The uninstall script removes it, but disabling the module prevents the service from running and does not itself remove the old marker. The diagnostics script later prints the marker as JARVIS module status. The marker is informational only and is not used as authorization evidence, but it may incorrectly suggest the module is active after disable.

**Acceptance:** avoid presenting the marker as live status; include a timestamp/boot identity and label it as last service-start evidence, or implement a reliable disable cleanup mechanism supported by the KernelSU lifecycle. Verify enable → reboot → disable → reboot → uninstall on device.

**P2 — Root reader cleanup is not fully deterministic on exceptional exits.**

File: `RootDiagnosticExecutor.kt`

The output reader thread and stream are local to the main `try` path. If the worker is interrupted or an exception occurs after the reader starts, the catch path destroys the process but does not explicitly close the stream and join the reader. Process termination will commonly close the pipe, but cleanup is not guaranteed by the code path itself.

**Acceptance:** place process, stream and reader cleanup in a single finally path; close streams, terminate/reap the process and join the reader within a bounded interval on every exit. Test timeout, interruption, reader failure and process-start failure.

#### Phase 2 disposition

All Phase 2 review topics have now been inspected at source level: UI-to-dispatch flow, Root process/cancellation/timeout/output handling, authorization lifecycle, task state/revision/outcome handling, snapshot codec/repository/store contract, logger retention/redaction/export, Android target-SDK behavior, activity ownership and package visibility. This is a static source review, not a claim that device-only behavior has been verified. The outstanding unknowns are explicitly carried into Phase 3's device matrix.

CI documentation commits:
- #211 for `9f3cea871b4cb6b9d6ca6ec35b7f10e604a5c51f`: success.
- #212 for `e89b8471555a9a61ec68aa605690742bcc0a8c64`: success.

#### Phase 3 initial test and release readiness inventory

- Production Kotlin source files: 23.
- JVM test source files: 19.
- Declared JUnit `@Test` methods: 124 (static source count, not a CI-reported executed-test count).
- CI #210 and #212 both completed all configured steps successfully: shell syntax validation, KernelSU ZIP metadata/layout/CRC checks, Android Lint, JVM tests, Debug APK build and artifact uploads.
- No `androidTest` source set, instrumentation test, UI test, emulator test or connected-device job is present in the inspected tree/workflow.
- No unit/integration tests directly exercise `MainActivity`, `AndroidCapabilityAdapter`, `RootCommandExecutor`, `AppLogger`, `SettingsStore` or the Android `AtomicFileTaskSnapshotStore`. Root script allowlisting, Root result classification, repository behavior and codec logic do have JVM tests; these do not substitute for real process/Android framework tests.
- CI builds only a Debug APK and assembles the KernelSU ZIP. It does not build a signed Release APK/AAB, test install/upgrade/downgrade, install or disable the module, or validate rollback/uninstall on a real KernelSU device.
- No Gradle Wrapper is checked in; CI installs Gradle 8.9 explicitly. Reproducible local builds therefore depend on an externally installed compatible Gradle unless the developer follows the CI setup.
- Target assumptions remain compileSdk/targetSdk 35, minSdk 26, Java/Kotlin 17. The manifest has no INTERNET, microphone, foreground-service or broad package-visibility permission. Launcher package visibility is limited to MAIN/LAUNCHER query intents, matching current app discovery.
- The KernelSU module currently only writes a small status marker at boot, offers a read-only manual action, and removes its marker on uninstall. The CI validates archive structure and shell syntax, not KernelSU install lifecycle or device behavior.
- Device matrix and resource/thermal testing remain pending; no claims are made about battery impact, background behavior, installation safety or Android 17 layout until the user/device test is performed.

### Phase 3 — Test and release readiness
- [x] Map every production class to its current test coverage and identify untested branches.
- [x] Inspect CI step results, test count, warnings and artifact metadata.
- [x] Define a manual OnePlus 9 Pro / crDroid 13 / Android 17 / KernelSU Next test matrix.
- [x] Review APK/module installation, upgrade, disable, uninstall and recovery behavior.
- [ ] Check resource use, battery/thermal impact and long-running behavior on-device.

#### Phase 3 — Target-device validation matrix (not yet executed)

Target environment from the repository device profile/README: OnePlus 9 Pro, crDroid 13 / Android 17, KernelSU Next. Record exact device variant, ROM build fingerprint, kernel, KernelSU Next/Manager versions and module version in the test report.

| Area | Test cases | Pass criteria |
|---|---|---|
| APK installation | Clean install; update over an existing install; reinstall after app-data backup; downgrade attempt | Installs as expected; update preserves app data; downgrade is rejected safely; no unexpected data loss |
| Non-Root behavior | Launch app, open Settings, launch uniquely named app, unknown command | Non-Root features remain usable; unsupported requests fail closed |
| Root authorization | First prompt, approve, deny, revoke, stale evidence, unavailable su | No diagnostic starts without a fresh successful preflight and one-shot authorization |
| Diagnostics | Root status, KernelSU modules, device/battery report | Results match device state; missing sysfs nodes are reported without crash |
| Logcat | Capture when output is below and above 14,000 chars; inspect local snapshot and export | UI accurately distinguishes complete vs truncated; expected capture is saved without exceeding bounded storage |
| Cancellation | Cancel during KernelSU prompt/preflight, active Root process, output reading, timeout | Process stops within bounded time; task is terminal CANCELLED or a clearly reported failure; no lingering worker/reader |
| Activity/process lifecycle | Rotate, background/foreground, destroy Activity during preflight and during logcat, force-stop/relaunch | No stale busy UI, duplicate execution or false success; task loss is disclosed until persistence is integrated |
| Module lifecycle | Install, enable, reboot, disable, reboot, re-enable, upgrade, uninstall | No boot loop or system mutation; marker state is not misreported; uninstall removes only module-owned files |
| Android UI compatibility | API 35+ status/navigation bars, gesture navigation, cutout, display scaling, keyboard, dialogs, bottom navigation | No content hidden behind system bars; controls remain reachable and scrollable |
| Privacy | Generate events, capture logcat, inspect redaction, export, clear logs | Local-only behavior; explicit review before sharing; documented limits of redaction remain clear |
| Resource behavior | Idle 30 minutes; repeat diagnostics; maximum-duration logcat; screen-off/background | No unexpected persistent process, excessive CPU, thermal rise or battery drain |

No connected-device or instrumentation environment is available in the current CI. These tests require a physical target device and must not be marked passed from source inspection.

**P2 — CI Debug APK signer continuity is not established.**

Files: .github/workflows/android-ci.yml, app/build.gradle.kts

The workflow builds assembleDebug on a fresh GitHub-hosted runner and does not provision or persist a stable debug keystore. Gradle's default debug signing key is local to the runner; across fresh runners the signing certificate may differ. Therefore installing a later CI APK as an update over an earlier CI APK may fail with a signature mismatch, forcing uninstall/reinstall and loss of app-private data. This is a release/test-distribution risk inferred from the workflow configuration; signer fingerprints from two separate artifacts have not yet been compared.

**Acceptance:** either provide a controlled, stable test signing key through protected CI secrets (never commit it), or clearly document that CI APKs are disposable clean-install artifacts. For release, add a separate protected signing pipeline and verify signer continuity plus upgrade behavior.

#### Phase 3 — Release readiness findings

- There is no production Release build type/signing pipeline or AAB artifact in the inspected Gradle/CI configuration.
- CI artifact retention is configured as 14 days in the workflow; the APK and module are temporary test artifacts, not permanent releases.
- The workflow uses third-party GitHub Actions by major-version tags (checkout@v4, setup-java@v4, setup-android@v3, setup-gradle@v4, upload-artifact@v4) rather than immutable commit SHAs. This is a supply-chain hardening opportunity, not evidence of a compromised action.
- The project has no declared repository LICENSE in the inspected root metadata. Do not add one without the maintainer's choice of license.
- No dependency vulnerability scan, SBOM generation, artifact provenance/attestation or release checksum publication is configured.
- CI #212's configured job completed successfully. CI #213/#214 correspond to the current audit documentation commits and must be checked before the next handoff.

### Phase 4 — Final product alignment decision
- [x] Reconcile the roadmap with the previously agreed V0.5–V1.0 order.
- [x] Separate essential product capabilities from development-only diagnostics and placeholder settings.
- [x] Produce a prioritized remediation plan: P0/P1/P2, dependencies, tests and acceptance criteria.
- [x] Only after the audit is complete, decide which fixes to implement first.

#### Phase 4 product alignment and remediation decision

#### Product alignment

The repository has **not fundamentally drifted from the JARVIS product goal**. README, ARCHITECTURE and SECURITY consistently describe a device-resident assistant that should understand goals, use code-owned capabilities, verify outcomes and hand control back when necessary. The current app remains an early local diagnostic prototype, not an AI agent.

There is, however, a **roadmap-order conflict**. PRODUCT_GAPS currently places Accessibility/HITL at V0.6, local experience store at V0.7, voice at V0.8 and the hybrid orchestrator at V1.0. The previously agreed project sequence is more coherent with the actual dependency graph:

1. **V0.5.x — Stabilize the capability core:** close P1 correctness/security gaps and add deterministic tests; do not expand privileges.
2. **V0.6 — Task orchestration and closure:** process-level task ownership, persist-before-side-effect snapshots, legal state/outcome invariants, cancellation, verification, recovery and user handoff/resume.
3. **V0.7 — AI interface and intent understanding:** hybrid provider abstraction; model output is an untrusted proposal that can only request registered typed capabilities. Keep local deterministic commands useful offline.
4. **V0.8 — Memory and skill experience:** provenance, confidence, expiry/revalidation, user inspection/edit/export/delete, and no memory-derived authorization.
5. **V0.9 — Cross-app control and perception:** semantic Accessibility adapter, app/screen observation, task-bound evidence and multi-app steps; no fixed-coordinate-only automation.
6. **V1.0 — End-to-end task completion and release hardening:** retries/rollback policy, long-run reliability, privacy, signed release, full target-device regression and documented compatibility.

Voice should be an optional parallel workstream after task lifecycle and permission controls are stable. Start with push-to-talk and measured local VAD/ASR/TTS; custom always-on wake-word must not block the task engine and must pass battery/thermal, foreground-service and stop-control release gates.

#### Essential product functions vs placeholders

**Essential before calling JARVIS a useful agent:**
- Goal/intent representation that handles negation, ambiguity and clarification.
- Typed capability registry with code-owned schemas and authorization.
- A task engine with durable identity, state transitions, cancellation, verification, recovery and user handoff.
- Task/step/attempt-bound evidence and a truthful user-visible result.
- A small but reliable set of real Android tasks, tested end to end.
- Local audit events with explicit privacy boundaries.

**Currently diagnostic/development-oriented or placeholder:**
- Root status, module listing, battery/device report and logcat capture are useful diagnostics, not general assistant intelligence.
- KernelSU module marker is informational only, not an IPC or health proof.
- Memory mode is a preference only; there is no memory engine.
- Root confirmation setting is a fixed policy explanation, not a user-configurable switch.
- AI, voice, wake-word, Accessibility, experience learning and multi-step cross-app operation are not implemented.
- The current local planner is a small phrase matcher, not semantic intent understanding.

#### Prioritized remediation plan

No P0 issue was confirmed in this static audit. In particular, the reviewed implementation has no general arbitrary-shell capability; Root scripts are fixed and capability-ID selected; authorization grants are short-lived, one-shot and bound to task/step/capability/argument digest. The P1 findings below must be addressed before broadening autonomous execution.

| Priority | Remediation | Depends on | Acceptance evidence |
|---|---|---|---|
| P1 | [x] Fix planner negation/quotation/conditional false positives; ambiguous input must be UNKNOWN | None | Chinese/English positive, negative, quoted and hypothetical regression suite |
| P1 | [x] Wire ExecutionPolicy confidence/handoff into the live authorization path using code-owned exact-grammar confidence and canonical capability risk | Deterministic local grammar and explicit UI origin | Low-confidence task enters AWAITING_USER without identity/dispatch; model cannot self-assert confidence |
| P1 | [x] Strengthen snapshot state/outcome/dispatch invariants and legal transitions | State/outcome matrix design | Negative codec/repository tests; invalid initial RUNNING/SUCCEEDED snapshots rejected |
| P1 | [x] Move task/worker ownership out of Activity and define cancel/recreate/process-death behavior | Process-level owner design | Rotation/background/Activity destruction/process-death tests; no duplicate or orphaned work |
| P1 | [x] Bind verification evidence to task, step, capability and attempt identity | Task execution identity | Cross-task/cross-attempt evidence substitution tests rejected |
| P1 | [x] Make Root process state invocation-scoped or strictly single-owner; guarantee bounded cleanup | Root executor redesign | Deterministic overlap, cancel, timeout, interrupt and reader cleanup tests |
| P2 | Correct logcat capture size/save semantics; stream bounded chunks rather than readLine whole lines | Root output pipeline | Short/typical/oversized capture tests and explicit truncation UX |
| P2 | [x] Implement strict UTF-8 snapshot decoding and validate semantic payloads | Snapshot codec | Malformed/truncated byte tests; exact-SHA CI passed with snapshot hardening |
| P2 | Add Android 15+/17 edge-to-edge and WindowInsets handling | UI layout policy | API 35+ and target-ROM visual regression |
| P2 | Prevent stale KernelSU module marker from implying current active status | Module lifecycle contract | Disable/reboot/uninstall matrix |
| P2 | Add tests for Android adapter, Root process runner, logger, settings and real AtomicFile | Test seams/instrumentation | CI includes relevant unit/instrumentation tests |
| P2 | Stabilize test APK signing or label CI APKs disposable; create protected signed Release pipeline | Signing-key policy | Compare signer fingerprints; verify install/update and release artifact |
| P2 | Pin GitHub Actions to immutable SHAs, add dependency scanning/SBOM/provenance, decide LICENSE | Maintainer/security policy | CI supply-chain checks and explicit license decision |
| P2 | Split MainActivity by responsibility without introducing unnecessary abstractions | Stable behavior/tests | Smaller UI coordinator and unchanged tested behavior |

#### Remediation progress update (2026-12-24)

- [x] P1 planner false-positive guard: commit `958a891`, exact-SHA CI #222 success.
- [x] P1 Root invocation isolation and bounded streaming: commit `15e4569`, exact-SHA CI #223 success.
- [x] P1 snapshot repository/codec state-outcome invariants, legal transition enforcement, write-once dispatch boundary and strict UTF-8: implemented and exact-SHA CI verified in the snapshot hardening milestone.
- [x] P1 verifier evidence identity (task/step/capability/attempt); current implementation is in-memory and single-step.
- [x] P1 process-level task/worker owner and live persistence integration.
- [x] P1 trusted confidence policy integrated into live authorization path; see ADR-0004.

The snapshot contract now requires new tasks to begin as PROPOSED/NONE, validates state/outcome pairs, permits only legal state transitions, requires exactly one revision increment, and prevents dispatch-boundary evidence from being removed or rewritten. RUNNING, VERIFYING and SUCCEEDED require durable dispatch-boundary metadata. UTF-8 decoding rejects malformed sequences. The live repository is now wired to task lifecycle transitions. Persist-before-publish, write-ahead RUNNING, conservative non-replaying recovery, runtime closure-fault warnings and partial-creation cleanup are covered by JVM tests; AtomicFile and Activity continuity are additionally covered by API 35 instrumentation.

#### Audit conclusion

The project is **architecturally promising but not yet ready for autonomous multi-step actions or public stable release**. The strongest foundation is the code-owned capability allowlist, one-shot authorization, fixed read-only Root scripts and honest distinction between dispatch and verified completion. The largest risk is that persistence, task lifecycle and confidence policy exist partly as separate foundations rather than one enforced end-to-end runtime contract.

Recommended next development batch: move task/worker ownership to a process-level runtime and connect the hardened snapshot repository to live execution with persist-before-side-effect and non-replaying crash recovery. Do not add AI, Accessibility or autonomous write capabilities ahead of this work.

The static repository audit is complete. Physical-device validation, real AtomicFile rollback behavior, module lifecycle, signer continuity and battery/thermal measurements remain explicitly unverified and are release gates, not assumed successes.

## 7. Audit exit criteria

The audit is complete only when all production code paths, security boundaries, persistence/lifecycle behavior, tests, build/release configuration, device assumptions and product roadmap have been reviewed; every material finding has a severity and acceptance criterion; and the final recommendation clearly distinguishes confirmed defects, latent risks, missing functionality and device-only unknowns.


## Verification evidence provenance remediation (2026-12-24)

The earlier finding that verification evidence lacked task/step/capability/attempt identity has been addressed in source and JVM tests. The verifier requires an immutable identity tuple and checks evidence equality; the lifecycle coordinator independently checks the same identity against the active task before recording an outcome. Tests cover cross-task, cross-step, cross-capability and cross-attempt evidence, plus stale identity at lifecycle commit. The current trusted in-process path prevents accidental misbinding; this is not a cryptographic defense against malicious code already executing inside the process. Step identity is currently `step-1`, and identity remains in-memory pending process-level task ownership and snapshot integration.


#### Current execution-policy and planner verification (2026-12-24)

- Current `main` HEAD is `21901c20c415a7a0268ac71e5691d32beff07239` (`Reject compound app intents and preserve app labels`).
- Android CI #231 (`51473984147`) completed successfully for that exact SHA.
- The immediately preceding commit `921838a0a47241ddd760f2a6f01a231c4cd37fdb` had CI #230 fail; the follow-up fix is what is verified green. This historical failure is not a failure of current HEAD.
- Compound app-intent guard and app-name suffix regression tests are included in the passing current-HEAD workflow.
- Next P1 remains moving task/worker ownership to process scope and connecting the hardened snapshot repository to live execution with persist-before-side-effect and conservative startup recovery.


#### Process ownership and durable lifecycle implementation update (2026-12-24)

The P1 process-runtime and live snapshot integration is now implemented in source: `JarvisApplication` owns a process-scoped `TaskRuntime`; task/authorization/verification coordination and the diagnostic worker are no longer recreated per Activity. `TaskLifecycleCoordinator` commits the snapshot transition before publishing it to the in-memory orchestrator, including a RUNNING write-ahead marker before any platform side effect. Repository write failure prevents the task from entering RUNNING. Startup recovery classifies potentially dispatched work as NEEDS_ATTENTION and never replays it. JVM regression tests cover these contracts. Remaining validation: Android instrumentation for Activity recreation and actual AtomicFile behavior, plus target-device Root/background execution checks. This does not claim work survives OS process death; only its safe metadata recovery does.


#### Activity completion ownership remediation (2026-12-24)

- [x] Root diagnostic execution has been extracted from MainActivity into a process-owned `DiagnosticTaskRunner`; the worker closure no longer captures the Activity.
- [x] Completion is delivered through an acknowledgement-based process mailbox. Pending events survive Activity replacement, listeners are weakly referenced, and only a resumed Activity acknowledges a result after UI handling.
- [x] Busy state remains asserted until the result is acknowledged, avoiding overlapping work while a completion waits for presentation.
- [x] JVM tests cover mailbox retention, Activity listener replacement and acknowledgement/no-redelivery.
- [ ] Android instrumentation for actual Activity recreation/background transitions and real AtomicFile behavior remains pending.
- Current exact checkpoint `5d0f2987d3057ca31c32f37de5ce7283f631ba49`; Android CI #51480272422 completed successfully. No physical-device validation is claimed.


#### Fail-closed startup on snapshot storage failure (2026-12-24)

- [x] TaskRuntime captures snapshot initialization exceptions rather than crashing Application startup.
- [x] A failed load does not mark the repository initialized, substitute an empty history, or overwrite the existing file.
- [x] MainActivity displays a degraded-storage warning and centrally blocks all capability execution.
- [x] JVM test verifies load failure keeps the repository unavailable and prevents subsequent writes.
- [ ] Corruption diagnosis, explicit backup/export and user-confirmed repair remain future work; no silent reset.
- [ ] Android AtomicFile crash/rollback behavior and OnePlus device validation remain pending.


#### Durable closure failure and Root output reader hardening (2026-12-24)

- [x] Identified the mismatch where a Root operation can stop after dispatch persistence fails, while a repeated terminal snapshot write also fails.
- [ ] Next code batch introduces a process-local runtime fault marker without changing the last durable snapshot or violating persist-before-publish.
- [ ] Diagnostic completion appends an explicit warning when task-history closure is unresolved, even when command output exists.
- [ ] Root output reader ordinary exceptions mark captured output incomplete; fatal Errors are propagated to the command thread after reader cleanup.
- [ ] Fault-injection and output-capture tests require exact-SHA CI confirmation.
- Emulator baseline: five API 35 instrumentation tests passed on `95d9a1a...`; no physical-device validation is claimed.


#### Android Intent closure and Root reader hardening — 2026-12-24

- [x] Android Intent task closure extracted into a testable handler; persistence failures no longer escape directly to the UI thread.
- [x] JVM fault-injection tests added for failed dispatch and verification writes; accepted-but-unobservable Intent remains NEEDS_ATTENTION.
- [x] Root output-reader ordinary failures are typed and polled to prevent child-process pipe stalls.
- [x] Fatal reader Errors are propagated on the command thread after cleanup, not thrown uncaught from the reader thread.
- [x] Exact-SHA Android CI #51490877673 passed.
- [x] Exact-SHA API 35 instrumentation #51490877676 passed: five tests completed, zero failed and zero skipped.
- [ ] Physical-device and process-death validation remain pending.


#### Partial task creation failure handling — 2026-12-24

- [x] A failed durable PROPOSED→VALIDATING transition removes the unstarted in-memory task without rewriting the last durable snapshot.
- [x] PROPOSED records are safely evictable under capacity because no dispatch evidence exists; active tasks are never evicted.
- [x] Fault-injection tests verify no in-memory orphan and successful subsequent task creation.
- Exact-SHA Android CI #51491634077 and API 35 instrumentation #51491634092 both passed; five API 35 emulator tests completed successfully (0 failed, 0 skipped).


#### Android AtomicFile recovery test — 2026-12-24

- Added an Android instrumentation test that writes lifecycle snapshots through the actual AtomicFile store, then initializes a fresh repository instance over the same file.
- The test expects pre-dispatch PROPOSED/VALIDATING work to recover as CANCELLED and possibly dispatched RUNNING work to recover as NEEDS_ATTENTION; recovery never invokes a capability executor.
- Exact-SHA Android CI #51493174323 passed; API 35 instrumentation #51493174426 was pending at the last check.
- This does not simulate an OS-level process kill or prove behavior under vendor-specific process reclamation.


#### AtomicFile recovery instrumentation result — 2026-12-24

- Exact-SHA Android CI #51493174323 and API 35 instrumentation #51493174426 passed for code checkpoint `cb1bed81ebd860de39ab5cf94e207abc6a332261`.
- All six emulator tests passed (0 failed, 0 skipped). The new test recreated the repository over the same Android AtomicFile and confirmed conservative recovery for pre-dispatch and possibly dispatched tasks.
- This validates Android durable-file recovery across runtime-object recreation. It is not an OS-level process kill/relaunch test, nor a substitute for OnePlus 9 Pro validation.


#### Corrupt-history runtime startup and CI efficiency — 2026-12-24

- Added Android instrumentation for constructing `TaskRuntime` over corrupt AtomicFile history. It confirms storage readiness is false, original bytes remain intact and the repository does not expose an empty-history fallback.
- Exact-SHA Android CI #51493723893 and API 35 instrumentation #51493723906 passed; seven tests completed successfully (0 failed, 0 skipped).
- Android CI workflow now filters out documentation-only commits and cancels superseded same-ref builds. This reduces unnecessary runner usage without weakening app/source/build validation.


#### Current main verification and destination-verification boundary — 2026-12-24

- Current `main` HEAD `61b57c4ec87915a8e8b69b97576128a0eeadb68f`: Android CI #51494276415 passed; API 35 instrumentation #51494276450 passed seven tests (0 failed, 0 skipped) in 38 seconds.
- CI artifacts uploaded: V0.5.0 Debug APK (ID `17729773445`), V0.1.1 KernelSU ZIP (ID `17730397299`), and instrumentation reports (ID `17730693463`). Artifacts expire 2027-01-07.
- Android Intent results are correctly classified as `NEEDS_ATTENTION`, not `VERIFIED`, because the adapter currently observes only framework dispatch acceptance. ADR-0009 records the proof boundary and requirements for future destination read-back.
- No physical OnePlus 9 Pro test or OS-level process-kill/relaunch test has been performed.


#### Android Intent adapter framework tests — 2026-12-24

- Added API 35 instrumentation for launcher query resolution and injected dispatch behavior, including unknown-app no-dispatch and Settings action validation.
- Exact-SHA Android CI #51495461805 and instrumentation #51495461845 succeeded; the emulator reported hardware acceleration enabled and `BUILD SUCCESSFUL`.
- The test-report artifact is retained as ID `17731816372`. No exact test count is stated here because the job log excerpt exposes task success rather than the XML summary.
- This does not establish destination Activity postconditions or physical-device compatibility. Intent dispatch remains unverified under ADR-0009.


## CI incident closure — zero-timeout Thread.join deadlock (2026-12-24)

- Root cause confirmed from run #51569632447: Gradle reached `:app:testDebugUnitTest` at 10:54:31 UTC and made no further progress because `RootProcessLifecycleTest.reportsReaderThatDoesNotExitWithinBoundedJoin` deadlocked.
- Java `Thread.join(0)` means wait indefinitely. The test released its reader latch only after the call returned, so it could never finish.
- Fixed in `d949bdc79561fe07c1408fdc689e1e6b0a3f4c3a`: zero-duration join now performs an immediate liveness check; positive durations retain bounded joining. The regression test has a 2-second timeout.
- Exact-SHA Android CI #51580336041 passed on the fix commit. Gradle reported `BUILD SUCCESSFUL in 57s`; the complete workflow took about 102 seconds. Lint, JVM unit tests, Android test-source compilation, Debug APK assembly and artifact uploads completed.
- Added CI safety limits: validation job timeout 15 minutes and combined Gradle validation step timeout 10 minutes. The single Gradle invocation is retained to avoid repeated configuration/startup overhead; task progress remains visible in its log.
- This closes the 2026-12-24 CI hang. It does not constitute emulator instrumentation or physical-device validation.



#### Recovery review UI and runtime fault-isolation checkpoint — 2026-12-24

- Exact-SHA Android CI #51581477424 for code SHA `2fafb6072dbf3ed8e242025344e6464ccf008ac7` completed successfully. The full fast workflow passed shell validation, KernelSU ZIP validation, Android Lint, JVM unit tests, Android instrumentation-source compilation, Debug APK build and both APK/module artifact uploads.
- Added all-items recovery history and explicit user review/self-report actions backed only by the separate review metadata store. Original execution snapshots remain immutable; user reports are not verification and never initiate retry, adapter, or Root side effects.
- Next validation batch adds Android runtime instrumentation for secondary review-store corruption, primary-history unavailability, and failed review writes. No emulator execution or physical-device validation is claimed until the matching exact-SHA instrumentation workflow completes.


## Current checkpoint — review-store write failure injection (2026-12-24)

- Main HEAD before this batch: `04824e9635478d1d5d0c872a5433d07dc3c26a9c`; exact-SHA Android CI #51582016474 completed successfully.
- `TaskRuntime` now accepts an internal `RecoveryReviewStore` dependency, defaulting to the same app-private AtomicFile store. Production construction remains unchanged; tests can inject deterministic storage failures.
- Replaced filesystem-directory manipulation in `failedReviewWriteLeavesAuthoritativeRecoverySnapshotUnchanged` with a store that loads from the real AtomicFile store and throws `IOException` on save. The test asserts review storage initializes, the write fails, the authoritative snapshot remains identical, and in-memory review state remains `NOT_REVIEWED`.
- The primary-history parent directory is created before the secondary review bytes are written in `unavailablePrimaryHistoryDoesNotRewriteSecondaryReviewFile`; no directory-creation defect was found there.
- The three runtime-level Android instrumentation cases are source changes only until a manual API 35 instrumentation workflow completes. No emulator or physical-device result is claimed.
- Next: exact-SHA fast CI, then run the manual API 35 instrumentation suite. Do not expand recovery behavior until these failure boundaries pass.


## Validation addendum — recovery review runtime fault isolation (2026-12-24)

- Audited code checkpoint: `08b01a574e80db3771032f0938fa5a598ff7373e` (live `main` HEAD at verification).
- Fast CI #51583876330: success.
- API 35 AOSP ATD instrumentation #51584776058: success; XML reports 17 tests, 0 failures, 0 errors, 0 skipped.
- Runtime fault-isolation coverage passed: corrupt secondary review store does not hide healthy primary history; unavailable primary history does not rewrite secondary review data; failed review write does not mutate authoritative recovery snapshot or publish an in-memory review state.
- AtomicFile review/snapshot round-trip, interrupted-write rollback and corruption-preservation tests also passed. Activity recreation and stopped/resumed completion delivery passed.
- No new product/security regression was exposed by this batch. The tests establish emulator behavior only; they do not prove OS process kill/relaunch, OnePlus OEM behavior, KernelSU integration, process-tree cleanup, or Android destination-state verification.
- Remaining audit focus: Root process lifecycle under Android runtime conditions, observable postconditions for platform intents, and real-device validation. Preserve fail-closed and no-automatic-replay invariants.


## Follow-up test addition — Android direct-process cleanup

- Added targeted API 35 instrumentation source for actual Android process termination and output-reader pipe closure/join.
- Scope is intentionally narrow: direct child process only, no Root invocation, no descendant tree, and no claim about OEM KernelSU process semantics.
- Validation is pending for the new source. Existing Root JVM lifecycle tests remain the primary deterministic unit coverage until the next manual emulator run completes.


### Android Process lifecycle instrumentation — validation boundary

- Fast CI #51585785227 passed for `c74b1aff427094716db0ff2f5628baf9beb72b34`.
- The new instrumentation source is compile-verified only. No manual API 35 run exists for this SHA; process/pipe runtime assertions remain pending.
- This is an intentional validation gate, not a pass. Keep the distinction explicit in release readiness and handoff notes.


## Latest validation — Android process lifecycle instrumentation (2026-12-24)

- Code SHA: `c74b1aff427094716db0ff2f5628baf9beb72b34`; fast Android CI #51585785227 passed.
- API 35 AOSP ATD instrumentation #51586283287 passed on the same code tree (workflow dispatched from documentation HEAD `fcbe5d29dbec03bbd1c22fe7a078efe0fc33596a`): 19 tests, 0 failures, 0 errors, 0 skipped. The downloaded XML report was inspected.
- `RootProcessLifecycleInstrumentedTest` passed both actual Android direct-process termination and output-pipe reader closure/join cases.
- This proves direct-process and pipe behavior on the API 35 emulator only. It does not prove process-tree termination, `su`/KernelSU behavior, OS process-death recovery, or physical OnePlus compatibility.
- Code review found no confirmed production defect in the current direct-process cleanup path. The remaining explicit limitations are direct-child-only ownership and lack of target-device evidence. Avoid changing process ownership semantics without a tested minSdk-compatible design.
- Next: define trustworthy destination-state observation for supported Android Intent routes, with least-privilege boundaries. Intent dispatch acceptance remains `NEEDS_ATTENTION`, not `VERIFIED`.


## Current engineering checkpoint — Android destination observation review (2026-12-24)

- Live main HEAD before this documentation batch: `185db4d394cbaa92b69b2c9eb48600bf38f5998a`.
- Reviewed `AndroidCapabilityAdapter`, `TaskVerificationCoordinator`, `CapabilityRegistry`, the manifest, and JVM/API 35 adapter tests.
- The manifest already declares a narrowly scoped `<queries>` intent signature for `ACTION_MAIN` + `CATEGORY_LAUNCHER`. This is the appropriate limited package-visibility declaration for the current exact-name launcher lookup; do not replace it with `QUERY_ALL_PACKAGES`.
- Current Android adapter tests cover exact visible launcher resolution, no-match/no-dispatch, Settings intent shape, and dispatch exceptions. JVM verifier tests ensure accepted Settings/app launch dispatch remains `NEEDS_ATTENTION`, never `VERIFIED`.
- Platform feasibility review: Activity lifecycle callbacks describe this application's Activity transitions. They do not identify the external foreground package or prove the destination's semantic task completed. A lifecycle return to JARVIS is not destination evidence.
- Usage Access / UsageStats observation would require a separate special-access permission and would only provide package-usage/foreground evidence, not semantic completion inside the target app. Accessibility would be broader still. Neither is justified as a default dependency for this baseline.
- Decision: keep the default observer permission-free. Treat dispatch acceptance as `NEEDS_ATTENTION`; treat any future user confirmation as a user report, not trusted verification. A future opt-in observer must be a separate capability with explicit scope, consent, revocation, freshness and task/attempt binding.
- No production code or permissions changed in this batch. The current narrow package query and verifier behavior are already correct; avoid adding an ambient observer just to create a green success state.
- Next: inspect UI presentation and cancellation semantics for launched-app tasks, then design a small user-facing acknowledgement/handoff path that cannot promote self-report into `VERIFIED`. Physical-device validation remains open.



## Current implementation batch — live unresolved-task review (2026-12-24)

- Live main HEAD before this batch: `45f24be941697701f7918589e6ddc201c463c80b`.
- Confirmed gap: Home derived its unresolved card only from immutable startup `recoveryResults`. A task newly reaching `NEEDS_ATTENTION` during the current process was durably saved but not shown until the next process start.
- Fix in this batch: project pending items from the authoritative current snapshot repository; allow the review repository to register a task only after TaskRuntime confirms its persisted snapshot is currently `NEEDS_ATTENTION`; keep review data separate from execution outcome.
- Added JVM coverage for current-session presentation and dynamic review registration, plus API 35 instrumentation for writing a current-session self-report and recovering it after a fresh runtime is created.
- User-reported completion remains separate review metadata; the authoritative task snapshot must remain `NEEDS_ATTENTION`. No retry, grant restoration, adapter or Root side effect is introduced.
- Exact-SHA fast CI #51590325821 passed; manual API 35 instrumentation remains pending.



## Validation checkpoint — live unresolved-task review (2026-12-24)

- Code HEAD: `97c89581cd7f2dc11f705802c7bbd4c3e637de20` (`Fix live unresolved task review projection`).
- Exact-SHA Android CI run #51590325821 completed successfully. Shell validation, KernelSU ZIP validation, Android Lint, JVM tests, instrumentation-source compilation, Debug APK build and artifact uploads all passed.
- The code batch fixes the stale Home projection: unresolved tasks are now derived from the current authoritative snapshot repository, including tasks that become `NEEDS_ATTENTION` during the current process.
- Review registration is permitted only after TaskRuntime confirms the retained snapshot is currently `NEEDS_ATTENTION`. Review metadata remains separate from the immutable execution snapshot; user self-report does not verify, retry, restore grants or trigger platform/Root work.
- Added JVM coverage for current-session projection and API 35 instrumentation source for current-session review persistence across fresh TaskRuntime construction.
- **Manual API 35 instrumentation is still pending** for this code tree; no matching `workflow_dispatch` run exists yet. Fast CI compiles the instrumentation source but does not execute it.
- Physical OnePlus 9 Pro / crDroid Android 17 / KernelSU Next validation remains pending.
- Next: run the manual API 35 suite for this checkpoint, then inspect launched-app user handoff and cancellation semantics without broadening permissions.


## Documentation checkpoint — bilingual README accuracy review (2026-12-24)

- README was comprehensively rewritten in Chinese and English against live source, workflow configuration, and current engineering/product status.
- README commit: `c42021f48ea00be246216d657ff270e656698623`.
- Updated content: project identity and maturity; implemented capability scope and exact registered capability IDs; Root/non-Root boundary; authorization and recovery safeguards; current-session recovery review; target architecture vs shipped features; APK and optional KernelSU module installation; source build requirements; CI/instrumentation split; exact validation evidence and pending gates; device compatibility caveats; roadmap, contribution guidance and document links.
- Corrected stale test claims: the prior API 35 run #51586283287 passed 19 tests on its tested code tree; the newer live-session recovery code has a green fast CI #51590325821, but its matching full API 35 instrumentation run remains pending. No physical OnePlus device validation is claimed.
- README states app V0.5.0, minSdk 26, compileSdk 35, JDK 17, Gradle 8.9, AGP 8.7.3, and optional KernelSU helper v0.1.1 based on current build/module metadata.
- Documentation-only change; no production source, permissions, build logic, or tests changed. No Android CI run is expected from the README-only commit.


## Audit finding and correction — user handoff identity (2026-12-24)

- Finding: the live policy could persist `AWAITING_USER`, but the UI presented it as a generic authorization failure. In addition, `TaskOrchestrator` permitted same-ID revalidation from `AWAITING_USER` and `NEEDS_ATTENTION`, contradicting accepted ADR-0013's requirement for a new task ID after user takeover/recheck.
- Correction: handoff UI now clearly reports that no action ran and requests a fresh, clearer user instruction. Same-ID transitions back to `VALIDATING` from `AWAITING_USER` and `NEEDS_ATTENTION` are prohibited. Approval-only revalidation from `AWAITING_APPROVAL` remains unchanged.
- Regression coverage: durable low-confidence handoff snapshot, no execution identity, no RUNNING transition, fresh task ID after handoff, and rejection of same-ID revalidation for unresolved states.
- Code commit: `000c4c45bde1df952f29d2e6844f65a1755dbf9b`. Exact-SHA CI and API 35 instrumentation pending.
- No permission expansion, destination observer, or self-report trust promotion.


### Verification follow-up — fresh-task state-machine regression test (2026-12-24)

- Final test-source review found one older `TaskExecutionCoreTest` still asserted that `AWAITING_USER` and `NEEDS_ATTENTION` could re-enter `VALIDATING` under the same task ID. Updated it to assert those transitions are rejected while `AWAITING_APPROVAL` revalidation remains allowed.
- Follow-up commit: `0e5f54cba8cdc468741c144b18a6e8f16baba2ae`.
- Exact-SHA Android CI run #51592639746 is pending at the time of this note. The earlier run for `000c4c45` is superseded by this follow-up; only the latest exact-SHA result should be used.
- API 35 instrumentation for the latest code is not yet dispatched. Physical-device validation remains pending.


## Accessibility ticket-bound postcondition checkpoint — 2026-12-25

- Exact current code SHA: `eea295c51c60c65487631e771c27ae2793f5708c`; Android CI #333 (run `51627376936`) passed.
- The registered expected postcondition is copied into the action ticket, preserved by the authorized claim and copied into a one-shot action receipt. The verifier uses receipt-bound expectation rather than a caller-provided expected-state value.
- The receipt is bound to task/step/attempt, workflow, exact target package/version, operation, dispatch timestamp and outcome. Observation must reference the same receipt and occur no earlier than dispatch.
- This is a process-local code-ownership and object-identity boundary, not a cryptographic token system.
- Production Accessibility workflow catalog remains empty. No service, permission, screen inspection or real workflow is present.
- API 35 instrumentation for the latest batch and physical-device validation remain open.

## Accessibility ticket-bound postcondition checkpoint — 2026-12-25

- Latest code SHA: `eea295c51c60c65487631e771c27ae2793f5708c`; exact-SHA Android CI #333 (run `51627376936`) passed.
- The registered expected postcondition is copied into the action ticket, preserved by the authorized claim and copied into a one-shot action receipt. The verifier uses the receipt-bound expectation rather than a caller-provided expected-state value.
- The receipt binds task/step/attempt, workflow, exact target package/version, operation, dispatch timestamp and outcome. Observation must reference the same receipt and occur no earlier than dispatch.
- This is a process-local code-ownership and object-identity boundary, not a cryptographic token system.
- Production Accessibility workflow catalog remains empty. No service, permission, screen inspection or real workflow is present.
- API 35 instrumentation for the latest batch and physical-device validation remain open.


## Comprehensive audit — 2026-12-25

The full current-state review, evidence matrix, confirmed fixes, unresolved correctness risks, release blockers and prioritized next actions are recorded in [docs/audits/COMPREHENSIVE_AUDIT_2026-12-25.md](docs/audits/COMPREHENSIVE_AUDIT_2026-12-25.md).
