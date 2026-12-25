# Autonomous Evolution Batch Log

This is the compact evidence ledger for the two-batch pilot in
[Autonomous Evolution Operating Protocol](../strategy/AUTONOMOUS_EVOLUTION_OPERATING_PROTOCOL.md).
Record only evidence that changes a decision. Unknown values stay explicitly unknown.

## Pilot scope

- Experiment: use a lightweight bottleneck radar + one batch record for two consecutive meaningful work batches.
- Baseline: no comparable measured baseline yet. The consolidated-CI cadence experiment is still unevaluated.
- Guardrails: no added dashboard, new metrics, CI run, permission, data collection or release action merely to support this pilot; do not weaken tests or skip required validation.
- Evaluation: after two completed batches, decide adopt / revise / revert based on actual waiting, rework, handoff clarity, validation quality and process overhead.

## Batch 1 — 2026-12-25

- State: ACTIVE
- Starting repository HEAD: `737aa2ca7fbbe3f841dfa4d9b971696f9436bc66`
- Intended outcome: apply the new operating protocol to real work without creating a parallel process burden.
- Primary bottleneck candidate: validation evidence is fragmented across code review, exact-SHA CI and physical-device checks. Current UI/IME and typography changes have explicit pending validation; a source review or older CI run must not be mistaken for current-build/device evidence.
- Evidence supporting candidate: current `DEVELOPMENT_STATE.md` and `HANDOFF.md` identify exact-SHA CI and OnePlus 9 Pro checks as pending for the current UI batch; the prior successful CI run is explicitly tied to an earlier code SHA.
- Primary task: close the asynchronous transcript placeholder defect found during focused review, add a deterministic regression test, then continue the existing UI/IME validation work.
- Secondary task: none assigned yet.
- Process experiment: one compact batch record + evidence-led bottleneck selection. No automation is introduced.
- Acceptance criteria:
  1. Identify the actual candidate code SHA before validation.
  2. Tie focused checks and consolidated CI to that exact SHA.
  3. Record physical-device evidence separately and only after user/device confirmation.
  4. At batch close, record waiting/rework and whether the process added useful clarity or overhead.
- Baseline metrics: not measured; do not infer time saved or defect reduction.
- Current validation: static source review identified the defect and reviewed the proposed helper/test boundaries. Regression tests are added but have not yet been executed; no Android CI or physical-device validation has been triggered in this work session.
- Focused review finding: `removePendingAiMessage()` only removed the pending AI placeholder when it was the final transcript item. If a follow-up message arrived before the original AI completion, the placeholder remained stale. The fix moves this operation into a UI-independent helper and adds tests for appended messages, duplicate placeholders and non-matching messages.
- Unverified risks: current UI/IME and typography behavior on OnePlus 9 Pro; exact-SHA CI for the candidate after this fix; Activity-level lifecycle/rendering behavior.

- Fix commit / current candidate code SHA: `1162485ce12ea5c2da5de559bfec2c80aa31a10e`. The helper and three JVM regression cases are present in the live tree; source files were re-fetched and their blob SHAs verified after commit.
- Additional static review of `AiPlanningCoordinator` and its mailbox found that results remain pending until acknowledged, listeners are weakly held, and pending results are re-dispatched when the Activity reattaches/resumes. This supports the existing lifecycle-recovery design; it is not runtime proof.
- Batch 1 remains ACTIVE. The regression tests have not been executed yet. The next validation gate is consolidated Android CI on the exact candidate SHA; physical OnePlus 9 Pro checks remain independent and pending.
- Experiment decision: pending.
- Next action: complete the focused source/test change, then continue a bounded review of completion delivery and viewport behavior. Run consolidated CI at the batch boundary and keep physical-device validation separate.


## Ten-round engineering-efficiency foundation phase — 2026-12-25

- User-approved phase: complete 10 substantive dialogue/work rounds focused on engineering-efficiency foundations before resuming the next planned product-capability milestone.
- Round 1/10: project capability/gap/strength/weakness assessment and explicit agreement on the bounded phase.
- Count substantive analysis, process change, experiment or decision; do not count short “continue” messages as separate rounds.
- Expected coverage: planning/prioritization; task decomposition and acceptance; WIP/batch design; CI and validation flow; evidence quality; handoff/context continuity; reusable knowledge; failure diagnosis/rework; automation selection; retrospective and phase exit.
- This is not a requirement to add ten documents, metrics or tools. Improve or simplify existing mechanisms where possible; a round may conclude no change if evidence does not justify one.
- No efficiency gain is claimed at phase start. Do not create CI runs, permissions, data collection, dashboards or costs merely for this phase.
- After Round 10: retrospective and pruning, then resume product delivery with one real daily-use workflow that JARVIS can plan, authorize, execute, independently verify and recover honestly.
- The ten dialogue rounds are distinct from the approximately five-work-session code/CI batch cadence.


## Round 2/10 — CI flow baseline and cancellation safety — 2026-12-25

- Focus: replace assumptions about CI waste with evidence from recent GitHub Actions history.
- Sample: Android CI runs #340–#349 (10 consecutive runs, 2026-12-24 18:24–19:31 UTC): 8 succeeded, 1 was cancelled, and 1 failed. This is a historical sample, not a claim that all ten were redundant.
- Failure diagnosis: run #345 (run ID `51648135323`, commit `2849b35c`) failed in `compileDebugKotlin` at `MainActivity.kt:598` because a local `val text: TextView` shadowed the Activity's `text` property. Gradle reported `BUILD FAILED in 21s`. This was a real source defect caught by CI, not an infrastructure failure.
- Cancellation evidence: run #346 (run ID `51648511902`) completed as cancelled while the Gradle validation step was running; shell and KernelSU ZIP checks had completed. The exact cancellation actor/reason is not established from the available job summary.
- Current workflow inspection: `.github/workflows/android-ci.yml` now triggers on PRs to `main` and manual `workflow_dispatch`; direct main pushes do not trigger it. Concurrency is grouped by `github.ref` with `cancel-in-progress: true`.
- Diagnosis: consolidated trigger cadence is now structurally in place, but there is a remaining safety/efficiency edge case: two manual main-branch dispatches share the same concurrency group, so a newer dispatch can cancel an already-running main validation/release job. This is a configuration risk inferred from the workflow, not an observed cause of run #346.
- Recommendation: in a future workflow edit, retain cancellation of superseded PR validation, but set cancellation to false for `workflow_dispatch` runs (or otherwise isolate manual main runs). Do not change this merely to claim an efficiency gain; make the narrow config adjustment in a code/config batch and validate it once at that batch boundary.
- Experiment decision: adopt the existing PR + manual-main batch trigger policy provisionally; defer the conditional-cancellation config tweak until the next workflow edit or until a manual-run collision is observed.
- No efficiency gain is claimed. No new CI run was started for this diagnostic/documentation round.
- Round count: 2/10. Next round should focus on prioritization/task decomposition and measurable acceptance, not more CI policy.


## Round 3/10 — outcome-first task selection — 2026-12-25

- Reviewed the existing prioritization guidance in `ENGINEERING_EFFICIENCY_EVOLUTION.md` and the accepted agent delivery phases. The existing four dimensions (user value, risk reduction, unblocking leverage, cost/uncertainty) were directionally sound but did not establish an explicit ordering when priorities compete, nor require acceptance evidence tied to a user outcome.
- Added a lightweight decision gate: (1) safety/integrity blockers, (2) evidence-backed blockers on the active path, (3) one concrete end-to-end user-task slice, (4) only the foundations that slice demonstrably requires, (5) unrelated polish/expansion deferred.
- Added a task acceptance contract: user outcome, preconditions/authority, independent success evidence, failure/recovery behavior and validation plan. Use qualitative judgments; no numerical scoring or dashboard.
- Applied to current documented project state: broad agent abstractions, general Accessibility automation, wake-word/always-on sensing, Windows expansion and unrelated polish should remain parked. First resolve any verified build/device/UI blocker that prevents trustworthy use of the existing narrow execution path; then select one reversible, everyday task with an independently observable postcondition. Do not choose a workflow merely because its automation looks impressive.
- Key trade-off: this gate may defer attractive architecture work, but reduces the risk of building infrastructure before a real workflow proves it necessary. Overhead is a short task brief; rollback is simply to stop using the gate if it creates delay without improving task clarity.
- Success criterion for the next batch: the primary task can be stated as a user outcome with explicit success/failure evidence before implementation begins. Evaluate after one batch; no numeric efficiency claim yet.
- No product code or CI workflow changed; no build was triggered.
- Round count: 3/10. Next round should examine task decomposition and dependency/WIP control using this gate, not add another scoring framework.


## Round 4/10 — dependency-aware task decomposition — 2026-12-25

- Reviewed the current WIP policy, batch exit criteria, operating protocol and live handoff/state documents.
- Finding: WIP already limits active work, but the repository did not give a practical rule for deciding which work is truly independent, when an interface must be agreed first, or when parallel work should be recombined. This leaves room for hidden integration and merge costs.
- Added a lightweight dependency-map rule to the existing efficiency policy: outcome/work package, prerequisite, safe parallel work, integration gate and acceptance evidence. No separate project board or dependency graph is required.
- Ordering rules: serial by default on shared mutable boundaries; parallelize only independent outputs; freeze the smallest typed contract before dependent implementation; integrate once the contract is stable; prioritize the critical path; recombine work when coordination exceeds independence.
- Applied to JARVIS: changes to MainActivity's same UI region, task-state model, capability contracts, permission policy or CI workflow should normally be one integrated work package. Independent architecture review, test-case design and bounded documentation work may run alongside implementation only when they do not alter the same unstable boundary.
- Documentation consistency finding: the live DEVELOPMENT_STATE contains older checkpoint material while HANDOFF and the efficiency ledger contain later round records. This reinforces the need for one current checkpoint section in DEVELOPMENT_STATE and a handoff that points to it, rather than treating historical entries as current status.
- Updated the current checkpoint references in DEVELOPMENT_STATE and HANDOFF to identify the authoritative live status and Round 4 outcome. Historical entries are retained as history, not silently rewritten.
- Trade-off: a short dependency note may add minor planning overhead, but should reduce late interface changes and integration rework. If it becomes a formal graph/board or slows small tasks, revert to a few bullets or omit it.
- Success signal: the next multi-package task can be ordered without discovering an avoidable shared-interface conflict at integration. No quantitative gain is claimed.
- No product code, CI workflow, permission or validation policy changed; no build was triggered.
- Round count: 4/10. Next round should evaluate batch sizing and WIP at the boundary, not add another planning artifact.


## Round 5/10 — batch sizing and validation timing — 2026-12-25

- Reviewed the live engineering policy, operating protocol, batch ledger and Android CI workflow.
- Finding: the repository already has an approximately five-meaningful-work-session consolidated-CI cadence, focused-check expectations, exact-SHA validation and early-validation exceptions. The gap was not the absence of a cadence; it was insufficient guidance for deciding when a coherent batch is ready and which checks must happen immediately.
- Clarified batch sizing: define a batch by one coherent primary outcome and its dependency/integration boundary. The approximately five-session cadence is a soft planning guide, not a quota. Validate earlier when a coherent batch is ready; do not force an incomplete investigation into a build just because the count was reached.
- Defined three validation levels: immediate focused checks after localized changes; full consolidated Android CI on the exact candidate SHA at batch integration; and risk-triggered validation before dependent work continues for authorization, permissions, Root, Accessibility, persistence/recovery, privacy/retention, release/signing/publication, destructive behavior or confidence-blocking failures.
- Added guardrails: never combine unrelated work solely to amortize a build, never split a safety-critical change to satisfy cadence, and keep physical-device evidence separate from CI evidence.
- Existing Android CI currently performs lint, JVM unit tests, instrumentation-source compilation and Debug APK assembly, plus KernelSU ZIP validation and manual-dispatch release assets. No workflow configuration was changed. The previously noted concurrent manual-dispatch cancellation edge remains deferred.
- Trade-off: focused checks add small local effort but provide earlier feedback; full CI remains consolidated. No tests were removed and no efficiency gain is claimed without comparable batch evidence.
- No product code, CI workflow, permissions or validation depth changed; no build/CI run was triggered for this docs-only round.
- Round count: 5/10. Next round should focus on evidence quality and confidence labels, avoiding duplicate reporting.


## Round 6/10 — evidence quality and confidence labels — 2026-12-25

