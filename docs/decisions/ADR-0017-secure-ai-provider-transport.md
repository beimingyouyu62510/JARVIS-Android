# ADR-0017: Secure initial AI provider transport and credential storage

- Status: Accepted
- Date: 2026-12-24

## Decision

1. The first remote planner uses the fixed HTTPS OpenAI Chat Completions endpoint. Redirects are disabled; cleartext traffic remains disabled.
2. The initial model is a code-owned default. User-configurable provider URLs and local HTTP endpoints are not part of this slice.
3. API credentials are encrypted with an AES-256-GCM key held by Android Keystore. Preferences store only the IV and ciphertext. Credentials and request/response bodies must never be logged.
4. Network connect/read timeouts and strict request/response byte limits are mandatory. Non-success HTTP responses are surfaced as generic provider failures without exposing provider bodies.
5. Provider output is parsed as one exact JSON object containing only `capability_id` and string-valued `arguments`. The existing `AiPlanValidator` remains a separate mandatory policy boundary.
6. A provider proposal is not an executable command. It must be displayed and explicitly approved by the user before entering the existing authorization and task lifecycle.
7. Remote planning is optional and requires a user-supplied API key. Local planning remains available when no credential is configured or the provider is unavailable.

## Consequences

- The app now requests INTERNET permission, but sends only the user-entered task text and the fixed planner instruction to the configured provider. No logs, Root output, task history or device telemetry are uploaded.
- Provider/model customization and an explicit privacy disclosure UI are required before this transport is exposed in the settings/chat interface.
- API usage may incur separate provider charges; a ChatGPT subscription does not imply API credits.
