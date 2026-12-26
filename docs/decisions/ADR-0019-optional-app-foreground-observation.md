# ADR-0019: Optional foreground observation for app-launch verification

- Status: Accepted
- Date: 2026-12-24
- Scope: The existing app.launch capability only; not general cross-app automation

## Decision

JARVIS may optionally verify the narrow postcondition that the exact application requested by a user launch task entered the foreground after that task's dispatch. The feature is disabled by default and requires both an explicit in-app opt-in and Android Usage Access special access. To avoid broad usage-event queries, this implementation is supported only on Android 15 (API 35) and later.

## Evidence semantics

1. The only positive claim is “target app foreground observed”. This is not proof that a screen loaded correctly, a user action occurred, or an in-app goal completed.
2. Use UsageEvents.Event.ACTIVITY_RESUMED and Android 15's UsageEventsQuery.Builder with both setPackageNames(exactTargetPackage) and setEventTypes(ACTIVITY_RESUMED). The system query itself filters to the exact target package and foreground event type.
3. Bind the observed package and event timestamp to the exact current launch attempt. The event timestamp must be greater than or equal to the dispatch-start timestamp, and the package must exactly match the package resolved by the trusted launcher adapter.
4. API 26–34 do not use this observer. Their Usage Events query cannot apply the same package filter; JARVIS deliberately does not query a global event stream on those versions. App launching remains available and dispatch-only.
5. A dispatch without matching foreground evidence remains NEEDS_ATTENTION. Missing/null events, timeout, unavailable service, denied/revoked access, stale event, wrong package, or ambiguous evidence must never be interpreted as success.
6. Settings navigation and all semantic in-app actions remain dispatch-only. This observer does not grant or imply verification of purchases, messages, bookings, rides, or other in-app outcomes.

## Privacy and permission model

1. Usage Access is never requested at startup. On the first supported app-launch workflow, JARVIS presents an in-app explanation before any Usage Access query or system-settings handoff. The explanation states why verification is useful, what is queried, what is not retained or uploaded, and that app launch remains available without this permission.
2. The user makes an explicit first-use choice: enable verification and visit Android settings, continue with this launch without verification, or cancel this launch. Enable/continue choices are remembered so JARVIS does not repeatedly interrupt the user; cancel closes the prompt and cancels only the current launch attempt without recording a consent decision. Verification can later be enabled or disabled in JARVIS settings. The OS special access remains independently revocable.
3. If the user chooses to enable verification, JARVIS opens Android Usage Access settings. After returning, it checks the actual permission state. If granted, JARVIS asks whether to continue the already-approved app launch. If not granted, the user may continue without verification or cancel. A pending command is held only in the live Activity instance; it is never persisted or replayed after process death.
4. Immediately before every event query, the observer re-checks both the in-app opt-in and Android Usage Access. Disabling consent in JARVIS or revoking special access stops subsequent queries and degrades to NEEDS_ATTENTION; launching apps remains available.
5. Query only the short bounded interval associated with the current explicit launch request. API 35+ filters at the system query layer to the exact package and ACTIVITY_RESUMED event. No event history is persisted, logged, uploaded, aggregated, or reused.
6. No background polling beyond the bounded one-shot observation, no always-on observer, no Accessibility service, no QUERY_ALL_PACKAGES, and no Root access is used.

## Implementation and validation requirements

- The observer uses a bounded timeout and returns an explicit unavailable reason; it never blocks the UI thread.
- The execution task enters VERIFYING before the bounded observation and records the final result only after observation finishes.
- JVM tests cover exact package, foreground event, stale timestamp, dispatch-boundary equality, invalid input and verifier semantics.
- API 35 instrumentation covers access-denied and unavailable-event behavior without requiring a user's personal Usage Access grant.
- Physical OnePlus 9 Pro / crDroid Android 17 testing validates OEM event delivery before release claims.
- User-facing copy explicitly says foreground observation does not mean an in-app task completed.

## Consequences

- The manifest declares the protected PACKAGE_USAGE_STATS permission. It is not a runtime dialog; the user grants special access through Android Settings.
- Android 15+ can use system-side package/event filtering. Android 8–14 do not use UsageStats events for this feature.
- Without both opt-in and access, app launch remains available but is dispatch-only and remains NEEDS_ATTENTION. The user-facing result must explicitly say foreground entry was not independently confirmed; it must never imply success.
- User may disable the feature in JARVIS or revoke Usage Access in Android Settings at any time.
- No usage event data is retained after the in-memory verification attempt.

## Validation checkpoint — 2026-12-24

- Exact implementation SHA: `71abfb5d9c87d9a62d93a421d441e876f10ef346`.
- Android CI Run #321 (`51615691135`) passed: lint, JVM tests, instrumentation source compilation, Debug APK build, and APK/KernelSU artifacts.
- API 35 AOSP ATD instrumentation for this exact SHA remains pending manual workflow execution. OnePlus 9 Pro / crDroid Android 17 validation remains pending.


## Latest lifecycle implementation checkpoint — 2026-12-25

- The app-launch foreground path now records the durable `VERIFYING` transition before beginning bounded UsageEvents observation.
- Observation and task-lifecycle closure run on a daemon worker thread, not the Activity UI thread.
- If the durable `VERIFYING` write fails, JARVIS does not start the observer; it attempts the normal bounded closure path and reports the storage issue conservatively.
- Android verification rejects mismatched capability IDs/result types and invocation routes. Foreground evidence can verify only `app.launch`, not `android.settings.open`.
- Exact-SHA Android CI #336 (run `51631074949`) passed for code SHA `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486`. Full API 35 instrumentation for this exact code SHA and OnePlus physical-device validation remain pending.


