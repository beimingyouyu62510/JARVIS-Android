# ADR-0009: Android Intent dispatch is not destination verification

- Status: Accepted
- Date: 2026-12-24
- Scope: Android Settings navigation and installed-app launch capabilities

## Context

JARVIS can request Android to open Settings or launch an installed application. A normal return from `Activity.startActivity()` proves only that the framework accepted the dispatch request. It does not prove that the requested Activity became visible, remained in the foreground, completed its intended work, or reached a meaningful destination state.

The current `AndroidCapabilityAdapter` reports `SettingsDispatched` or `AppLaunched`. `AndroidIntentCapabilityVerifier` correctly maps both outcomes to `TaskVerificationResult.NEEDS_ATTENTION`. This is intentional and must not be weakened to make the UI appear more successful.

## Decision

1. Treat `startActivity()` acceptance as dispatch evidence only.
2. Keep Settings and app-launch tasks in `NEEDS_ATTENTION` until a trusted observer supplies destination-specific read-back evidence.
3. Never map a successful API return, Activity pause/resume, elapsed delay, or the mere existence of a launch Intent to `VERIFIED`.
4. Preserve the distinction between:
   - dispatch failure (`FAILED`);
   - dispatch accepted but destination unobserved (`NEEDS_ATTENTION`);
   - destination state independently observed and matched (`VERIFIED`).
5. Do not add broad package visibility, Usage Access, Accessibility, or other sensitive permissions solely to make a status badge look green. Any observer must have a documented least-privilege model, user-visible consent where required, revocation behavior, and tests for stale/ambiguous observations.
6. Keep invocation-bound one-shot evidence and task/step/attempt identity checks. A future observer must bind its observation to the active invocation and the exact expected destination; stale observations must not complete a newer task.

## Consequences

- Current app launch and Settings navigation can be useful actions, but their task outcome remains explicitly unverified.
- UI wording must say that the launch request was accepted/requested, not that the destination task succeeded.
- End-to-end destination verification remains an open product gap until an observer and its permission model are implemented.
- This boundary avoids false-positive success and protects the task history from claiming a result that JARVIS cannot currently see.

## Acceptance criteria for a future verified Android destination

A future implementation may return `VERIFIED` only when all are true:

- A destination-specific observer exists and its permission is explicit, minimal, revocable, and documented.
- The observer identifies the expected package/component or semantic destination, not just that JARVIS lost foreground focus.
- The observation is fresh, obtained after the dispatch boundary, and bound to the current task/step/attempt.
- Missing, stale, contradictory, or ambiguous observations resolve to `NEEDS_ATTENTION` or `FAILED`, never success.
- JVM and Android instrumentation tests cover positive read-back, wrong destination, stale observation, permission denial/revocation, and observer timeout.
- Physical-device tests cover the supported Android/ROM range before release.


## Implementation naming clarification — 2026-12-24

The adapter outcome for an app launch is named `AppLaunchDispatched`, not `AppLaunched`. The name records exactly what the adapter can prove: it handed the launch Intent to the framework without a synchronous exception. It does not assert that the target Activity became visible or that the app reached a requested state. Settings continues to use `SettingsDispatched` for the same reason.

This is a semantic correction only; verification remains `NEEDS_ATTENTION` for both accepted dispatch outcomes. No new permission or observer is introduced by this change.


## Observer feasibility review — 2026-12-24

The implementation review confirms that the current manifest already declares only the launcher intent signature needed by `queryIntentActivities(ACTION_MAIN + CATEGORY_LAUNCHER)`; no broad package visibility permission is required for this lookup.

The default architecture deliberately does **not** install an ambient foreground observer:

- Activity lifecycle events describe JARVIS's own Activity transitions. Losing foreground does not identify which app became foreground; returning to JARVIS does not prove what happened inside the target.
- A future Usage Access observer would require separate user-granted special access and can at most contribute package-usage evidence. It cannot prove a semantic outcome such as a ride being booked, a message being sent, or a purchase being completed.
- Accessibility would expose substantially broader screen content and interaction power and is not justified merely to verify a launcher dispatch.
- User acknowledgement may be recorded as a user-reported outcome, but must remain distinct from trusted verification and must never trigger automatic retry or mutate the authoritative execution result.

Therefore the default remains permission-free and conservative: successful dispatch -> `NEEDS_ATTENTION`; a missing/failed dispatch -> `FAILED`. Any future observer must be separately scoped, opt-in, revocable, fresh, bound to the exact task/step/attempt and expected destination, and tested against wrong/stale/ambiguous observations. No permission or observer is added by this decision.
