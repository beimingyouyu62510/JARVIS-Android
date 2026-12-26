# AI Review Entry Index

This file is the single reproducible entry point for the current reliability-review work. It separates the code under review from the collaboration-policy branch and from historical discovery evidence.

## Canonical references

| Purpose | Exact reference | Meaning |
|---|---|---|
| Current code under review | `work/ai-transcript-process-recovery` — `7564244c6e3369510d211aa45e550d16e6e61434` | Exact source SHA for G0 and both independent design-review task briefs. |
| Original discovery baseline | `7c4d09ace2aab20b3b7e71683b975952daee2124` | Historical baseline used by Claude review 001, GPT cross-checks 001/002 and the original fix-plan draft. Do not present it as current code. |
| Collaboration policy and review workspace | `ai-review/gpt-crosscheck-001` — current PR #3 head `9ecd788dff4981eeab37f7db0e11d128a07f0ec0` | Current PR #3 review-workspace head. Canonical policy content blobs: role charter `f8e71ea33425901c02c95b3083d4ddc7428fabdf`; protocol `4736abceaf1215816d8f05880a5a719b5e64ef74`. The original policy branch baseline was `f8d08994...`; none of these refs is the code baseline. |
| GPT reliability fix-plan content | `docs/ai-collaboration/reviews/gpt/GPT_RELIABILITY_FIX_PLAN_001.md`, blob SHA `275b42a17ed2a8d8ad02bc5822f5cdddc9ccf90c` | Draft design artifact. Blob SHA identifies file content, not a branch commit. |
| Current-head recheck | `docs/ai-collaboration/reviews/gpt/GPT_G0_CURRENT_HEAD_RECHECK_001.md` | Static source recheck against current code SHA 7564244. |

**Do not conflate these refs.** The PR #3 base SHA is the original discovery baseline. The G0/current code baseline is PR #1 head 7564244. The policy/role charter exists on the separate PR #3 head.

## Pull-request map

- [PR #1 — Validate AI transcript process recovery](https://github.com/beimingyouyu62510/JARVIS-Android/pull/1): code-bearing branch, open/Draft/unmerged; current head 7564244. Exact-SHA Android CI run 51922255971 and API 35 AOSP ATD instrumentation run 51922255968 succeeded. Physical-device validation remains pending.
- [PR #3 — Archive independent AI reviews and GPT cross-checks](https://github.com/beimingyouyu62510/JARVIS-Android/pull/3): collaboration/review documentation branch, open/Draft/unmerged; base 7c4d09, current head 9ecd788. No production code changes are included. Its Actions status must be checked against its own head; PR #1 runs do not validate PR #3.

## Review artifact inventory

| Artifact | Location | Source baseline / status |
|---|---|---|
| Canonical role charter | [AI_ROLE_CHARTER.md](AI_ROLE_CHARTER.md) | Current collaboration policy on PR #3 head. |
| Shared protocol | [AI_COLLABORATION_PROTOCOL.md](../process/AI_COLLABORATION_PROTOCOL.md) | Defers role prompts to the canonical charter. |
| Claude original technical review 001 | [CLAUDE_REVIEW_001.md](reviews/claude/CLAUDE_REVIEW_001.md) | Received; audited historical source SHA 7c4d09. |
| GPT cross-check 001 | [GPT_CROSSCHECK_001.md](reviews/gpt/GPT_CROSSCHECK_001.md) | Historical source SHA 7c4d09; independently checks Claude's findings. |
| GPT cross-check 002 | [GPT_CROSSCHECK_002.md](reviews/gpt/GPT_CROSSCHECK_002.md) | Historical source SHA 7c4d09; independently checks the six Mistral findings. |
| Mistral original reliability review 001 | **Not present as a standalone file on the PR #3 head or checked review branches.** | The review was received and its six findings are summarized/cross-checked in GPT cross-check 002, but the original report artifact is not archived in this repository snapshot. Do not link to a nonexistent `MISTRAL_REVIEW_001.md` or claim it is included. |
| GPT current-head G0 recheck | [GPT_G0_CURRENT_HEAD_RECHECK_001.md](reviews/gpt/GPT_G0_CURRENT_HEAD_RECHECK_001.md) | Exact source SHA 7564244; static recheck. |
| GPT reliability fix plan 001 | [GPT_RELIABILITY_FIX_PLAN_001.md](reviews/gpt/GPT_RELIABILITY_FIX_PLAN_001.md) | Draft design only; original design baseline 7c4d09; content blob SHA above. |
| Claude design-review task 001 | [CLAUDE_DESIGN_REVIEW_TASK_001.md](reviews/claude/CLAUDE_DESIGN_REVIEW_TASK_001.md) | Read-only assignment; source 7564244; design blob 275b42; preferred report branch `ai-review/claude-design-review-001`. |
| Mistral design-review task 001 | [MISTRAL_DESIGN_REVIEW_TASK_001.md](reviews/mistral/MISTRAL_DESIGN_REVIEW_TASK_001.md) | Read-only Android reliability assignment; same source/design refs; preferred report branch `ai-review/mistral-design-review-001`. |

## G0 result at current code SHA 7564244

The static recheck confirms findings 001, 002, 003, 004 and 006 as source-level P2 concerns. Finding 005 remains an evidence-semantics limitation; current user-facing wording is conservative. No P0/P1 issue or demonstrated authorization bypass was established by this recheck.

A green CI/instrumentation run confirms automated checks for the exact SHA; it does not dynamically close the source findings or establish OnePlus 9 Pro / crDroid Android 17 behavior.

## G1 — independent design-review gate

Claude and Mistral have separate read-only task briefs. Each must independently inspect source SHA 7564244 and the exact GPT plan blob 275b42, must not read the other reviewer's conclusions before submitting, and may write only its assigned report on its own review branch. No production implementation is authorized by these task briefs. GPT reconciles both reports; consequential policy decisions remain with the user.

## Validation and device boundary

- Android CI run `51922255971`: success for exact source SHA `7564244...`.
- API 35 AOSP ATD instrumentation run `51922255968`: success for the same exact SHA.
- These are automated/emulator results, not OnePlus 9 Pro physical-device evidence.
- Full physical chat → review/approval → launch → foreground observation → user-feedback journey remains unverified on the target phone.
