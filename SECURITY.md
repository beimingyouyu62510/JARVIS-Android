# Security and Privacy Model

## Current implementation

JARVIS uses a code-owned capability registry, argument validation, one-shot task-bound authorization, durable task lifecycle snapshots, and route-specific verification. AI proposals are untrusted input: they cannot define privileges, execution routes, risk levels, task identity, or arbitrary commands.

The current AI planning slice can propose only opening Android Settings or launching an exact-name installed app. Remote planning is explicitly enabled by saving an OpenAI API key. Only chat task text and fixed planner instructions are sent to the provider; local logs, Root output, task history and device telemetry are not uploaded. API usage may incur separate charges.

Task snapshots are connected to the live task lifecycle and process startup. They deliberately exclude arguments, conversations, Root output, authorization grants and pending challenges. Recovery never replays a Root command or Android Intent. Uncertain dispatched work is retained for read-only review; user feedback is stored separately and never changes the authoritative execution outcome.

## Optional app foreground verification

- Disabled by default. The user must opt in inside JARVIS and separately grant Android Usage Access in system settings.
- Supported only on Android 15 (API 35) and later. Android 15's `UsageEventsQuery` supports system-side filtering by the exact target package and `ACTIVITY_RESUMED` event type. Older Android versions are deliberately not queried, because their Usage Events API cannot apply the same package filter.
- The observer runs only after an explicit `app.launch` dispatch, queries a bounded interval, checks both the in-app opt-in and special access before every query, and binds the result to the exact package and dispatch timestamp.
- Only the narrow statement “target app foreground observed” may be verified. It does not prove the intended screen loaded or that an in-app action (purchase, booking, message, ride, etc.) completed.
- Missing events, timeout, locked/unavailable event data, permission denial/revocation, or an unsupported Android version leave the task unresolved. App launching itself remains available.
- Usage events are not persisted, logged, uploaded, aggregated into analytics, or reused as memory. The observer retains only the matching event timestamp in memory long enough to close the current task.
- The user can disable the feature in JARVIS or revoke Usage Access in Android settings at any time.

## Foreground verification lifecycle and verifier binding

- When optional app-launch foreground observation is active, the durable task state advances to `VERIFYING` before the first UsageEvents query. The bounded observation and lifecycle closure run off the UI thread.
- If the durable transition cannot be recorded, the observer is not started; the standard closure path reports the persistence problem conservatively.
- Android verification requires the evidence invocation route to match the registered capability route and the result type to match the exact capability ID. An app-launch foreground event cannot verify an Android Settings task; malformed package/label/timestamp evidence is rejected.
- The only positive app-launch claim remains “the exact target app entered the foreground,” never semantic in-app completion.

## Proposed Accessibility boundary — not implemented

ADR-0020 is a proposed design, not an enabled feature or permission request. A process-owned, in-memory session gate has been added as preparatory code, but it is not connected to an AccessibilityService or any production workflow; it does not inspect app content and adds no manifest service or permission. Any future Accessibility integration must satisfy all of the following before it can be enabled:

- The service is disabled by default and is never enabled or granted by JARVIS without the user's explicit action in Android Settings.
- A trusted, code-owned workflow must create a short-lived session bound to one task ID, step ID, attempt ID, exact target package, installed app version, allowed operation set and deadline. AI output cannot create or widen this session.
- Outside an active session, the service performs no app-content inspection, action, event logging or background monitoring. Events from packages other than the session target are ignored.
- The first implementation is limited to app-specific, registered semantic selectors and one bounded, reversible action. No coordinate taps, arbitrary gestures, arbitrary text entry, clipboard access, password/OTP/payment fields, or model-authored selector paths.
- A package/version mismatch, unexpected screen, ambiguous selector, timeout, cancellation or permission revocation stops the workflow and hands control to the user. A new user instruction receives a fresh task ID.
- Accessibility text and screen content are untrusted data, not instructions or authorization. Raw node trees, screenshots and sensitive field values are not persisted, logged or uploaded.
- A click or Accessibility action is dispatch evidence only. Success requires a separate, invocation-bound verifier for the intended postcondition; otherwise the task remains unresolved.
- No implementation may use Accessibility to bypass app security, consent screens, authentication, payment confirmation or anti-abuse controls.

The initial vertical slice must not be chosen until a concrete supported app/workflow has a stable, observable, reversible postcondition. The service/session foundation can be tested with fakes before any user-facing workflow is enabled.

## Required controls for the future agent

- **Untrusted plans:** model output, OCR, webpages, notifications and app content are data, never authority.
- **Typed capability allowlist:** each action declares schema, risk, required permission, timeout, data access and verification.
- **Least privilege:** use supported app integrations and Android APIs first; Accessibility only for appropriate, explicitly disclosed UI actions; narrowly scoped Root only when needed.
- **Uncertainty handoff:** pause and ask the user rather than guessing when confidence is insufficient.
- **Explicit approval:** state-changing and sensitive actions require human-readable confirmation; destructive actions stay disabled by default.
- **Task continuity:** user takeover must create a fresh task identity and revalidate current context; never silently resume an old uncertain action.
- **No credential learning:** passwords, OTPs, payment credentials, session tokens and sensitive form contents must never become reusable experience.
- **Experience provenance:** learned steps record app identity/version, validation evidence and confidence; memory never grants permissions.
- **Verification:** confirm the resulting state rather than trusting a click, Intent dispatch, or process exit code.
- **Cancellation and idempotency:** prevent duplicate actions and stop supported work safely.
- **Recovery:** stale work is never replayed. Persist only minimal task metadata and require fresh validation and authorization after recovery. A storage failure must block any side effect whose pre-dispatch state has not been durably committed.
- **Local-first data:** raw traces are bounded; persistent experience is distilled, inspectable, editable, exportable and deletable.
- **Cloud boundary:** send only the minimum user-authorized task context; never Root credentials or unrestricted device telemetry.

## Threats to test

Prompt injection through app content, webpages, notifications, files and OCR; malformed plans; stale app selectors; revoked permissions; duplicate purchases; partial execution; user handoff races; app updates; process death; reboot; low-memory termination; Root/module conflicts; accidental secret retention; and cloud data leakage.

## Release rule

A green CI build proves automated checks passed, not safe autonomous behavior or target-device compatibility. No autonomous state-changing feature should ship before permission checks, explicit consent, bounded execution, cancellation, idempotency, verification, recovery and privacy tests exist.


## Reporting a vulnerability

Please do not disclose suspected vulnerabilities in public issues, pull requests, or discussions.

- Prefer GitHub's private vulnerability reporting flow for this repository: open the repository's **Security** tab and choose **Report a vulnerability** under Security Advisories, if that option is available.
- If private reporting is unavailable, contact the repository maintainer privately through their GitHub profile. Do not include live credentials, personal data, or unredacted device logs in the initial report.
- Include the affected commit or release, the affected component (Android app, KernelSU module, or GitHub Actions workflow), a concise impact description, and safe reproduction steps. Redact tokens, passwords, signing material, device identifiers, and user data.
- Please allow time for acknowledgement and coordinated remediation before public disclosure. No response-time guarantee is currently offered.
