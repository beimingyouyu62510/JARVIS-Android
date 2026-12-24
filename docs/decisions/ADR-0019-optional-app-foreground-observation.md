# ADR-0019: Optional foreground observation for app-launch verification

- Status: Accepted
- Date: 2026-12-24
- Scope: The existing app.launch capability only; not general cross-app automation

## Decision

JARVIS may optionally verify the narrow postcondition that the exact application requested by a user launch task entered the foreground after that task's dispatch. This feature is disabled by default and requires both an explicit in-app opt-in and Android Usage Access special access.

## Evidence semantics

1. The only positive claim is “target app foreground observed”. This is not proof that a screen loaded correctly, a user action occurred, or an in-app goal completed.
2. On Android 10/API 29 and later, use UsageEvents.Event.ACTIVITY_RESUMED. On supported API 26–28 devices, use the legacy MOVE_TO_FOREGROUND event.
3. Bind the package and event timestamp to the exact current launch attempt. The event timestamp must be greater than or equal to the dispatch-start timestamp, and the package must exactly match the package resolved by the trusted launcher adapter.
4. A dispatch without matching foreground evidence remains NEEDS_ATTENTION. Missing/null events, timeout, unavailable service, denied/revoked access, stale event, wrong package, or ambiguous evidence must never be interpreted as success.
5. Settings navigation and all semantic in-app actions remain dispatch-only. This observer does not grant or imply verification of purchases, messages, bookings, rides, or other in-app outcomes.

## Privacy and permission model

1. Usage Access is never requested at startup. Settings explains the special access and its limited purpose before opening Android's Usage Access settings.
2. The feature is active only after the user enables it in JARVIS and grants Android Usage Access. Either can be revoked independently.
3. The app checks Usage Access immediately before every event query. Revocation degrades to NEEDS_ATTENTION; launching apps remains available.
4. Query only the short bounded interval associated with the current explicit launch request. Inspect only matching foreground events for the exact expected package; do not aggregate, enumerate, persist, log, or upload app-usage history.
5. No background polling beyond the bounded one-shot observation, no always-on observer, no Accessibility service, no QUERY_ALL_PACKAGES, and no Root access is used.

## Implementation and validation requirements

- The observer uses a bounded timeout and returns an explicit unavailable reason; it never blocks the UI thread.
- The execution task remains in VERIFYING until the one-shot observation finishes and the result is durably recorded.
- JVM tests cover exact package, foreground event, stale timestamp, dispatch-boundary equality, invalid input and verifier semantics.
- API 35 instrumentation covers Android event extraction and access-denied/revoked behavior without requiring a user's personal Usage Access grant.
- Physical OnePlus 9 Pro / crDroid Android 17 testing validates OEM event delivery before release claims.
- User-facing copy explicitly says foreground observation does not mean an in-app task completed.

## Consequences

- The feature adds the protected PACKAGE_USAGE_STATS declaration but does not request a runtime dialog; the user grants special access through Android Settings.
- Without both opt-in and access, app launch behaves exactly as before and remains NEEDS_ATTENTION.
- User may disable the feature in JARVIS or revoke Usage Access in Android Settings at any time.
- No usage event data is retained after the in-memory verification attempt.