- Reviewed the existing evidence ledger and confidence rules in `AUTONOMOUS_EVOLUTION_OPERATING_PROTOCOL.md` §2 and §5, the engineering policy's evidence/measurement rules, the batch history and the dated comprehensive audit.
- Finding: the project already has the essential distinctions: implemented, static-reviewed, focused-test, exact-SHA CI, emulator and physical-device evidence; each evidence claim requires its own SHA/run/environment; claims are marked confirmed, inferred or unknown; CI and emulator results explicitly state what they do not prove.
- Decision: do not add another confidence scale, evidence database, dashboard or per-claim template. That would duplicate existing controls without evidence of a practical gap. Keep the current three labels and evidence table as the single standard.
- Important interpretation reinforced: evidence proves only the tested scope, scenario, environment and code SHA. A passing build does not prove device behavior; an emulator test does not prove OEM/KernelSU behavior; a source review does not prove runtime behavior; a screenshot proves only the visible state captured. A newer code-bearing SHA requires fresh evidence unless code-tree identity is explicitly established.
- The comprehensive audit dated 2026-12-25 is a historical snapshot with its own stated code SHA and validation runs, not a live status page. Current status remains in the latest DEVELOPMENT_STATE checkpoint and HANDOFF; historical audit evidence should not be silently rewritten as current.
- No evidence mechanism was added or modified. The useful outcome is avoiding redundant process while reaffirming disciplined interpretation and explicit limitations.
- No product code, tests, CI workflow, validation policy or permissions changed; no CI/build was triggered.
- Round count: 6/10. Next round should examine handoff/context continuity and eliminate stale-current-state ambiguity without duplicating the existing ledger.


## Round 7/10 — handoff and context continuity — 2026-12-25

- Inspected live `main`, the full handoff, current-state document, process batch log, engineering-efficiency strategy and operating protocol.
- Finding: `HANDOFF.md` had grown to 126,638 characters and 116 headings, mixing multiple stale checkpoints, device plans, product history and current continuation instructions. It was not a reliable first-read handoff: a new session had to scan a large historical document and could encounter contradictory “current” notes.
- Decision: retain the full prior handoff verbatim as `docs/archive/HANDOFF_HISTORY_2026-12-25.md`, and replace `HANDOFF.md` with a short entry point containing the live repository/code candidate, validation boundary, active 10-round phase, next safe action and source-of-truth rules. No historical evidence was deleted.
- Clarified responsibility boundaries: `DEVELOPMENT_STATE.md` is the sole current implementation/validation authority; `HANDOFF.md` is only the concise session entry point; this batch log is process-decision history; strategy/protocol files hold durable rules. Historical checkpoints and dated audits must not be treated as current state.
- Updated the top of `DEVELOPMENT_STATE.md` with the verified Round 7 checkpoint and explicit validation limitations. No second status database, tracker or template was introduced.
- Trade-off: one archive file preserves traceability while the shorter handoff reduces rediscovery and stale-state ambiguity. If the archive becomes actively used as a current status source, the separation has failed and must be corrected.
- No product code, tests, CI workflow, permissions, validation depth or product direction changed. No build/CI was triggered; the three transcript-placeholder JVM tests remain unexecuted pending the existing batch boundary.
- Round count: 7/10. Next round: examine reusable knowledge/playbooks and repeated rediscovery; prefer reuse/pruning over adding documentation.


## Round 8/10 — knowledge reuse and duplicate guidance — 2026-12-25

- Inspected the live repository tree, the existing bilingual `ENGINEERING_PLAYBOOK.md`, the current efficiency strategy and operating protocol, the project health review cadence, the batch ledger, the handoff and representative ADRs.
- Finding: the project already has a reusable engineering overview, 20 numbered ADRs, a process decision ledger and a current execution protocol. Creating another knowledge base or troubleshooting index would duplicate existing assets without evidence of a missing retrieval mechanism.
- Found policy drift in the existing playbook: it said every mainline commit triggered CI, while the current workflow uses automatic PR validation and consolidated manual validation on main; it also retained a numeric priority formula despite the newer qualitative-only priority gate.
- Decision: keep `ENGINEERING_PLAYBOOK.md` as the concise bilingual overview and ADR-0002's referenced entry point. Clarify its authority boundary: detailed operating policy lives in the efficiency strategy/protocol; live implementation and validation state lives in `DEVELOPMENT_STATE.md`; durable technical decisions live in numbered ADRs.
- Corrected the playbook's CI description, removed the stale numeric priority formula, and linked periodic review guidance to the existing health-review cadence. Marked its metric list as diagnostic candidates rather than a second mandatory reporting system.
- Reused existing structures; added no knowledge base, index, playbook, dashboard, script or automation. No repeated implementation-level rediscovery pattern was established from this review, so none was invented.
- Trade-off: the overview now depends on links to detailed policies; this is preferable to copying them and allowing them to drift. When a detailed policy changes, update only the overview statements that materially conflict.
- No product code, tests, CI workflow, permissions or validation depth changed. No build/CI was triggered. The three transcript-placeholder JVM tests remain unexecuted pending the existing product batch boundary.
- Round count: 8/10. Next round: inspect real CI/device failure evidence for recurring root causes and proven diagnostics; only then decide whether a focused reusable failure playbook is warranted.

## Round 9/10 — failure diagnosis and reusable learning — 2026-12-25

- Inspected the current Android CI workflow, recent Actions history, and decoded job logs for failed/cancelled runs #324, #330, #345 and #346, plus successful run #349.
- **Confirmed source failure:** run #345 (SHA `2849b35c...`) passed setup, shell validation and KernelSU ZIP validation, then failed `:app:compileDebugKotlin` at `MainActivity.kt:598` with a Kotlin reassignment/type-mismatch error. This is a code compile defect, not a Gradle infrastructure outage.
- **Confirmed test failures, root cause not established:** run #324 failed `AccessibilitySessionRegistryTest.expiryRevokesSessionAndPendingTicket` (assertion at line 80); run #330 failed `forgedTicketCannotSubstituteAnotherAllowedOperation` (IllegalArgumentException at line 201). These are different test cases on different SHAs. Available job logs do not prove a shared cause or establish whether each reflects implementation behavior, invalid test setup or an outdated expectation. Do not label them flaky or prescribe retries without reproducing and inspecting the exact source/report.
- **Cancellation evidence:** run #346 was cancelled during Gradle validation, but the job log does not identify the initiating actor or reason. The current workflow's same-ref concurrency group and `cancel-in-progress: true` can cancel an overlapping manual run on the same branch; that is a configuration risk, not proof of the historical cancellation cause. Preserve PR supersession behavior and address manual-run concurrency when the workflow is next intentionally revised.
- **Warnings versus failures:** logs include Node.js 20 action deprecation warnings and Kotlin/Android API deprecation warnings. They are maintenance signals, not the cause of the observed failed builds. Do not mix warning cleanup into a failure fix without a direct compatibility need.
- **No device failure evidence:** no OnePlus 9 Pro physical-device execution/logs were available. No Root, KernelSU, crDroid, OEM or Accessibility runtime failure diagnosis can be generalized from these CI runs.
- **Decision:** do not create a troubleshooting playbook. The existing operating protocol already requires symptom/environment, confirmed cause versus hypothesis, proven steps/output, verification evidence, limitations and rollback/escalation, and prohibits blind repeated retries. The sampled failures are too few and too different to justify another knowledge artifact.
- **Reusable diagnostic sequence reaffirmed:** identify exact run SHA and first failing step; classify source compile / test assertion / workflow or infrastructure / cancellation / warning; capture the failing test and environment; inspect exact source and diff; reproduce with the narrowest deterministic check; record confirmed cause separately from hypotheses; rerun the full exact-SHA gate only after addressing the cause. A cancellation without diagnostic logs remains unknown, not a code failure.
- **Known follow-up, not changed in this round:** consider separating manual main-branch runs from cancel-on-newer PR runs in workflow concurrency when making the next deliberate CI workflow change. This avoids an unneeded workflow mutation in a documentation-only round.
- No product code, tests, CI workflow, permissions or validation depth changed. No build/CI was triggered. The three transcript-placeholder JVM tests on code candidate `1162485` remain unexecuted pending the existing product batch boundary.
- Round count: 9/10. Next round: review the nine-round pilot for actual benefit and overhead, prune duplication, and resume product delivery.



## Round 10/10 — retrospective, pruning and return to product delivery — 2026-12-25

- Reviewed all nine prior round records, the live handoff, current-state checkpoint, bilingual engineering overview, detailed strategy/protocol and the current product vision/gap audit.
- **Durable value retained:** outcome-first task selection and acceptance evidence; WIP/dependency rules; coherent batch sizing and risk-triggered validation; exact-SHA/environment evidence boundaries; a short handoff with archived history; clear ownership between current state, process ledger, strategy, playbook and ADRs; and evidence-led failure diagnosis.
- **What was actually improved:** handoff discovery burden was materially reduced by replacing the 126 KB active handoff with a concise entry point while preserving the full history; stale CI and priority guidance in the bilingual playbook was corrected; CI failures and cancellation uncertainty were classified from actual logs. These are concrete clarity/consistency improvements, not proof of faster implementation.
- **What remains unproven:** no comparable completed product batches establish lower lead time, fewer full CI runs, fewer cancellations, lower rework or better first-pass success. The two-batch consolidated-CI pilot is incomplete because Batch 1 remains active and no comparable Batch 2 is closed. The policy remains provisional; do not report a measured gain.
- **Process cost / negative result:** the ten-round phase generated substantial documentation and coordination work and delayed the return to a user-visible product workflow. Repeated checkpoint summaries and review-cadence wording created drift/duplication. More process documentation would have diminishing or negative returns without evidence of a new bottleneck.
- **Pruning decision:** keep the existing five source-of-truth roles and the concise engineering overview; remove the stale operating-protocol rollout checkpoint; make the strategy point to the protocol for review cadence rather than duplicating it; remove the duplicated next-action item from HANDOFF. Do not add dashboards, metrics, trackers, knowledge bases, playbooks or additional templates.
- **Operating decision:** the 10-round foundation phase is complete. Return to product delivery. Reopen process improvement only when a concrete recurring bottleneck is observed, and change one smallest useful mechanism at a time.
- **First product vertical slice selected:** “Open a specifically named installed app.” This is the narrowest existing real-world action that exercises the user-facing path without introducing generic Accessibility automation or Root. Current code has a one-step exact-name app-launch proposal and API 35+ foreground observation, but their full end-to-end integration is not yet established.
- **Acceptance contract:** (1) user names one app unambiguously; (2) JARVIS presents the exact target and obtains explicit review/authorization; (3) it launches only that app through the existing registered capability; (4) an independent package-filtered foreground observation confirms the app entered foreground before JARVIS reports “opened”; (5) foreground evidence is not misrepresented as completion of an in-app task. If app resolution, consent/Usage Access or observation is missing/ambiguous, stop and hand off without claiming success or blindly replaying the launch.
- **Validation order:** first close the existing 1162485 code candidate's three focused JVM regression tests and exact-SHA Android CI at the next coherent product batch boundary; keep OnePlus 9 Pro / crDroid / KernelSU device evidence separate. Then implement the app-launch vertical slice and test its authorization, cancellation, denial, missing-permission, foreground-confirmation and uncertain-outcome paths.
- No product code, tests, CI workflow, permissions or validation depth changed in this retrospective. No build/CI was triggered.
- Round count: 10/10 complete. The next work session begins the first product vertical slice, not an eleventh process-improvement round.


## Failure lessons — regression and CI diagnosis — 2026-12-25

This is a corrective learning record, not an additional engineering-efficiency round.

### Confirmed incidents

1. **Test fixture assumed the wrong installed app label.** API 35 instrumentation run #35 on `b9e1ce0` executed 29 tests: 27 passed and two `AndroidCapabilityAdapterInstrumentedTest` cases failed. Both tests hard-coded `JARVIS Android`, while the installed launcher label was `JARVIS`. The first test never resolved the app; the rejected-dispatch test never reached its injected failure path. The product resolver/manifest was not the cause. Fix: derive the fixture label from the installed package via PackageManager and retain exact package/dispatch assertions. Candidate `50856fa` contains this test-only correction; Android CI #352 passed, but its instrumentation result must be checked separately.

2. **A workflow run was initially at risk of being attributed to the wrong code.** Instrumentation #37 ran for PR #2's workflow-configuration SHA `fb6a45a`, not the product candidate `50856fa`. It reproduced the old hard-coded-label failures (25/27 passed). Those failures do not test or disprove the fix on PR #1. The run's event, head SHA and PR base must be checked before assigning a failure to a candidate.

3. **Instrumentation automation depended on a manual-only trigger.** The workflow originally exposed `workflow_dispatch` only, while the available connected GitHub actions did not provide a direct dispatch operation. This made the validation path depend on manual user action. A narrowly scoped PR trigger was added and merged in PR #2 (`e4ffdaf`); it runs for relevant app/build/workflow changes and leaves documentation-only changes out. Verify future trigger behavior from actual run records; do not assume configuration text alone proves it works.

4. **Earlier compile-time and documentation defects showed the same evidence discipline is needed.** A nullable command was captured by a callback without a Kotlin-visible non-null local; it was corrected by assigning a checked local value. Separately, handoff/current-state documents have previously lagged behind live branch heads and CI evidence. These are recorded in the dated development-state checkpoints and Round 7/10 history.

### Prevention rules to apply

