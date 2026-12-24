# Project health review cadence

- Adopted: 2026-12-25
- Status: Active engineering policy
- Applies to: source, architecture, security/privacy, persistence, tests, CI, release readiness, documentation and product-direction alignment.

## Review rhythm

| Review | Cadence | Scope | Required output |
|---|---|---|---|
| Lightweight health check | Every 7 days | Live main HEAD, exact-SHA CI, active blockers, new regressions, task progress and documentation freshness | Updated short checkpoint and next work batch |
| Comprehensive project audit | Every 14 days | Repository/source architecture, capability boundaries, authorization, Root, privacy, persistence/recovery, test evidence, CI/build/release, device compatibility, docs and product alignment | Dated comprehensive audit plus prioritized executable work plan |
| Milestone audit | At each major milestone | The milestone's complete vertical slice, dependencies, failure/recovery paths, security and validation evidence | Milestone acceptance report and revised roadmap |

A material security, data-integrity, authorization or release-blocking issue triggers an immediate focused review; it must not wait for the calendar.

## Audit evidence rules

1. Fetch the live main branch and identify the exact code-bearing SHA before inspecting or editing.
2. Associate every CI claim with the exact SHA and run result. Documentation-only commits do not inherit code validation claims.
3. Separate static review, unit/JVM tests, instrumentation-source compilation, emulator runtime tests and physical-device tests. Never promote one evidence level into another.
4. Inspect implementation and tests, not only status documents. Treat old checkpoints as historical.
5. Record scope, inspected paths, findings, severity, evidence, limitations and unresolved questions.
6. Compare actual behavior with the product vision; flag scope drift and infrastructure that does not unblock a user-visible capability.

## Severity and work-plan format

- **P0 — Critical:** exploitable security issue, data corruption/loss, unsafe side effect or release-blocking failure. Stop affected work and contain immediately.
- **P1 — High:** correctness, authorization, recovery, privacy or core workflow defect. Schedule in the next implementation batch.
- **P2 — Medium:** maintainability, reproducibility, CI, documentation or operational debt. Schedule when it unblocks delivery or can be safely batched.
- **P3 — Low / strategic:** optional UX, future capability and exploratory improvements. Keep in the roadmap without displacing core delivery.

Every actionable finding must include:
- evidence and affected component;
- user/product impact and risk;
- recommended smallest safe change;
- dependencies and ordering;
- estimated effort as a relative size (S/M/L), not a false-precision time promise;
- tests and acceptance criteria;
- validation level required;
- status and owner/handoff note.

## Mandatory outputs

A comprehensive review creates `docs/audits/COMPREHENSIVE_AUDIT_YYYY-MM-DD.md` and a prioritized work plan in that report. It also synchronizes:
- `HANDOFF.md` — exact next actions and blockers;
- `DEVELOPMENT_STATE.md` — verified implementation and evidence;
- `PRODUCT_GAPS.md` — remaining product gaps;
- roadmap/strategy documents — sequencing and deferred work.

A lightweight check updates the authoritative checkpoint and handoff only when facts or priorities changed; it does not create a noisy full audit document.

## Execution loop

1. Rank findings by severity, dependency and impact on the next useful end-to-end capability.
2. Group related changes into coherent batches to reduce redundant CI runs.
3. Implement the smallest complete batch with focused regression tests.
4. Run fast CI once for the resulting code SHA; run full API 35 instrumentation at meaningful integration milestones.
5. Require target-device evidence before claiming OnePlus/crDroid/KernelSU compatibility.
6. Update audit/work-plan status from actual results, then proceed to the next batch.
7. Keep unverified items open; do not close them merely because documentation changed.

## Scheduling convention

The cadence is measured from the adoption date and should be maintained in the handoff. If a scheduled review is missed, perform it at the next development session rather than silently shifting or skipping it. The first lightweight check is due 7 days after adoption; the first comprehensive audit is due 14 days after adoption. Milestone reviews are event-driven.


## Engineering efficiency evolution

The project uses `docs/strategy/ENGINEERING_EFFICIENCY_EVOLUTION.md` as the process-improvement policy. At every ~5-session development-batch boundary, review accumulated friction and trial at most one or two measurable process improvements. Include efficiency signals in the 7-day lightweight check and 14-day comprehensive audit. Routine reversible process improvements may be documented and implemented autonomously; material security, privacy, data-integrity, recurring-cost, release or product-direction changes require explicit approval. Do not trade away safety or validation quality for fewer CI runs.
