# ADR-0005: Process-owned diagnostic completion delivery

- Status: Accepted
- Date: 2026-12-24
- Scope: Root diagnostic worker ownership and Activity lifecycle boundaries

## Context

Moving the task coordinator and executor to Application/process scope prevented Activity destruction from shutting down work. However, the worker closure was still created inside MainActivity and called `runOnUiThread` on that Activity. A rotation or other Activity replacement could therefore leave a process-owned task holding a callback to an obsolete UI instance.

## Decision

1. Move Root diagnostic execution into `DiagnosticTaskRunner`. It receives `TaskRuntime`, task identifiers, validated capability metadata and command inputs; it must not receive or retain an Activity, View or Activity callback.
2. Publish a compact `DiagnosticCompletion` through a process-owned mailbox. The mailbox stores pending completions by task ID until acknowledged.
3. Store Activity listeners as weak references. MainActivity registers while started and unregisters when stopped/destroyed.
4. Listener callbacks may arrive from the worker thread. MainActivity must marshal presentation to the UI thread and acknowledge only while resumed and not finishing/destroyed.
5. Replay unacknowledged events when an Activity registers or resumes, so a completion that arrives during rotation/backgrounding is not silently lost.
6. Keep the process busy flag set until the active Activity acknowledges completion. This avoids a second diagnostic starting while the prior result is still awaiting presentation.
7. Do not persist raw diagnostic output or completion text into task snapshots. The mailbox is process-local; process death continues to use the conservative snapshot recovery policy and never replays work.

## Consequences

- Worker execution no longer owns an Activity reference.
- Completion delivery is resilient to Activity replacement while the process remains alive.
- A result may remain pending while no Activity is resumed; the runtime remains busy until a user-visible Activity can consume it.
- Process death discards the in-memory completion payload; the durable task snapshot records only safe lifecycle metadata and startup recovery marks potentially dispatched work for attention.
- This design still requires Android instrumentation for real rotation, stop/start races and background delivery. JVM mailbox tests do not establish Android lifecycle correctness.

## Verification

- JVM tests cover pending completion delivery to a replacement listener, acknowledgement/no-redelivery and retention of unacknowledged results.
- Exact-SHA Android CI for `5d0f2987d3057ca31c32f37de5ce7283f631ba49` (run #51480272422) completed successfully.
- OnePlus 9 Pro / Android 17 / KernelSU Next device validation remains pending.


## Process-death history clarification — 2026-12-26

The completion mailbox remains process-local and its pending UI payload is lost when the process dies. This does **not** mean every terminal task outcome is lost: when a terminal snapshot was durably committed, the snapshot remains in the authoritative task history and may be projected read-only after restart under [ADR-0013](ADR-0013-read-only-recovered-task-history.md).

Keep these guarantees distinct:
- The mailbox provides delivery across Activity replacement while the same process lives.
- Durable snapshots preserve the authoritative lifecycle outcome that was committed before process death.
- Read-only terminal history is not an exactly-once notification or a replay/authorization mechanism. No command, grant, challenge or executable arguments are restored.

This clarification complements the original design and does not add a persistent acknowledgement store.
