# Learning Progression System Requirements

**Task:** #20 `Define Solo Leveling learning-system requirements and user stories`  
**Owner:** codex  
**Date:** 2026-05-02  
**Phase:** requirements discovery → ready for product/design review

## 1. Product vision

Create an original, game-like learning system where a software learner feels guided by a personal progression engine: daily missions, challenge gates, visible growth, meaningful rewards, and unlockable mastery paths.

The experience should borrow the *structure* of action-RPG progression without copying protected names, art, characters, or lore. Product language should be original: **Learning System**, **Missions**, **Rank**, **Attributes**, **Skills**, **Challenge Gates**, **Rewards**, and **Mastery Paths**.

Desired learner feeling:

> “I know exactly what to do next, I can see myself getting stronger, and every completed learning loop moves my character/profile forward.”

Primary product outcome: increase activation and retention by turning the core learning loop — lesson → practice → feedback → progress — into a satisfying progression loop.

## 2. Core requirements by epic

### Epic A — Learner profile, rank, and progression

- Learners have a progression profile with level, XP, rank/tier, streak, completed missions, unlocked skills, and current path.
- XP is earned for verified learning actions, not passive screen views.
- Rank/tier reflects demonstrated progress across content, exercises, quizzes, and challenges.
- Progress must map back to real curriculum outcomes; game mechanics should support learning, not obscure it.
- The system should expose clear “next best action” guidance.

### Epic B — Daily missions and quests

- Learners receive daily missions aligned to their goal, skill level, and active learning path.
- Missions may include completing a lesson, passing an exercise, reviewing weak concepts, continuing a streak, or attempting a challenge gate.
- Missions have visible rewards before starting and clear completion states.
- Missions should reset on a predictable cadence and avoid punishing healthy breaks too harshly.
- The system should distinguish required progression missions from optional bonus missions.

### Epic C — Challenge gates and mastery checks

- Challenge gates unlock after prerequisite lessons/exercises are completed.
- Gates validate readiness through coding tasks, quizzes, debugging prompts, or project milestones.
- Passing a gate unlocks the next module, rank, skill, or challenge area.
- Failing a gate gives actionable feedback, recommended remediation, and a retry path.
- Gates should prevent superficial progression while remaining encouraging.

### Epic D — Skills, attributes, and rewards

- Skills represent real competencies, e.g. `Variables`, `Functions`, `Debugging`, `APIs`, `Data Modeling`, `Testing`.
- Attributes summarize learning dimensions, e.g. `Problem Solving`, `Code Fluency`, `Concept Mastery`, `Consistency`, `Debugging`.
- Rewards can include XP, badges/titles, cosmetic profile elements, unlocked missions, harder challenges, or skill upgrades.
- Rewards must be transparent and tied to learning value.
- Avoid pay-to-progress mechanics in learning-critical paths.

### Epic E — Feedback, analytics, and safety rails

- The system records progression events consistently with the analytics foundation in `docs/analytics-discovery-handoff.md`.
- Core tracked moments should include mission assignment/completion, XP earned, skill unlocked, rank changed, challenge started/passed/failed, streak continued/broken, and recommended remediation.
- Analytics must not capture PII, raw code contents, free-text answers, or sensitive learner data.
- Learners should understand why they earned or did not earn progress.
- System should include anti-gaming rules: no repeated XP farming from trivial actions, capped rewards for retries, and server-side validation for critical milestones if applicable.

## 3. User stories with acceptance criteria

### Story 1 — See my learning status

**As a learner,** I want to see my level, rank, XP, current mission, streak, and unlocked skills so I understand my current progress.

Acceptance criteria:
- Profile/progression screen shows level, XP progress to next level, rank/tier, streak, active path, and recent rewards.
- Each displayed progression element has a short explanation.
- Empty/new-user state explains how to earn the first progress.
- Progress shown is consistent with completed learning records.

### Story 2 — Receive daily missions

**As a learner,** I want a short list of daily missions so I know what to do next without planning my own study session.

Acceptance criteria:
- Learner sees 1–3 daily missions after onboarding or session start.
- Each mission shows title, objective, estimated time/difficulty, reward, and completion status.
- Missions are based on the learner’s active path, skill level, and recent progress.
- Completing the required objective marks the mission complete and grants the advertised reward once.

### Story 3 — Complete a verified learning loop

**As a learner,** I want XP only when I actually practice and receive feedback so my progress feels earned.

Acceptance criteria:
- XP is awarded for verified actions such as passing an exercise, completing a quiz, finishing a lesson with a knowledge check, or completing a challenge.
- Passive content views alone do not grant major XP.
- Reward feedback appears immediately after completion.
- Event tracking supports the activation milestone from the analytics handoff: onboarding → lesson start → exercise/knowledge check → feedback → first learning loop.

### Story 4 — Unlock a skill

**As a learner,** I want to unlock or upgrade skills when I prove competency so my profile reflects what I can actually do.

Acceptance criteria:
- Skill unlock requirements are visible before unlock.
- Skill unlock occurs only after required lessons/exercises/challenges are completed.
- Unlock confirmation explains what the skill means and where it applies next.
- Skills remain mapped to curriculum IDs/content versions for future analytics and curriculum updates.

### Story 5 — Attempt a challenge gate

**As a learner,** I want to take a challenge when I am ready so I can prove mastery and unlock the next stage.

