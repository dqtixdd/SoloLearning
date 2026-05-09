# Phase 1 Backend Domain Design — Progression System

**Task:** #23 `Phase 1 backend design for .NET progression domain model`  
**Owner:** backend-dev  
**Date:** 2026-05-02  
**Status:** ready for review  
**Related docs:** `MASTERPLAN.md`, `docs/learning-progression-system-requirements.md`, `docs/dotnet-angular-learning-content-proposal.md`, `docs/analytics-discovery-handoff.md`

## 1. Scope and assumptions

This design defines the Phase 1 backend domain/data model for the MVP progression loop:

> learner selects the C#/.NET + Angular path → backend assigns a first mission → learner completes a verified learning task → XP/reward is granted once → profile progress updates → analytics event is emitted.

Assumptions:
- Target platform is web Angular + ASP.NET Core API.
- MVP may run with a demo/guest learner before full authentication is added.
- Progression is server-authoritative for XP, mission completion, unlocks, and challenge gate state.
- Passive content views do not grant major XP.
- Progression rules are configurable/versioned data, not hard-coded application logic.
- Curriculum entities use stable IDs and content versions for analytics and content migrations.

Out of scope for Phase 1: full admin UI, advanced adaptive personalization, advanced anti-cheat, and full auth details beyond learner ownership boundaries.

## 2. Domain model overview

Separate mostly-static curriculum/rule configuration from learner-specific progression state.

### Configuration/content entities

| Entity | Purpose |
| --- | --- |
| `LearningPath` | Top-level curriculum path, e.g. C#/.NET + Angular. |
| `Rank` | Ordered tier/module grouping, e.g. Onboarding, C# Fundamentals, Web API Basics. |
| `Module` | Curriculum unit within a path/rank. |
| `Lesson` | Learning content metadata. |
| `Exercise` | Verified practice item, quiz, coding task, or objective validation unit. |
| `MissionTemplate` | Configurable mission definition used to assign learner missions. |
| `ChallengeGate` | Mastery check that unlocks ranks/modules/skills/rewards. |
| `SkillDefinition` | Real competency, e.g. C#, API Design, Angular Components. |
| `AttributeDefinition` | Aggregate growth dimension, e.g. Problem Solving, Code Fluency. |
| `RewardDefinition` | Configured reward bundle: XP, badge/title, unlock, skill progress. |
| `ProgressionRuleSet` | Versioned XP thresholds, rank thresholds, prerequisites, retry caps. |

### Learner-state entities

| Entity | Purpose |
| --- | --- |
| `Learner` | Account/demo identity owner. |
| `LearnerProfile` | Current level, XP, rank, streak, active path, summary state. |
| `LearnerPathEnrollment` | Enrollment in a path and path-specific current rank/module. |
| `LearnerMission` | Assigned mission instance with lifecycle state. |
| `LearnerLessonProgress` | Per-lesson state. |
| `LearnerExerciseAttempt` | Attempt records and bounded result metadata. |
| `LearnerChallengeAttempt` | Gate attempts, pass/fail state, remediation categories. |
| `LearnerSkillProgress` | Skill unlock/level/progress state. |
| `LearnerAttributeScore` | Derived/awarded attribute state. |
| `XpTransaction` | Immutable XP ledger with reason, source, idempotency key, rule version. |
| `LearnerReward` | Awarded reward history for profile/recent rewards UI. |
| `UnlockState` | Generalized unlock ledger for modules, ranks, skills, missions, badges. |
| `StreakState` | Meaningful-action streak and grace/freeze state. |
| `OutboxEvent` | Reliable analytics/integration event dispatch. |

## 3. Core entity shape

### 3.1 Learner and profile

