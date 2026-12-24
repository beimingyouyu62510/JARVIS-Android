# JARVIS visual system — Liquid Glass direction

- Status: first implementation committed for build validation; device visual review pending.
- Reference: Apple's Liquid Glass language, adapted to Android rather than copied.
- Brand baseline: dark-first, technology cyan accent, system-following language, optional light theme.
- No external UI dependency is introduced. Existing programmatic Android views and minSdk 26 remain supported.

## Visual principles

1. **Layered glass, not flat panels:** translucent cool-blue surfaces, thin pale borders, restrained highlights, soft gradients and large radii.
2. **Depth with restraint:** a deep navy atmospheric background, floating header and bottom navigation, clear elevation hierarchy; avoid excessive neon, glow or blur.
3. **Readable first:** strong text contrast, stable spacing, scalable text, selectable diagnostic output and bilingual copy remain intact.
4. **One visual language:** cards, quick actions, composer, chat bubbles and navigation share the same surface vocabulary; cyan is reserved for active/interactive emphasis.
5. **Icon as a brand mark:** centered J monogram, orbital ring and cyan glint; adaptive icon background is separate from foreground so Android launchers can mask it correctly.

## Tokens

| Token | Dark | Light |
|---|---|---|
| Canvas | deep navy gradient | cool mist gradient |
| Glass surface | translucent navy-blue | translucent white-blue |
| Border | low-alpha ice cyan | low-alpha cool blue |
| Active | technology cyan | technology cyan |
| Text | ice white / muted blue-gray | ink / slate |

## Platform and performance rules

- API 26–30 use gradient + alpha + stroke as a graceful glass approximation.
- Do not claim true backdrop blur. The first pass deliberately avoids screenshot-based blur and API-31-only RenderEffect so the same design remains stable on older devices.
- Keep the view tree light; no new runtime dependency, continuous animation, GPU-heavy shader or background polling.
- Preserve the dark theme and current accent/language settings. Light theme remains supported.
- Accessibility: do not encode state by color alone; keep labels and text content. Keep touch targets close to or above 48dp.

## Acceptance checklist

- [ ] Android Lint and Debug APK build pass.
- [ ] Header, home cards, conversation, composer, quick actions, logs, settings and navigation use consistent glass styling.
- [ ] Adaptive launcher icon previews correctly in circle, squircle and teardrop masks.
- [ ] OnePlus 9 Pro visual check: text legibility, status/navigation bars, scrolling, keyboard/composer and bottom navigation.
- [ ] Check dark and light themes and font scaling; no clipped Chinese/English labels.


## Typography and readability baseline — 2026-12-25

- Default in-app text scale is 115% for first installs; an explicit saved user choice is preserved.
- The font-size control offers 90%, 100%, 110%, 115%, 120%, 130% and 140%.
- Shared text sizing raises former micro-labels (9–11sp) to a readable baseline before applying the user's scale. Status chips, navigation, composer, chat, quick actions, diagnostic output and logs use the same sizing helper.
- TextView sizes remain in Android scaled pixels, so the operating-system accessibility font scale continues to apply. Avoid fixed-height text containers; preserve wrapping and scroll behavior.
- Review Chinese and English layouts at 115% and 140%, especially compact rows, status values, composer and bottom navigation. Do not shrink body text merely to fit a row; allow wrapping or revise the row layout.


## Conversation and keyboard layout — 2026-12-25

- The home screen uses a three-zone structure: compact brand/header, a vertically scrollable conversation/content region, and a persistent task composer anchored above bottom navigation.
- The composer is not part of the transcript ScrollView. It must remain visible while the IME is open; the activity uses `windowSoftInputMode="adjustResize"` and the secondary bottom tab bar hides while the keyboard is visible.
- The input grows from one line to at most four lines, then scrolls internally. The send target is a dedicated 48dp control. Sending clears the draft and dismisses the IME before refreshing the conversation.
- Logs and Settings screens hide the task composer; Home restores it. Navigation remains visible when the keyboard is closed.
- Avoid double-applying IME insets. If the app later migrates to Compose/edge-to-edge, use one consistent inset owner (Scaffold/PaddingValues or IME-aware container), not nested duplicate padding.
- Voice interaction is a first-class future mode, not a decorative microphone button. When speech recognition is implemented, the composer should switch states in place (idle / listening / transcribing / ready-to-send / sending / error), preserve a visible cancel/stop action, and never auto-execute a low-confidence transcript. Keep text input available as fallback.
- Future conversation content must support long assistant responses, task progress cards, permission/confirmation prompts, recoverable errors, attachments and playback controls without covering the composer. Transcript scroll position should follow new messages only when the user is already near the bottom; otherwise show a “new response” affordance.
- Device verification must cover Gboard and at least one alternate keyboard, gesture and 3-button navigation, portrait/landscape, 115% and 140% app font scales, long Chinese/English prompts, multiline drafts, keyboard open/close animation, and all three tabs.


