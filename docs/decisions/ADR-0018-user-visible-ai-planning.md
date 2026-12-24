# ADR-0018: User-visible AI planning and explicit proposal review

- Status: Accepted
- Date: 2026-12-24

## Context

The secure provider transport and credential store are implemented, but infrastructure alone is not a usable assistant. The first user-facing increment must expose configuration and connect chat without allowing model output to bypass the existing capability, authorization or task-lifecycle boundaries.

## Decision

1. The first provider is the fixed HTTPS OpenAI Chat Completions endpoint; provider URL/model customization remains out of scope for this increment.
2. A user must explicitly save an API key in Settings → Voice & AI. The UI discloses that task text is sent to OpenAI and API billing is separate from a ChatGPT subscription.
3. The API key is encrypted by the existing Android Keystore AES-256-GCM store. The UI never displays or logs the stored secret; removal clears ciphertext and the Keystore alias.
4. Chat uses remote planning only when a key is configured. Network work runs off the UI thread. Missing configuration, provider failure or rejected proposals fall back to the deterministic local planner.
5. The provider result is parsed and independently validated by `AiPlanValidator`. It can propose only one non-Root Settings-open or exact app-launch action.
6. The UI shows the concrete capability and arguments before execution. Only the positive button's direct user callback calls `toCommandAfterUserReview(true)`; model output and default values cannot approve a plan.
7. An approved plan still enters the existing capability router, authorization broker and task lifecycle. Dispatch acceptance remains unverified; the UI must not claim destination-state completion.
8. Only the user's task text and fixed planner instructions are sent to the provider. Local logs, Root output, task history and device telemetry are excluded.

## Consequences

- JARVIS now has a user-operable but deliberately narrow remote planning path.
- API use requires the user's own provider key and may incur separate charges.
- The local planner remains available offline and is the fallback.
- Multi-step planning, Root access, Accessibility, arbitrary endpoints and trusted destination verification remain separate future decisions.