```csharp
public sealed class Learner
{
    public Guid Id { get; set; }
    public string DisplayName { get; set; } = "Learner";
    public LearnerType Type { get; set; } // Guest, Registered, InternalTest
    public DateTimeOffset CreatedAt { get; set; }
}

public sealed class LearnerProfile
{
    public Guid LearnerId { get; set; }
    public int Level { get; set; }
    public int TotalXp { get; set; }
    public int CurrentLevelXp { get; set; }
    public int XpToNextLevel { get; set; }
    public Guid? ActiveLearningPathId { get; set; }
    public Guid? CurrentRankId { get; set; }
    public int CurrentStreakDays { get; set; }
    public DateOnly? LastMeaningfulActionDate { get; set; }
    public DateTimeOffset UpdatedAt { get; set; }
}
```

`TotalXp` should be derived from `XpTransaction` but denormalized for fast dashboard reads. `DisplayName` must not be sent to analytics unless privacy rules explicitly allow it.

### 3.2 Curriculum

```csharp
public sealed class LearningPath
{
    public Guid Id { get; set; }
    public string StableKey { get; set; } = default!; // dotnet-angular-fullstack
    public string Title { get; set; } = default!;
    public string Description { get; set; } = default!;
    public string ContentVersion { get; set; } = default!;
    public bool IsActive { get; set; }
}

public sealed class Rank
{
    public Guid Id { get; set; }
    public Guid LearningPathId { get; set; }
    public string StableKey { get; set; } = default!;
    public string Name { get; set; } = default!;
    public int SortOrder { get; set; }
    public int MinimumXp { get; set; }
}

public sealed class Module
{
    public Guid Id { get; set; }
    public Guid LearningPathId { get; set; }
    public Guid RankId { get; set; }
    public string StableKey { get; set; } = default!;
    public string Title { get; set; } = default!;
    public int SortOrder { get; set; }
    public Guid? ChallengeGateId { get; set; }
}

public sealed class Lesson
{
    public Guid Id { get; set; }
    public Guid ModuleId { get; set; }
    public string StableKey { get; set; } = default!;
    public string Title { get; set; } = default!;
    public LessonType Type { get; set; } // Text, Video, Lab, ProjectStep
    public int EstimatedMinutes { get; set; }
    public int SortOrder { get; set; }
}

public sealed class Exercise
{
    public Guid Id { get; set; }
    public Guid LessonId { get; set; }
    public string StableKey { get; set; } = default!;
    public ExerciseType Type { get; set; } // Quiz, CodingTask, ApiCheck, UiCheck
    public string Title { get; set; } = default!;
    public int MaxAttemptsForFullReward { get; set; }
    public int SortOrder { get; set; }
}
```

### 3.3 Missions

```csharp
public sealed class MissionTemplate
{
    public Guid Id { get; set; }
    public Guid LearningPathId { get; set; }
    public Guid? ModuleId { get; set; }
    public Guid? LessonId { get; set; }
    public Guid? ExerciseId { get; set; }
    public string StableKey { get; set; } = default!;
    public string Title { get; set; } = default!;
    public string Objective { get; set; } = default!;
    public MissionKind Kind { get; set; } // Required, Daily, Bonus, Remediation, ChallengePrep
    public MissionDifficulty Difficulty { get; set; }
    public int EstimatedMinutes { get; set; }
    public Guid RewardDefinitionId { get; set; }
    public string PrerequisiteExpressionJson { get; set; } = "{}";
    public bool IsActive { get; set; }
}

public sealed class LearnerMission
{
    public Guid Id { get; set; }
    public Guid LearnerId { get; set; }
    public Guid MissionTemplateId { get; set; }
    public MissionStatus Status { get; set; } // Assigned, Started, Completed, Expired, Skipped
    public DateOnly AssignedForDate { get; set; }
    public DateTimeOffset AssignedAt { get; set; }
    public DateTimeOffset? StartedAt { get; set; }
    public DateTimeOffset? CompletedAt { get; set; }
    public Guid? CompletionExerciseAttemptId { get; set; }
    public string IdempotencyKey { get; set; } = default!;
}
```

Mission assignment should create 1–3 records based on active path, current module/rank, incomplete required missions, and remediation needs.

