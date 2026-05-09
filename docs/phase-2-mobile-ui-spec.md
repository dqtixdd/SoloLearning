# Phase 2 Mobile APK UI Spec — Duolingo-Friendly Progression App

**Task:** #38 `Redo Phase 2 mobile APK UI mockups`  
**Owner:** ux-designer / main completion assist  
**Date:** 2026-05-03  
**Phase:** Phase 2 — Mobile UI redesign  
**Status:** ready for review  
**Related docs:**
- `docs/phase-2-ui-ux-mockup-spec.md`
- `docs/phase-2-angular-prototype-notes.md`
- `docs/phase-1-wrap-up-review.md`

## 1. Goal

Replace the earlier web-style mockups with **mobile-first Android APK frames**. The visual direction remains Duolingo-like: approachable, playful, low-friction, obvious next action, visible progress, friendly remediation, and no guilt-heavy dark patterns.

The mobile UI must look like a native app screen first, not a desktop layout squeezed into a phone.

## 2. Target frame and safe areas

- Reference device: Pixel 7-ish Android phone
- Frame size for review assets: **390 × 844px**
- Status bar safe area: **24dp top**
- Navigation/home indicator safe area: **48dp bottom**
- Content safe width: 24px side margins minimum
- Scroll behavior: vertical-only; no horizontal overflow
- Bottom CTA / nav must stay above the Android nav bar

## 3. Typography and spacing rules

- Minimum body text: **16sp**
- Small labels: 13–14sp only for metadata, never primary instructions
- Line height: ~1.4–1.5
- No overlapping text; cards must grow vertically instead of clipping
- Primary heading: 24–28sp, rounded/playful weight
- Tap targets: **minimum 48 × 48dp**
- Minimum spacing between interactive targets: **8dp**
- Cards: 16–20px padding, 16–24px vertical gap

## 4. Mobile visual system

### Palette

- Background: `#F4F7FF`
- Surface/card: `#FFFFFF`
- Primary CTA blue: `#2D5BFF`
- Growth green: `#40C463`
- Reward gold: `#FFC94A`
- Text primary: `#172033`
- Text secondary: `#637083`
- Soft danger/remediation: `#FF6B6B`
- Soft border: `#E4E9F5`

### Shape and elevation

- App shell uses rounded top/bottom visual grouping only inside safe area.
- Cards: 22px radius.
- Primary CTA: pill button, 18–24px radius.
- Bottom navigation: floating rounded pill/card above nav safe area.
- Shadows are soft and shallow; avoid dense dashboard feel.

## 5. Required mobile screens

### 5.1 Home / next mission

Purpose: answer “what do I do next?” immediately.

Must include:

- status bar-safe top header
- greeting / path label
- compact rank + streak + XP summary
- large XP progress card
- one dominant “next mission” card
- one primary CTA, e.g. `Start Mission`
- compact secondary actions: Skills, Profile, Gates
- bottom navigation or tab affordance

Acceptance criteria:

- Main CTA visible without scrolling on 390×844.
- No more than one primary CTA above the fold.
- Mission card text wraps cleanly; no clipped objective text.
- Rank/streak/XP indicators are visible but not visually louder than the next mission.

### 5.2 Mission detail

Purpose: explain completion criteria without walls of text.

Must include:

- mission title
- rank/difficulty chip
- concise objective
- checklist of required actions
- reward preview
- verification note: `manual_dev_seed — demo only`
- sticky bottom CTA above nav safe area

Acceptance criteria:

- Checklist rows have 48dp height or enough spacing for touch.
- CTA never overlaps nav bar.
- Verification copy is legible and not hidden in tiny text.

### 5.3 Reward / progress feedback

Purpose: celebrate verified completion without trapping the learner.

Must include:

- `+XP` reward moment
- level/skill unlock if applicable
- continue button
- optional next mission preview
- dismiss/continue path

Acceptance criteria:

- Reward modal fits within 390×844 without clipping.
- Animation guidance is optional/skippable.
- Copy remains encouraging and short.

### 5.4 Friendly remediation

Purpose: help after failure without shame.

Must include:

- “Almost there” style headline
- 1–3 remediation actions
- retry CTA
- reduced retry XP note if applicable

Acceptance criteria:

- No “failed” scolding tone.
- Remediation actions are readable and tappable.
- Retry CTA is clear but does not pressure the learner.

## 6. Android implementation guidance

- Build layouts from mobile breakpoints first; desktop/tablet can adapt later.
- Keep all major screens inside vertical scroll containers.
- Use CSS/Angular layout equivalents that avoid absolute positioning for text-heavy cards.
- Respect safe area insets if packaged into a WebView/Capacitor-style APK:
  - `padding-top: env(safe-area-inset-top)` where applicable
  - bottom CTA/nav spacing must account for Android nav area
- Avoid hover-only affordances.
- Use `button`, `a`, or accessible role semantics for all tap targets.

## 7. Review assets created

- `attachments/phase-2-mobile-ui/mobile-frame.html`
- `attachments/phase-2-mobile-ui/home-screen.svg`

## 8. Relationship to previous UI work

Task #33 remains useful as the visual/product direction, but task #38 supersedes it for **APK/mobile review framing**. Future prototype screenshots should use phone-sized frames and Android-safe layout constraints.
