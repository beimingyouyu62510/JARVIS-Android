# ADR-0013: Read-only recovered task history and explicit revalidation

- Status: Accepted
- Date: 2026-12-24

## Context

The durable snapshot repository is initialized by the process-owned `TaskRuntime`, and startup recovery conservatively classifies interrupted work. The resulting `TaskRuntime.recoveryResults` are currently not shown to the user and are not loaded into the process-local `TaskOrchestrator`.

Persisted snapshots deliberately omit arguments, conversation text, Root output, authorization grants and challenges. This is the correct privacy and safety boundary, but it means a recovered task cannot be resumed by replaying its original request. A user-facing recovery experience must make uncertainty visible without manufacturing execution authority or implying that an interrupted side effect completed.

## Decision

1. Treat `TaskSnapshotRepository` as the authoritative source for recovered task history. Do not hydrate recovered entries into the active `TaskOrchestrator` as executable `ManagedTask` instances.
2. Add a read-only presentation model derived from the recovery result/snapshot. It may contain task ID for internal navigation, a safe capability label, lifecycle/recovery disposition and timestamps. It must not expose arguments, conversation text, raw Root output, grants, challenges or credentials.
3. Present `NEEDS_ATTENTION` as an unresolved operation with plain language such as “上次操作未能确认完成，请检查设备状态”. Never label it successful based only on a dispatch record.
4. Preserve pre-dispatch cancellation and terminal history as history. A terminal `SUCCEEDED` snapshot is historical evidence from the prior process, not a new execution authorization.
5. “查看” is read-only and must not call an adapter, Root command or verifier that has side effects.
6. Any “重新检查” or continuation is a new user-initiated task with a new task ID. Reconstruct intent and arguments from fresh user input, validate the current capability, collect fresh consent/authorization where required, then execute only through the normal policy and write-ahead path.
7. Never restore one-shot grants/challenges, infer missing arguments, reuse an old execution identity, replay an old adapter call or automatically retry a possibly dispatched task.
8. Unknown/removed capability IDs must remain visible as a generic historical item; they must not block startup or be mapped to a different capability.
9. Keep the first UI compact: a small “待确认操作” section on Home with count and a focused detail view. Do not introduce a complex task-management console.

## Consequences

- Durable crash recovery becomes understandable to the user without weakening the execution boundary.
- Recovery summaries remain useful even when the original capability has since been removed.
- Revalidation is explicit and uses current policy, current device state and fresh authorization.
- The UI cannot promise exact continuation because the snapshot intentionally does not retain the original request parameters.
- The implementation must add tests for safe projection, unknown capabilities, no-dispatch inspection, fresh task identity and denial of stale grant/evidence reuse.

## Acceptance criteria

- Recovered summaries are derived only from durable snapshots/recovery results.
- No recovered item is inserted into the active orchestrator or receives an execution identity.
- Inspecting a recovered item causes no capability adapter or Root invocation.
- A user-requested recheck creates a distinct task and runs the full current validation/authorization path.
- NEEDS_ATTENTION is never shown as verified success.
- Snapshot storage failure continues to fail closed; corrupt history is never reset or hidden.
