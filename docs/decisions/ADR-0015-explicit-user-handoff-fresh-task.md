# ADR-0015: Explicit user handoff requires a fresh task

- Status: Accepted
- Date: 2026-12-24

## Context

The execution policy can place a low-confidence request in `AWAITING_USER`, and a verifier can return `USER_ACTION_REQUIRED`. The UI previously rendered policy handoff like a generic authorization failure. The in-memory orchestrator also exposed same-task revalidation methods for `AWAITING_USER` and `NEEDS_ATTENTION`, conflicting with ADR-0013's new-task-ID rule.

## Decision

1. Present policy handoff as a request for clarification or user takeover, not as an authorization error.
2. When confidence is insufficient before dispatch, no platform side effect occurs. The durable task remains `AWAITING_USER`, has no execution identity, and is not marked cancelled or failed.
3. The user restates the goal or missing target details. That input creates a new task ID and goes through current validation, policy, authorization and write-ahead persistence.
4. `AWAITING_USER` and `NEEDS_ATTENTION` tasks cannot return to `VALIDATING` under the same task ID. Durable snapshots intentionally omit arguments and conversation text, so same-ID reuse could blur old and new intent.
5. Approval of a pending confirmation remains separate: the same not-yet-dispatched task may revalidate after explicit approval, with a fresh one-shot grant before execution.
6. User self-report remains untrusted review metadata. It never changes execution outcome, verifies a task, restores grants or authorizes retry.
7. Do not add Accessibility, Usage Access or foreground-app monitoring as part of this handoff UI.

## Consequences

- Low-confidence handoffs are understandable and actionable.
- Old unresolved records remain historical evidence; new user intent is represented by a new task.
- A future history UI may offer explicit dismissal of obsolete handoff records, but dismissal must be auditable and must not dispatch work.

## Acceptance criteria

- Low-confidence handoff is durably `AWAITING_USER` with no execution identity.
- UI says nothing was executed and asks for a clearer fresh request.
- Same-ID revalidation from `AWAITING_USER` or `NEEDS_ATTENTION` is rejected.
- Fresh user input receives a distinct task ID and uses the normal execution path.
- `AWAITING_APPROVAL` revalidation remains intact.
- No new Android permission or observer is introduced.