### 3.4 Skills, attributes, and rewards

```csharp
public sealed class SkillDefinition
{
    public Guid Id { get; set; }
    public string StableKey { get; set; } = default!;
    public string Name { get; set; } = default!;
    public string Description { get; set; } = default!;
    public string ContentVersion { get; set; } = default!;
}

public sealed class LearnerSkillProgress
{
    public Guid LearnerId { get; set; }
    public Guid SkillDefinitionId { get; set; }
    public SkillStatus Status { get; set; } // Locked, InProgress, Unlocked, Upgraded
    public int Level { get; set; }
    public int ProgressPoints { get; set; }
    public DateTimeOffset? UnlockedAt { get; set; }
}

public sealed class RewardDefinition
{
    public Guid Id { get; set; }
    public string StableKey { get; set; } = default!;
    public RewardKind Kind { get; set; } // Xp, Badge, Title, SkillUnlock, ModuleUnlock, RankUnlock, Bundle
    public int XpAmount { get; set; }
    public string PayloadJson { get; set; } = "{}";
    public string RuleVersion { get; set; } = default!;
}

public sealed class LearnerReward
{
    public Guid Id { get; set; }
    public Guid LearnerId { get; set; }
    public Guid RewardDefinitionId { get; set; }
    public Guid? SourceMissionId { get; set; }
    public Guid? SourceChallengeAttemptId { get; set; }
    public DateTimeOffset AwardedAt { get; set; }
    public string Summary { get; set; } = default!;
}
```

### 3.5 Challenge gates

```csharp
public sealed class ChallengeGate
{
    public Guid Id { get; set; }
    public Guid ModuleId { get; set; }
    public string StableKey { get; set; } = default!;
    public string Title { get; set; } = default!;
    public string PrerequisiteExpressionJson { get; set; } = "{}";
    public string PassCriteriaJson { get; set; } = "{}";
    public Guid RewardDefinitionId { get; set; }
    public int RetryCooldownMinutes { get; set; }
    public int MaxFullRewardAttempts { get; set; }
    public GateBehavior Behavior { get; set; } // StrictBlocker, SoftRecommendation
}

public sealed class LearnerChallengeAttempt
{
    public Guid Id { get; set; }
    public Guid LearnerId { get; set; }
    public Guid ChallengeGateId { get; set; }
    public int AttemptNumber { get; set; }
    public ChallengeResult Result { get; set; } // Started, Passed, Failed
    public decimal? ScorePercent { get; set; }
    public string WeakConceptsJson { get; set; } = "[]"; // bounded category IDs only
    public string RemediationMissionIdsJson { get; set; } = "[]";
    public DateTimeOffset StartedAt { get; set; }
    public DateTimeOffset? CompletedAt { get; set; }
}
```

## 4. EF Core schema proposal

Recommended tables:
- Configuration/content: `learning_paths`, `ranks`, `modules`, `lessons`, `exercises`, `mission_templates`, `challenge_gates`, `skill_definitions`, `attribute_definitions`, `reward_definitions`, `progression_rule_sets`.
- Learner state: `learners`, `learner_profiles`, `learner_path_enrollments`, `learner_missions`, `learner_lesson_progress`, `learner_exercise_attempts`, `learner_challenge_attempts`, `learner_skill_progress`, `learner_attribute_scores`, `xp_transactions`, `learner_rewards`, `unlock_states`, `streak_states`, `outbox_events`.
- Optional join/config tables: `mission_template_skills`, `reward_definition_items`, `gate_prerequisite_items` if JSON rules become too opaque.

Key constraints:
- `learning_paths(stable_key, content_version)` unique.
- `mission_templates(stable_key)` unique.
- `learner_profiles(learner_id)` primary/unique.
- `learner_missions(learner_id, mission_template_id, assigned_for_date)` unique.
- `xp_transactions(learner_id, idempotency_key)` unique.
- `learner_skill_progress(learner_id, skill_definition_id)` unique.
- `learner_path_enrollments(learner_id, learning_path_id)` unique.

