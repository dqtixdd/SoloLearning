# Phase 2 UI/UX Visual Mockup Spec — Software Edu App

**Task:** #33 `Phase 2 UI/UX visual mockups for Duolingo-friendly progression app`  
**Owner:** ux-designer / main completion assist  
**Date:** 2026-05-02  
**Phase:** Phase 2 — Base Implementation  
**Status:** ready for Codex prototype/screenshots  
**Related docs:**
- `MASTERPLAN.md`
- `docs/phase-1-wrap-up-review.md`
- `docs/phase-1-ux-flow-design.md`
- `docs/phase-1-canonical-api-event-contract.md`
- `docs/phase-2-analytics-implementation-plan.md`

## 1. Visual style direction

Blend **Duolingo-friendly accessibility** — playful, low-friction, encouraging, habit-forming — with original **Learning System/RPG progression energy** — ranks, missions, XP, skill growth — without dark patterns or pressure-heavy streak mechanics.

The learner should understand the next action within a few seconds and feel encouraged even after failure.

### Color palette

- Primary: `#2D5BFF` — trustworthy blue for CTAs and progress bars
- Secondary: `#4CAF50` — growth green for success states and XP awards
- Accent: `#FFC107` — energetic yellow for rewards, rank badges, streak counters
- Background: `#F5F5F5` — light neutral surface
- Text: `#333333` primary, `#666666` secondary
- Error/remediation: `#F44336` used sparingly with friendly copy

### Typography

- Headers: rounded sans-serif such as **Nunito** for playful/game-like moments
- Body: clean sans-serif such as **Inter** for readable learning content
- Code snippets: **Roboto Mono** or equivalent monospace

### Component standards

- Rounded corners: 8–12px for cards, buttons, modals
- Subtle shadows for depth without clutter
- Consistent icon family for missions, skills, ranks, streaks
- Mobile-first responsive layout, 375px+ width and desktop-friendly scaling
- Large tap targets and obvious CTAs

## 2. Screen-by-screen mockups

### 2.1 Onboarding / path selection

**Purpose:** let learners choose the C#/.NET + Angular path with near-zero friction.

**Layout:**

- Full-screen header with app logo and tagline: “Level up your coding skills, one mission at a time.”
- Path card grid, initially focused on **Full-Stack Hunter — C#/.NET + Angular**
- Path card fields:
  - full-stack rocket/icon
  - title
  - short description: “Build a real learning tracker app from scratch. Master backend APIs and Angular frontend over ranked modules.”
  - estimated time / scope label
  - primary CTA: `Select Path`
- Guest mode option: “Try as guest — no account needed.”

**States:**

- Loading: skeleton path cards with subtle shimmer
- Empty: “No paths available yet — check back soon.” with refresh
- Error: “Oops, couldn’t load paths. Tap to retry.”

**Component hierarchy:**

`OnboardingContainer → AppHeader → PathCardGrid → PathCard → PathIcon / PathTitle / PathDescription / PathCTA → GuestToggle`

### 2.2 Learner dashboard / next action

**Purpose:** answer “what do I do now?” in under 5 seconds.

**Layout:**

- Top: level/XP progress bar and current rank badge, e.g. Rank E Candidate
- Streak + total XP summary
- Primary focus: 1–3 active mission cards, with the recommended mission visually dominant
- Secondary quick links: Skills, Profile, Challenge Gates
- Recent rewards feed

**Mission card content:**

- mission title and objective summary
- estimated time
- reward preview, e.g. `+50 XP`
- status: `Ready`, `In Progress`, `Completed`
- CTA: `Start Mission` or `Resume Mission`

**States:**

- Empty/new learner: “Select a path to get your first mission.”
- Loading: skeleton profile/mission/streak sections
- Error: “Couldn’t load your progress. Tap to retry.” with cached state if available

**Component hierarchy:**

`DashboardContainer → ProfileProgressHeader → StreakCounter → ActiveMissionList → MissionCard → MissionCTA → QuickLinksRow → RecentRewardsFeed`

### 2.3 Mission detail

**Purpose:** explain exactly what completion means and why the mission matters.

**Layout:**

- Mission title and rank badge
- Objective, e.g. “Build a GET /api/health endpoint in your .NET API.”
- Required action checklist:
  - create controller
  - add GET method
  - return 200 OK with status message
- Estimated time and difficulty
- Reward preview, e.g. `+50 XP`, `+5 C# Fundamentals`
- Primary CTA: `Start Mission`, `Resume`, or `Mark Complete`
- Verification rule explanation: “Completion verified by manual dev seed — MVP/demo only.”

**States:**

- Loading: skeleton title/objective/checklist
- Error: “Mission content failed to load. Go back and try again.”
- In progress: visible checklist progress and resume CTA
- Completed: reward summary and `Next Mission` CTA

