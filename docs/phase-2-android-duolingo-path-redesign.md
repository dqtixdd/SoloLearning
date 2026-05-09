# Phase 2 Android Path Redesign — Duolingo-style Principles

**Task:** #45  
**Date:** 2026-05-03  
**Status:** implementation-guiding spec

## User feedback addressed

- Buttons need obvious mobile feedback: glow/ripple/press state so users know taps registered.
- Physical phone testing feels slow because backend URL is emulator-only (`10.0.2.2`) and unavailable from a phone.
- Choosing a learning track currently jumps to a rank display that feels useless because there is nothing meaningful to click.
- Quest pages should not be long scrolling documents; they should be staged learning steps.

## Design direction

Use a Duolingo-like path model without copying brand/art:

1. **One obvious next action**
   - The current lesson node glows and is tappable.
   - A primary `Start Next Lesson` action always opens the next current lesson.

2. **Path nodes instead of dead rank text**
   - Completed nodes: check state, tap explains already cleared.
   - Current node: glowing/tappable, opens staged quest flow.
   - Locked nodes: tap gives a short reason, not silence.
   - Gated nodes: tap explains challenge gate requirement.

3. **Staged quest flow**
   - Stage 1: Briefing
   - Stage 2: Action
   - Stage 3: Verification
   - No long scroll page for a single quest.

4. **Immediate feedback**
   - Buttons use Android ripple/state feedback plus glow stroke and press scale.
   - Cards/nav items react to taps and either navigate or explain locked state.

5. **Offline phone-test mode**
   - Demo APK should not wait on unreachable backend.
   - Backend-connected builds can disable offline mode later.

## Acceptance criteria

- Selecting a learning track moves to a meaningful path screen.
- At least the current lesson node is tappable and opens the quest stage flow.
- Locked/gated nodes give visible feedback/explanation.
- Quest flow is stage-based, not one long scroll.
- Buttons visibly glow/ripple/press on touch.
- APK builds with `./gradlew :app:assembleDebug`.
