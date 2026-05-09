# Phase 1 UX Flow Design — Software Edu App (C#/.NET + Angular Path)

**Task:** #22 `Phase 1 UX/product flow design for learning progression MVP`  
**Owner:** ux-designer / main completion assist  
**Date:** 2026-05-02  
**Phase:** Phase 1 — Base Product Design  
**Status:** ready for review  
**Related docs:**
- `MASTERPLAN.md`
- `docs/learning-progression-system-requirements.md`
- `docs/dotnet-angular-learning-content-proposal.md`
- `docs/phase-1-backend-domain-design.md`
- `docs/phase-1-angular-api-design.md`
- `docs/phase-1-progression-event-dictionary.md`

## 1. Learner journey — MVP loop

The core MVP learner journey follows the progression loop:

1. **Onboarding:** learner selects the **Full-Stack Hunter / C# .NET + Angular** path in guest or account mode.
2. **Dashboard initialization:** app presents initial profile, e.g. Level 0, 0 XP, Rank E Candidate, and first 1–3 daily missions.
3. **Mission engagement:** learner selects a mission and completes verified actions such as coding exercise, quiz, API task, or UI task.
4. **Verification and reward:** backend validates completion, awards XP, updates rank/skills, and frontend shows reward feedback.
5. **Challenge gate:** after Rank E content, learner attempts the gate to unlock Rank D / the next progression tier.
6. **Retry/remediation:** failed gates show targeted remediation and allow retry after review without shaming language.

The UX should make the learner feel: “I know exactly what to do next, I can see myself getting stronger, and each learning action moves me forward.”

## 2. Screen list and key components

### 2.1 Onboarding / path selection

**Purpose:** help the learner choose a starting path and understand the progression fantasy without requiring heavy setup.

**Key components:**

- App intro / value proposition
- Path cards, with C#/.NET + Angular path highlighted
- Short path description: what the learner will build and unlock
- Skill level selector if needed: beginner, intermediate, advanced, unsure
- Guest mode or sign-in option, depending product decision
- Primary CTA: `Select Path`

**States:**

- Loading: brief loading state while fetching path configs
- Empty/unavailable: no paths configured
- Error: “Unable to load paths. Please try again.” with retry button

### 2.2 Learner dashboard — main screen

**Purpose:** show current status and the next best action.

**Key components:**

- Level/XP progress bar
- Current rank/tier
- Streak counter
- Active mission cards, ideally 1–3
- Quick links to skills/profile/challenge gates
- Mission reset timer or next refresh indicator
- Recent reward/activity feed

**States:**

- Empty/new learner: prompt to select a path
- Loading: skeleton loaders for profile and mission sections
- Error: “Failed to load progress. Tap to retry.” with cached/offline fallback if available

### 2.3 Mission list

**Purpose:** let learners browse active and completed missions without losing clarity.

**Key components:**

- Tabs: Active, Completed
- Mission cards showing title, objective, estimated time, reward XP, status
- Sort/filter by rank, difficulty, type
- Optional label for required vs optional/bonus missions

**States:**

- Empty: “No missions available — complete onboarding to get started.”
- Loading: skeleton mission cards
- Error: “Could not load missions. Check your connection.”

### 2.4 Mission detail

**Purpose:** explain exactly what completion means and why the mission matters.

**Key components:**

- Mission title and objective
- Required actions/checklist
- Estimated time and difficulty
- Reward preview
- `Start Mission` CTA
- Progress tracker
- Verification rule summary, e.g. “Pass the quiz with 80%+” or “Complete the API endpoint task.”

**States:**

- Loading: skeleton text/progress bar
- Error: “Mission content failed to load. Go back and try again.”
- In progress: progress tracker + resume CTA
- Completed: reward summary and next mission CTA

### 2.5 Reward feedback modal/toast

**Purpose:** make progress feel satisfying while staying tied to verified learning.

**Trigger:** only after backend-verified completion. No passive XP.

**Key components:**

- XP gain animation
- Level-up animation when applicable
- Rank promotion notification when applicable
- Skill unlocked badge when applicable
- Next mission prompt
- `Continue` CTA

**Behavior:**

- Appears immediately after verified completion response
- Dismissible after roughly 5 seconds or via CTA
- Should be celebratory but not noisy or manipulative

### 2.6 Challenge gate

**Purpose:** validate readiness before unlocking the next rank/module.

**Key components:**

