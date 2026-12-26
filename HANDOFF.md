# JARVIS-Android — Current Handoff

> This is the short operational handoff, not a development diary. Historical implementation details and exact validation records belong in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md), product priorities in [PRODUCT_GAPS.md](PRODUCT_GAPS.md), and durable engineering rules in [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md).

## Current repository state

- Repository: `beimingyouyu62510/JARVIS-Android`.
- Source branch under validation: `work/ai-transcript-process-recovery`.
- Exact source baseline for this handoff: `7564244c6e3369510d211aa45e550d16e6e61434`.
- PR #1: [Validate AI transcript process recovery](https://github.com/beimingyouyu62510/JARVIS-Android/pull/1), Draft, open, unmerged.
- Documentation/review workspace: PR #3, [Archive independent AI reviews and GPT cross-checks](https://github.com/beimingyouyu62510/JARVIS-Android/pull/3), Draft, open, unmerged. Its documented head is separate from the source baseline; do not assume its role charter is present in PR #1.
- This handoff is being consolidated on a docs-only branch. No production source, permissions, authorization rules, or runtime behavior are changed by this branch.

## Exact validation evidence

For source SHA `7564244c6e3369510d211aa45e550d16e6e61434`:

- Android CI run `51922255971`: success.
- API 35 AOSP ATD Instrumentation run `51922255968`: success.
- These results apply only to that exact SHA. They do not establish OnePlus 9 Pro / crDroid Android 17 physical-device validation or completion of the full real-world user journey.
- PR #1 remains Draft. Passing checks do not authorize merge.

## Product and safety boundaries

- The immediate product slice is a controlled, explicit app-launch workflow—not general autonomous phone control.
- The current app supports limited deterministic local commands and optional single-step AI proposals. AI proposals require explicit user review; model output cannot define capabilities, permissions, risk, or execution authority.
- App targets must resolve unambiguously. Usage Access is optional observation consent, not action authorization.
- Foreground observation proves only that the target app entered the foreground; it does not prove an in-app task completed.
- Executable commands/proposals are not persisted or replayed after interruption. Uncertain outcomes require user attention.
- Do not add Root/Accessibility automation, broader permissions, background sensing, persistent executable state, or autonomous authority without explicit user approval.

## Current engineering blockers

The current-head static recheck records five source-confirmed P2 issues and one evidence limitation:

1. Approval ticket/proof TTL uses wall-clock time rather than a monotonic clock.
2. A stale Root preflight can cause the coordinator to cancel retryable authorization state.
3. Returning from Usage Access settings can reuse an old approval ticket rather than requiring fresh confirmation.
4. Unconfirmed Root-process cleanup can be represented as ordinary cancellation.
5. UI-thread persistence/fsync and per-task closure-thread creation need bounded off-main-thread handling.

The sixth reviewed item concerns the limits of UsageEvents as causal evidence. Current UX wording is appropriately conservative; do not over-engineer it.

See [G0 current-head recheck](https://github.com/beimingyouyu62510/JARVIS-Android/blob/ai-review/gpt-crosscheck-001/docs/ai-collaboration/reviews/gpt/GPT_G0_CURRENT_HEAD_RECHECK_001.md) and [reliability fix plan](https://github.com/beimingyouyu62510/JARVIS-Android/blob/ai-review/gpt-crosscheck-001/docs/ai-collaboration/reviews/gpt/GPT_RELIABILITY_FIX_PLAN_001.md). These are source-review/design findings, not claims of runtime reproduction. Production implementation remains gated on independent design review.

## Collaboration and review baselines

- GPT is the sole project coordinator/integration owner.
- Claude is the independent technical reviewer.
- Mistral is the independent Android reliability reviewer.
- The user remains product owner and final approver for consequential product, security, permission, privacy, persistence/retention, autonomy, and cost decisions.
- Canonical role charter and updated collaboration protocol are currently on PR #3's documentation branch, not in this PR #1 source baseline.
- When assigning a review, state both refs explicitly: source code baseline `7564244...`; canonical policy content blobs `AI_ROLE_CHARTER.md` = `f8e71ea33425901c02c95b3083d4ddc7428fabdf`, `AI_COLLABORATION_PROTOCOL.md` = `4736abceaf1215816d8f05880a5a719b5e64ef74`; the PR #3 review-workspace branch is separate and its live head is tracked by PR metadata. Never conflate code and policy content refs.

## Next actions

1. Complete Claude and Mistral independent design reviews of the bounded reliability fix plan.
2. Resolve the documentation baseline split and stale PR description text through reviewed docs-only changes.
3. After design review, implement only approved bounded fixes in small batches with regression tests and exact-SHA CI.
4. When the user can access the OnePlus 9 Pro, run the physical-device workflow and record what was actually observed.
5. Keep PRs Draft until review, validation, and explicit merge authorization are complete.

## Source-of-truth map

| Topic | Canonical document |
|---|---|
| Product purpose and long-term direction | [PROJECT_VISION.md](PROJECT_VISION.md) |
| Current product gaps and priorities | [PRODUCT_GAPS.md](PRODUCT_GAPS.md) |
| Architecture contracts | [ARCHITECTURE.md](ARCHITECTURE.md), relevant ADRs, and source |
| Security and privacy boundaries | [SECURITY.md](SECURITY.md) |
| Task recovery semantics | [TASK_RECOVERY.md](TASK_RECOVERY.md) |
| Current implementation and validation history | [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md) |
| Durable engineering/process rules | [ENGINEERING_PLAYBOOK.md](ENGINEERING_PLAYBOOK.md) and [ADR index](docs/decisions/README.md) |
| Current documentation/complexity audit | [DOCUMENTATION_AUDIT_2026-12-26.md](docs/audits/DOCUMENTATION_AUDIT_2026-12-26.md) |
| Long-form chronological audit ledger | [PROJECT_AUDIT.md](PROJECT_AUDIT.md) (dated checkpoints; not the live operational handoff) |
| Dated comprehensive audit snapshot | [COMPREHENSIVE_AUDIT_2026-12-25.md](docs/audits/COMPREHENSIVE_AUDIT_2026-12-25.md) (historical 2026-12-25 snapshot) |
| Failure learning and recurrence prevention | [docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md](docs/process/AUTONOMOUS_EVOLUTION_BATCH_LOG.md) |
| AI roles and review register | PR #3 documentation workspace until synchronized into the canonical source branch |

Before every code change, re-fetch the live source branch, confirm its exact HEAD, inspect the full diff, and attach every test result to the exact commit it validates.
