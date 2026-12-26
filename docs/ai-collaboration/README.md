# JARVIS-Android AI Collaboration Workspace

This directory is the shared, version-controlled handoff point for every AI collaborator. The canonical roles, ready-to-use prompts and boundaries are defined in [AI_ROLE_CHARTER.md](AI_ROLE_CHARTER.md). Every AI must read that charter before project work.

## Source of truth

- [REVIEW_ENTRY_INDEX.md](REVIEW_ENTRY_INDEX.md) — single reproducible map of code/policy/design refs, review artifacts, missing deliverables and G0/G1 status.

1. Actual source and tests at an exact Git commit SHA.
2. Exact-SHA CI, instrumentation, emulator and physical-device results.
3. Current project records (`DEVELOPMENT_STATE.md`, `HANDOFF.md`, `PROJECT_AUDIT.md` when present, and architecture/security documents).
4. AI review reports, which are independent evidence and proposals—not automatically accepted project decisions.

Every review must pin its audited source SHA. A report on one SHA must never be presented as a review of a later SHA. A passing check on a different SHA does not validate the current head.

## Canonical roles

- **User:** product owner and final approver for consequential product, security, permission, privacy, persistence/retention, cost and autonomy decisions.
- **GPT:** sole global coordinator; owns architecture coherence, prioritization, task allocation, integration, cross-review and validation.
- **Claude:** independent technical reviewer; focuses on correctness, architecture, security boundaries, contracts and maintainability.
- **Mistral:** independent Android reliability reviewer; focuses on lifecycle, platform behavior, concurrency, process cleanup, storage, compatibility and test realism.

Claude and Mistral are independent reviewers, not additional project managers. They do not maintain competing roadmaps. GPT reconciles their evidence; disagreements are preserved until resolved. The user retains final authority over consequential decisions.

**Before starting work, each AI must read [AI_ROLE_CHARTER.md](AI_ROLE_CHARTER.md) and follow the role prompt assigned there.** Task-specific assignments must include the exact source SHA, scope, non-goals, acceptance criteria, validation expectations and permitted write locations.

## Files

- [AI_ROLE_CHARTER.md](AI_ROLE_CHARTER.md) — canonical team structure, full role boundaries and ready-to-paste prompts for GPT, Claude and Mistral.
- [CURRENT_STATE.md](CURRENT_STATE.md) — pinned handoff snapshot for the current review.
- [CLAUDE_REVIEW_TASK_001.md](CLAUDE_REVIEW_TASK_001.md) — exact initial Claude assignment and acceptance criteria.
- [REVIEW_REGISTER.md](REVIEW_REGISTER.md) — finding-level register and disposition.
- [REVIEW_ENTRY_INDEX.md](REVIEW_ENTRY_INDEX.md) — exact refs and one-page review entry point.
- [Claude design review task 001](reviews/claude/CLAUDE_DESIGN_REVIEW_TASK_001.md) — independent technical review of GPT's reliability fix plan.
- [Mistral design review task 001](reviews/mistral/MISTRAL_DESIGN_REVIEW_TASK_001.md) — independent Android reliability review of the same plan.
- [reviews/claude/README.md](reviews/claude/README.md) — Claude report naming and evidence conventions.
- [../process/AI_COLLABORATION_PROTOCOL.md](../process/AI_COLLABORATION_PROTOCOL.md) — shared operating rules.

## Review lifecycle

1. GPT pins the exact code SHA and records current validation state.
2. Claude and/or Mistral read the project context and inspect their assigned scope independently.
3. A reviewer commits only its assigned report and register update on its dedicated branch unless GPT explicitly assigns a different bounded task.
4. GPT independently verifies each finding and records accepted, rejected, duplicate, already-fixed or decision-needed disposition.
5. Only accepted findings become implementation tasks. Consequential decisions return to the user before implementation.

A review report is not itself authorization to change code or policy. No AI may merge a PR or bypass required validation.
