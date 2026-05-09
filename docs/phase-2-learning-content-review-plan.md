# Phase 2 Learning Content Review Plan

**Task:** #40 `Learning content review plan and seed curriculum`  
**Owner:** codex  
**Date:** 2026-05-03  
**Status:** ready for review  
**Inputs:**
- `docs/dotnet-angular-learning-content-proposal.md`
- `docs/learning-progression-system-requirements.md`
- Current base-loop backend/config scaffold under `backend/SoftwareEdu.Api` and `config/progression`

## 1. Purpose

Define how the C#/.NET + Angular learning path should be reviewed, sliced, and seeded after the base progression loop exists.

The content proposal gives a useful curriculum direction, but it is still a **draft**. The full lesson body, quizzes/question sets, exercises, challenge gates, answer keys, rubrics, and remediation material are **not fully reviewed yet**. They should not be treated as production-ready curriculum.

For MVP implementation, content should stay intentionally small: enough seed data to exercise the loop, prove UI/backend integration, and validate progression mechanics. A complete curriculum/question bank is partly outside the first implementation slice and should become its own content-quality workstream.

## 2. Product/content principles

1. **Teach through verified practice.** XP should come from knowledge checks, coding exercises, challenge gates, or project milestones — not passive reading.
2. **Keep the first path coherent.** The C#/.NET + Angular path should build one cumulative full-stack project rather than isolated toy examples.
3. **Separate content quality from platform plumbing.** Backend/frontend should support stable content IDs, versions, rewards, and completion events before the team commits to a large reviewed curriculum.
4. **Prefer small reviewable batches.** Seed one rank/module at a time so content can be checked for accuracy, tone, difficulty, and verification fit.
5. **Make failure useful.** Exercises and gates need bounded weakness categories and remediation links, not vague “wrong answer” feedback.

## 3. Curriculum structure to review

Use the proposed path as the long-range map:

- Rank 0 / onboarding: environment setup and frontend/backend mental model
- Rank E: C# fundamentals
- Rank D: .NET Web API basics
- Rank C: EF Core persistence
- Rank C+: Angular fundamentals
- Rank B: Angular + API integration
- Rank B+: authentication and learner-specific progression
- Rank A: testing, quality, reliability
- Rank A+: deployment and production basics

For each rank, content review should confirm:

- learning goal and prerequisite assumptions
- lesson list and order
- mission/exercise types
- expected learner output
- verification method
- XP/reward mapping
- skill/attribute mapping
- challenge gate readiness criteria
- remediation content for common failures

## 4. Question sets and exercises

Question sets and exercises should be authored as versioned content attached to stable IDs:

```text
learningPathId → rankId → moduleId → lessonId → exerciseId/questionSetId → rewardId/skillId
```

Recommended review dimensions:

- **Correctness:** technically accurate for modern C#, .NET 8+/ASP.NET Core, Angular standalone components, TypeScript, and selected persistence stack.
- **Difficulty fit:** beginner-friendly but not trivial; one clear objective per exercise.
- **Verification fit:** answer can be checked through bounded choices, expected API/UI behavior, tests, or explicit rubric.
- **No unsafe capture:** do not store raw code/free-text answers in analytics; store result enums, score bands, content IDs, and attempt metadata.
- **Remediation mapping:** each failed concept maps to 1–3 review actions.

Initial exercise types:

- multiple-choice / multi-select knowledge checks
- short structured matching/classification questions
- local coding tasks with checklist-style verification
- API behavior tasks checked by route/status/response shape
- Angular UI tasks checked by visible state or component route behavior
- challenge gates combining several prior concepts

## 5. Challenge gates

Challenge gates are the mastery checkpoints that unlock the next rank/module. They should be reviewed separately from normal lessons because they define progression truth.

Each gate should include:

- `gateId`, path/rank/module references, and content version
- prerequisites: missions/exercises, minimum XP, required skills, optional streak state
- learner-facing objective and expected output
- verification method and pass/fail thresholds
- retry rules and XP cap behavior
- remediation categories and recommended missions
- unlocks/rewards on pass

MVP can keep gates lightweight or defer most gate flows until after the base loop is stable. If gates are strict blockers, the UI/backend must clearly show locked state and remaining prerequisites.

## 6. Seed MVP content boundary

The current backend seed is intentionally tiny:

- path: `fullstack-dotnet-angular`
- rank: `rank-e-onboarding`
- module: `module-orientation`
- mission: `mission-meet-your-stack`
- reward: `reward-first-stack-map` (`+40 XP`)
- skill: `skill-dotnet-api-basics`
- challenge gates: empty for now

This is the right boundary for the first platform slice. It proves:

1. learner selects a path
2. backend assigns a first mission
3. Angular can display dashboard/mission detail
4. learner starts/completes a mission
5. backend awards XP/reward/skill progress
6. frontend refreshes visible progress
7. analytics/outbox records authoritative progression events

Do **not** expand to a full curriculum before the base loop is validated. The next seed batch should be small:

- 2–3 onboarding lessons/missions
- 2–3 C# fundamentals checks/exercises
- 1 .NET API basics mission
- 1 Angular dashboard basics mission
- optional first integration challenge gate after API/UI completion works end-to-end

## 7. Connection to base-loop UI/backend

The learning content model should plug into the existing base loop rather than create a parallel system.

Backend/config responsibilities:

- load versioned path/mission/reward/skill/gate config from `config/progression`
- validate references between path, rank, module, lesson, exercise, reward, skill, and gate IDs
- assign missions from active path state
- accept completion only through configured verification methods
- award XP/rewards server-side
- emit safe analytics/outbox events after accepted mutations

Angular responsibilities:

- path selection page reads `GET /api/learning-paths`
- dashboard reads `GET /api/learners/me/dashboard`
- mission detail reads `GET /api/learners/me/missions/{missionId}`
- mission flow calls start/complete endpoints
- UI displays lesson/mission instructions, objective, reward, progress, next action, and remediation state
- UI does not calculate authoritative XP/rank/unlocks locally

Content responsibilities:

- provide reviewed display copy and instructions
- define checks/exercises/gates using stable IDs
- map each item to rewards, skills, concepts, and remediation
- maintain content version history so analytics and learner records remain interpretable

## 8. Review workflow

Recommended workflow for each content batch:

1. **Draft:** content author creates lesson summaries, question sets, exercises, expected outputs, and rewards.
2. **Technical review:** .NET/Angular reviewer checks correctness, current best practices, and terminology.
3. **Instructional review:** reviewer checks clarity, progression, cognitive load, hints, and remediation.
4. **Product review:** confirm tone, difficulty, reward pacing, and fit with MVP goals.
5. **Implementation mapping:** convert approved items into config/content files with stable IDs and version.
6. **QA pass:** test assignment, display, completion, rewards, analytics, failure/retry, and no-PII tracking.
7. **Release note:** record content version, included modules, known gaps, and deferred question/gate sets.

## 9. Suggested follow-up tasks

- Create a versioned content schema for lessons, question sets, exercises, and challenge-gate rubrics.
- Add reference validation across lesson/exercise/gate IDs in the progression config catalog.
- Draft the first reviewed seed batch for onboarding + C# fundamentals.
- Design QA test cases for content display, completion, reward mapping, and remediation.
- Decide whether first challenge gate is strict blocker or soft recommendation for MVP.

## 10. Review readiness

This plan is ready for review. It intentionally does **not** claim the curriculum itself is reviewed or production-ready. It defines the boundary and workflow needed to turn the draft C#/.NET + Angular path into seed MVP content after the base learning loop is validated.