- Before diagnosing any failed check, record **workflow name/run ID, event, PR number, head SHA, base SHA, failing job/step, and test report**. Compare the head SHA with the candidate under review.
- Never infer that a PR's instrumentation tests its neighboring PR or current `main`; verify the actual tested merge/head SHA.
- Android tests must derive environment-dependent app labels, package metadata and installed state from PackageManager/fixture setup. Keep assertions strict about the intended package and dispatch; do not weaken production matching to satisfy a fixture.
- A test that is expected to reach an injected error must first prove its preconditions resolve the intended target; otherwise the test may pass/fail for the wrong reason.
- After source changes, validate the exact candidate SHA. Android CI success (including AndroidTest compilation) is not instrumentation success; emulator success is not physical-device validation.
- For nullable values crossing lambdas/callbacks, capture an explicitly checked non-null local in the branch that establishes the invariant; do not assume a preceding Boolean/helper call gives Kotlin smart-cast guarantees.
- On every meaningful handoff, reconcile the live branch head and exact run evidence with `DEVELOPMENT_STATE.md`; keep `HANDOFF.md` concise and never let an old checkpoint masquerade as current.
- Do not blindly retry a failed/cancelled run. First classify source compile, assertion, environment/infrastructure, trigger/configuration, cancellation or warning; preserve unknown causes as unknown.

### Current disposition

- The installed-label fixture correction is awaiting API 35 instrumentation on exact candidate `50856fa3115ce3c3236ed451ad29bf716444575e`.
- The PR-trigger automation is merged; the first candidate runs after enabling it are queued as Android CI #354 and Instrumentation #38. Their completion and exact-SHA reports remain the next verification gate.
- OnePlus 9 Pro / crDroid Android 17 behavior remains a separate physical-device check.


## Recurrence-prevention policy adopted — 2026-12-25

- Decision: recurrence prevention is a permanent part of the engineering-efficiency mechanism, not an eleventh foundation-phase round or a new documentation subsystem.
- A failure is fully closed only when its cause is sufficiently established, a proportionate prevention control exists, and that control has been exercised. Otherwise label it corrected-but-prevention-pending or unresolved.
- Prefer regression tests, type/state invariants, static checks and CI guards over documentation-only reminders for deterministic defects. Keep human guidance for judgment and device-specific caveats.
- Preserve exact SHA/run attribution, distinguish confirmed causes from hypotheses, retain unknowns as unknown, and do not weaken assertions or safety boundaries to get green checks.
- Reuse the existing batch log and source-of-truth files; no incident tracker, dashboard or mandatory form is added. Apply this policy to real failures while keeping product delivery as the priority.


## Multi-word app names and first-use permission ordering audit — 2026-12-25

- Updated the deterministic local planner to accept multi-word app launcher labels (for example, Google Play Store and YouTube Music) instead of rejecting every target containing whitespace.
- Replaced broad English substring checks for compound actions with word-boundary phrase matching. Regression coverage includes multi-word names and explicit compound requests such as opening WeChat and then sending a message. This prevents normal names from being rejected merely because a character sequence resembles a dangerous keyword.
- Exact code candidate: `c48b1203e57b5a3455b29584d852d54866ad9b77`.
- Android CI #358 (`51678529184`) passed for that exact SHA. Android Instrumentation #42 (`51678529061`) was still running at the time of this record; its result must be checked before closure.
- No permission, Root, Accessibility or execution-authority expansion was made. App resolution remains exact and package-owned; the planner does not guess installed packages.
- **Confirmed adjacent issue found during whole-flow review:** `MainActivity.executeCapability()` currently displays the first-use Usage Access prompt before `AndroidCapabilityAdapter.launchInstalledApp()` performs the exact installed-app lookup. This means an unknown or ambiguous target can trigger an optional privacy-permission prompt unnecessarily. This contradicts the intended order “resolve target → explain optional verification → obtain choice → dispatch”.
- Planned prevention: add a non-dispatching exact app-resolution preflight; do not show Usage Access prompt unless one unique installed target is found; revalidate the package/label immediately before dispatch; add tests for not-found, ambiguous, changed target and consent branches.
- This is a confirmed flow-ordering/UX defect, not evidence of an authorization bypass. Do not conflate it with the existing one-shot authorization grant, which still gates dispatch.
- Do not broaden this into a MainActivity rewrite. Fix the vertical slice first; extract a cohesive coordinator only where it removes duplicated orchestration or makes the end-to-end contract testable.
- Device validation on OnePlus 9 Pro remains separate from CI and emulator evidence.


## Usage Access ordering correction — 2026-12-25

- Verified Android CI #358 and Android Instrumentation #42 both succeeded for exact code SHA `c48b1203e57b5a3455b29584d852d54866ad9b77`.
- Implemented a non-dispatching installed-app preflight before the first-use Usage Access explanation. Unknown, ambiguous, missing-launch-intent and resolver-failure outcomes stop without showing the optional permission prompt.
- The resolved app label/package identity is held only with the in-memory launch command during consent and system-settings handoff. It is not persisted and cannot survive process death.
- The adapter re-resolves immediately before dispatch and rejects a changed package identity instead of silently launching a different same-name app.
- Both “continue without verification” and “return from settings and continue” paths carry the original target identity into the final dispatch check. Consent exit paths clear the in-memory target.
- Added API 35 instrumentation coverage verifying that preflight does not dispatch and a mismatched package identity is rejected without dispatch.
- Product code candidate: `4fd4c19f5d08e20ec372518ac96904e181c901c1`. Android CI #363 and Android Instrumentation #47 were automatically triggered for this exact code SHA; both were pending/in progress at checkpoint. No physical-device result is claimed.
- No Root, Accessibility, Usage Access scope, autonomous authority or data-retention expansion was made. PR #1 remains draft and unmerged.


## App-target preflight closure and exact-SHA validation — 2026-12-25

- Final product candidate: `4cbab67969818f7f2b3a4e57238e794e55b59c0f`.
- Android CI #367 (run ID `51680678052`) completed successfully for this exact SHA. The validation job passed shell validation, KernelSU module metadata/ZIP layout checks, Android Lint, JVM unit tests, Debug APK build and APK/module artifact uploads. Release-publication steps were skipped for the PR event.
- Android Instrumentation #51 (run ID `51680677961`) completed successfully for this exact SHA on the API 35 AOSP ATD emulator; the instrumentation job and report upload both passed.
- This closes the exact-SHA automated validation gate for the current preflight/identity-retention/cancellation-cleanup changes. It does not close physical-device validation or prove the complete chat-to-launch-to-foreground-evidence UI flow.
- The final code commit `4cbab67969818f7f2b3a4e57238e794e55b59c0f` clears `pendingForegroundSetupTarget` both when the user presses Cancel and when the Usage Access explanation dialog is dismissed. This prevents a stale target identity from remaining in Activity memory after either cancellation path.
- The previously added non-dispatching exact-app preflight ensures unknown, ambiguous, missing-launch-intent and resolver-failure cases stop before showing the optional Usage Access prompt. The adapter re-resolves before dispatch and rejects a changed package identity rather than launching a different target.
- No Root, Accessibility, permission scope, data-retention, or autonomous execution authority was expanded. Consent still does not replace one-shot task authorization; process death does not replay the pending command.
- **Remaining boundary:** API 35 emulator evidence is not OnePlus 9 Pro evidence. Full chat UI → AI review → authorization → Intent → UsageEvents → final feedback and lifecycle recovery still needs an integrated review/device validation.
- PR #1 remains Draft and unmerged. Green automation is evidence, not merge authorization.
- Next work: trace task lifecycle behavior on preflight rejection and audit the full user-visible path; add Activity-level permission-prompt regression coverage only if it can be made stable without brittle UI coupling.


## Consent-path identity continuity closure — 2026-12-25

- Final product code candidate: `a459a61d1587cb1608e0c5775e454625265057a6`.
- A targeted branch review found one remaining identity-continuity edge: when the user selected “enable and open settings” but Usage Access was already granted, the code immediately continued execution without forwarding the originally pre-resolved app target. That could allow a changed same-name installation to be re-resolved after the user's consent choice.
- Minimal correction: pass `expectedAppTarget = resolvedTarget` into `executeCapability` in this already-granted branch. The normal package-identity revalidation remains authoritative before dispatch; no new permission or execution authority is added.
- Android CI #369 (run ID `51681531201`) passed for the exact SHA. Android Instrumentation #53 (run ID `51681531202`) passed for the exact same SHA on API 35 AOSP ATD emulator; the instrumentation report upload also passed.
- This closes the automated validation gate for this code candidate. It does not establish OnePlus 9 Pro / crDroid Android 17 behavior or complete chat UI → AI review → authorization → real Intent → UsageEvents → final feedback/process-recovery validation.
- PR #1 remains open, Draft and unmerged. No merge authorization is implied by green checks.
- A small UX follow-up remains: explicitly acknowledge when the user cancels the first-use Usage Access prompt, making clear the app was not launched and no additional permission was enabled. Keep this separate from the completed identity-continuity fix.
- No Root, Accessibility, permission scope, data retention, background sensing or autonomous execution authority was expanded.


## App-launch consent UX and validation workflow consolidation — 2026-12-25

- **User-facing correction:** the neutral “Cancel this operation” action in the first-use Usage Access prompt previously only dismissed the dialog. It now emits explicit Chinese/English chat feedback that the action was cancelled, the app was not launched and Usage Access permissions were not changed, then returns to the home view. It does not record a consent choice, launch the app or alter permissions.
- Product code commit: `e8f55b7c951ccc8f9123e0d9d92f04868d2a44e0`; subsequent `e4aa93b1877f4267e6ae44278535eb67b29b4b90` corrected the workflow filter syntax without changing app source.
- Android CI #373 (run ID `51683213533`) passed for exact candidate `e4aa93b...`. Android Instrumentation #57 (run ID `51683213517`) passed for the same SHA on API 35 AOSP ATD; report upload passed. Instrumentation #55 (run ID `51683137165`) also passed on source-equivalent `e8f55b7...`.
- **Workflow prevention improvement:** expensive-job concurrency moved from workflow scope to the actual `validate` and `instrumentation` jobs; both use `cancel-in-progress: false`. Thus lightweight documentation/configuration-only runs do not enter the expensive concurrency groups or cancel pending/running code validation.
- PR opened/reopened/ready-for-review events and manual dispatches force full validation. Subsequent PR synchronize events inspect the latest commit. Workflow files remain in PR path filters to run the lightweight detector, but are excluded from the expensive build/test relevance patterns.
- Workflow-only behavior was verified on exact HEAD `98699627d3c144bb06808d707308f823610e0615`: Android CI #375 (run ID `51684289871`) and Instrumentation #59 (run ID `51684289921`) both succeeded; their lightweight change jobs passed and expensive jobs were skipped.
- **Disposition:** workflow behavior verified; no further build is needed for this documentation checkpoint. This does not validate force-push histories where an earlier code commit is hidden behind a latest documentation-only commit; that edge remains a known limitation of latest-commit-only filtering.
- **Still pending:** OnePlus 9 Pro / crDroid Android 17 device validation and the integrated chat UI → AI review → authorization → real launch → foreground evidence → final feedback/process-recovery journey.
- PR #1 remains open, Draft and unmerged. Passing Actions is not merge authorization.


## First-use Usage Access prompt interruption recovery — 2026-12-25

- **Problem:** the first-use Usage Access dialog holds its pending command and resolved app target only in Activity memory. If the Activity is recreated or the process dies while the dialog is open, the request is intentionally not replayed, but without an explicit recovery message the user may be left with a stale “checking” message.
- **Change:** persist one boolean marker, `app_foreground_verification_prompt_pending`, synchronously before showing the dialog. Clear it on positive/negative/neutral/cancel exits. On next Activity creation, if still set, clear it and append a bilingual interruption notice: the request was interrupted, the app was not launched and the old request will not be replayed.
- **Data boundary:** no command, app label, package name or executable proposal is persisted. No retry or replay mechanism was introduced.
- **Candidate:** `caaf31177710f93a6248e731a0fce565c3c646ca`.
- **Android CI #377** (run ID `51684603697`) and **Android Instrumentation #61** (run ID `51684603581`) both passed for the exact candidate SHA. CI included Lint, JVM tests, Debug build and APK/module artifact uploads; instrumentation ran on API 35 AOSP ATD and uploaded its report.
- **Disposition:** `CORRECTED_PENDING`. The implementation is present and the exact candidate passed CI/instrumentation, but there is no dedicated regression test yet that recreates the Activity while this dialog is open and asserts the interruption notice. Real-device Activity/process lifecycle behavior also remains pending on OnePlus 9 Pro.
- PR #1 remains Draft and unmerged.


## First-use Usage Access prompt interruption regression verified — 2026-12-25

- Added dedicated ActivityScenario regression coverage: `TaskRuntimeLifecycleInstrumentedTest.recreatedActivityReportsPendingFirstUsePromptAsInterruptedWithoutReplayingIt`. It recreates the Activity while the boolean-only prompt marker is pending, then asserts the marker is cleared and an interruption message is surfaced; no executable command or target is replayed.
- Exact product/test candidate: `8887b154d5e5a549f118a03d58298d73f791aff8`.
- Android CI #380 (run ID `51685521434`) passed for this exact SHA.
- Android Instrumentation #64 (run ID `51685521401`) passed for the same SHA on API 35 AOSP ATD. The 31-test report artifact explicitly records the new ActivityScenario test as **PASSED**.
- **Disposition:** `PREVENTION_CLOSED` for the Activity-recreation regression on the emulator. This does not establish true process-kill recovery or physical OnePlus 9 Pro behavior; both remain separate validation items.
- No Root, Accessibility, permission scope, executable-command persistence, background sensing or autonomous execution authority was added.
- PR #1 remains open, Draft and unmerged. Green checks do not authorize merge.