**Component hierarchy:**

`MissionDetailContainer → MissionHeader → ObjectiveSection → ActionChecklist → MissionMetadata → RewardPreview → MissionCTA`

### 2.4 Reward feedback

**Purpose:** celebrate verified progress with satisfying, dismissible feedback.

**Trigger:** only after backend-verified completion; no passive XP.

**Layout:**

- Centered modal or prominent toast
- Bouncing `+50 XP` number
- Level-up line if applicable
- Skill unlock badge if applicable
- Primary CTA: `Continue`
- Optional next mission prompt after dismiss

**Behavior:**

- Dismissible at any time
- Auto-dismiss after ~5 seconds if appropriate
- No manipulative confetti overload
- Fast enough not to block the learning loop

**Component hierarchy:**

`RewardModal → XPGainAnimation → LevelUpNotification → SkillUnlockBadge → ContinueCTA`

### 2.5 Friendly remediation/error states

**Purpose:** guide learners after failure without shame language.

**Layout:**

- Header: “Almost there — let’s review a few things.”
- Weak area summary, e.g. “Review: C# controller structure, HTTP GET methods.”
- 1–3 remediation recommendations
- Retry CTA: `Try Again`
- Retry reward note: “Retry awards reduced XP to keep progress fair.”

**General copy:**

- Connection error: “Looks like you’re offline. Your progress is safe; try again when reconnected.”
- Duplicate completion: “You already completed this mission. Check your dashboard for the next one.”
- Verification failure: “We couldn’t verify that yet. Review the checklist and try again.”

**Component hierarchy:**

`RemediationPanel → FailureHeader → WeakAreaSummary → RemediationList → RetryCTA`

### 2.6 Learner profile / progress

**Purpose:** show durable growth across levels, skills, missions, and streaks.

**Layout:**

- Level, total XP, current rank badge
- Weekly streak history with flame icons
- Skill badge grid: C# Fundamentals, APIs, Angular Components, etc.
- Completed mission count
- Challenge gate status/history, if enabled later
- Path progress bar, e.g. “Rank E → 60% complete”

**States:**

- New learner: “Complete your first mission to unlock skills and progress.”
- Loading: skeleton profile sections
- Error: “Couldn’t load your profile. Tap to retry.”

**Component hierarchy:**

`ProfileContainer → ProfileHeader → StreakHistory → SkillsGrid → MissionHistory → PathProgressBar`

## 3. Mobile and desktop considerations

- Mobile first: design for 375px width before desktop.
- Dashboard should keep the recommended mission above the fold on mobile.
- Cards stack vertically on mobile and use a two-column layout on desktop.
- Primary CTA should be full-width on mobile, right-aligned/contained on desktop.
- Reward modal should fit small screens without clipping.
- Keep mission detail readable without excessive scrolling.

## 4. Accessibility and UX quality bar

- Maintain WCAG-friendly contrast for text/buttons.
- Use semantic headings and button labels.
- Do not rely on color alone for states.
- Animations should be subtle and skippable/reducible.
- Copy should be encouraging, not guilt-heavy.
- Streaks should be motivating but not punitive.
- Error messages should say what to do next.

## 5. Prototype guidance for Codex

Build a static/clickable HTML/CSS or Angular prototype with four review surfaces:

1. onboarding/path selection
2. dashboard / next action
3. mission detail
4. reward + remediation states

Prototype should demonstrate:

- Duolingo-like friendliness and obvious next action
- original learning progression/rank/mission energy
- verified XP only after backend acceptance
- `manual_dev_seed` shown as demo/internal verification method
- locked/deferred challenge gate status rather than full challenge implementation
- responsive layout basics

Expected deliverables:

- prototype source under `prototypes/phase-2-ui/`
- review assets under `attachments/phase-2-ui/`
- notes doc under `docs/phase-2-angular-prototype-notes.md`

## 6. Acceptance criteria

- Onboarding makes path selection obvious and low-friction.
- Dashboard clearly shows the next recommended mission.
- Mission detail explains objective, completion criteria, reward, and verification.
- Reward feedback appears celebratory but dismissible.
- Remediation states are friendly and actionable.
- Visual hierarchy works on mobile and desktop.
- No dark-pattern copy, shaming, or pressure-heavy streak messaging.
- Prototype guidance is specific enough for Codex/frontend to render reviewable mockups.

## 7. Open decisions

- Final app name/logo treatment.
- Whether rank labels use “Rank E Candidate” style or softer plain-language equivalents.
- Exact first mission content and checklist.
- Whether streak display is included in the very first implementation slice.
- How much animation is acceptable for the first prototype.