Indexes:
- `learner_missions(learner_id, status, assigned_for_date)` for dashboard reads.
- `xp_transactions(learner_id, created_at)` for reward/history reads.
- `learner_exercise_attempts(learner_id, exercise_id, attempt_number)` for retry logic.
- `learner_challenge_attempts(learner_id, challenge_gate_id, attempt_number)` for gate status.
- `unlock_states(learner_id, unlock_type, target_id)` for access checks.
- `outbox_events(status, created_at)` for event dispatch.

Use JSON columns initially for prerequisite/pass/reward expressions because Phase 1 needs tuning flexibility. Keep JSON bounded and schema-validated in application code. Do not store raw code, free-text answers, raw stack traces, or PII in progression/analytics payloads.

## 5. Relationships

- `LearningPath` 1→many `Rank` and `Module`.
- `Rank` 1→many `Module`.
- `Module` 1→many `Lesson`.
- `Lesson` 1→many `Exercise`.
- `LearningPath`/`Module`/`Lesson`/`Exercise` 1→many `MissionTemplate` depending mission scope.
- `Module` 0/1→1 `ChallengeGate`.
- `MissionTemplate` many→many `SkillDefinition` via `mission_template_skills`.
- `RewardDefinition` references XP, unlocks, skills, badges, titles, or bundle items.
- `Learner` 1→1 `LearnerProfile`.
- `Learner` 1→many enrollments, missions, attempts, XP transactions, rewards, unlocks.
- `Learner` many→many `SkillDefinition` through `LearnerSkillProgress`.

## 6. Service boundaries

- `LearningPathService`: list paths, enroll learner, initialize profile/path/first missions.
- `MissionAssignmentService`: generate 1–3 daily missions, enforce no duplicate assignment.
- `MissionProgressService`: start/complete missions after verification, ensure idempotent completion.
- `ProgressionService`: apply rewards/rules, write XP transactions, update profile, level/rank, skills, attributes, streaks, unlocks.
- `ChallengeGateService`: evaluate prerequisites, process attempts, remediation, cooldowns, unlocks, capped retry rewards.
- `RuleEvaluationService`: evaluate bounded prerequisite/pass expressions from active rule set and validate rule definitions.
- `AnalyticsEventService`: publish sanitized events through an outbox pattern.
- `ProgressionQueryService`: read-optimized dashboard projection for Angular.

## 7. Progression rules approach

Use a versioned `ProgressionRuleSet` so XP/rank/gate behavior can evolve without rewriting historical meaning.

```csharp
public sealed class ProgressionRuleSet
{
    public Guid Id { get; set; }
    public string Version { get; set; } = default!; // 2026.05.mvp.1
    public DateTimeOffset EffectiveFrom { get; set; }
    public DateTimeOffset? EffectiveTo { get; set; }
    public string LevelThresholdsJson { get; set; } = default!;
    public string RankRulesJson { get; set; } = default!;
    public string RetryRulesJson { get; set; } = default!;
    public string StreakRulesJson { get; set; } = default!;
    public bool IsActive { get; set; }
}
```

Award XP only for verified actions: exercise pass, quiz completion with threshold, challenge gate pass, project milestone validation, or lesson completion paired with a knowledge/practice check. Every award creates one immutable `XpTransaction` with source type, source ID, rule version, idempotency key, and reason code.

MVP anti-farming rules:
- Duplicate mission completion never awards XP twice.
- Repeated attempts use capped/reduced XP after full-reward attempts.
- Failed attempts can generate remediation missions but not large XP.
- Passive view events do not grant major XP.
- Server decides rewards; Angular displays previews and results.

Gate behavior should be configurable as `StrictBlocker` or `SoftRecommendation`. Recommendation: support both in the model, start MVP with `StrictBlocker` for the one full-stack gate unless product chooses otherwise.