## Lifecycle regression test isolation follow-up — 2026-12-25

- Review found that the prompt-interruption ActivityScenario test set its pending marker after Activity launch. Although it passed, a stale preference from a prior abnormal test termination could contaminate the initial Activity state.
- Test-only correction in commit `3c3f7ea03857eee1b05969faecc1c49aab44cd02`: clear `app_foreground_verification_prompt_pending` directly in test preferences before launching MainActivity; retain cleanup in `finally`.
- Android CI #382 (run ID `51686434565`) passed for the exact SHA.
- Android Instrumentation #66 (run ID `51686434548`) passed for the exact SHA on API 35 AOSP ATD. The uploaded report explicitly marks `recreatedActivityReportsPendingFirstUsePromptAsInterruptedWithoutReplayingIt` as passed; 31 instrumentation tests, zero failures, errors or skips.
- **Disposition:** test isolation follow-up validated. Activity-recreation prevention remains `PREVENTION_CLOSED` on emulator only; real process-kill and OnePlus 9 Pro behavior remain pending.
- PR #1 remains open, Draft and unmerged.


## Usage Access settings-handoff durability correction — 2026-12-25

- Review found that the two boolean recovery markers for the system-settings handoff used asynchronous SharedPreferences `apply()` immediately before starting Android settings. If Android terminated the process before the queued write reached disk, the return path could lose the interruption state.
- Changed only `appForegroundVerificationSetupPending` and `appForegroundVerificationLaunchPending` to synchronous `commit()`. This is a tiny boolean-only write and completes before the external settings handoff. No command, app label or package identity is persisted.
- Candidate `b104f354f0d927eaf873aa9a35591cdb25773d64`: Android CI #384 (run ID `51687017102`) passed; Instrumentation #68 (run ID `51687017051`) passed on API 35 AOSP ATD.
- Artifact `android-instrumentation-results-51687017051`: 31 tests, zero failures/errors/skips. First-use prompt interruption, settings-handoff interruption and settings-only return tests all passed.
- **Disposition:** code-level handoff marker durability correction validated. Actual process-kill boundary behavior and OnePlus 9 Pro validation remain pending.
- PR #1 remains open, Draft and unmerged.


## Capability risk taxonomy review item — 2026-12-25

- Source review clarified the practical meaning of the open `app.launch` risk question: `READ_ONLY` in `ExecutionPolicy` means a confidence-qualified operation can execute without an extra risk confirmation. `app.launch` does cause an external Android Intent, but it is a bounded navigation action after exact target resolution and does not perform an in-app transaction.
- The behavior may fit the intended low-friction assistant experience, while the risk label is semantically imprecise. Candidate future taxonomy: separate `LOW_IMPACT_NAVIGATION` from true read-only observation.
- This is recorded as a design review, not implemented. Preserve current behavior until the confirmation contract is agreed; do not add needless confirmation friction or silently broaden autonomy.


## Process restart after app-launch dispatch — persistence regression and test-source prevention — 2026-12-25

- Review identified a missing persistence integration regression: policy tests covered `RUNNING` / `VERIFYING` recovery transitions, but did not recreate the repository over the same durable store after a task had been recorded as dispatched.
- Added `TaskLifecyclePersistenceTest.processRestartAfterDispatchMarksVerifyingTaskNeedsAttentionWithoutReplay`: persist `VERIFYING / DISPATCHED`, initialize a fresh repository over the same store, assert `NEEDS_ATTENTION`, preserve dispatch timestamp, advance revision once, and prove no replay / no repeated recovery mutation.
- First CI attempt exposed a missing JUnit `assertTrue` import in the test file. This was a test-source compilation issue; the correction only added the import. No production code, assertions, or safety rules were changed.
- Exact corrected candidate: `cd9450a54ef34583bbba687e6e12f77988db5f85`.
- Android CI #389 (run ID `51759736825`) passed for the exact SHA. Android Instrumentation #73 (run ID `51759736850`) passed for the same SHA on API 35 AOSP ATD; report: 31 instrumentation tests, zero failures/errors/skips. The new test belongs to the JVM unit-test source set and is covered by CI, not by the instrumentation report.
- **Disposition:** `PREVENTION_CLOSED` for the repository-level restart classification/idempotency contract. Real abrupt process-kill timing and OnePlus 9 Pro / crDroid behavior remain pending.
- **Prevention rule:** confirm the owning test source set compiles and runs as part of full CI; do not infer JVM test coverage from a green instrumentation workflow. Preserve exact-SHA attribution.
- PR #1 remains open, Draft and unmerged.


## App-launch vertical-slice review — 2026-12-25

- Reviewed chat routing, AI proposal review, capability preflight, Usage Access consent, task authorization, Android Intent dispatch, foreground observation and lifecycle closure.
- Confirmed non-dispatching exact-target preflight occurs before Usage Access consent and before task authorization. Unknown, ambiguous, missing-launch-intent and resolution-failure outcomes neither prompt nor dispatch. The resolved label/package identity remains Activity-memory-only and is revalidated immediately before launch.
- Confirmed RUNNING is persisted before platform dispatch; with foreground verification enabled, VERIFYING / DISPATCHED is persisted before UsageEvents observation. Without independent foreground evidence, dispatch is not reported as success. Failures and durable closure errors have explicit non-success handling.
- Feedback distinguishes dispatch acceptance from observed foreground entry and does not claim an in-app task completed.
- No code change was warranted; no defect was found in this reviewed path. Avoid brittle UI tests without a stable seam. The remaining proof gap is integrated OnePlus 9 Pro / crDroid Android 17 device validation.
- Docs-only checkpoint 8cffbdc67a0efb2e5787cd20317c65e3aaa0d861: CI #390 (run ID 51760326164) passed change detection and skipped expensive validation; Instrumentation #74 (run ID 51760326143) passed change detection and skipped emulator execution. Full code validation remains exact SHA cd9450a54ef34583bbba687e6e12f77988db5f85 (CI #389 run ID 51759736825; Instrumentation #73 run ID 51759736850).

## AI transcript process-recovery correction — 2026-12-25

- Static review found a transcript integrity defect: when an AI request was unresolved at process save, recovery removed every assistant message matching the proposal-summary prefix, including older summaries that had already been reviewed.
- Minimal correction in `ChatTranscriptMessages.reconcileAfterProcessRestart`: separately track whether the unresolved item was a pending proposal review. For an in-flight request, remove only pending placeholders. For a pending review, remove only the latest matching proposal summary. Preserve earlier completed summaries.
- Persist only the boolean `jarvis_ai_review_pending` in Activity saved state; no executable proposal, command, target label or package identity is persisted.
- Added JVM tests `processRestartPreservesCompletedProposalHistoryWhileNewRequestIsInFlight` and `processRestartRemovesOnlyLatestPendingReviewAndPreservesOlderProposalSummaries`.
- Exact candidate `2d67b94aaf2a9b4152050333ec75c0f66bb6e2f3`: Android CI #393 (run `51761318787`) and Android Instrumentation #77 (run `51761318796`) both passed. CI ran lint, JVM tests, debug build and artifact uploads; instrumentation ran on API 35 AOSP ATD and uploaded its report.
- **Disposition:** `PREVENTION_CLOSED` for the tested transcript reconciliation contract. Actual process-kill timing and OnePlus 9 Pro behavior remain unverified.
- Learning: lifecycle recovery must distinguish an unresolved request from a pending human review; transcript text alone is not a reliable proxy for executable or pending state. Persist only the minimum boolean needed to explain/reconcile UI state.
- PR #1 remains open, Draft and unmerged.



## Android capability completion mailbox — 2026-12-25

- Found a same-process lifecycle feedback gap: task state closure was persisted, but final Android capability chat feedback was delivered directly to the originating Activity. If Activity recreation occurred before the UI callback, the durable task result could exist without its final chat feedback being presented.
- Added `AndroidCapabilityCompletionMailbox` owned by process-scoped `TaskRuntime`, with weak Activity listeners, pending results keyed by task ID, explicit acknowledgement after presentation, and de-duplication in `MainActivity`.
- Added JVM tests for replacement delivery, acknowledged event suppression, duplicate delivery and independent task IDs.
- The mailbox carries the already-computed result and optional lifecycle-closure warning only. It does not contain an executable command, authorization grant or retry path. It is process-local; process death drops mailbox events and durable task snapshots remain authoritative.
- Candidate `cacdec004a90f974e54ccbc07711ea40da4d6068`; Android CI run `51762171740` and API 35 Instrumentation run `51762171732` were pending/in progress when recorded. Validation status: `CORRECTED_PENDING`.
- Intermediate commit `37d986bff8c0b7a04efe74acbe3d44aad33f0ecd` was caught by CI for a Kotlin visibility error (public callback exposing internal event type). Corrected by changing the public callback to accept only task ID; event lookup stays internal to TaskRuntime.
- Remaining boundary: process-death presentation of already-terminal task outcomes is not solved by this mailbox; review separately without persisting or replaying commands.



## Full process-death terminal feedback review — 2026-12-25

- Inspected `TaskSnapshotRepository`, `TaskRecoveryPolicy`, `TaskRecoveryPresentation`, `TaskRuntime`, `RecoveryReviewStorage`, and Home recovery UI in `MainActivity`.
- Confirmed: terminal snapshots are preserved unchanged by recovery; `NEEDS_ATTENTION` snapshots are shown in the Home recovery card. However, terminal outcomes are not part of that card. The Activity completion mailbox is process-local and is lost on process death.
- Consequence: when terminal state is durably written but final chat feedback is not yet presented/acknowledged, the next process has the authoritative terminal state but no current UI path to surface it. This is a user-feedback delivery gap, not an execution replay or task-state corruption.
- Recommended bounded fix: a dedicated terminal-feedback acknowledgement record containing task ID and terminal revision only. Persist after the chat feedback is presented; startup shows only terminal snapshots without matching acknowledgements. On ack-store failure, re-present (at-least-once) rather than suppress. Do not reuse unresolved-task review states or persist executable data.
- No code change in this review. Add storage/restart JVM tests first, then UI integration.
- Status: `UNRESOLVED`; real-device process-kill testing remains pending.



## Read-only terminal task history — 2026-12-25

- Revisited the process-death terminal-feedback gap without adding persistent acknowledgement data. Existing snapshots already retain bounded task identity, capability ID, terminal state, revision and update time; TaskRuntime recovery results also distinguish preserved terminal outcomes from unresolved tasks.
- Chosen no-new-storage alternative: present the newest three retained terminal snapshots on Home as recent task history, separately from the existing NEEDS_ATTENTION recovery card. The history explicitly describes recorded terminal states, not undelivered notifications.
- Added TaskRecoveryPresentation.recentTerminalSnapshots: only SUCCEEDED, FAILED, CANCELLED and BLOCKED are eligible; order newest-first; limit is explicit and positive; output contains only task ID, capability labels, terminal state and update time.
- Home shows the bounded read-only projection and status labels (Verified / Failed / Cancelled / Blocked). It does not offer retry, replay, authorization, or task-state mutation.
- Added JVM tests for terminal-only filtering, newest-first ordering, bounded output and preserving the distinction between unresolved and terminal tasks.
- Privacy decision: no new persisted fields, acknowledgement store, preference, command, argument, grant, transcript text or execution metadata. This is a read-only projection of the existing bounded snapshot history.
- Trade-off: because no durable acknowledgement is stored, the same retained history may appear again after later cold starts. This is intentional history, not an exactly-once notification. If product requirements later demand one-time delivery, that requires a separate explicit data-retention decision.
- Validation must be attributed to the exact resulting branch HEAD; physical OnePlus 9 Pro validation remains separate.
- PR #1 remains open, Draft and unmerged.



## Terminal history test fixture correction — 2026-12-25

- Exact candidate `995b21da8bd02cd11bf9438ca59bd6f80dead397` failed Android CI unit tests: 274 tests completed, one failure in `TaskRecoveryPresentationTest.recentTerminalHistoryShowsOnlyTrueTerminalStatesNewestFirstAndIsBounded` at line 104. API 35 instrumentation on the same candidate passed; it did not cover this JVM-only failure.
- Root cause: the test helper created snapshots with `createdAtMillis=100` and dispatch evidence at `150`, then copied one successful snapshot to `updatedAtMillis=100`. This violated the snapshot constructor invariant that dispatch time must fall within the task lifetime. The production invariant is correct; the fixture was invalid.
- Minimal correction: test-only fixture now uses creation time `0` and dispatch time `50`, keeping every overridden update time (100, 200, 300, 400, 500) valid. No production behavior or lifecycle invariant was weakened.
- Prevention: when test cases vary snapshot timestamps, validate the full timeline (creation <= dispatch <= update) after every `copy`; do not treat Kotlin data-class `copy` as bypassing constructor invariants.
- Status: `CORRECTED_PENDING`. New exact-SHA CI and instrumentation results are required before closure. The earlier instrumentation pass does not clear the JVM failure.
- PR #1 remains open, Draft and unmerged.


