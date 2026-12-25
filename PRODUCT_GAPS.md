# JARVIS-Android — Current Product Gaps

> Live gap register. Exact implementation and validation evidence is maintained in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md) and [HANDOFF.md](HANDOFF.md). This file intentionally separates validated emulator behavior from real-device and product-level completion.

## P0 — First real user workflow: app launch

- [~] **Deterministic app target resolution and safe rejection:** exact launcher-label resolution, package deduplication, ambiguous/missing-launch-intent rejection, and package-identity revalidation are covered by JVM and API 35 tests. This does not prove behavior on the target phone.
- [~] **First-use Usage Access explanation and user choice:** real chat/UI tests cover prompt entry, cancel/no consent, and “Continue, but don't verify”. The latter dispatches exactly once after the explicit choice and clearly reports that foreground entry was not independently confirmed. Exact candidate `ccde9fd5c4c25c73220f53ba5dab836021e2479d`; CI `51826122742` and API 35 AOSP ATD Instrumentation `51826122696` passed (38 tests, 0 failures/errors/skips).
- [~] **Post-settings handoff:** API 35 instrumentation covers second confirmation, cancel/no dispatch, continue/exactly-once dispatch, and Activity recreation without replay. Usage Access settings return is not itself treated as authorization to launch.
- [~] **Positive foreground observation (emulator):** granted Usage Access plus a real UsageEvents foreground event is now verified by AppForegroundObserver on API 35 AOSP ATD (39 instrumentation tests, 0 failures/errors/skips; run 51828579000; exact candidate 60c6309211c4fd0955b1f7c19d22a38e6ae44693). This uses the system HOME package as the target, not the integrated user-selected app launch. OnePlus 9 Pro / crDroid Android 17 integrated target-package verification remains pending. Do not infer verification from successful intent dispatch.
- [ ] **OnePlus 9 Pro / crDroid Android 17 integrated run:** exercise actual settings, permission, launch and foreground-observation behavior on the target device. API 35 AOSP ATD results are not a substitute.
- [ ] **End-to-end target-app task completion:** opening an app is not completing a task inside it. Any future in-app action needs its own explicit authorization, evidence and truthful completion boundary; do not expand into Accessibility automation prematurely.

## P1 — Authorization policy consistency

- [ ] **Approval provenance + risk taxonomy:** `android.settings.open` and `app.launch` dispatch external Android intents but are registered `READ_ONLY`; both broker and ExecutionPolicy therefore allow them without the sensitive/reversible confirmation path. Do not merely change their risk enum: `createAndAuthorize` hardcodes `approveSensitiveAction=false`, and AI proposal approval is not propagated into that coordinator API, so a risk change would reject/cancel these tasks. First model distinct approval provenance (direct user-issued command vs acknowledged AI proposal; separate from Usage Access privacy consent/user takeover), wire it through coordinator → broker/policy, and add end-to-end dispatch tests. Audit evidence and exact call chain are in DEVELOPMENT_STATE.md. No production authorization behavior changed. Further dependency found: `AiPlanValidator` currently rejects every capability whose risk is not `READ_ONLY` (`NON_READ_ONLY_CAPABILITY`), so reclassifying navigation would also disable AI proposals before the review UI is reached. The provenance/risk change must update this validation contract and its tests in the same coherent change; it must not broaden AI proposals to arbitrary sensitive capabilities.

## P1 — Transcript and process lifecycle consistency

- [x] Process-session-aware transcript recovery and idempotent proposal summaries have regression coverage and were previously validated by exact-SHA CI. Executable proposals/commands are not persisted or replayed.
- [x] Interrupted in-flight request recovery preserves older completed proposal summaries; pending-review cleanup is limited to the latest matching pending summary.
- [x] Activity recreation, pending consent/settings interruption, task lifecycle recovery and no-replay behavior have JVM/API 35 regression coverage. Abrupt physical process-kill timing on the target phone remains a separate device-validation item.

## P2 — UI acceptance and maintainability

- [ ] Review typography (115% first-install default; 90–140% range), Chinese/English clipping, row collisions, composer overlap, navigation truncation and keyboard behavior on OnePlus 9 Pro.
- [ ] Review visual hierarchy, contrast, scrolling, insets and adaptive launcher icon on the target device. Emulator pass is not device acceptance.
- [ ] MainActivity maintainability debt remains; defer broad extraction until the first app-launch workflow is stable, then split only along demonstrated responsibilities with focused tests.

## P3 — Deferred product/release work

- [ ] Decide repository LICENSE with the user; do not choose a license on the user's behalf.
- [ ] Plan a second real daily workflow only after app launch and its foreground-evidence boundary are stable.
- [ ] General semantic completion verification remains unsolved: app foreground entry proves only that the app entered foreground, not that an in-app task completed.
- [ ] Review GitHub Actions Node.js/action deprecation warnings in a deliberate maintenance batch; they are warnings, not current build failures.
- [ ] Consider separating manual validation from prerelease publication and preventing overlapping manual runs from cancelling each other when CI is next intentionally changed.

## Explicit non-goals

