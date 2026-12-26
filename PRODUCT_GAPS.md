# JARVIS-Android — Current Product Gaps

> **Purpose:** concise product-outcome register. This file tracks what the user can reliably accomplish, not the full engineering incident diary. Detailed implementation history, source traces, design contracts and exact validation records belong in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md); current work and blockers belong in [HANDOFF.md](HANDOFF.md); durable architectural constraints belong in the [ADR index](docs/decisions/README.md).

> **Evidence baseline:** source SHA `7564244c6e3369510d211aa45e550d16e6e61434`; Android CI run `51922255971` and API 35 AOSP ATD instrumentation run `51922255968` passed for that exact SHA. These results do not establish OnePlus 9 Pro / crDroid Android 17 physical-device acceptance.

## Status legend

- **[ ] Not complete:** implementation, required test evidence, or the stated acceptance gate is missing.
- **[~] Partially complete:** implementation or automated evidence exists, but a material acceptance gate remains (for example, physical-device validation or a complete user journey).
- **[x] Complete for the stated scope:** implementation and its relevant automated checks passed at an identified exact SHA. This does not imply physical-device certification or a broader feature than the item describes.

Priority (P0–P3) describes product sequencing, not implementation status. Emulator, physical-device and user-journey evidence must remain separate.

## P0 — First real user workflow: app launch

- [~] **Resolve the requested app safely:** exact launcher-label matching, package deduplication, ambiguity/missing-launch-intent rejection and package-identity revalidation have automated coverage. The current exact-SHA CI/emulator suite passes; OEM launcher behavior on the target phone remains unverified.
- [~] **Explain Usage Access and obtain a separate user choice:** the first-use flow explains why foreground observation needs special access. The user can decline verification and continue with dispatch-only behavior; declining must not be treated as action approval.
- [~] **Handle the Settings round-trip safely:** returning from Android Settings requires a fresh confirmation. Cancel/no-consent paths do not launch; Activity/process interruption does not replay the old command.
- [~] **Report foreground evidence honestly:** API 35 AOSP ATD tests cover positive and unavailable observation behavior. The positive system-event test uses the system HOME package; integrated observation of a user-selected target app on the OnePlus 9 Pro remains unverified. Foreground entry is not proof of in-app task completion.
- [ ] **OnePlus 9 Pro / crDroid Android 17 integrated run:** exercise target resolution, first-use consent, Settings round-trip, launch, foreground observation, cancellation and recovery on the actual device. Emulator evidence is not a substitute.
- [ ] **Complete a task inside a target app:** opening an app is only navigation. A real in-app workflow needs a selected supported app, explicit action scope, least-privilege authorization, independent postcondition evidence, cancellation and truthful recovery. Do not enable broad Accessibility automation as a shortcut.

## P1 — Approval and execution policy

- [x] **Typed approval provenance for the current narrow proposal paths:** AI proposal review and sensitive broker-challenge approval use separate, process-local, one-shot proof flows bound to the relevant request/task/step/capability/arguments (and challenge where applicable). Usage Access consent remains observation consent only. Current exact-SHA CI and API 35 instrumentation passed for the source baseline above. Detailed design, code-path and regression evidence is in DEVELOPMENT_STATE.md.
- [ ] **Confirm the product risk classification for external navigation:** Settings/app launch are currently registered as READ_ONLY even though they dispatch external Android intents. Before changing risk levels or adding state-changing capabilities, explicitly decide whether direct low-impact user navigation may remain prompt-light while AI-suggested navigation requires review, and define the boundary for reversible/sensitive actions. Keep the existing allowlist and behavior unchanged until that decision is recorded. This is a product-policy decision, not evidence of a current authorization bypass.

## P1 — Task and transcript lifecycle

- [x] **No replay after interruption:** executable proposals/commands are not restored from process state; unresolved dispatched work remains attention-required; a fresh user instruction creates a new task identity. JVM/API 35 regression coverage and exact-SHA CI are green.
- [~] **Physical process-death assurance:** automated repository/runtime tests cover conservative recovery and fresh-runtime behavior, but abrupt OS process-kill timing and OEM lifecycle pressure on the target phone remain a separate device-validation gate.

## P2 — User experience and maintainability

- [ ] **Target-device UI acceptance:** review typography (115% first-install default; 90–140% range), Chinese/English clipping, row collisions, composer overlap, navigation truncation, keyboard behavior, visual hierarchy, contrast, scrolling, insets and adaptive launcher icon on OnePlus 9 Pro.
- [ ] **Focused maintainability work:** MainActivity remains a large integration class. Defer broad extraction until the first app-launch workflow is stable; then split only along demonstrated responsibilities with focused tests.

## P3 — Deferred product and release work

- [ ] **License decision:** repository has no LICENSE. Choose one with the product owner; do not infer reuse rights from public visibility.
- [ ] **Second real daily workflow:** select only after the first app-launch path and its evidence boundary are stable.
- [ ] **Semantic completion verification:** app foreground entry does not prove that a message was sent, a ride was booked, a purchase completed or any other in-app goal was achieved.
- [ ] **Memory and validated experience:** the product vision is local-first, but no general memory/learning engine is claimed as implemented.
- [ ] **Voice and wake word:** remain later, separately gated work; voice must not become the only interaction path.
- [ ] **Release reproducibility and CI maintenance:** Gradle Wrapper, signing/release discipline and action/deprecation maintenance remain separate release-engineering work.

## Explicit non-goals for the current milestone

- No broad MainActivity rewrite, framework migration, dashboard, generic agent framework or extra management layer.
- No expansion of Root authority, Accessibility service/workflow, background sensing, or AI capability allowlist.
- No persistent executable-command replay or automatic retry of uncertain side effects.
- No claim that emulator CI proves physical-device compatibility or that app launch completes an in-app task.

## Where engineering detail lives

- Current source baseline, blockers and next action: [HANDOFF.md](HANDOFF.md).
- Detailed source review, approval-provenance design/implementation history, lifecycle traces and exact-SHA validation: [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md).
- Long-form chronological audit findings: [PROJECT_AUDIT.md](PROJECT_AUDIT.md).
- Durable decision constraints: [docs/decisions/README.md](docs/decisions/README.md).
- Current documentation and complexity governance: [documentation audit](docs/audits/DOCUMENTATION_AUDIT_2026-12-26.md).

This register intentionally avoids copying full engineering findings or chronological validation logs. When an item changes, update its concise product status here and record detailed evidence once in the engineering record.
