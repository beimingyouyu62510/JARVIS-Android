# ADR-0004: Enforce trusted execution policy in the live authorization path

- Status: Accepted
- Date: 2026-12-24
- Scope: deterministic local intent routing and capability authorization

## Context

The project already had an `ExecutionPolicy` with confidence thresholds, risk handling and user handoff decisions. However, the live `AuthorizedTaskCoordinator` consumed authorization and entered RUNNING without evaluating that policy. The confidence field was not connected to a trusted producer. This made the policy a tested but unenforced design artifact.

The current local planner is deterministic and intentionally narrow. It recognizes a small catalogue of explicit commands; it does not yet use an AI model. Direct capability buttons and explicit confirmation dialogs are separate, observable user-originated entry points.

## Decision

1. **Confidence is code-owned.** The local planner assigns a route-confidence score only when an exact normalized command form matches its allowlisted grammar. Compound, ambiguous, quoted, hypothetical or negated requests remain UNKNOWN and cannot reach dispatch.
2. **No self-asserted model confidence.** User text and future model output cannot populate or override the trusted confidence value. Any future AI planner must return typed intent proposals; a separate code-owned validator must derive execution confidence from validated evidence.
3. **Explicit UI origin is separate.** Direct capability UI actions receive a code-owned explicit-origin score. System-log capture receives its score only after the explicit confirmation path is taken.
4. **Risk and availability are canonical.** The live policy reads risk from `CapabilityRegistry`, not from an untrusted plan. Capability availability is rechecked, permission is considered granted only after successful one-shot grant consumption, and sensitive approval comes from the existing explicit confirmation flow.
5. **Policy is enforced before side effects.** After grant consumption and before the platform caller receives an Authorized result, the coordinator calls `ExecutionPolicy.decide`. Any decision other than EXECUTE transitions the task to its corresponding approval, handoff or blocked state and returns Rejected. No platform side effect can start from that result.
6. **Destructive actions remain disabled.** The current call path passes `destructiveActionsEnabled = false`; adding destructive capabilities requires a separate explicit architecture/security decision.
7. **Scores are heuristic, not probabilities.** The current numeric values express deterministic route evidence under the narrow grammar. They are not calibrated statistical confidence and must not be used as model confidence.

The one-shot grant is consumed before policy evaluation so a non-executing decision cannot leave a reusable authorization ticket. A user handoff must re-enter validation and obtain fresh authorization on any later attempt.

## Consequences

- Low-confidence operations cannot enter RUNNING and receive no execution identity.
- Existing exact supported commands continue to work; planner command matching is now exact after normalization, reducing accidental dispatch of a valid prefix followed by unrelated text.
- Adding phrases requires tests for exact positive forms and compound/ambiguous negative forms.
- Future AI integration must keep model understanding separate from authorization and derive trusted evidence inside app-owned code.
- The numeric threshold and heuristic scores should be recalibrated only with a documented dataset/evaluation process; do not casually increase them to make more requests execute.

## Verification

- Planner tests cover supported exact forms, negation, quotes, hypotheticals and compound suffixes.
- Dispatcher tests verify confidence propagation and explicit log-capture origin.
- Authorized coordinator tests verify low-confidence handoff and explicit approval for sensitive capture.
- Full Android CI for the exact commit is the required automated acceptance gate; physical-device validation remains separate.