## 8. API endpoint outline

Final DTO details belong to the API contract task, but backend should support:

### Learning path and onboarding
- `GET /api/learning-paths`
- `POST /api/learners/{learnerId}/path-selection` with `{ learningPathId }`

### Dashboard/progression read model
- `GET /api/learners/{learnerId}/progression-dashboard`

### Missions
- `GET /api/learners/{learnerId}/missions?status=active`
- `POST /api/learners/{learnerId}/missions/assign-daily`
- `POST /api/learners/{learnerId}/missions/{missionId}/start`
- `POST /api/learners/{learnerId}/missions/{missionId}/complete` with `{ verificationType, exerciseAttemptId?, clientRequestId }`

### Lessons/exercises
- `POST /api/learners/{learnerId}/lessons/{lessonId}/start`
- `POST /api/learners/{learnerId}/lessons/{lessonId}/complete`
- `POST /api/learners/{learnerId}/exercises/{exerciseId}/attempts`

### Challenge gates
- `GET /api/learners/{learnerId}/challenge-gates/{gateId}/status`
- `POST /api/learners/{learnerId}/challenge-gates/{gateId}/start`
- `POST /api/learners/{learnerId}/challenge-gates/{gateId}/complete` with `{ result, scorePercent?, weakConceptIds[], clientRequestId }`

### Skills/rewards/history
- `GET /api/learners/{learnerId}/skills`
- `GET /api/learners/{learnerId}/rewards/recent`
- `GET /api/learners/{learnerId}/xp-transactions?limit=20`

Temporary admin/config endpoints, if needed, should be protected/internal-only: `POST /api/admin/progression-rules/validate`, development-only content seed endpoint.

## 9. Data validation

Entity validation:
- Stable keys use a predictable lowercase/kebab format.
- Content/rule versions are required for curriculum/rule configuration.
- XP amounts are non-negative except explicit admin adjustments.
- Estimated minutes are positive for missions/lessons/gates.
- Difficulty, mission kind, statuses, results, and reward kinds are enums/bounded values.
- Weak concepts reference known concept/skill IDs, never arbitrary free text.

State transition validation:
- Mission states: `Assigned → Started → Completed`; `Assigned/Started → Skipped/Expired` if allowed.
- Completed missions cannot be completed again.
- XP inserts are idempotent by `(learner_id, idempotency_key)`.
- Challenge completion requires a started attempt.
- Gate pass unlocks configured targets only once.
- Reward application, profile update, unlocks, and outbox events happen in one transaction.

API validation:
- Write endpoints that can be retried require `clientRequestId`.
- Route learner ID must match authenticated learner once auth exists.
- Completion payloads include IDs/bounded metadata, not raw code/free-text answers.
- Use ASP.NET Core `ProblemDetails` for validation errors.

Rule validation at startup/seed time:
- Referenced paths/modules/lessons/exercises/skills/rewards exist.
- Each mission has a valid reward definition.
- Gates have valid prerequisites/unlock targets.
- Rank/module order is acyclic and unique.
- XP thresholds are monotonic.

## 10. Persistence recommendation

Recommendation: SQLite for local MVP design, with a PostgreSQL-compatible EF Core model for the production path.

SQLite advantages for MVP:
- Simple local setup for a teaching app.
- Easy EF Core migrations.
- Low infrastructure burden.
- Good demo/dev fit.

Keep migration to PostgreSQL easy by using `Guid` IDs, UTC `DateTimeOffset`, avoiding provider-specific SQL in domain logic, keeping JSON behind application abstractions, and adding PostgreSQL CI before production realism matters.

If production realism is required immediately, PostgreSQL is the stronger long-term option. My suggested path: SQLite for MVP/dev, PostgreSQL for staging/production candidate once auth, multiple learners, and deployment are active.

## 11. Transaction and consistency model

Mission completion, XP awarding, reward creation, unlock updates, profile summary update, and analytics outbox insert should happen in one database transaction.