Acceptance criteria:
- Challenge gate displays prerequisites, difficulty/rank, estimated time, reward, and retry rules.
- Gate is locked until prerequisites are met, with clear guidance on what remains.
- Passing the gate unlocks the configured next module/rank/reward.
- Failing the gate gives specific remediation recommendations and allows retry under defined rules.

### Story 6 — Recover after failure

**As a learner,** I want failure to guide me instead of discouraging me so I can keep improving.

Acceptance criteria:
- Failed exercises/challenges identify weak concepts using bounded categories, not shaming language.
- System recommends 1–3 remediation actions.
- Learner can retry after remediation.
- Retry rewards are capped or adjusted to prevent XP farming while still acknowledging improvement.

### Story 7 — Maintain a streak without unhealthy pressure

**As a learner,** I want streaks and daily goals to motivate me without making the app feel punitive.

Acceptance criteria:
- Streak rules are visible and simple.
- Completing at least one meaningful daily learning action can continue the streak.
- System supports a grace/freeze mechanic or low-pressure recovery option for missed days.
- Breaking a streak is framed constructively with a restart path.

### Story 8 — Admin/configure progression rules

**As a product/admin user,** I want progression rules to be configurable so the team can tune XP, missions, gates, and rewards without rewriting app logic every time.

Acceptance criteria:
- XP values, mission templates, gate prerequisites, rank thresholds, and reward definitions are represented as configurable data.
- Rules reference stable curriculum/content IDs and versions.
- Invalid rule configurations can be detected before release.
- Changes can be analytics-reviewed for impact on activation, retention, and curriculum health.

### Story 9 — Track progression analytics safely

**As a product team member,** I want progression events tracked safely so we can measure whether the system improves learning outcomes.

Acceptance criteria:
- Events follow the event naming/property guidance in `docs/analytics-discovery-handoff.md`.
- Events include relevant IDs such as learning path, module, lesson, exercise, mission, challenge, skill, rank, content version, result, and reward amount/category.
- Events exclude PII, raw code, free-text answers, and raw stack traces.
- Product can report activation, mission completion, challenge pass/fail, rank progression, streak continuation, and retention by cohort.

## 4. MVP vs later scope

### MVP scope

- Progression profile: level, XP, rank/tier, streak, active learning path, unlocked skills.
- XP and rank rules for core verified learning actions.
- Daily missions: 1–3 generated from active path and current progress.
- Basic rewards: XP, badges/titles, skill unlocks, next-module unlocks.
- Challenge gates for module completion/readiness.
- Failure feedback with remediation recommendations.
- Progression analytics event dictionary and instrumentation plan aligned with existing analytics handoff.
- Config-driven progression rules, even if initially stored simply.

### Later scope

- Personalized mission generation based on weak concepts and retention risk.
- Social/party/guild features, leaderboards, or peer challenges.
- Cosmetic profile customization and seasonal reward tracks.
- Adaptive difficulty and spaced-repetition scheduling.
- Narrative world map, dungeon-like challenge areas, or richer visual theming.
- AI tutor dialogue tied to progression state.
- Monetization experiments, if product direction supports them.
- Advanced anti-cheat, server-authoritative scoring, and abuse detection.

## 5. Open questions for user review

1. What is the first target platform: web, Android, iOS, or cross-platform?
2. What curriculum area should the first progression path cover: programming fundamentals, web development, backend, interview prep, or something else?
3. Should rank/tier names be plain product terms (`Novice`, `Apprentice`, `Practitioner`) or more game-flavored original terms?
4. How intense should the game feel: subtle productivity layer, strong RPG layer, or full themed experience?
5. Should challenge gates block progression, or should learners be allowed to skip ahead with warnings?
6. What failure tone is preferred: playful, coaching-focused, serious, or minimal?
7. Should streak freezes/grace days exist in MVP?
8. Who can configure progression rules initially: developers only, admin UI, or content authors via data files/CMS?
9. Is guest usage required, or does progression require an account from the start?
10. Are there monetization constraints that should affect rewards, unlocks, or progression pacing?

## 6. Recommended next design/implementation tasks and assignees

1. **Product review and scope decisions** — assignee: `main` / product owner  
   Review open questions, choose MVP tone/scope, and approve terminology.

2. **Progression data model and rule schema** — assignee: `codex` or `backend-dev`  
   Define entities for learner progression, XP transactions, missions, skills, ranks, gates, rewards, and rule versions.

3. **UX flow/wireframe pass** — assignee: `designer` if available, otherwise `frontend-dev`/`codex`  
   Design onboarding-to-first-mission, progression profile, mission list, reward feedback, and challenge gate screens.

4. **Analytics event dictionary for progression system** — assignee: `codex` / analytics owner  
   Extend `docs/analytics-discovery-handoff.md` into exact event definitions for progression and missions.

5. **MVP implementation slice** — assignee: target-platform developer once platform is confirmed  
   Implement profile state, XP awards for verified learning loop, daily missions, and basic reward feedback.

6. **QA/test design for progression loop** — assignee: `tester`  
   Validate onboarding → mission → lesson/exercise → feedback → XP/reward → analytics events, including failure/retry paths.

## Review readiness

This document is ready for main/user review. No implementation should start until the user confirms MVP tone, first curriculum path, platform target, and challenge-gate strictness.