- Gate title
- Prerequisite checklist
- Difficulty/rank label
- Reward preview
- `Attempt Gate` CTA, locked until prerequisites are met if strict gates are chosen
- Embedded quiz/coding/debugging/project milestone interface
- Remediation section after failure

**States:**

- Locked: unmet prerequisites highlighted
- Ready: prerequisites met, attempt CTA enabled
- Attempting: challenge interface active
- Failed: failed criteria, remediation links, retry button, capped retry rewards
- Passed: unlock confirmation, new rank/skill rewards

### 2.7 Skill unlock modal

**Purpose:** connect game-like rewards to real learning outcomes.

**Key components:**

- Skill name
- Short description
- Curriculum mapping
- Where the learner can apply it next
- `Got it` CTA

**Trigger:** automatically after mission/challenge completion that unlocks or upgrades a skill.

### 2.8 Learner profile

**Purpose:** provide a deeper progress history and durable sense of growth.

**Key components:**

- Level and total XP
- Current rank
- Streak history
- Unlocked skills list
- Completed missions count
- Path progress bar
- Recent rewards and challenge outcomes

**States:**

- Empty: guest/new user with no progress yet
- Loading: skeleton profile sections
- Error: “Failed to load profile data.”

## 3. Reward feedback logic

- **Server authority:** rewards appear only after backend completion/XP acceptance.
- **Anti-farming:** retry rewards should be capped, e.g. 50% of original XP value, subject to product decision.
- **Timing:** reward feedback appears immediately after completion response.
- **Contents:** XP gain, level/rank changes, skill unlocks, next mission recommendation.
- **Transparency:** learner can understand why they did or did not earn XP.
- **No shame language:** failed missions/gates should focus on next steps and remediation.

## 4. Challenge gate UX

- Show prerequisites before the learner attempts the gate, e.g. “Complete 3/5 Rank E missions.”
- If gates are strict, disabled CTA should explain what remains.
- If gates are soft, CTA can allow an attempt but warn about recommended preparation.
- Pass flow unlocks next rank/module and shows success screen.
- Fail flow highlights unmet criteria or weak areas, recommends 1–3 remediation lessons/missions, and enables retry after remediation.
- Retry behavior should align with backend idempotency and analytics duplicate-completion rules.

## 5. Implementation team notes

### Angular frontend

- Use standalone components and modern Angular patterns.
- Prefer signals for simple local MVP state; avoid NgRx until complexity warrants it.
- Build reusable loading, error, empty, and reward feedback components.
- Use `HttpClient` for API integration.
- Handle 401/403/409/429/500 errors gracefully.
- Reward feedback should be a shared modal/service triggered from verified completion responses.
- Frontend DTOs must include idempotency fields such as `clientRequestId` once the canonical API contract is finalized.

### Backend .NET

- Validate all completions server-side before awarding XP.
- Log XP transactions for auditability.
- Store progress, skills, rank, streak, and mission state in EF Core entities.
- Use an outbox for authoritative analytics events.
- Candidate endpoints to reconcile with API design:
  - `GET /api/learners/me/dashboard`
  - `GET /api/learners/me/profile`
  - `GET /api/learners/me/missions`
  - `POST /api/learners/me/missions/{missionId}/complete`
  - `POST /api/learners/me/challenges/{challengeId}/attempt`

### API

- Use a standardized error envelope, e.g. `{ "error": "message", "code": "ERROR_CODE" }`.
- Mission completion response should include XP awarded, new level/rank, unlocked skills, and duplicate/idempotent result status.
- Challenge attempt response should include pass/fail status, score or criteria summary, remediation IDs, rewards, and next unlock state.
- UX copy should never expose raw stack traces or unbounded backend errors.

## 6. Open questions

1. MVP guest mode or required account login?
2. Strict challenge gate blockers or soft recommendations?
3. Plain rank names, e.g. Novice/Apprentice, or game-flavored original terms?
4. Are streak freezes/grace days in MVP?
5. What is the first concrete project type, e.g. learning tracker, task manager, API dashboard?
6. Is Angular signals-only state enough for MVP, or do specific screens require RxJS streams/shared stores?
7. What exact duplicate completion behavior should the learner see after retry/reload?
8. Which UX events are MVP analytics versus later engagement telemetry?

## 7. Review notes

This UX flow closes the missing Phase 1 UX artifact gap called out in the early and final design reviews, but it still needs reconciliation with:

- canonical backend/frontend API contract
- analytics event dictionary and emitter ownership
- idempotency/duplicate completion behavior
- progression rule schema decisions
- final rank naming and gate strictness product decisions