Recommended `CompleteMission` flow:
1. Load learner mission with template/reward.
2. Validate ownership and non-completed state.
3. Validate objective completion evidence.
4. Insert `XpTransaction` with idempotency key.
5. Insert `LearnerReward` records.
6. Update `LearnerProfile` summary.
7. Update skill/attribute/unlock/streak state.
8. Insert analytics `OutboxEvent` rows.
9. Commit.
10. Return updated progression summary and reward feedback.

Use optimistic concurrency tokens on `LearnerProfile` and unique XP idempotency constraints for duplicate completion safety.

## 12. Analytics handoff notes

Backend should enqueue sanitized events aligned with the analytics handoff:
- `select_learning_goal` / path selected
- `mission_assigned`
- `mission_started`
- `mission_completed`
- `xp_earned`
- `level_changed`
- `rank_changed`
- `skill_unlocked`
- `challenge_started`
- `challenge_passed`
- `challenge_failed`
- `remediation_recommended`
- `continue_streak` / `break_streak`

Properties should use IDs and bounded enums: `learning_path_id`, `module_id`, `lesson_id`, `exercise_id`, `mission_id`, `challenge_gate_id`, `skill_id`, `rank_id`, `content_version`, `rule_version`, `result`, `xp_amount`, `reward_kind`, `attempt_number`.

Do not include email/name/display name, raw code, free-text answers, raw stack traces, or private learner notes.

## 13. Handoff notes for Angular/API design

Angular/API contract should plan for:
- One dashboard read endpoint for MVP screens.
- Idempotent write actions with `clientRequestId` for double-click/retry safety.
- Reward feedback DTO returned immediately from mission/gate completion endpoints.
- Lock state DTOs: `isLocked`, `lockReason`, `remainingPrerequisites[]`.
- Mission DTOs: title/objective, status, estimated minutes, difficulty, reward preview, required/optional/remediation kind.
- Profile DTO: level, total XP, XP progress to next level, rank, streak, active path, recent rewards.
- Backend-owned XP calculations; frontend should display returned progress values.
- Remediation displayed as bounded categories and linked next missions, not raw failure diagnostics.

## 14. Open questions

1. Should MVP ship with demo/guest learner only, or include account/login from the start?
2. Should challenge gates be strict blockers for MVP, or soft recommendations with warnings?
3. Should rank names remain plain/productive, game-flavored original, or configurable per path?
4. Should the backend teach with minimal APIs or controllers? Recommendation: controllers for clearer domain separation unless the curriculum specifically teaches minimal APIs first.
5. Which analytics provider will consume outbox events?
6. Who authors progression rules initially: developers via seed JSON, content authors via files/CMS, or admin UI later?
7. Are coding exercise results evaluated locally/client-side in MVP, server-side, or manually marked complete?
8. Should SQLite be accepted for MVP, or should PostgreSQL be selected immediately for production realism?
9. What is the exact first challenge gate validation proof for the full-stack loop?

## 15. Phase 2 implementation sequencing recommendation

1. Create EF Core entities and DbContext for learner/profile/path/mission/reward/XP subset.
2. Seed one C#/.NET + Angular learning path, first rank/module, one lesson/exercise, one mission template, one reward definition, one rule set.
3. Implement path selection and first mission assignment.
4. Implement dashboard read model.
5. Implement mission start/complete with idempotent XP transaction and reward feedback.
6. Add outbox events for path selected, mission assigned/completed, XP earned.
7. Add challenge gate model after the basic mission loop works.
8. Add tests for duplicate completion, XP calculation, dashboard consistency, and locked/unlocked gate behavior.

## 16. Review checklist

Before implementation starts, reviewers should confirm:
- Entity set is small enough for MVP but extensible for gates/skills.
- XP awarding is idempotent and server-authoritative.
- Configuration/rules are versioned.
- Analytics privacy constraints are preserved.
- Angular has a simple read/write contract for the first loop.
- Persistence choice is approved.
