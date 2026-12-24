# ADR-0019: Optional foreground observation for app-launch verification

- Status: Proposed — requires explicit product/privacy approval before implementation
- Date: 2026-12-24
- Scope: The existing app.launch capability only; not general cross-app automation

## Context

JARVIS currently records a successful Android launch-Intent dispatch as NEEDS_ATTENTION. This is correct: startActivity() acceptance alone does not prove that the target application became foreground. The existing recovery-review flow already lets the user report completed/not completed separately from the immutable execution outcome, but a user report is not trusted verification.

Android exposes UsageStatsManager.queryEvents() for foreground/background activity events. Access requires the special PACKAGE_USAGE_STATS app-op and a user-granted Special app access setting. On API 29+, ACTIVITY_RESUMED identifies an Activity moving to foreground; older supported releases use the legacy MOVE_TO_FOREGROUND event. This evidence can establish that a target app Activity resumed after a launch request, but cannot prove that the app's semantic work completed.

## Proposed decision

Offer an optional, disabled-by-default foreground observer solely to verify the narrow app.launch postcondition (“the requested application became foreground at least once after this dispatch”). Do not use it for Settings navigation, purchases, ride-hailing, messages, or other in-app task completion.

## Proposed privacy and safety constraints

1. Do not request Usage Access at startup. Explain the exact benefit and data scope only when the user chooses to enable foreground verification in Settings.
2. Keep launch capability usable without this access. Denial, revocation, null/unavailable event data, timeout, stale events or ambiguity must leave the task unresolved; never fail open.
3. Check the special access state immediately before every observation. The user can revoke it in Android Settings at any time.
4. Query only the narrow interval beginning immediately before the current dispatch and inspect only whether the exact expected package has a qualifying foreground event. Do not build usage analytics, enumerate installed-app histories, upload events, or persist unrelated package names.
5. Bind the observed package and event timestamp to the current task/step/attempt and expected package. Reject observations older than the dispatch boundary or belonging to a different target.
6. The only positive claim is “target app foreground observed”. Do not imply that a screen loaded successfully, a user action occurred, or an in-app goal completed.
7. No background polling or always-on observer. Use a bounded, low-cost observation path; any unavailable/late event resolves to NEEDS_ATTENTION.
8. No Accessibility service, QUERY_ALL_PACKAGES, Root, or extra runtime permission is introduced by this proposal.

## Alternatives considered

- Keep dispatch-only and user self-report: lowest permission footprint, but no automatic confirmation that the app actually opened.
- Usage Access: potentially supports the narrow package-foreground postcondition, but exposes sensitive app-usage event access and therefore must remain explicit opt-in.
- Accessibility: broader screen content and interaction power; disproportionate for merely confirming that an app opened.
- Activity lifecycle callbacks: describe JARVIS's own Activity, not the destination app; insufficient evidence.

## Acceptance criteria if approved

- User-facing rationale clearly states that Android grants access to app-usage events and that JARVIS uses only the target app's foreground event around an explicit launch request; no event history is uploaded or retained.
- Permission state is checked on every use and after returning from Settings; revocation safely degrades to unresolved.
- JVM tests cover exact-package match, wrong package, stale timestamp, dispatch-boundary equality, unsupported/unavailable events and malformed evidence.
- API 35 instrumentation covers the Android UsageStats event adapter and permission-denied behavior without depending on a user's real Usage Access grant.
- Physical OnePlus 9 Pro / crDroid Android 17 testing validates the OEM event stream before the capability can claim verified launch.
- Documentation and UI distinguish “app foreground observed” from semantic task completion.

## Current status

No manifest permission, Settings UI, observer, verifier change or production code is added by this proposal. Implementation is blocked pending the user's explicit decision because Usage Access is a sensitive special permission.

## References

- Android UsageStatsManager.queryEvents(): https://developer.android.com/reference/android/app/usage/UsageStatsManager
- Android UsageEvents.Event.ACTIVITY_RESUMED: https://developer.android.com/reference/android/app/usage/UsageEvents.Event
- Android special-permission UX requirements: https://developer.android.com/training/permissions/requesting-special
