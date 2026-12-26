# JARVIS-Android AI Collaboration Workspace

This directory is the shared, version-controlled handoff point for AI collaborators. It supplements (does not replace) the existing project records and `docs/process/AI_COLLABORATION_PROTOCOL.md`.

## Source of truth

1. Actual source and tests at an exact Git commit SHA.
2. Exact-SHA CI and instrumentation results.
3. Current project records (`DEVELOPMENT_STATE.md`, `HANDOFF.md`, `PROJECT_AUDIT.md`, architecture/security documents).
4. AI review reports, which are independent evidence and proposals—not automatically accepted project decisions.

Every review must pin its audited source SHA. A report on one SHA must not be presented as a review of a later SHA.

## Roles

- **User:** product owner and final approver for consequential product, security, permission, privacy, persistence/retention, cost and autonomy decisions.
- **ChatGPT:** project coordinator, architecture integrator, task allocator, evidence reconciler, implementation and validation owner.
- **Claude:** independent technical reviewer; challenges assumptions and audits implementation. Initial scope is read-only except its own report and register entry on a dedicated branch.
- **Other collaborators:** work only within explicitly assigned scopes and the same protocol.

No parallel editing of the same files. Reviewers may disagree; they must preserve evidence rather than force consensus.

## Files

- [CURRENT_STATE.md](CURRENT_STATE.md) — pinned handoff snapshot for the current Claude review.
- [CLAUDE_REVIEW_TASK_001.md](CLAUDE_REVIEW_TASK_001.md) — exact initial assignment and acceptance criteria.
- [REVIEW_REGISTER.md](REVIEW_REGISTER.md) — index of reports, findings and disposition.
- [reviews/claude/README.md](reviews/claude/README.md) — report naming and evidence conventions.
- [../process/AI_COLLABORATION_PROTOCOL.md](../process/AI_COLLABORATION_PROTOCOL.md) — shared collaboration rules.

## Review lifecycle

1. Coordinator pins the exact code SHA and records current validation state.
2. Reviewer reads the project context and inspects source/tests independently.
3. Reviewer commits only its report and register update on a dedicated branch; no production-code edits in the initial audit.
4. Coordinator independently verifies each finding and records accepted, rejected, duplicate, already-fixed or decision-needed disposition.
5. Only accepted findings become implementation tasks. Consequential decisions return to the user before implementation.

A review report is not itself authorization to change code or policy.