## Terminal history fixture correction — validation and prevention closure — 2026-12-25

- The failing CI #402 / run `51764009728` was associated with pre-correction code candidate `995b21da8bd02cd11bf9438ca59bd6f80dead397`, not the corrected code SHA. Its failing JVM test was `TaskRecoveryPresentationTest.recentTerminalHistoryShowsOnlyTrueTerminalStatesNewestFirstAndIsBounded`; API 35 Instrumentation #86 passing on the old SHA did not validate that JVM test.
- Root cause recorded: the fixture copied snapshots to update times earlier than their dispatch evidence, violating the constructor invariant. Correction in `8d58abe7ebc21db1528194ab2e9236c0cb28a326` sets creation time 0 and dispatch time 50, so every updated timestamp remains later than dispatch.
- Exact-SHA Android CI #403 / run `51764569701`: success, including full unit tests, lint, Debug build, shell/KernelSU checks and artifacts.
- Exact-SHA API 35 Instrumentation #87 / run `51764569684`: success.
- Documentation HEAD `50fb0d8f19ee7fca872b8b4d79079de9087cd4a4` then passed docs-only change detection in CI #404 / run `51764603243` and Instrumentation #88 / run `51764603222`; expensive jobs were correctly skipped.
- Learning/prevention: for every copied task snapshot in a test fixture, validate the entire temporal invariant `createdAt <= dispatchAt <= updatedAt`, not only the newly assigned field. Keep CI evidence attached to the exact SHA that actually ran; do not infer the tested SHA from the latest PR HEAD alone.
- **Disposition: `PREVENTION_CLOSED`** for this test-only defect. No production behavior, state invariant, permission, persistence scope or execution authority changed. Device validation remains a separate open item.

## Task-history retention capacity review — 2026-12-25

- Reviewed `TaskSnapshotRepository`, `TaskSnapshotStorage`, `TaskRuntime`, `TaskOrchestrator` and `RecoveryReviewStorage` after adding the read-only recent terminal history projection.
- Confirmed the primary task snapshot store is bounded at 100 entries; the in-memory `TaskOrchestrator` default is also 100. Active/non-terminal snapshots are not evicted. Oldest `PROPOSED` or eligible terminal snapshots may be evicted.
- Found a potential long-run capacity stall: `TaskRuntime` supplies every persisted recovery-review record ID as `protectedSnapshotTaskIds`. Those IDs remain protected even after their task leaves `NEEDS_ATTENTION` and becomes terminal. The secondary review store is also bounded at 100 and intentionally refuses to evict existing review records. If enough tasks accumulate review records, all retained snapshots can become non-evictable; a later task creation can fail with `Task snapshot capacity reached; active tasks cannot be evicted`. A full review store can also reject new review writes.
- This is a retention-policy / availability concern, not evidence of data corruption or unsafe execution. Fail-closed behavior preserves review metadata and avoids silently deleting user review history.
- No code or stored data was changed in this review. Do not silently prune review records or weaken snapshot protection: that changes user-visible retention semantics. Next design step should define whether completed/terminal tasks may release their review metadata, and whether a small bounded recent history can be pruned in tandem with snapshots. Preserve all `NEEDS_ATTENTION` tasks and their review state; never evict active work.
- Suggested regression coverage once retention policy is approved: fill the snapshot store with terminal tasks carrying review records, add a new task, verify the chosen pruning rule; ensure unresolved tasks remain protected; verify primary/review stores stay referentially consistent after write failures and process restart.
- Status: `UNRESOLVED` — confirmed by source inspection, no implementation change made pending explicit retention semantics. Existing task history remains capped at 100.

## Retention audit refinement — review-state semantics and reachable capacity pressure — 2026-12-25

- Follow-up source inspection covered `TaskStateMachine`, `TaskRuntime.recordRecoveryReview`, `MainActivity.showRecoveredTaskDetail`, `RecoveryReviewRepositoryTest`, and `TaskSnapshotRepositoryTest`.
- User feedback is explicitly an annotation: `USER_REPORTED_COMPLETED` / `USER_REPORTED_NOT_COMPLETED` never changes the authoritative task snapshot, never proves platform completion, and never authorizes retry. The UI says this directly. This is the correct safety boundary and must be preserved.
- `recordRecoveryReview` accepts feedback only while the authoritative snapshot is `NEEDS_ATTENTION`. The state machine permits a later transition from `NEEDS_ATTENTION` to `FAILED` or `CANCELLED`, so review records can legitimately outlive the unresolved state and continue protecting a now-terminal snapshot. Existing tests explicitly permit a persisted review record to reference a terminal task and verify that it remains retained.
- Therefore the previously recorded capacity concern is real but should be described precisely: a finite set of reviewed tasks (including tasks later moved to terminal states) can remain protected indefinitely; once all 100 snapshot slots are active or protected, new task creation fails closed. Separately, after 100 distinct review records, further feedback writes fail closed. This preserves history but can reduce availability after prolonged use.
- Existing coverage verifies the individual policies (snapshot eviction protects referenced IDs; review history is bounded and never evicted; store failures do not publish memory state), but lacks an end-to-end saturation test exercising both repositories and the `TaskRuntime` callback together. This is the next useful regression test once a retention policy is chosen.
- No code or data was changed. Do not automatically delete or rewrite user feedback. Keep the authoritative execution state separate from user-reported status. Status remains `UNRESOLVED` as a product-retention decision, not a current data-integrity failure.


## Cross-repository retention capacity regression — 2026-12-25

- Added `TaskRetentionCoordinationTest.fullReviewAndSnapshotCapacityFailClosedWithoutPartialTaskCreationOrHistoryLoss` as a JVM regression exercising the interaction between `TaskSnapshotRepository`, `RecoveryReviewRepository`, and `TaskLifecycleCoordinator`.
- The test fills a one-record review store, verifies a rejected second review write leaves both repositories unchanged, then fills a two-snapshot store with one review-protected terminal task and one active `NEEDS_ATTENTION` task. A third task creation must fail closed before partial in-memory publication.
- Reopening both repositories over the same stores preserves both authoritative task states and the existing review reference. No eviction, pruning, review rewrite, or new persistent field was introduced.
- Exact code candidate: `8109f33fcb413cbb8e1ebc6b0fdbf77924306f02`.
- Android CI #411 (run `51766519853`) passed for the exact SHA, including the owning JVM unit-test step, Android Lint, Debug build, shell/KernelSU validation, and APK/KernelSU artifact uploads.
- Android Instrumentation #95 (run `51766519794`) passed for the same SHA on API 35 AOSP ATD; instrumentation report upload succeeded. This is complementary emulator validation; the new test itself is a JVM unit test covered by Android CI.
- **Disposition:** `PREVENTION_CLOSED` for cross-repository fail-closed capacity coordination and preservation of existing review/snapshot data under the tested saturation scenario. The broader product retention policy remains `UNRESOLVED`: reviewed terminal snapshots may remain protected indefinitely, and full stores can reduce long-run availability.
- No production behavior or user data changed. Preserve the existing policy until retention semantics are explicitly decided; do not silently prune review history or weaken protection for active / `NEEDS_ATTENTION` tasks.
- OnePlus 9 Pro / crDroid Android 17 and physical process-kill timing remain separate, unverified device checks. PR #1 remains open, Draft, and unmerged.


## Recovery / feedback architecture review — 2026-12-25

- Reviewed the live source at branch HEAD `06f28849f01b055d86912c03e866397319209528`: `TaskRuntime`, `TaskLifecycleCoordinator`, `TaskSnapshotRepository`, `TaskRecoveryPolicy`, `TaskRecoveryPresentation`, `RecoveryReviewStorage`, `AndroidCapabilityCompletionMailbox`, and the corresponding `MainActivity` lifecycle integration.
- **No architectural rewrite is justified.** The responsibilities are distinct and the data boundaries are coherent:
  - `TaskSnapshotRepository` is the authoritative, bounded execution-history source; lifecycle transitions are validated and persisted before in-memory publication.
  - `TaskRecoveryPolicy` only classifies interrupted work; it never resumes or replays it.
  - `RecoveryReviewRepository` stores bounded user annotations separately; user-reported completion never changes authoritative task state or authorizes execution.
  - `AndroidCapabilityCompletionMailbox` is process-local UI delivery only; it carries a completed result, not an executable command. Acknowledgement removes the pending event after presentation.
  - `TaskRecoveryPresentation` and Home history are read-only projections of retained snapshots.
- `TaskRuntime` is a reasonable process-scope composition root. Its initialization order is intentional: the review repository is initialized against known snapshot IDs before review IDs can influence snapshot eviction. A failed review-store initialization returns a null protection set, which conservatively prevents terminal eviction. Do not split it merely to reduce file size.
- `MainActivity` remains a large lifecycle/UI integration point, but this audit found no reason for a broad extraction. Extract only a cohesive app-launch interaction when the next feature or a stable test seam benefits from it.
- The diagnostic and Android-capability completion mailboxes share a delivery pattern but have different payload and consumer contracts. Do not introduce a generic event bus or unify them pre-emptively.
- Minor maintainability observation: Activity-local handled-completion ID sets are retained for the Activity lifetime. This is not a correctness blocker; revisit only if long-lived sessions or measured growth justify a bounded/in-flight deduplication change. No speculative patch was made.
- **Decision:** stop adding lifecycle/persistence scaffolding for now. Preserve current fail-closed behavior, no-replay guarantees, data minimization and unresolved retention policy. Resume product progress on the first real app-launch workflow; complete OnePlus 9 Pro / crDroid Android 17 integrated validation when the device is available.
- The read-only recent-terminal-history projection remains the chosen alternative to a new persistent acknowledgement store. Any earlier historical suggestion to add such a store is superseded by this decision; no new persisted fields or retention changes are authorized.
- No source code, runtime behavior, permission, persistent schema, or user data changed in this audit. Documentation-only update; PR #1 remains open, Draft and unmerged.


## Local-first chat planning — 2026-12-25

- Code candidate: `a74ca5b3ec4b7e5be1daf3a72320d8a554babced`.
- Changed chat routing so deterministic local commands already recognized by `LocalTaskPlanner` / `LocalTaskDispatcher` are handled on-device before checking whether a remote AI credential is configured. Only locally unsupported requests enter the remote planning path.
- Preserved the process-scoped AI single-flight and pending-review gate before the local fast path. A local command cannot bypass an unresolved AI request or an unreviewed proposal. The exact local plan/command is reused rather than recomputed.
- Existing capability validation, explicit AI proposal review, app-target preflight, authorization, Usage Access consent, package identity revalidation and foreground verification are unchanged.
- Expected benefits: fewer unnecessary API calls, lower latency/cost for known commands, and less task text sent off-device. No new permission, persisted field, telemetry, or provider context was added.
- Existing JVM coverage for deterministic local planning/dispatch and AI single-flight/pending-review behavior remains applicable. The new MainActivity routing composition has no dedicated UI-level test yet; treat that integration seam as pending until CI and device validation.
- Android CI #417 (run `51769611818`) and Android Instrumentation #101 (run `51769611850`) were triggered for this exact SHA. At documentation time both runs were pending after their `changes` jobs succeeded; no build/test success is claimed yet.
- **Disposition:** `CORRECTED_PENDING` — code change committed, exact-SHA validation pending. If validation fails, diagnose and correct without weakening existing tests.
- No app-launch security boundary or execution authority was relaxed. PR #1 remains Draft, open and unmerged.


## App display-name punctuation and apostrophe matching — 2026-12-25

- Exact code candidate: `ffd04129cf259cf47f78bd7e803f763776bfe530`.
- Corrected app-target extraction to use the original user input rather than globally normalized command text. Only command-edge punctuation is trimmed; internal punctuation and repeated spaces are preserved for exact Android launcher-label matching.
- Added JVM regressions for hyphens, commas, periods, parentheses, repeated internal spaces, and natural-language polite prefixes. Added apostrophe cases: `O'Reilly` and `Foo'Bar` are accepted as ordinary app-name characters, while a genuinely quoted target remains rejected as unsafe context.
- A prior explanation incorrectly suggested hyphens were normalized away. Source inspection corrected that claim: hyphens already survived; the actual mismatch involved punctuation such as commas/periods and internal spacing.
- Engineering failures caught before closure:
  - Initial apostrophe implementation `aa3c815753f11791e4e7e5fcec527d1c50bdf0af` used malformed Kotlin character escaping; Android CI #422 and Instrumentation #106 failed. The implementation was corrected to compare the apostrophe character code (39), without weakening tests.
  - Intermediate syntax correction `85a9e1bb61454fddb26025d9ef9aa71fe7ab5b3b` was constructed from an outdated Git tree and unintentionally omitted the new regression test. Diff review caught this before accepting its validation; the test was restored in `ffd04129`. Prevention: when creating Git trees/commits manually, always use the exact latest parent tree and inspect the full resulting diff, not only the intended file patch.
