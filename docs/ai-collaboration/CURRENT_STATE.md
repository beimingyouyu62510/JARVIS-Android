# JARVIS-Android — AI Review Handoff Snapshot

**Snapshot prepared:** 2026-12-26  
**Purpose:** Claude independent review #001  
**Repository:** https://github.com/beimingyouyu62510/JARVIS-Android

## Exact source under review

- **Audited code SHA:** `7c4d09ace2aab20b3b7e71683b975952daee2124`
- **Source branch:** `work/ai-transcript-process-recovery`
- **PR:** [#1 — Validate AI transcript process recovery](https://github.com/beimingyouyu62510/JARVIS-Android/pull/1)
- PR #1 state at snapshot: **open, Draft, unmerged**. It must remain Draft and unmerged.

This is the pinned source target. The reviewer must not silently substitute the preparation branch head or a later code commit.

## Validation state for the exact SHA

| Workflow | Run | Result | Meaning |
|---|---:|---|---|
| Android CI | [51857333312](https://github.com/beimingyouyu62510/JARVIS-Android/actions/runs/51857333312) | **Failure** | The JVM unit-test task completed 314 tests with 1 failure: `AuthorizedCapabilityGateTest.sensitiveLogCaptureRequiresOperationBoundApprovalProof` (exception reported at test line 76). The Gradle compile phase completed; do not call the full CI passed. |
| Android Instrumentation | [51857333306](https://github.com/beimingyouyu62510/JARVIS-Android/actions/runs/51857333306) | **Success** | API 35 AOSP ATD instrumentation workflow passed and uploaded report artifact [17876142232](https://github.com/beimingyouyu62510/JARVIS-Android/actions/runs/51857333306). This does not override the JVM unit-test failure and is not physical-device validation. |

The failure's precise root cause has not yet been confirmed. The test constructs a registry with its default monotonic clock while the Broker fixture uses a synthetic clock; inspect the exact failure path before concluding whether this is the cause. Do not weaken the test or alter production behavior merely to make CI green.

## Current architecture focus

The immediate engineering slice is the V0.5 agent-core authorization boundary:

- AI proposal approval uses a process-local, one-shot ticket bound to proposal request, capability and canonical argument digest; the coordinator binds it to a fresh task and step.
- Sensitive Broker approval uses a distinct process-local ticket/proof, bound to the exact challenge, task, step, capability and arguments.
- Usage Access consent is a separate privacy/verification choice, not action approval.
- Broker confirmation now accepts typed proof rather than a Boolean approval flag.
- Root preflight must occur before proof consumption so the standalone Broker retry contract remains intact.
- Coordinator abandonment cancels pending challenges and revokes proofs.
- Task IDs include a UUID to avoid collisions across process restarts.
- Recovery must never replay old executable work. A takeover must create a fresh task identity and fresh authorization episode.

Key source files to inspect include (not exhaustive):
- `SensitiveActionApprovalRegistry.kt`
- `ExecutionAuthorizationBroker.kt`
- `AuthorizedCapabilityGate.kt`
- `AuthorizedTaskCoordinator.kt`
- `TaskRuntime.kt`
- `TaskLifecycleCoordinator.kt`
- `MainActivity.kt`
- `DiagnosticTaskRunner.kt`
- Related unit and instrumentation tests.

## Product constraints

JARVIS is intended to be a useful, local-first Android personal assistant. Keep daily use simple; do not turn it into a battery monitor, root-management tool or architecture experiment. Uncertain actions must stop and return control to the user. Root diagnostics remain narrowly scoped. Accessibility is not to be enabled or expanded by this review. Do not expand permissions, persistence, data collection, network transmission or autonomous authority.

## Validation boundaries

- API 35 AOSP ATD is emulator evidence only.
- OnePlus 9 Pro LE2120 / crDroid Android 17 / KernelSU Next physical-device validation remains pending.
- The full successful chat → user approval → app launch → independent foreground evidence → user feedback journey is not proven end-to-end on the physical device.
- Foreground evidence, if present, proves only that the target app entered foreground; it does not prove an in-app action completed.

## Known documentation caveat

The PR #1 description and some older handoff/audit sections contain historical SHAs and older validation checkpoints. Compare them with the pinned source and exact-SHA workflow records. Treat stale status text as a documentation synchronization finding, not as proof that source code is defective.

## Review ownership

Claude is asked to independently review the pinned source and report evidence-based findings. ChatGPT remains the coordinator and will reconcile the report against source, tests, history and CI. The user retains approval authority for consequential changes.