## Unified assistant conversation MVP — 2026-12-25

- Product direction: one continuous conversation surface is the primary home experience. Text input, voice input/output, task progress, approval and outcome messages belong to the same interaction flow.
- Home is conversation-first: remove the oversized system overview, duplicated device-tools panel and separate latest-diagnostic panel from the primary path. Keep local-core/AI mode as compact status, recovery attention visible, and contextual suggestions only for a new conversation.
- Text remains the always-available fallback. Speech input uses Android's system `RecognizerIntent` handoff; recognized speech is placed in the composer as an editable draft and is never auto-submitted. This avoids adding a direct microphone permission or background recording service in this MVP.
- Assistant replies expose optional on-device TextToSpeech playback. Speech output is user-triggered, can be interrupted by starting voice input, and degrades to text when no TTS engine is ready.
- Remote AI proposals are rendered as inline conversation approval cards with explicit Cancel and Approve actions. Approval still flows through the existing local capability/authorization/task-lifecycle checks; no model response can bypass them.
- Capability dispatch adds a conversational progress update. Existing dispatch/verification outcomes and diagnostic completions remain assistant messages, including explicit wording when the destination action cannot be verified.
- This is an interaction MVP, not a full voice agent: no wake word, continuous listening, streaming transcription, full-duplex interruption, persistent conversation database, or multi-step agent plan is included. These require separate lifecycle, privacy, battery and safety design.
- Follow-up acceptance: keyboard/IME visibility, voice recognition cancellation/no-result/provider missing, transcript editing before send, TTS missing/unsupported locale, long responses, inline approval/cancel, Root task cancellation/completion, rotation/process recreation and accessibility font scaling.


## Minimal conversation home — user direction, 2026-12-25

- The Home tab is an intelligent interaction surface, not a system dashboard. Its primary content is the conversation transcript and contextual task interaction only.
- Remove persistent system-health summaries, device-tool grids, diagnostic panels, redundant status cards and decorative content from the Home content path. Diagnostics, logs and settings remain in their dedicated destinations.
- Keep the composer persistently accessible and visually integrated with the transcript. Text and voice entry are peers in one composer; voice recognition remains an editable draft before send.
- Use a quiet hierarchy: compact JARVIS identity/status, readable conversation bubbles, inline approval/progress/result elements only when relevant, and a restrained empty state for a new conversation.
- Polish spacing, typography, contrast, bubble width, icon consistency, touch targets and keyboard transitions. Preserve dark-first navy/glass surfaces and restrained cyan emphasis; avoid excessive glow, oversized hero areas and decorative cards.
- Acceptance: on first launch the user can immediately understand where to speak/type; during an active conversation, no unrelated system information competes with messages or task feedback; long conversations keep the composer reachable.


## Conversation-only Home refinement — 2026-12-25

- Home no longer repeats local-core/cloud-AI status badges or version labels; the brand header is intentionally compact.
- Remove the separate greeting dashboard, conversation section label, transcript glass container and starter-action list. The transcript itself is the primary canvas; a short welcome appears only when the conversation is empty.
- Preserve safety-critical storage warnings, unresolved-task recovery, pending AI approval and active-task cancellation because these are directly relevant to the interaction and appear only when needed.
- Keep diagnostics and settings exclusively in their dedicated tabs. Do not add static device information or feature shortcuts to Home.
- Composer remains fixed at the bottom; all conversation content scrolls independently above it.
