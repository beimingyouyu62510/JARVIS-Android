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
