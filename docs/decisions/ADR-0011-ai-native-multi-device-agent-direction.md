# ADR-0011: Open, user-controlled multi-device agent direction

- Status: Accepted
- Date: 2026-12-24

## Context

The product discussion reviewed the growing market for AI-enhanced phones, agentic mobile interfaces, AI-native OS experiments and integrated device ecosystems. Large platform vendors have structural advantages in operating-system integration, models, distribution and hardware ecosystems. JARVIS cannot realistically win by copying a complete vendor OS, training a frontier model or matching a large company's feature count.

However, an open Android-first agent can pursue a different value proposition: user choice, Root-aware but bounded system capabilities, model/provider independence, local-first privacy, verifiable execution and eventual interoperability across user-selected devices.

## Decision

1. Position JARVIS as an **open, user-controlled personal agent layer**, not merely a Root command launcher or a clone of a vendor AI assistant.
2. Treat Android as the first host and execution surface, not the permanent product boundary.
3. Add cross-device interoperability to the long-term architecture: shared goal/task coordination may span devices, but every device retains an independent capability registry, permission broker, verifier, audit trail and recovery boundary.
4. Require explicit opt-in and scope for shared memory/context. No device inherits another device's Root authority, grants or credentials.
5. Preserve model independence: models may interpret and propose typed capability calls, but code-owned policy and per-device authorization remain authoritative.
6. Prioritize a trustworthy single-device end-to-end task loop before adding companion apps, wearables, vehicles, home integrations or multi-device orchestration.
7. Treat named products/projects discussed in the market review as a research watchlist, not as verified competitive claims. Revalidate specific product capabilities from primary sources before relying on them.

## Strategic differentiation hypotheses

- User choice across devices, providers and execution surfaces.
- Carefully scoped Root capabilities for advanced Android users.
- Reliable execution with independent state verification, cancellation, recovery and human handoff.
- Local-first privacy and explicit data-egress controls.
- Open, documented capability contracts that can be adapted to multiple devices.

These are hypotheses to validate with real users and working software, not established market advantages.

## Consequences

- The long-term vision and product-gap roadmap must explicitly include per-device execution boundaries and multi-device orchestration.
- No immediate scope expansion: V0.5.x/V0.6 reliability and task closure remain the highest priority.
- Future device adapters must declare compatibility, capabilities, privilege, data access, cancellation and verification semantics.
- Shared context must be user-controlled, revocable and separated from authorization.
- Competitive research should inform focused design choices, not trigger reactive feature copying.

## Validation

This is a product/architecture decision. It is validated through future design reviews and staged implementation, not by the current Android CI run. No multi-device feature is claimed as implemented.