- Android CI #424 (run `51776642124`) passed for exact SHA `ffd04129cf259cf47f78bd7e803f763776bfe530`: shell/KernelSU validation, Android Lint, JVM unit tests, Debug build, APK and KernelSU module artifact uploads all succeeded.
- Android Instrumentation #108 (run `51776642176`) passed for the same exact SHA on API 35 AOSP ATD; instrumentation test execution and report upload succeeded. The new app-name planner regressions are JVM tests covered by Android CI; do not misattribute them to the instrumentation report.
- **Disposition:** `PREVENTION_CLOSED` for the app-label punctuation/apostrophe planner behavior covered by the exact-SHA JVM and emulator suites. OnePlus 9 Pro / crDroid Android 17 validation remains pending.
- No permissions, persistence fields, Root/Accessibility authority, execution routing, or automatic replay behavior changed. PR #1 remains open, Draft and unmerged.
- Follow-up review identified a separate deterministic test gap: duplicate installed-app labels are safely rejected as ambiguous in `AndroidCapabilityAdapter`, but the branch lacks stable synthetic coverage of zero/one/multiple candidate resolution. Next bounded improvement: extract only the pure candidate-selection rule for JVM tests; do not add an app picker or relax exact-match safety without a demonstrated product need.


## Deterministic installed-app ambiguity resolution — 2026-12-25

- Exact code candidate: `6c8c06971f7e87feed24340a2622f8547b27b9b9`.
- Extracted the installed-app candidate-selection rule into pure `InstalledAppTargetResolver`; Android package discovery and launch-intent lookup remain in the platform adapter.
- Resolution is exact-label, case-insensitive and package-deduplicated: zero matches → NotFound; one candidate with a launch intent → Resolved; one candidate without a launch intent → MissingLaunchIntent; multiple distinct packages sharing the same label → Ambiguous. Ambiguous candidates are rejected before launch-intent checks.
- Added six JVM tests covering no match, unique case-insensitive match, duplicate launcher activities for one package, same label across different packages, missing launch intent, and unrelated near-match candidates.
- Android CI #426 (run `51777734273`) passed for the exact SHA, including Android Lint, JVM unit tests, Debug build, Shell/KernelSU validation and APK/KernelSU artifact uploads.
- Android Instrumentation #110 (run `51777734113`) passed for the same SHA on API 35 AOSP ATD; test execution and report upload succeeded. The six resolver tests are JVM tests covered by Android CI, not tests in the instrumentation report.
- **Disposition: `PREVENTION_CLOSED`** for deterministic exact-label candidate resolution and ambiguity rejection under the tested cases. Real OnePlus 9 Pro / crDroid Android 17 behavior remains unverified.
- No app picker, fuzzy matching, new permission, persisted data, Root/Accessibility authority, or automatic replay was introduced. Existing fail-closed behavior remains intact.
- PR #1 remains open, Draft and unmerged; green checks do not authorize merge.


## App-launch preflight ordering — 2026-12-25

- Exact code candidate: `1bc10086837113021c70251be0a54924471cde39`.
- Extracted the narrow `AppLaunchPreflightCoordinator` production seam so exact installed-app resolution and staged package-identity validation happen before the optional first-use Usage Access prompt decision or authorization/task-creation entry point.
- Rejected outcomes (not found, ambiguous, missing launch intent, resolver failure, or changed expected package identity) return through the rejection callback without checking the first-use prompt policy, showing a prompt, or entering authorized execution.
- A unique target may either show the first-use prompt or proceed to authorization. When a staged target is supplied after consent/settings handoff, the coordinator passes the re-resolved target with the verified package identity forward, preserving identity continuity.
- Added five JVM tests in `AppLaunchPreflightCoordinatorTest`: ambiguous target blocks prompt and authorization; missing target blocks both; unique target can prompt; unique target without prompt enters authorization with the resolved identity; changed expected package blocks prompt and authorization.
- Android CI #430 (run `51779318896`) passed for the exact SHA, including JVM unit tests, Android Lint, Debug build, Shell/KernelSU checks and artifact uploads.
- Android Instrumentation #114 (run `51779318908`) passed for the same SHA on API 35 AOSP ATD. The five coordinator tests are JVM tests covered by Android CI, not instrumentation-report tests.
- **Disposition: `PREVENTION_CLOSED`** for preflight ordering and rejection-before-authorization behavior under the tested JVM/emulator conditions. This does not replace OnePlus 9 Pro / crDroid Android 17 validation or prove the complete chat-to-real-launch journey end-to-end.
- No permission policy, task persistence semantics, user-facing interaction, Root/Accessibility authority, or replay behavior changed. PR #1 remains open, Draft and unmerged.


## Chat-to-app-launch unknown-target rejection — validated (2026-12-25)

- Exact code candidate: `3d3dc70853061d914ba79e90a6f5a3f8d2635e9b`.
- Added instrumentation test `chatComposerRoutesUnknownAppLaunchLocallyAndReportsExactNotFoundWithoutPrompt`. It launches MainActivity, submits an unknown app name through the real chat composer, verifies the rendered exact not-found feedback, and verifies that neither first-use Usage Access prompt nor settings-handoff marker was set.
- The test exercises chat UI → local-first routing/planning → local capability dispatch → exact installed-app resolution → user-visible rejection. It does not launch an app and does not prove the successful app-launch journey.
- Android CI #436 (run `51783055789`) passed for the exact code SHA, including JVM unit tests, Android Lint, Debug build, Shell/KernelSU checks and artifact uploads.
- Android Instrumentation #121 (run `51783055790`) passed on API 35 AOSP ATD. The emulator executed 32 instrumentation tests and Gradle reported `BUILD SUCCESSFUL`; the instrumentation result artifact was uploaded (artifact ID `17847409503`). This chat-composer regression is an instrumentation test, not a JVM test.
- Two earlier test attempts exposed incorrect test expectations, not product defects: first the expected feedback text did not match the actual product wording; then the test expected uppercase app text although the planner normalizes the target to lowercase. The final test expectation now matches the actual user-visible normalized output. No production behavior was weakened to make the test pass.
- **Disposition: `PREVENTION_CLOSED`** for the tested unknown-target rejection route: no extra permission prompt and no launch. Successful unique-target flow, real app launch, full chat-to-foreground verification, process-death boundaries, and OnePlus 9 Pro / crDroid Android 17 remain unverified.
- No permission policy, persistent data, Root/Accessibility authority, execution authority, or replay behavior changed. PR #1 remains open, Draft and unmerged.


## Multi-AI collaboration protocol introduced — 2026-12-25

- Added `docs/process/AI_COLLABORATION_PROTOCOL.md` to establish a lightweight multi-AI operating model.
- ChatGPT coordinates product direction, architecture coherence, bounded task assignment, integration, validation, CI/failure handling and project-state synchronization. Grok provides independent review, bounded research, test design and explicitly assigned isolated implementation.
- Grok's initial onboarding task is read-only and requires evidence-based reconciliation of docs, implementation, test source sets, emulator evidence and physical-device gaps. No code edits in the first pass.
- User remains final authority for consequential product, security, permission, privacy, persistence/retention, autonomy and cost decisions. No parallel edits to the same files; no PR merge without explicit authorization.
- Documentation/process only; no application code, permissions, persistent data or execution behavior changed.


## Chat UI first-use app-launch privacy prompt — validated (2026-12-25)

- Exact code candidate: `756bc88fe6c27f53984e784705a68adbc12350a8`.
- Added instrumentation test `chatComposerShowsFirstUsePrivacyPromptForAnExactInstalledAppWithoutAuthorizingOrLaunching`. It submits the current app's exact installed launcher label through the real chat composer, verifies the first-use privacy dialog title and Usage Access explanation in the active accessibility tree, and confirms the prompt-pending marker is set while the settings-handoff marker remains clear. The test does not press any consent button.
- Android CI #438 (run `51783876502`) passed exact SHA, including JVM unit tests, Android Lint, Debug build, Shell/KernelSU checks and artifact uploads.
- Android Instrumentation #122 (run `51783876522`) passed exact SHA on API 35 AOSP ATD. The emulator completed 33 instrumentation tests; Gradle reported `BUILD SUCCESSFUL`; result artifact ID `17847729253` was uploaded.
- Combined with the unknown-target rejection test, this adds UI-level coverage for both the fail-closed unknown-name route and the unique exact-name first-use explanation route. It does not validate the user's subsequent choice, authorization grant, actual launch, foreground observation, or full end-to-end success.
- Disposition: `PREVENTION_CLOSED` for the tested prompt-entry behavior only. Successful authorized app launch and OnePlus 9 Pro / crDroid Android 17 validation remain pending.
- The collaboration protocol was added in `docs/process/AI_COLLABORATION_PROTOCOL.md`; Grok's initial task is read-only onboarding and independent audit. Documentation/process changes do not alter application behavior.
- PR #1 remains open, Draft and unmerged.


## 2026-12-26 — first-use dialog test assertion correction

- The attempted `AlertDialog.title` property was not available in the Android SDK API and caused test compilation failure on candidate `726d964cf3727912e74dffd163752b92cc094378`; neither CI nor emulator tests ran to completion for that candidate.
- Replaced it with a public view-tree assertion against the retained dialog's visible `window.decorView`, reusing `findViews`; message verification continues through `android.R.id.message`.
- Fix commit: `d4fba8fe1b34525f0e3eeb499e65b590f45d7271`. Exact-SHA CI and instrumentation remain pending.
- Confirmed full-PR-diff detection selected real `validate` and `instrumentation` jobs for the preceding branch head. Those jobs do not validate the subsequent assertion fix.


## 2026-12-26 — first-use privacy prompt/cancellation validation closed

- Candidate `da32783e290775e64f3099b317b0e2a93975a229` passed Android CI run `51815771475` and API 35 AOSP ATD Instrumentation run `51815771455`.
- Instrumentation JUnit report: 34 tests, 0 failures, 0 errors, 0 skipped. Both the first-use privacy prompt and cancellation tests passed in the same run; related permission denial/revocation, exact app resolution/dispatch and no-replay recovery tests passed too.
- CI full-PR-diff detection is confirmed to select downstream validation for source changes even when later commits only update documentation.
- Closed: the test-source compile/assertion regression. Not closed: real-device validation, end-to-end target-app task completion, or any claim beyond the tested app-launch/foreground evidence boundary.
- PR #1 remains Draft, open and unmerged.


## 2026-12-26 — first-use and post-settings dialog lifecycle cleanup validated

- Candidate `022d6899dafb8283f90c7fbe274a36c9156e35c0` passed Android CI run `51824650177` and API 35 AOSP ATD Instrumentation run `51824650203`.
- CI's full-PR-diff changes job selected the real `validate` job. Lint, JVM tests, Debug build, shell-script checks, KernelSU metadata/ZIP validation and APK/module artifact uploads passed.
- Instrumentation JUnit artifact `17864410062`: 37 tests, 0 failures, 0 errors, 0 skipped. The actual first-use prompt close assertion, post-settings cancellation, continue-exactly-once, and recreation/no-replay tests all appear in the report.
- Production cleanup dismisses and clears both first-use and post-settings dialogs in `MainActivity.onDestroy()`. The test retains the first-use dialog and asserts it is no longer showing after ActivityScenario close.
- Inspected all per-test Logcat files from this run: no `WindowLeaked` / leaked-window signature found. Do not overgeneralize this single emulator run into a universal leak-free claim.
- **Disposition: `PREVENTION_CLOSED`** for these tested lifecycle and confirmation paths on API 35 AOSP ATD. The earlier post-settings dialog UI test target is closed.
- Not validated: OnePlus 9 Pro / crDroid Android 17 real-device behavior, complete real chat-to-launch flow on that device, or task completion inside the target application. PR #1 remains Draft, open and unmerged.


## 2026-12-26 — first-use Continue without foreground verification validated

- Exact code candidate `ccde9fd5c4c25c73220f53ba5dab836021e2479d` passed Android CI run `51826122742` and API 35 AOSP ATD Instrumentation run `51826122696`.
- CI completed successfully, including Lint, JVM unit tests, Debug build, shell/KernelSU checks and APK/module artifact uploads.
- Instrumentation artifact `17864557174` contains JUnit results: 38 tests, 0 failures, 0 errors, 0 skipped. The newly added real UI test `continuingFirstUsePromptWithoutVerificationDispatchesOnceAndReportsUnverifiedLaunch` passed.
- The test proves the no-verification choice dispatches exactly once only after user action, keeps foreground verification disabled, and presents explicit unverified feedback. It does not claim foreground verification or target-app task completion.
- Inspected all 40 per-test output/logcat text files; no `WindowLeaked` signature was present.
- **Disposition: `PREVENTION_CLOSED`** for this tested branch on API 35 AOSP ATD. OnePlus 9 Pro / crDroid Android 17 integrated validation remains pending. PR #1 remains Draft, open and unmerged.


## 2026-12-26 — positive Usage Access foreground observation closed

