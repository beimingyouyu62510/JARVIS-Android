# Security model

## Current release

V0.1.1 is diagnostic-only. The app contains three fixed diagnostic actions and does not expose a command text box. Root is invoked only after a user tap.

## Required controls before autonomous actions

- **No model-generated shell:** AI output is untrusted data and must never be concatenated into a shell command.
- **Typed allowlist:** privileged operations are registered by stable ID and strict schemas.
- **Least privilege:** use Android APIs before Accessibility, and Accessibility before Root when appropriate.
- **Explicit consent:** state-changing operations require a human-readable preview and confirmation.
- **Destructive actions:** wipe, format, boot, account, credential, security and module-management operations remain disabled by default.
- **Timeouts and cancellation:** every privileged process has a deadline and a cancellation path.
- **Auditability:** record operation ID, timestamp, caller, consent decision, result and error; do not log secrets or raw conversation content by default.
- **Data protection:** local memory and logs should be private to the app, encrypted when sensitive, exportable and deletable by the user.
- **Network boundary:** cloud AI must not receive Root credentials, tokens, private files or unrestricted device telemetry.
- **Module independence:** Zygisk, LSPosed, SUSFS and proxy modules are optional; no security decision may depend on their presence.

## Threats to test

- Prompt injection through webpages, notifications, files or OCR.
- Malformed model output and argument injection.
- Stale permissions, revoked Root authorization and partial command execution.
- Process hangs, app backgrounding, reboot and low-memory termination.
- Module conflicts, ROM updates and KernelSU updates.
- Sensitive data exposure in logs, crash reports, backups or cloud requests.

## Release rule

A green CI build proves only that automated checks passed. It does not prove the APK is safe for unrestricted Root or that target-device behavior is correct. State-changing Root features must not ship until they have tests, rollback behavior and explicit consent UX.