- No broad MainActivity rewrite, framework migration, dashboard, generic agent abstraction, Root expansion, Accessibility automation, background sensing expansion, permission broadening, or persistent executable-command replay.
- No real-device validation is implied by emulator CI. No successful target-app internal task completion is claimed.
- PR #1 remains Draft, open and unmerged; green checks do not authorize merge.

### Proposed approval-provenance contract (design only; awaiting product rule confirmation)

- Carry a typed, task-scoped approval origin with the command from its trusted creation boundary. Candidate origins: `DIRECT_USER_INTENT`, `AI_PROPOSAL_REVIEW`, and a distinct `EXPLICIT_SENSITIVE_ACTION_CONFIRMATION`. Do not derive any origin from model output, confidence, Usage Access consent, or a persisted/recovered task snapshot.
- Bind any approval grant to the task identity, capability ID, canonical validated arguments, and a short expiry; make it one-shot and consume it at authorization/dispatch. A grant for one app/package or settings route must not authorize a different target or later task.
- AI approval is minted only by the positive UI review callback after the exact validated proposal is displayed. It must not be inferred from calling a public command factory with a boolean. AI proposal eligibility remains an independent explicit allowlist (currently only `android.settings.open` and `app.launch`), not a blanket “all non-Root capabilities” or a risk-enum shortcut.
- Usage Access is privacy/observation consent only. It cannot satisfy action approval. Returning from Settings remains a separate post-settings confirmation; cancellation or process recreation cannot mint or replay approval. User takeover ends the prior task scope; a replacement action needs fresh provenance.
- Broker and ExecutionPolicy must independently enforce the same typed contract. Tests should cover direct user navigation, AI proposal before/after review, tampered capability/arguments, expired/reused grant, Usage Access consent without action approval, user takeover, sensitive-action challenge, and process-death/no-replay.
- Recommended usability rule: a clear direct user instruction may authorize low-impact navigation without a redundant second prompt; AI-suggested navigation still requires explicit review. This rule is not implemented and remains pending user confirmation. No production authorization behavior changed.

**Additional cleanup requirement from coordinator tests:** when the broker returns `RequiresConfirmation` but the coordinator has no valid approval to complete that challenge, the coordinator rejects/cancels the task but currently leaves the broker's pending challenge alive until its 60-second TTL. The broker exposes no challenge-revocation method. This is not currently reachable through the registered Android-intent routes while they remain `READ_ONLY`, and the Root log-capture path uses a separate diagnostic runner; treat it as a latent capacity/cleanup issue, not an active user-facing bypass. Any future provenance/risk refactor must revoke abandoned challenges on rejection/cancellation and test repeated denied attempts without exhausting the 128-entry pending-challenge limit.

The coordinator/Broker cleanup gap is now addressed in code, pending exact-SHA CI validation:
- Broker exposes synchronized one-shot challenge cancellation; Gate forwards it.
- Coordinator revokes a challenge whenever it abandons the authorization attempt: no approval was supplied, or confirmation cannot proceed because Root evidence is unavailable/stale, or another non-granted confirmation result is returned.
- Broker still retains a challenge after a Root preflight failure when called directly, preserving its documented retry behavior. The coordinator explicitly cancels only because it terminates that task and does not offer a retry path.
- Regression coverage: 130 consecutive coordinator denials must not exhaust the 128 pending-challenge capacity; failed Root confirmation must also release its challenge; broker cancellation must make later confirmation fail and permit a fresh full set of challenges.
- Candidate: `28953c1cf7dc66ebdc9f6ecd2e6971ef033ed9d3`. No CI result has yet been observed for this exact SHA. Do not mark this closed until Android CI and instrumentation/change-detection status are checked.
- This cleanup does not change capability risk classifications, approval provenance, UI confirmation rules, or production authorization policy. PR #1 remains Draft/open/unmerged.


### Exact-SHA validation closure — 2026-12-26

The authorization-challenge cleanup candidate was validated after the missing JUnit `assertTrue` import was corrected in commit `691544e9e0478f10d1bf9a406e3e87274c13b9c3` (this supersedes the earlier pending-validation statements for candidate `28953c1cf7dc66ebdc9f6ecd2e6971ef033ed9d3`):

- Android CI run `51840826030`: completed successfully; both `changes` and `validate` jobs succeeded. The validation job includes shell/module checks, Android Lint, unit tests, and debug build.
- Android Instrumentation run `51840826034`: completed successfully; emulator instrumentation job succeeded on API 35 AOSP ATD.
- Downloaded instrumentation artifact `17870386813`: JUnit XML reports 39 tests, 0 failures, 0 errors, 0 skipped. The first-use continuation-without-verification regression is present in the report.
- Reviewed all 39 per-test Logcat files in the artifact: no `WindowLeaked` matches.
- These are CI/emulator results only; OnePlus 9 Pro / crDroid Android 17 real-device validation remains pending. They do not establish completion of an in-app task after app launch.
- PR #1 remains Draft, open, and unmerged. No risk taxonomy, approval provenance, UI confirmation, permission, or dispatch policy was changed by this validation-only correction.