- Exact candidate 60c6309211c4fd0955b1f7c19d22a38e6ae44693 passed Android CI 51828578965 and API 35 AOSP ATD Instrumentation 51828579000.
- CI completed shell/KernelSU validation, Android Lint, JVM unit tests, Debug build and APK/module artifact uploads successfully.
- Instrumentation artifact 17865297277 reports 39 tests, 0 failures, 0 errors, 0 skipped. The positive real-system-event test grantedUsageAccessObservesTheRealForegroundHomePackage passed.
- The test temporarily grants Usage Access, starts the system HOME activity, and verifies that the production observer sees the exact expected package's real UsageEvents foreground event with timestamp at/after dispatch start; cleanup restores the original app-op.
- Prior failure on c034abfbd87575521dd7c7ba6261ffdb0b292df6 was a test fixture assumption (ATD did not resolve a Settings activity), before the observer positive assertion. The fixture was changed to HOME; no observer assertion was relaxed.
- All 41 per-test Logcat files were checked; no WindowLeaked signature was present.
- Disposition: PREVENTION_CLOSED for this positive observer path on API 35 AOSP ATD. Still pending: OnePlus 9 Pro / crDroid Android 17 integrated validation and any claim of completion inside a target app. PR #1 remains Draft, open and unmerged.


## Capability risk taxonomy review — unresolved design finding (2026-12-26)

- Read-only source review found that android.settings.open and app.launch are both registered with CapabilityRisk.READ_ONLY even though their routes dispatch Android intents that change the visible device/app state. The authorization broker issues grants for READ_ONLY definitions without its separate sensitive-action confirmation challenge.
- This is not yet established as an authorization bypass: app launch has its own first-use Usage Access/privacy interaction and explicit user command context, while opening Settings is itself a user-requested navigation action. The concern is semantic consistency and future policy safety: downstream policy/consent code may incorrectly infer that these routes have no side effect.
- No code or authorization behavior was changed. Before changing risk values, trace every consumer of CapabilityRisk and ExecutionPolicy, map the intended user-confirmation contract for app.launch and android.settings.open, then add focused tests. Do not simply change the enum values: that may introduce an unintended confirmation flow or block the current first real workflow.
- Status: UNRESOLVED, security/policy review required. Keep the existing first-use prompt, post-settings confirmation, exact-target validation and no-replay behavior unchanged. PR #1 remains Draft, open and unmerged.


## Capability risk taxonomy — end-to-end trace (2026-12-26)

Read-only trace at this candidate confirms the mismatch and its coupling to consent plumbing:

1. `CapabilityRegistry` assigns `READ_ONLY` to both `android.settings.open` (`ANDROID_SETTINGS_INTENT`) and `app.launch` (`INSTALLED_APP_LAUNCHER`). These routes dispatch Android intents; they are externally visible state transitions, not pure reads. `CapabilityRegistryTest.registryContainsOnlyExplicitTypedCapabilities` currently asserts that every registered capability except `system.logcat.capture` is `READ_ONLY`, so the test currently codifies the broad classification.
2. `ExecutionAuthorizationBroker.requestAuthorization` immediately issues a one-shot grant for every `READ_ONLY` capability. `ExecutionPolicy` also returns `EXECUTE` for `READ_ONLY` once capability/permission/confidence checks pass. The broker and policy therefore both inherit the same semantic assumption.
3. `AuthorizedTaskCoordinator.createAndAuthorize` always calls `authorizeExisting(... approveSensitiveAction = false)`. If either intent capability were simply reclassified to `REVERSIBLE_CHANGE` or `SENSITIVE_ACTION`, the broker would return `RequiresUserConfirmation`; the coordinator would reject with `EXPLICIT_CONFIRMATION_REQUIRED` and cancel the validating task. The execution policy would also require `userApproved=true` for `REVERSIBLE_CHANGE` / `SENSITIVE_ACTION`.
4. `MainActivity.showAiPlanReview` does present an explicit “Approve and continue” step for validated AI proposals, but its call to `executeCapability(plan.toCommandAfterUserReview(...))` does not pass an approval-provenance value into `AuthorizedTaskCoordinator`. Ordinary direct user commands and AI-approved proposals currently converge on the same coordinator API. App-launch first-use Usage Access prompt is a separate privacy/verification choice, not a substitute for action approval.
5. The existing low-confidence handoff and one-shot grant tests cover parts of this flow, but there is no end-to-end test proving approval provenance from direct user intent / AI proposal UI through broker challenge, policy decision and final dispatch.

**Conclusion:** the classification is inaccurate, but changing only the two enum values would break the current dispatch path. The next safe engineering change is to model explicit approval provenance at the task boundary (e.g. direct user-issued command versus an acknowledged AI proposal), define which reversible navigation actions require a separate confirmation, pass that provenance through coordinator → broker/policy, and add end-to-end tests before changing registry risk levels. Do not use a bare boolean that conflates privacy consent, action approval, and user takeover. No production code or authorization behavior changed in this audit pass. Treat this as an unresolved security/policy design decision, not a closed defect.

**Additional dependency found during call-site review:** `AiPlanValidator` rejects every capability whose registry risk is not `READ_ONLY` (`NON_READ_ONLY_CAPABILITY`). Therefore, reclassifying `android.settings.open` / `app.launch` without revising this validator would prevent AI proposals from reaching their explicit review UI. Any future change must replace this broad risk-based gate with an explicit allowlist of proposal-eligible low-impact navigation capabilities; it must not broaden AI proposals to sensitive or destructive capabilities. This is a design dependency only; no production behavior changed.

## 2026-12-26 — abandoned authorization challenge cleanup candidate

- Read-only source review found that a coordinator rejection cancelled the task but left its Broker confirmation challenge alive until the 60-second TTL. The same leak occurred when a user-approved confirmation encountered failed/stale Root evidence: Broker retained the challenge for retry, but the coordinator ended the task and offered no retry.
- Implemented synchronized `cancelChallenge` in Broker, forwarded it through Gate, and invoked it from Coordinator whenever that task abandons confirmation. Broker's standalone retry semantics remain unchanged.
- Added regression tests: 130 sequential coordinator denials (greater than the 128 pending-challenge cap), Broker cancellation invalidates later confirmation and releases capacity, and failed Root preflight cleanup is followed by a successful authorization after 128 further denied attempts.
- Candidate SHA: `28953c1cf7dc66ebdc9f6ecd2e6971ef033ed9d3`.
- No capability risk classification, approval provenance, user-facing confirmation, permission or dispatch policy changed.
- Validation remains pending exact-SHA Android CI and instrumentation/change-detection checks. Do not mark prevention closed until those results are observed. PR #1 remains Draft/open/unmerged.


### Exact-SHA validation closure — 2026-12-26

The authorization-challenge cleanup candidate was validated after the missing JUnit `assertTrue` import was corrected in commit `691544e9e0478f10d1bf9a406e3e87274c13b9c3` (this supersedes the earlier pending-validation statements for candidate `28953c1cf7dc66ebdc9f6ecd2e6971ef033ed9d3`):

- Android CI run `51840826030`: completed successfully; both `changes` and `validate` jobs succeeded. The validation job includes shell/module checks, Android Lint, unit tests, and debug build.
- Android Instrumentation run `51840826034`: completed successfully; emulator instrumentation job succeeded on API 35 AOSP ATD.
- Downloaded instrumentation artifact `17870386813`: JUnit XML reports 39 tests, 0 failures, 0 errors, 0 skipped. The first-use continuation-without-verification regression is present in the report.
- Reviewed all 39 per-test Logcat files in the artifact: no `WindowLeaked` matches.
- These are CI/emulator results only; OnePlus 9 Pro / crDroid Android 17 real-device validation remains pending. They do not establish completion of an in-app task after app launch.
- PR #1 remains Draft, open, and unmerged. No risk taxonomy, approval provenance, UI confirmation, permission, or dispatch policy was changed by this validation-only correction.


### Approval-provenance audit — 2026-12-26 (static review, no policy change)

Reviewed `TaskExecutionCore.kt`, `ExecutionAuthorizationBroker.kt`, `AuthorizedTaskCoordinator.kt`, `AuthorizedCapabilityGate.kt`, `AiTaskPlanning.kt`, `AiPlanValidatorTest.kt`, `AuthorizedTaskCoordinatorTest.kt`, and the relevant `MainActivity.kt` call sites.

Confirmed current safe boundary:

- AI proposals are restricted by an application-owned capability ID allowlist to `android.settings.open` and `app.launch`; registry validation enforces canonical arguments, no Root, and currently `READ_ONLY` risk. Model-supplied risk/confidence/route/task identity are absent from the proposal schema.
- The review card explicitly separates proposal presentation from execution; cancel acknowledges and discards the pending proposal. The positive callback is the user-visible approval point.
- Broker grants are one-shot and bound to task ID, step ID, capability ID, canonical argument digest, risk, Root requirement and expiry; consumption revalidates those values.
- Current settings/app-launch registry entries are `READ_ONLY`, so their execution does not currently depend on a sensitive-action confirmation challenge.

Confirmed integration gap to resolve before any capability is reclassified above `READ_ONLY` or AI allowlist is expanded:

- `ValidatedAiPlan.toCommandAfterUserReview(true)` only creates an ordinary `LocalTaskCommand.InvokeCapability`; the Boolean is not retained as trusted approval provenance.
- The AI review callback invokes `executeCapability(...)` without a typed approval object. The Android path then calls `AuthorizedTaskCoordinator.createAndAuthorize(...)`, which unconditionally calls `authorizeExisting(... approveSensitiveAction=false)`.
- The coordinator currently accepts a Boolean `approveSensitiveAction`; tests can set it directly, but production Android intent dispatch does not carry a review-origin credential through this boundary. The UI's approval event and the coordinator's sensitive-action approval are therefore not cryptographically/structurally linked.
- The same command shape can represent direct user intent or an AI-reviewed proposal. The existing `explicitUserConfirmation` parameter is used by diagnostic flow and is not passed to Android capability authorization; it must not be repurposed as a generic provenance signal.

Disposition: architectural gap / future-enablement blocker, not evidence of a currently exploitable bypass for the two allowlisted read-only capabilities. Do not change capability risk classifications, AI allowlist, or dispatch behavior in this slice.

Required design before implementation: introduce an app-issued, task-scoped typed approval context (not a model field or Boolean), issued only from the exact review callback for the exact pending proposal; bind it to task/capability/canonical arguments and short expiry; consume once; reject stale, mismatched, replayed, cancelled, replaced, or process-restored contexts. Direct user intent, AI proposal review, explicit sensitive-action confirmation, Usage Access privacy consent, and post-handoff user takeover must remain distinct origins. AI proposal eligibility remains a separate explicit allowlist from risk classification. Add end-to-end tests across review callback -> command -> coordinator -> broker -> policy -> dispatch, including cancellation, stale proposal replacement, Activity recreation/process death, argument substitution, replay, and user takeover. Keep current read-only behavior unchanged until this is implemented and validated.


### Task lifecycle, recovery and user-handoff audit — 2026-12-26 (static review, no code change)

Reviewed `TaskLifecycleCoordinator.kt`, `TaskOrchestrator.kt`, `TaskRecoveryPolicy.kt`, `TaskSnapshotRepository.kt`, `TaskSnapshotStorage.kt`, `TaskRuntime.kt`, `TaskExecutionCore.kt`, `AuthorizedTaskCoordinator.kt`, `AndroidCapabilityTaskCompletionHandler.kt`, the lifecycle/recovery unit tests, and relevant `MainActivity.kt` lifecycle and app-launch call sites.

Confirmed safeguards:

- The durable snapshot schema contains only task ID, capability ID, state/outcome, revision and timestamps. It has no fields for command arguments, conversation text, Root output, execution identity, approval provenance, authorization challenge IDs or grants.
- Snapshot writes are ordered and validated: initial state must be `PROPOSED`; every update must preserve task/capability identity, advance revision exactly once, follow a legal state transition, and preserve write-ahead dispatch evidence. The repository publishes an in-memory update only after the store save succeeds.
- The `RUNNING` write-ahead boundary is committed before the task is published as running or platform dispatch can begin. A failed durable write prevents the transition; closure-write failures preserve the last durable state and produce a runtime fault instead of claiming success.
- Recovery never resumes or replays work: `PROPOSED` and pre-dispatch `VALIDATING` tasks are cancelled; approval, handoff, running and verification states become `NEEDS_ATTENTION`; terminal history is preserved. Repeated initialization does not recover the same task twice.
- `TaskRuntime` is Application/process-owned, so Activity recreation preserves the current process runtime. Process restart creates a new runtime, new authorization gate and new in-memory orchestrator; recovered snapshots are not repopulated as executable tasks. Broker grants/challenges are process-local and are not serialized.
- User handoff is one-way for the old task: `AWAITING_USER` cannot transition back to `VALIDATING` or `RUNNING`; recovery converts it to `NEEDS_ATTENTION`. The app tells the user to restate the instruction and validates that as a completely new task. No old execution identity or authorization grant is reused.
- Returning from Usage Access settings is a separate, explicit second-confirmation flow. The retained command is only in process memory; Activity/process recreation clears it and reports interruption rather than replaying it. A successful second confirmation routes through normal resolution and creates fresh authorization.

Limitations / follow-up controls:

