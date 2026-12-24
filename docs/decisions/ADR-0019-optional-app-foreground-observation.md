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

1. Usage Access is never requested at startup. Settings explains the special access and its limited purpose before opening Android's Usage Access settings.
2. The feature is active only after the user enables it in JARVIS and grants Android Usage Access. Either can be revoked independently.
3. Immediately before every event query, the observer re-checks both the in-app opt-in and Android Usage Access. Disabling consent in JARVIS or revoking special access stops subsequent queries and degrades to NEEDS_ATTENTION; launching apps remains available.
4. Query only the short bounded interval associated with the current explicit launch request. API 35+ filters at the system query layer to the exact package and ACTIVITY_RESUMED event. No event history is persisted, logged, uploaded, aggregated, or reused.
5. No background polling beyond the bounded one-shot observation, no always-on observer, no Accessibility service, no QUERY_ALL_PACKAGES, and no Root access is used.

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
- Without both opt-in and access, app launch behaves as before and remains NEEDS_ATTENTION.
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
