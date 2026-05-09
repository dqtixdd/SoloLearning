# Phase 2 Mobile APK Visual Direction

**Goal:** mobile Android APK, not web app. The app should feel like a motivating Solo Leveling-style learning system while staying original, readable, and production-safe.

## User clarification

The purpose is to match a Solo Leveling-inspired theme so users feel pulled back into the app. Current web-style mockups are off-target.

## Visual direction

Use the references as mood only, not as copied IP:

- dark/navy sci-fi background
- cyan/blue glowing system-window panels
- quest modal energy: “Daily Quest”, “Goals”, “Reward”, “Penalty/Retry”
- stats/skills cards with rank, XP, streak, attributes
- thin neon borders, corner ornaments, glass panels
- subtle RPG/Hunter language adapted to software learning
- high contrast and readable text

Avoid:

- copying Solo Leveling characters, logos, exact frames, or exact layouts
- tiny desktop-like text
- web dashboard grids
- overflowing/overlapping text
- panels outside safe areas

## Mobile APK constraints

Design target:

- Android phone frame around 390 × 844 px
- safe top/bottom areas
- one-column flow
- 16–20 px base padding
- 44–56 px minimum touch targets
- text wraps inside cards; no fixed-height text traps
- primary CTA always visible or clearly reachable
- bottom navigation or system-menu pattern suitable for phone use

## Required revised screens

1. Onboarding / path selection as a “System Awakening” screen
2. Daily quest dashboard with next coding mission
3. Mission detail / quest info panel
4. Skills/stats progression screen
5. Reward / completion modal
6. Retry/remediation state that feels encouraging, not punitive

## Copy/theme guidance

Examples:

- “Daily Quest: Build your API foundation”
- “Goal: Complete the health-check endpoint”
- “Reward: +40 XP · API Basics unlocked”
- “Rank E — Novice Developer”
- “System Notice: Your streak is protected today”

Tone: motivating, game-like, but still clear for learners.

## Stronger visual target from user

The user explicitly wants the UI to look close in spirit to the provided Solo Leveling/System references:

- notification/system modal style
- quest-info panel with cyan glow and ornamental corners
- character/stat/skill HUD energy translated into original app UI
- dark blue-black glass surfaces
- neon cyan borders and dividers
- compact but readable RPG labels

This should be treated as the primary visual direction for the next mockup pass, while preserving originality and mobile usability.

## 2026-05-03 user refinement

- Background should be more explicitly system-like/cyber: dark blue digital grid, floating rectangles/lines, horizon glow, subtle sci-fi interface depth.
- Start flow must clearly let learners choose what to learn, e.g. C#/.NET and Angular tracks.
- After choosing a track/path, the learner should see an interactive roadmap from Rank E through Rank S.
- The roadmap should show locked/unlocked ranks, current rank, modules/missions, challenge gates, and rewards.
- Learning content/question sets are a separate content-quality stream. For MVP, implement the base structure and seed/sample content; reviewed curriculum/question banks can be added after the base loop is working.
