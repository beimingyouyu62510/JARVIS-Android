# ADR-0014: Separate recovery review from execution outcome

- Status: Accepted
- Date: 2026-12-24

## Context

The Home screen now presents recovered `NEEDS_ATTENTION` entries and allows read-only inspection. These entries represent operations whose outcome could not be confirmed after process recovery.

A user may inspect an item and know more about the device's current state. However, merely opening a detail dialog is not evidence that the operation completed, and a user's statement is not equivalent to a trusted postcondition verifier. Mutating the original task snapshot to SUCCEEDED or FAILED based on acknowledgement would corrupt the execution record.

## Decision

1. Keep the original `TaskRecoverySnapshot` immutable as the record of the last durable execution lifecycle state.
2. Model review/acknowledgement separately from execution outcome. A review record must reference the original task ID but must not alter its state, dispatch evidence, execution identity or authorization.
3. Distinguish at least:
   - NOT_REVIEWED: the user has not inspected the recovery item.
   - REVIEWED_UNRESOLVED: the user inspected it, but the outcome remains unknown.
   - USER_REPORTED_COMPLETED: the user says the intended result is present; this is a self-report, not system verification.
   - USER_REPORTED_NOT_COMPLETED: the user says the intended result is absent; this does not authorize retry.
4. Never convert a user report into `VERIFIED`, `SUCCEEDED`, `FAILED` or any trusted execution outcome. Preserve the original `NEEDS_ATTENTION` evidence.
5. Persist review records separately with bounded size, atomic replacement, schema versioning and corruption fail-closed behavior. Do not expand the execution snapshot schema solely to store UI review state.
6. A reviewed item may be visually de-emphasized, but it must remain accessible in recovery history and must not silently disappear from the user's records.
7. Any new attempt is a separate task created from fresh user intent, with a new task ID, current capability validation, current policy evaluation and fresh authorization. A user report never triggers retry automatically.
8. Do not store free-form explanations, conversation text, arguments, Root output, credentials or authorization material in review records.

## Consequences

- User acknowledgement improves workflow clarity without rewriting execution truth.
- The UI can distinguish "seen" from "resolved" and "user-reported" from "system-verified".
- A separate small persistence contract is required; it must be tested for atomicity, corruption, unknown task references, duplicate records and bounded retention before UI integration.

## Acceptance criteria

- Inspecting an item records no completion claim and causes no adapter/Root/verifier side effect.
- Review state never changes the original task snapshot or recovery disposition.
- User-reported completion is visibly labelled as user-reported, never verified.
- Reviewed items remain available in history.
- Corrupt review storage fails closed without deleting or rewriting original task snapshots.
- Reattempt always creates a fresh task and repeats current validation/authorization.


## Failure isolation and user-visible behavior

- The review store is secondary metadata, not the authoritative execution history. If it cannot be read or initialized, preserve the primary task snapshot repository and continue to expose its read-only recovery entries.
- In that condition, present review state as **unavailable**, not `NOT_REVIEWED`; disable review mutations until the store is healthy. Never replace corrupt review bytes with an empty store or silently reset review history.
- Review-store failure alone must not disable otherwise healthy task execution or rewrite any execution snapshot. Primary task-snapshot corruption continues to follow the existing fail-closed task-runtime policy.
- The history view must retain reviewed items. A user-reported state is a label about what the user said, not a trusted execution outcome.