## First-use consent implementation checkpoint — 2026-12-25

- The first-use explanation and choice flow is implemented on the isolated branch `work/ai-transcript-process-recovery`, latest candidate `869754a2b418c14a7162620a433c2c531d94aa4b`.
- The flow is not merged or validated. No build, test or CI run has been triggered for this candidate.
- The prompt is shown only after app-launch preflight resolves a launch target and before authorization/dispatch. Choosing “continue without verification” allows the separately approved app launch and reports it as unverified. Choosing enable opens Android settings; returning with permission granted asks for confirmation to continue. A command is not persisted across process death.
- Exact-SHA tests, Android 15 instrumentation, and OnePlus 9 Pro / crDroid Android 17 device validation remain pending.


## Consent lifecycle hardening checkpoint — 2026-12-25

- Candidate code SHA: `869754a2b418c14a7162620a433c2c531d94aa4b` on `work/ai-transcript-process-recovery`; not merged.
- Added a separate persisted marker indicating that an app-launch command was waiting while the user visited system settings. The command itself remains Activity-memory-only and is never persisted.
- If the Activity/process is recreated while system settings are open, JARVIS updates the permission state but explicitly reports that the previous launch request was not resumed. It never replays that command. Settings-only permission visits do not show a false interrupted-launch message.
- If Android settings cannot be opened, pending markers are cleared and the first-use prompt choice is not consumed, allowing a later retry.
- Added three pure JVM policy tests for first-use prompt eligibility, permission prerequisites, and interrupted-command reporting. Together with the eight transcript tests, eleven focused tests are pending execution.
- Static review only. No build, test, CI, merge, Android 15 instrumentation, or OnePlus device run has been performed for this candidate.


## Deterministic launch-pipeline test checkpoint — 2026-12-25

- Candidate SHA: `f8fb2b1e9309ddb7fead476e609df4717f19b30b` on `work/ai-transcript-process-recovery`; not merged or validated.
- Added three JVM integration tests connecting local planning/dispatch, canonical capability routing, one-shot authorization, task lifecycle closure, typed Android launch results, and foreground verification.
- Covered outcomes: matching foreground evidence → SUCCEEDED/VERIFIED; dispatch accepted without foreground evidence → NEEDS_ATTENTION; ambiguous app target → FAILED.
- These tests inject typed adapter results. They do not execute Android Intent dispatch, query UsageEvents, exercise the chat/AI proposal UI, or replace API 35 instrumentation and OnePlus 9 Pro device testing.
- The candidate now has 14 focused JVM tests pending execution. No build, test, CI, or device run has been performed for this SHA.


## Post-settings handoff lifecycle checkpoint — 2026-12-25

- Candidate SHA `b9e1ce0dce79c94b0d40141b8fa071de84246510` keeps the app-launch pending marker until the user explicitly continues, cancels, or dismisses the post-settings confirmation.
- Confirmation is shown only while the launch marker is set, the original command remains in Activity memory, and a confirmation is not already visible. Activity recreation with a lost command produces an interruption notice; the old command is never persisted or replayed.
- Settings-only permission visits do not produce a false interrupted-launch notice.
- Added one pure policy test and two Activity instrumentation tests for confirmation eligibility, interrupted launch after recreation, and settings-only return. These tests have not been executed; exact-SHA build/CI and device validation remain pending.


## Nullable command callback correction — 2026-12-25

- Candidate SHA advanced to `b9e1ce0dce79c94b0d40141b8fa071de84246510`.
- The post-settings confirmation callbacks now capture a checked non-null command before invoking the capability executor. This corrects a Kotlin nullability mismatch found by source inspection.
- No build or test has run for this correction; it does not change the consent, permission, execution, or replay safety contract.


## Latest exact-SHA validation — 2026-12-25

- Android CI #350 (`51668395541`) passed on `b9e1ce0dce79c94b0d40141b8fa071de84246510`; this covered lint, JVM tests, Debug build, AndroidTest compilation and generated artifacts.
- API 35 instrumentation #35 (`51668594041`) ran 29 tests: 27 passed, 2 failed in `AndroidCapabilityAdapterInstrumentedTest`. Both were caused by the tests hard-coding `JARVIS Android` instead of reading the actual installed app label `JARVIS`; no product resolver behavior was changed.
- The test fixture was corrected in candidate `50856fa3115ce3c3236ed451ad29bf716444575e` to use `activity.applicationInfo.loadLabel(activity.packageManager)`. This correction has not yet been rerun. OnePlus 9 Pro / crDroid Android 17 validation remains required.


## Current validation correction — 2026-12-26

The preceding “Latest exact-SHA validation” entry is a historical checkpoint, not the current status. Its two API 35 instrumentation failures and pending fixture correction refer to the earlier candidate `b9e1ce0...` / `50856fa...`.

The later source baseline `7564244c6e3369510d211aa45e550d16e6e61434` has:
- Android CI run `51922255971` — success.
- API 35 AOSP ATD instrumentation run `51922255968` — success.

These exact-SHA results supersede the old “latest validation” status for the current source baseline. They do not prove OnePlus 9 Pro / crDroid Android 17 OEM UsageEvents behavior, nor do they prove semantic completion inside a launched application. The observer's only positive claim remains that the exact target app foreground was observed.