- Activity recreation does not destroy the Application-owned authorization gate. Any future pending confirmation challenge therefore remains process-local until consumed, explicitly cancelled, or expired; it is not restored after process death. The current production Android capability path passes `approveSensitiveAction=false` and cancels unapproved challenges, so this is not presently an active user-confirmation replay path. When typed approval provenance is implemented, proposal replacement/cancellation and loss of its review UI must explicitly revoke its scoped challenge/context; do not rely only on TTL.
- Existing recovery tests prove conservative state conversion and no replay at repository level, but there is not yet one integrated regression test proving that a recovered task ID cannot be re-authorized through the fresh runtime/gate and that a user takeover always creates a distinct task identity. Add these to the approval-provenance end-to-end test matrix before enabling higher-risk AI capabilities.
- A `NEEDS_ATTENTION` task may retain its old execution identity in the current in-memory history object, but state-machine transitions prohibit it from returning to execution; the durable snapshot does not persist that identity. Do not interpret retained identity as a reusable authorization ticket.

Disposition: no immediate lifecycle/recovery code change justified by this static pass. Preserve current no-replay behavior. Next implementation work should first build typed, task-scoped approval provenance and explicit invalidation hooks, then add the integrated recovery/user-takeover tests; do not change risk classifications or expand the AI allowlist ahead of those controls. PR #1 remains Draft/open/unmerged.


### Approval-provenance implementation contract — 2026-12-26 (design locked, production behavior unchanged)

A second pass traced the actual proposal mailbox and Activity review lifecycle through `AiPlanningCoordinator.kt` and `MainActivity.kt`.

Observed lifecycle facts:

- `AiPlanningCoordinator` owns a process-local completion mailbox. A completed proposal remains pending until the Activity acknowledges its exact request ID; a recreated Activity can receive that pending event again.
- `MainActivity` reconstructs a validated plan from the mailbox event and only invokes the positive review callback after the user presses the review card's explicit approve button. The negative button acknowledges and discards the proposal.
- The proposal's request ID is a correlation identifier, not a security credential. The Activity's local `pendingAiPlan` is not persisted; after process death the process session changes and unresolved proposals are reconciled as interrupted, not restored for execution.
- The `userConfirmed` Boolean in `ValidatedAiPlan.toCommandAfterUserReview` is a local guard only. It is not passed as authorization provenance to the coordinator or broker.

Required approval-context design before higher-risk capability enablement:

1. **Separate intent from approval.** Record the request origin (direct user instruction, AI proposal, post-handoff restatement) independently from approval. A direct instruction expresses user intent but must not silently satisfy a sensitive-action confirmation requirement. Usage Access is privacy consent for observation only and must never satisfy action approval.
2. **Use app-issued opaque context, not a Boolean.** The exact UI approval callback may request a short-lived, process-local approval ticket from an application-owned issuer. Its internal record binds the current process-session ID, exact proposal request ID, capability ID, canonical argument digest and expiry. Model output cannot construct or modify it. The ticket is not Parcelable, persisted, serialized into task snapshots, or exposed as a user-editable value.
3. **Bind to the actual task at authorization time.** The coordinator creates a fresh task and binds/consumes the ticket to that task ID and step ID before broker authorization. It rejects expired, already-consumed, wrong-session, wrong-request, wrong-capability, changed-argument, cancelled, replaced or unknown tickets. A successful bind is one-shot. No approval object is accepted from a restored task.
4. **Keep explicit confirmation separate.** For a broker challenge, the app must obtain a fresh explicit confirmation event for that exact challenge and exact operation, then pass a typed confirmation proof to the coordinator/broker. The broker challenge ID alone is not proof that the user approved it. Never infer approval from Usage Access, a generic `explicitUserConfirmation` flag, or a previous task.
5. **Invalidate at every ownership boundary.** Revoke pending proposal tickets on Cancel, proposal replacement, mailbox acknowledgement without approval, review dismissal/Activity loss where the review cannot be reconstructed, task cancellation, task rejection, timeout, or process-session change. If the Activity is recreated and the same mailbox proposal is reconstructed, require the user to click Approve again; do not carry an already-issued ticket across Activity instances. Process death invalidates all tickets by construction.
6. **Treat takeover as a new authorization episode.** A task in `AWAITING_USER` remains non-resumable. A user restatement creates a new task ID, new step/attempt identity, and fresh intent/approval evaluation. Never attach the old task's approval context to the replacement task.
7. **Keep eligibility separate from risk.** AI proposal capability allowlisting remains an explicit application-owned allowlist. Raising a capability's risk must not implicitly make it AI-eligible; expanding AI eligibility must not lower its risk.

Required regression matrix before enabling any capability above `READ_ONLY` or expanding the AI allowlist:

- exact proposal approved -> exactly one ticket bind and at most one dispatch;
- proposal cancelled / replaced / acknowledged without approval -> no ticket and no dispatch;
- wrong request ID, capability, canonical arguments, task ID or step ID -> rejected;
- expired, replayed, revoked or unknown ticket -> rejected;
- Activity recreation -> proposal may be reconstructed from mailbox, but approval must be clicked again;
- process death/restart -> old ticket cannot be restored or consumed;
- task cancellation/rejection and coordinator handoff -> pending ticket/challenge revoked;
- user takeover -> new task identity and fresh authorization; old task remains non-executable;
- Usage Access consent alone -> never satisfies action approval;
- explicit challenge approval -> bound to that challenge and exact task/capability/arguments, consumed once;
- dispatch is impossible before authorization proof is validated and consumed.

Implementation sequencing: first introduce and unit-test the ephemeral issuer/registry and typed provenance model; next thread typed provenance through the real review callback -> `executeCapability` -> coordinator -> broker -> policy path; then add integrated Activity/recovery/takeover tests. Only after those tests pass should registry risk levels or AI eligibility change. Until then, keep the current `READ_ONLY` classification, allowlist and dispatch behavior unchanged. No production code or authorization behavior was changed in this design pass.


## AI approval ticket implementation slice 1 (2026-12-26)

Implemented an isolated, process-local approval registry in `AiTaskPlanning.kt` with unit coverage in `AiPlanValidatorTest.kt`.

- Opaque approval tickets are created only by an explicit caller of the registry; the planner receives no ticket.
- Tickets are short-lived and bind the exact proposal request ID, capability ID and SHA-256 digest of deterministically ordered, length-prefixed arguments.
- Binding consumes the ticket and creates an opaque proof scoped to one fresh task ID and step ID; proof consumption is one-shot and validates the exact capability and argument digest.
- Both handles carry the process-session identity and reject cross-session use, including a deterministic token-collision regression test.
- Expiry cleanup, explicit ticket/proof revocation, request/task revocation, bounded pending-ticket capacity, and fail-closed capacity behavior are covered.
- Tests cover exact binding, replay, request/capability/argument/task/step mismatch, expiry, revocation, capacity and map-order-independent argument hashing.

Validation for exact head `f3bc89f0195733659bc4ce7e37df98dfb7e2266d`:
- Android CI run `51853734361`: success (Lint, JVM unit tests, debug build and repository/module checks).
- API 35 AOSP ATD instrumentation run `51853728183`: success.
- An earlier process-session test fixture failed due to its deterministic token factory reusing a token within the same registry; the fixture was corrected and the final exact-head CI/instrumentation runs both passed.

Scope boundary: this is the isolated issuer/registry layer only. It is not yet owned by `TaskRuntime`, issued by the real AI review callback, or consumed by `AuthorizedTaskCoordinator` / broker / policy. Therefore it is not yet an end-to-end authorization fix. Do not change capability risk levels, AI eligibility, or dispatch behavior until the provenance is wired through the complete path and integrated tests pass. PR #1 remains Draft, open and unmerged.


## AI proposal approval integration slice 2 (2026-12-26)

The process-local ticket registry is now connected to the real proposal-review and task-authorization path.

- `TaskRuntime` owns the registry and scopes it to `JarvisApplication.processSessionId`; no ticket/proof is persisted.
- A ticket is issued only inside the explicit **Approve and continue** click callback. Proposal display alone does not issue approval.
- The typed approval context is threaded through `executeCapability`, including the first-use Usage Access prompt and the post-settings second-confirmation path. Cancelling, failing setup, replacing a proposal, or destroying the owning Activity revokes the pending ticket. Activity/process recovery still never replays the old command.
- `AuthorizedTaskCoordinator` creates a fresh durable task first, binds the ticket to that exact task ID, `step-1`, capability and canonical arguments, then consumes the resulting one-shot proof before authorization proceeds.
- The policy receives `userApproved=true` only when that exact proposal proof was successfully consumed (or through the existing separate explicit-confirmation path). Invalid, expired, replayed or mismatched proofs cancel the task before dispatch.
- Regression tests cover successful task binding, request-ID tampering, and replay against a second task. Existing direct-command and sensitive Root confirmation tests remain in the suite.

Validation for exact code head `9881508f6b3b4e4fd1dde7e0fe1a28f9e58de8e2`:
- Android CI run `51854907799`: success (Lint, JVM unit tests, Debug build, module checks and APK/module artifacts).
- API 35 AOSP ATD instrumentation run `51854907795`: success.
- PR #1 remains Draft, open and unmerged.

Security boundary still intentionally retained:
- The proposal proof is consumed by the task coordinator; it is **not** treated as Usage Access consent or as a broker challenge approval.
- If the broker requests a separate explicit challenge confirmation, the existing challenge path remains independently enforced. An AI proposal click cannot silently approve a future sensitive/destructive broker challenge.
- AI eligibility and capability risk classifications remain unchanged. This is a coordinator/UI integration slice, not permission to expand the AI allowlist or reclassify current capabilities. Full integrated UI lifecycle/recovery/takeover regression coverage and explicit broker-challenge provenance remain follow-up work; no claim of complete end-to-end sensitive-action authorization is made.


## Batch: Broker challenge provenance audit (2026-12-26)

**Scope:** static trace of `ExecutionAuthorizationBroker` -> `AuthorizedCapabilityGate` -> `AuthorizedTaskCoordinator` -> `MainActivity` / `DiagnosticTaskRunner`, plus existing lifecycle instrumentation.

**Findings:**
- Broker pending challenges are internally bound to task, step, capability, canonical argument digest, risk, Root requirement and expiry.
- The confirmation API still accepts a raw Boolean, and the coordinator's `approveSensitiveAction` Boolean both confirms the newly-created challenge and supplies `ExecutionPolicy.userApproved`.
- The only current production sensitive-action caller is system log capture. Its positive confirmation dialog is real, but it runs before task creation, Root preflight and challenge creation; no opaque one-shot proof binds that click to the later challenge/task.
- AI proposal proof is already separate and must not satisfy Broker challenge approval. Usage Access consent remains privacy/observation consent only.
- Broker Root preflight failure preserves a pending challenge for standalone retry; coordinator abandonment cancels the challenge. Both semantics must remain intact.
- Existing lifecycle instrumentation covers Activity recreation and no-replay behavior for pending app-launch/first-use flows, but not fresh-runtime reauthorization of restored task IDs or distinct identity on user takeover.

**Decision:** do not rename the Boolean or weaken confirmation. Introduce a separate process-local sensitive-action ticket/proof issued only from the positive confirmation UI callback, then bind it to process session, challenge ID, task ID, step ID, capability ID, canonical argument digest and expiry. Consume once before Broker confirmation and policy execution. Add mismatch/expiry/replay/revocation/process-restart/Root-retry/task-abandonment tests, plus restored-task and takeover lifecycle regressions. Keep AI proposal approval and Usage Access consent separate. Do not change risk levels or AI eligibility until the proof path and regression matrix pass.

**Code changes:** none in this audit slice. This is a documented security boundary, not a claim of completed sensitive-action authorization.


## Batch: Typed sensitive-action approval and restored-task identity (2026-12-26)

**Implementation:**
- Added a separate `SensitiveActionApprovalRegistry` with opaque UI ticket and Broker challenge proof types; exact capability/argument/task/step/challenge/process-session binding; expiry, replay protection, capacity bounds and revocation.
- The positive system-log capture confirmation callback issues the ticket. The ticket flows through `MainActivity` and `DiagnosticTaskRunner` into `AuthorizedTaskCoordinator`.
- Coordinator binds it to the exact Broker challenge. `ExecutionAuthorizationBroker.confirm` now requires a `BrokerChallengeApprovalProof`, and the Broker consumes it through an injected verifier against the stored request. The former Boolean approval argument is removed from coordinator/Broker APIs.
- Root preflight precedes proof consumption to preserve standalone retry. Coordinator cancellation/abandonment and exceptional paths clean challenge/proof state.
- AI proposal approval remains independent; Usage Access is not action approval; risk levels and AI allowlist unchanged.
- Task IDs now include a random UUID to prevent a timestamp + per-process counter collision after process restart. Added an instrumentation regression proving a recovered task ID cannot be reauthorized by a fresh runtime and takeover uses a distinct task ID.

**Validation:** run `51856714900` on older SHA `267c7c8...` compiled production Kotlin but failed one unit test due to a test-only clock mismatch in `AuthorizedCapabilityGateTest`; fixed fixture now injects the same test clock. Run `51856714924` on the same old SHA was still running at last observation. Current branch head `d46c021...` has not yet been validated by fresh workflows. No claims of completion/passing are made. PR #1 remains Draft/open/unmerged.
