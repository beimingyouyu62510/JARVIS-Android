# GPT Independent Cross-check — Claude Review 001

## Metadata

- Reviewer: GPT (coordinator's independent verification)
- Date: 2026-12-26
- Repository: https://github.com/beimingyouyu62510/JARVIS-Android
- Exact source audited: `7c4d09ace2aab20b3b7e71683b975952daee2124`
- Claude source report: [CLAUDE_REVIEW_001.md](../claude/CLAUDE_REVIEW_001.md)
- Scope: independently cross-check Claude's findings against source at the pinned SHA and the exact-SHA validation context. This is not a new full-repository audit.

## Executive result

Claude's report is substantially useful. The three P2 findings are supported by the pinned source, with one important qualification: P2-03's cited line numbers do not match the file at the pinned SHA, but the underlying persistence-failure path is reproducible from the actual control flow and is a valid defect.

The three P3 findings are also supported, with documentation status now partly changed by the preparation branch:
- The diagnostic response contains an escaped backslash-n rather than a newline.
- AI approval ticket expiry uses wall-clock time while the sensitive-action registry uses monotonic elapsed time.
- At the audited SHA, the collaboration protocol does not yet describe Claude; the preparation branch now adds that role. The stale `PRODUCT_GAPS.md` wording remains to be corrected.

No current authorization bypass or P0/P1 exploit is established by this cross-check. Claude's D1 is a valid structural-hardening concern, not a demonstrated current exploit: the actual AI review UI path supplies a typed ticket, but the coordinator API permits an ordinary READ_ONLY command without an AI ticket and cannot independently infer whether that command originated from AI or direct user intent.

## Finding-by-finding disposition

### CLAUDE-001-P2-01 — CI test fixture calls unmocked SystemClock

**Disposition: CONFIRMED. Priority: first fix.**

At the pinned SHA:
- `SensitiveActionApprovalRegistry.kt` defaults `nowMillis` to `SystemClock::elapsedRealtime`.
- `AuthorizedCapabilityGateTest.sensitiveLogCaptureRequiresOperationBoundApprovalProof` constructs `SensitiveActionApprovalRegistry("gate-test")` without injecting a clock.
- The test calls `registry.issue(...)`; `issue()` calls `cleanupExpired()`, which calls the default Android clock.
- The Broker fixture separately uses the test's synthetic `now`, but the two clock values are not compared. Claude is correct that the earlier “clock mismatch” explanation is not the root cause.

The Android local-test stub for `SystemClock.elapsedRealtime()` throws “not mocked”, which explains the exact-SHA JVM test failure. This is a test-fixture defect, not evidence that production approval expiry is broken.

**Minimal fix:** inject `nowMillis = { now }` into this registry fixture (and ensure any other JVM tests constructing it use an injected clock). Keep all proof-binding and confirmation assertions. Then run full exact-head Android CI and instrumentation.

### CLAUDE-001-P2-02 — AI proposal approval expires during first-use Usage Access flow

**Disposition: CONFIRMED. Priority: after CI baseline.**

At the pinned SHA:
- `MainActivity.kt` issues the AI approval ticket in the positive “Approve and continue” callback (line 853).
- The first-use Usage Access prompt stores the approval context (around line 909).
- The settings handoff retains it while the user leaves the app; the post-settings confirmation path uses it later.
- `AiProposalApprovalRegistry` has a 60,000 ms ticket TTL and expires it during `bind()`.

Therefore a user can explicitly approve a proposal, spend more than 60 seconds reading the privacy explanation or granting Usage Access, then return and receive `AI_APPROVAL_INVALID` rather than a clear reapproval path. This fails closed; it is a usability/continuity defect, not an authorization bypass.

**Recommendation:** preserve the short-lived one-shot security boundary unless the user explicitly approves a TTL policy change. On expiry, show a clear explanation that the prior approval expired and nothing was launched, then present the exact validated proposal for a fresh explicit confirmation that mints a new ticket. Do not silently refresh or extend the old ticket. Add an instrumentation test that holds the first-use/settings path beyond TTL, confirms no dispatch, then verifies that only a fresh explicit confirmation can proceed.

### CLAUDE-001-P2-03 — persistence failure can escape from coordinator rejection

**Disposition: CONFIRMED, with corrected source references. Priority: high, after P2-01.**

Claude's reported line numbers `AuthorizedTaskCoordinator.kt:301–307` and `:314` do not match the file length/content at the pinned SHA. The control-flow defect itself is present.

At the pinned SHA:
- `AuthorizedTaskCoordinator.authorizeExisting()` catches exceptions from authorization / durable transition work.
- Its catch block calls `reject(taskId, ...)`.
- `reject()` revokes task proofs, then calls `lifecycle.cancel(taskId)` if the task remains `VALIDATING`.
- `TaskLifecycleCoordinator.cancel()` first calls `persistTransition(... CANCELLED ...)`; it does not catch a storage exception.
- If the original failure was a durable write failure and the store continues failing, the cleanup write throws too. That second exception escapes the coordinator instead of returning `AuthorizedTaskStartResult.Rejected`.
- The durable snapshot can remain `VALIDATING`; because the RUNNING write-ahead write failed, dispatch is still blocked. On process recovery, pre-dispatch VALIDATING work is cancelled rather than replayed.

This is fail-closed with respect to dispatch, but it violates the coordinator's result contract and may crash the caller if invoked on the main thread. The precise crash behavior depends on the call thread and is not claimed as device-reproduced.

**Recommendation:** make cleanup-write failure an explicit runtime fault/result. Do not claim the task was durably cancelled if the write failed. Preserve the last durable snapshot, ensure the in-memory task cannot be dispatched again in the current process, log/record the persistence fault, and return a bounded Rejected result. Add a fault-injection test where task creation reaches VALIDATING, the RUNNING write fails, and the subsequent CANCELLED write also fails; assert no dispatch, no uncaught exception, accurate durable state, and safe recovery.

Also audit the early cancellation calls in `createAndAuthorize()` (for unavailable registry / failed ticket binding), because they occur outside the main authorization try/catch.

### CLAUDE-001-P3-01 — diagnostic reply displays literal `\n`

**Disposition: CONFIRMED. Low-cost cleanup.**

At `MainActivity.kt:2042`, the diagnostic reply prefix contains an escaped backslash followed by n, so the user sees the literal characters rather than a line break. Replace with a newline escape and add or adjust a focused formatting assertion if the message formatter is testable.

### CLAUDE-001-P3-02 — AI approval TTL uses wall-clock time

**Disposition: CONFIRMED. Bundle with P2-02.**

At `AiTaskPlanning.kt:157–159`, `AiProposalApprovalRegistry` defaults to `System.currentTimeMillis`; the sensitive approval registry uses `SystemClock.elapsedRealtime`. Wall-clock changes can lengthen or shorten the AI ticket's effective lifetime. Use a monotonic clock for expiry and inject the clock in JVM tests. This does not require changing the 60-second TTL value.

### CLAUDE-001-P3-03 — collaboration and product-gap documentation stale

**Disposition: PARTIALLY CONFIRMED / PARTIALLY ADDRESSED.**

- At the audited source SHA, `docs/process/AI_COLLABORATION_PROTOCOL.md` describes ChatGPT and Grok but not Claude. The preparation commit `5bf5a91583e7cc2bcc49b7a177a3728c54ba01d3` now adds Claude's independent-review role and the shared review workspace. This resolves the collaboration-protocol part on the preparation branch, not on the original pinned product branch.
- `PRODUCT_GAPS.md` still describes `createAndAuthorize` as hardcoding `approveSensitiveAction=false`, an API shape that no longer exists at the pinned SHA. The broader provenance/risk-taxonomy concern remains relevant, but that sentence must be rewritten to describe the actual optional `aiProposalApproval` typed context and the fact that READ_ONLY commands can be authorized without a proof because the coordinator cannot infer command origin from the command object alone.

Do not erase the underlying design concern while correcting the stale description.

## Design observation D1 — optional AI provenance

**Disposition: VALID STRUCTURAL RISK; NOT A DEMONSTRATED CURRENT BYPASS.**

The actual MainActivity AI proposal review callback issues and passes a typed approval context. The coordinator binds and consumes it when supplied. However, `aiProposalApproval` is optional, and the command object does not itself carry a trusted origin. Since the currently allowlisted `app.launch` and `android.settings.open` capabilities are READ_ONLY, the same coordinator can authorize them without a proof.

This does not demonstrate that the model can invoke the coordinator or bypass the actual UI callback today. It does mean future call sites could accidentally lose the AI approval context while still dispatching a READ_ONLY capability.

**Recommendation:** before expanding AI capability scope or changing risk classifications, add a typed command origin / invocation context at the trusted app boundary. Ensure an AI-originated command cannot be downgraded to a direct-user command by omitting an optional parameter. Add a negative integration test for AI-origin command without proof and preserve direct-user navigation behavior. This is a design/security-hardening task; do not change policy in the current CI-fix batch.

## H1 — Root probe freshness / timing

**Disposition: UNVERIFIED DEVICE-DEPENDENT RISK.**

The reported local synthetic test demonstrates that two slow probes can make earlier evidence stale under the five-second Broker freshness requirement. It does not establish that the actual KernelSU Next probe on the OnePlus 9 Pro exceeds the budget. Record probe timestamps/durations during the planned physical-device workflow before changing the freshness window or Root-probe sequence. Do not relax freshness based only on the synthetic example.

## AI UI-to-dispatch instrumentation gap

**Disposition: VALID TEST GAP.**

The JVM tests cover registry and coordinator behavior, but a unit-level coordinator test is not an Activity test of the actual positive review callback through first-use Usage Access / post-settings confirmation and final dispatch. Add focused instrumentation coverage for:
- positive AI review → fresh ticket → dispatch once;
- cancel / replacement / Activity recreation → no dispatch;
- ticket expiry during first-use or settings handoff → no dispatch and clear reapproval prompt;
- no fresh click means no new approval.

## Recommended work order

1. Fix P2-01 by injecting the test clock; run exact-head unit tests, Android CI and instrumentation.
2. Fix P2-03 with explicit persistence-failure handling and fault-injection regression tests.
3. Fix P2-02 UX and P3-02 monotonic expiry together, without extending the TTL or silently refreshing approval.
4. Add AI review / Usage Access / settings handoff instrumentation tests and close the provenance gap before expanding AI capabilities.
5. Correct stale `PRODUCT_GAPS.md` wording and fix the diagnostic newline in the same documentation/cleanup batch.
6. When the user can operate the phone, measure actual Root probe durations and run the integrated OnePlus 9 Pro app-launch workflow.

## Scope limitations

This cross-check inspected the reported source paths and current validation records. It did not perform a new full Gradle build, download CI artifacts, run a physical device, or re-audit every subsystem Claude listed as out of scope. No production code, security policy, permission, AI allowlist or TTL policy was changed by this review.
