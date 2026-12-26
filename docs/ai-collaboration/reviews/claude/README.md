# Claude Review Reports

Store each Claude review as a separate immutable report. Do not overwrite older reports.

## Naming

`CLAUDE_REVIEW_NNN.md`, where NNN is the sequence number recorded in `docs/ai-collaboration/REVIEW_REGISTER.md`.

## Required report metadata

- Review ID and date
- Repository, source branch and exact audited commit SHA
- Report commit SHA and review branch
- Scope and exclusions
- Exact-SHA CI / instrumentation status
- Confirmed findings, hypotheses, design observations and optional improvements separated
- File path plus class/function/test and line reference
- Evidence / reasoning chain, trigger conditions, user impact and severity
- Minimal remediation suggestion, regression test and validation requirement
- Prior-review agreement/disagreement
- Unreviewed areas and limitations

## Finding identifiers and severity

Use stable identifiers such as `CLAUDE-001-P1-01`. Severity:
- **P0:** critical security, data-loss or core availability issue.
- **P1:** major security or core execution reliability defect.
- **P2:** confirmed functional defect, meaningful test gap or maintainability risk.
- **P3:** non-urgent improvement.

Mark each finding as confirmed, hypothesis, duplicate, already fixed, rejected after evidence, or decision needed. Do not label a fix closed until its exact-SHA regression and required validation pass.
