# Security and Privacy Model

## Current implementation

The app is an early diagnostic prototype with a platform-independent task policy foundation and an app-side one-shot authorization gate integrated into Android Intent and Root diagnostic dispatch. It does not yet perform autonomous multi-step App actions, expose a general shell, run Accessibility automation, or store persistent learned skills. The gate is not a replacement for Android permissions or KernelSU enforcement, and accepted Intents are not treated as verified task completion.

## Required controls for the future agent

- **Untrusted plans:** model output, OCR, webpages, notifications and app content are data, never authority.
- **Typed capability allowlist:** each action declares schema, risk, required permission, timeout, data access and verification.
- **Least privilege:** use supported app integrations/Android APIs first, Accessibility only for appropriate UI actions, and narrowly scoped Root only when needed.
- **Uncertainty handoff:** pause and ask the user rather than guessing when confidence is insufficient.
- **Explicit approval:** state-changing and sensitive actions require a human-readable confirmation; destructive actions stay disabled by default.
- **Task continuity:** user takeover must resume only after revalidating the current screen and task state.
- **No credential learning:** passwords, OTPs, payment credentials, session tokens and sensitive form contents must never become reusable experience.
- **Experience provenance:** learned steps record app identity/version, validation evidence and confidence; memory never grants permissions.
- **Verification:** confirm the resulting state rather than trusting a click or exit code.
- **Cancellation and idempotency:** prevent duplicate orders/actions and stop supported work safely. The current Root diagnostic path supports cancellation during preflight and active process execution; cancellation is rechecked before dispatch and is recorded as a distinct terminal outcome. The pure-Kotlin process-death recovery policy now classifies stale tasks conservatively, but durable snapshot persistence and startup restoration are not yet implemented. Recovery never persists grants/challenges or replays Root commands. Universal cancellation for future platform actions is also not yet implemented.
- **Local-first data:** raw traces are bounded; persistent experience is distilled, inspectable, editable, exportable and deletable.
- **Cloud boundary:** send only the minimum user-authorized task context; never Root credentials or unrestricted device telemetry.

## Threats to test

Prompt injection through app content, webpages, notifications, files and OCR; malformed plans; stale app selectors; revoked permissions; duplicate purchases; partial execution; user handoff races; app updates; process death; reboot; low-memory termination; Root/module conflicts; accidental secret retention; and cloud data leakage.

## Release rule

A green CI build proves automated checks passed, not safe autonomous behavior or target-device compatibility. No autonomous state-changing feature should ship before permission checks, explicit consent, bounded execution, cancellation, idempotency, verification, recovery and privacy tests exist.


## Verification boundary

Capability verification is route-bound: a verifier accepts only evidence from the adapter associated with the canonical capability definition. A successful Android Intent dispatch is never treated as proof that the requested screen or app state was reached. Root output must be complete and exit successfully to count as verified; incomplete output, timeout or interruption requires attention. Unknown capabilities and mismatched evidence fail closed.
