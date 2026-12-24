# ADR-0016: Exclude Root capabilities from initial AI planning

- Status: Accepted
- Date: 2026-12-24

## Context

The first AI proposal validator used a read-only risk classification as part of its acceptance policy. Several registered diagnostic capabilities are marked read-only while still requiring Root. Read-only describes the effect category; it does not mean the capability has no privilege boundary.

A model should not be the component that selects privileged diagnostic operations in the first user-facing AI increment. The existing authorization and execution layers remain authoritative, but the initial AI surface should be narrower still.

## Decision

1. The initial AI allowlist contains only `android.settings.open` and `app.launch`.
2. AI proposals are independently rejected if the registry definition has `requiresRoot = true`, even if a future allowlist edit accidentally includes that capability.
3. AI proposals must still pass the exact `CapabilityRegistry` argument schema and the existing read-only risk check.
4. Model output cannot select Root, shell commands, risk, permissions, execution routes, confidence, task identity or verification outcome.
5. Adding AI access to any Root capability requires a new explicit security review and ADR amendment; it is not a routine allowlist expansion.
6. This restriction does not remove existing user-initiated Root diagnostics from the application. It only excludes them from model-originated proposals.

## Consequences

- The first AI workflow can open Android Settings or launch a specifically named installed app after validation and explicit user review.
- Device reports, Root status and KernelSU module inspection remain outside AI proposal selection.
- The validator tests assert rejection of all currently registered Root capabilities.
- This is a defense-in-depth boundary, not a substitute for the normal authorization, lifecycle, adapter and verification controls.
