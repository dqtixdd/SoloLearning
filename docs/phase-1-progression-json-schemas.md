# Phase 1 Progression JSON Schema Design

**Task:** #29 `Phase 1 progression JSON schema design`  
**Owner:** backend-dev  
**Date:** 2026-05-02  
**Status:** ready for review; dashboard update blocked in sandbox  
**Related docs:** `MASTERPLAN.md`, `docs/learning-progression-system-requirements.md`, `docs/dotnet-angular-learning-content-proposal.md`, `docs/phase-1-backend-domain-design.md`, `docs/phase-1-angular-api-design.md`, `docs/phase-1-progression-event-dictionary.md`, `docs/phase-1-final-design-review.md`

## 1. Purpose

This document defines the Phase 1 JSON configuration approach for the progression system. It fills the final review gap around explicit rule schemas, bounded operators/enums, validation, backend evaluation, and extension strategy.

Direction from product/main: prefer **several small JSON files by functionality** instead of one giant blob. Backend owns rule loading/evaluation; Angular renders server-returned results and explanations only.

## 2. Design goals

- Keep progression rules configurable without scattering constants through C# services or Angular UI.
- Keep files small enough for content authors/developers to reason about independently.
- Make every file schema-versioned and validation-friendly.
- Use bounded enums/operators; do **not** evaluate arbitrary JavaScript/C# expressions.
- Use stable external IDs, content versions, and rule versions for analytics and migration safety.
- Support Phase 2’s seeded MVP loop while leaving clean extension points for gates, skills, streaks, rewards, and future authoring tools.

## 3. Proposed file layout

Recommended repository layout:

```text
config/progression/
  progression-manifest.json
  paths.json
  missions.json
  rewards.json
  xp-rules.json
  rank-rules.json
  skills.json
  challenge-gates.json
  streak-rules.json
schemas/progression/
  common.schema.json
  progression-manifest.schema.json
  paths.schema.json
  missions.schema.json
  rewards.schema.json
  xp-rules.schema.json
  rank-rules.schema.json
  skills.schema.json
  challenge-gates.schema.json
  streak-rules.schema.json
```

### 3.1 Manifest

Each functional file owns one domain family, but `progression-manifest.json` ties them together for a coherent release.

```json
{
  "$schema": "../../schemas/progression/progression-manifest.schema.json",
  "schemaVersion": "1.0.0",
  "ruleSetVersion": "2026.05.mvp.1",
  "contentVersion": "dotnet-angular-2026.05.mvp.1",
  "effectiveFrom": "2026-05-02T00:00:00Z",
  "files": {
    "paths": "paths.json",
    "missions": "missions.json",
    "rewards": "rewards.json",
    "xpRules": "xp-rules.json",
    "rankRules": "rank-rules.json",
    "skills": "skills.json",
    "challengeGates": "challenge-gates.json",
    "streakRules": "streak-rules.json"
  }
}
```

The backend should load the manifest first, then only the files named in it. This prevents accidental mixing of files from different releases.

## 4. Common JSON conventions

### 4.1 Stable IDs

Use stable, human-readable IDs for external/config references and analytics. Database GUIDs can exist internally but should not be required in JSON files.

- Format: lowercase kebab-case, optionally namespaced with dots.
- Regex: `^[a-z][a-z0-9]*(?:[.-][a-z0-9]+)*$`
- Examples: `fullstack-dotnet-angular`, `rank-e-csharp-fundamentals`, `mission-create-health-endpoint`.

### 4.2 Required file envelope

Every config file should use a metadata envelope:

```json
{
  "$schema": "../../schemas/progression/<file>.schema.json",
  "schemaVersion": "1.0.0",
  "ruleSetVersion": "2026.05.mvp.1",
  "contentVersion": "dotnet-angular-2026.05.mvp.1"
}
```

Domain-specific arrays (`paths`, `missions`, `rewards`, etc.) should be used for readability.

### 4.3 Common condition expression model

Prerequisites, unlocks, eligibility, and pass criteria should use a bounded expression AST rather than arbitrary strings.

```json
{
  "all": [
    { "fact": "path.selected", "operator": "eq", "value": "fullstack-dotnet-angular" },
    { "fact": "lesson.completed", "operator": "contains", "value": "lesson-csharp-variables" },
    {
      "any": [
        { "fact": "skill.level", "ref": "skill-csharp-basics", "operator": "gte", "value": 1 },
        { "fact": "mission.completed", "operator": "contains", "value": "mission-csharp-console-hello" }
      ]
    }
  ]
}
```

Allowed logical nodes:

- `all`: every child condition must be true.
- `any`: at least one child condition must be true.
- `not`: one child condition must be false.
- leaf condition: `fact`, optional `ref`, `operator`, `value`.

Allowed operators:

| Operator | Meaning | Valid value types |
|---|---|---|
| `eq` | equals | string, number, boolean |
| `neq` | not equals | string, number, boolean |
| `gt` | greater than | number |
| `gte` | greater than/equal | number |
| `lt` | less than | number |
| `lte` | less than/equal | number |
| `in` | fact value is in list | array |
| `not_in` | fact value is not in list | array |
| `contains` | learner set/list contains value | string |
| `not_contains` | learner set/list does not contain value | string |
| `exists` | fact is present | boolean `true` only |

Disallowed: `eval`, regex predicates, dynamic method calls, SQL snippets, C# snippets, JavaScript snippets, and unbounded string expressions.

### 4.4 Common facts

Initial supported facts for rule evaluation:

| Fact | Shape | Example |
|---|---|---|
| `path.selected` | string | active path ID |
| `rank.current` | string | current rank ID |
| `level.current` | number | learner level |
| `xp.total` | number | total XP |
| `mission.completed` | set/string list | completed mission template IDs |
| `lesson.completed` | set/string list | completed lesson IDs |
| `exercise.passed` | set/string list | passed exercise IDs |
| `challenge.passed` | set/string list | passed challenge gate IDs |
| `skill.unlocked` | set/string list | unlocked skill IDs |
| `skill.level` | number with `ref` | level for referenced skill |
| `streak.current_days` | number | current streak days |
| `attempt.count` | number with `ref` | attempts for mission/exercise/gate |
| `time.cooldown_elapsed_minutes` | number with `ref` | elapsed cooldown minutes |

New facts require schema and evaluator updates; config files cannot invent arbitrary facts.

## 5. File schemas and examples

The examples below are compact but valid in shape. They should be expanded into formal JSON Schema files under `schemas/progression/` during implementation.

### 5.1 `paths.json`

Purpose: path/rank/module ordering and high-level curriculum map.

Key enums:

- `status`: `draft`, `active`, `inactive`, `deprecated`
- `difficulty`: `intro`, `beginner`, `intermediate`, `advanced`
- `moduleKind`: `onboarding`, `backend`, `frontend`, `full_stack`, `testing`, `deployment`
- `gateBehaviorDefault`: `strict_blocker`, `soft_recommendation`

```json
{
  "$schema": "../../schemas/progression/paths.schema.json",
  "schemaVersion": "1.0.0",
  "ruleSetVersion": "2026.05.mvp.1",
  "contentVersion": "dotnet-angular-2026.05.mvp.1",
  "paths": [
    {
      "id": "fullstack-dotnet-angular",
      "slug": "fullstack-dotnet-angular",
      "title": "C#/.NET + Angular Full-Stack Path",
      "status": "active",
      "difficulty": "beginner",
      "outcome": "Build and ship a small full-stack learning app with ASP.NET Core and Angular.",
      "gateBehaviorDefault": "strict_blocker",
      "ranks": [
        {
          "id": "rank-0-onboarding",
          "label": "Onboarding",
          "order": 0,
          "moduleIds": ["module-setup-first-loop"]
        },
        {
          "id": "rank-e-csharp-fundamentals",
          "label": "C# Fundamentals",
          "order": 1,
          "moduleIds": ["module-csharp-basics"]
        }
      ],
      "modules": [
        {
          "id": "module-setup-first-loop",
          "rankId": "rank-0-onboarding",
          "kind": "onboarding",
          "title": "Setup and First Learning Loop",
          "order": 0,
          "lessonIds": ["lesson-path-overview", "lesson-create-health-endpoint"],
          "challengeGateId": "gate-first-loop"
        },
        {
          "id": "module-csharp-basics",
          "rankId": "rank-e-csharp-fundamentals",
          "kind": "backend",
          "title": "C# Basics",
          "order": 1,
          "lessonIds": ["lesson-csharp-variables"]
        }
      ]
    }
  ]
}
```

Validation:

- Path, rank, and module IDs are unique.
- Rank orders are unique per path; module orders are unique per path.
- Every `module.rankId` exists in the same path.
- Every `rank.moduleIds[]` exists and maps back to that rank.
- `challengeGateId`, when present, must exist in `challenge-gates.json`.

### 5.2 `missions.json`

Purpose: mission templates, objectives, reward references, verification method, unlock/assignment rules.

Key enums:

- `missionType`: `lesson`, `exercise`, `quiz`, `project_task`, `challenge_prep`, `review`
- `requirement`: `required`, `optional`, `bonus`, `remediation`
- `difficulty`: `intro`, `beginner`, `intermediate`, `advanced`
- `verificationMethod`: `manual_dev_seed`, `quiz_score`, `exercise_pass`, `api_state_change`, `test_passed`, `challenge_pass`
- `assignmentReason`: `path_start`, `daily_reset`, `progression_unlock`, `remediation`, `manual_seed`

```json
{
  "$schema": "../../schemas/progression/missions.schema.json",
  "schemaVersion": "1.0.0",
  "ruleSetVersion": "2026.05.mvp.1",
  "contentVersion": "dotnet-angular-2026.05.mvp.1",
  "missions": [
    {
      "id": "mission-create-health-endpoint",
      "pathId": "fullstack-dotnet-angular",
      "moduleId": "module-setup-first-loop",
      "lessonId": "lesson-create-health-endpoint",
      "title": "Create your first health endpoint",
      "summary": "Add a simple ASP.NET Core endpoint and verify it responds successfully.",
      "objective": "Run the backend locally and return HTTP 200 from /api/health.",
      "missionType": "project_task",
      "requirement": "required",
      "difficulty": "intro",
      "estimatedMinutes": 20,
      "assignment": {
        "reasons": ["path_start", "daily_reset"],
        "maxActivePerLearner": 1,
        "eligibleWhen": {
          "all": [
            { "fact": "path.selected", "operator": "eq", "value": "fullstack-dotnet-angular" },
            { "fact": "mission.completed", "operator": "not_contains", "value": "mission-create-health-endpoint" }
          ]
        }
      },
      "verification": {
        "method": "manual_dev_seed",
        "required": true,
        "minCompletionPercent": 100,
        "description": "MVP seed verification; replace with api_state_change when backend exercise runner exists."
      },
      "rewardBundleId": "reward-first-endpoint",
      "skillContributionIds": ["skill-dotnet-api-basics"],
      "analytics": {
        "missionType": "project_task",
        "difficulty": "intro"
      }
    }
  ]
}
```

Validation:

- Mission IDs are unique.
- `pathId`, `moduleId`, `lessonId`, `rewardBundleId`, and `skillContributionIds[]` references exist.
- `estimatedMinutes` is positive and capped, e.g. `1..240`.
- `manual_dev_seed` must be allowed only in dev/demo configs or behind an explicit feature flag.
- `assignment.eligibleWhen` uses only allowed facts/operators.
- Required missions must have a non-empty reward bundle.

### 5.3 `rewards.json`

Purpose: reward definitions and bundles. Reward bundles are itemized so future reward types do not become opaque payload blobs.

Key enums:

- `rewardItemType`: `xp`, `badge`, `title`, `skill_unlock`, `skill_points`, `module_unlock`, `rank_unlock`, `streak_freeze`, `cosmetic`
- `grantPolicy`: `once_per_learner`, `once_per_source`, `repeatable_with_caps`
- `visibility`: `preview`, `hidden_until_awarded`

```json
{
  "$schema": "../../schemas/progression/rewards.schema.json",
  "schemaVersion": "1.0.0",
  "ruleSetVersion": "2026.05.mvp.1",
  "contentVersion": "dotnet-angular-2026.05.mvp.1",
  "rewards": [
    {
      "id": "reward-first-endpoint",
      "label": "First Endpoint Clear",
      "grantPolicy": "once_per_source",
      "visibility": "preview",
      "items": [
        {
          "type": "xp",
          "amount": 50,
          "xpRuleId": "xp-project-task-intro"
        },
        {
          "type": "skill_points",
          "skillId": "skill-dotnet-api-basics",
          "points": 1
        },
        {
          "type": "badge",
          "badgeId": "badge-first-endpoint",
          "label": "Endpoint Initiate"
        }
      ]
    },
    {
      "id": "reward-first-gate-clear",
      "label": "First Gate Clear",
      "grantPolicy": "once_per_source",
      "visibility": "preview",
      "items": [
        { "type": "xp", "amount": 150, "xpRuleId": "xp-challenge-intro" },
        { "type": "rank_unlock", "rankId": "rank-e-csharp-fundamentals" }
      ]
    },
    {
      "id": "reward-seven-day-streak",
      "label": "Seven Day Streak Bonus",
      "grantPolicy": "repeatable_with_caps",
      "visibility": "preview",
      "items": [
        { "type": "xp", "amount": 25, "xpRuleId": "xp-streak-weekly" }
      ]
    }
  ]
}
```

Validation:

- Reward IDs are unique.
- XP reward items reference an XP rule or have an amount allowed by `xp-rules.json`.
- Skill reward items reference known skills.
- Unlock reward items reference known modules/ranks/skills/gates.
- Bundle cannot be empty.
- `grantPolicy` must be compatible with source idempotency; MVP recommended `once_per_source`.

### 5.4 `xp-rules.json`

Purpose: XP award values, retry caps, duplicate behavior, anti-farming limits.

Key enums:

- `xpReason`: `mission_complete`, `exercise_pass`, `quiz_complete`, `challenge_pass`, `streak_bonus`, `remediation_complete`, `admin_adjustment`
- `sourceType`: `mission`, `exercise`, `quiz`, `challenge`, `streak`, `admin`
- `capReason`: `none`, `retry_limit`, `daily_limit`, `duplicate_prevention`, `manual_override`
- `duplicateCompletionBehavior`: `idempotent_replay`, `reject_completed_source`, `ignore_with_zero_xp`

```json
{
  "$schema": "../../schemas/progression/xp-rules.schema.json",
  "schemaVersion": "1.0.0",
  "ruleSetVersion": "2026.05.mvp.1",
  "contentVersion": "dotnet-angular-2026.05.mvp.1",
  "duplicateCompletionBehavior": "idempotent_replay",
  "rules": [
    {
      "id": "xp-project-task-intro",
      "sourceType": "mission",
      "xpReason": "mission_complete",
      "baseXp": 50,
      "verifiedOnly": true,
      "retryPolicy": {
        "fullRewardAttempts": 1,
        "retryMultiplier": 0.25,
        "minimumRetryXp": 5,
        "maxRewardedAttempts": 3
      },
      "dailyCaps": {
        "maxXpPerLearnerPerDay": 300,
        "capReason": "daily_limit"
      }
    },
    {
      "id": "xp-challenge-intro",
      "sourceType": "challenge",
      "xpReason": "challenge_pass",
      "baseXp": 150,
      "verifiedOnly": true,
      "retryPolicy": {
        "fullRewardAttempts": 1,
        "retryMultiplier": 0.5,
        "minimumRetryXp": 25,
        "maxRewardedAttempts": 2
      }
    },
    {
      "id": "xp-streak-weekly",
      "sourceType": "streak",
      "xpReason": "streak_bonus",
      "baseXp": 25,
      "verifiedOnly": true
    }
  ]
}
```

Validation:

- XP rule IDs are unique.
- `baseXp >= 0` and below configured max, e.g. `<= 10000`.
- `retryMultiplier` is `0..1`.
- `fullRewardAttempts >= 0`; `maxRewardedAttempts >= fullRewardAttempts`.
- `verifiedOnly` must be true for mission/exercise/quiz/challenge rewards in MVP.
- Duplicate behavior must match API contract decision. Recommendation: same `clientRequestId` replays original response; different completed-source request returns `409 MISSION_ALREADY_COMPLETED`.

### 5.5 `rank-rules.json`

Purpose: level thresholds, rank promotion rules, rank unlock requirements.

Key enums:

- `promotionReason`: `xp_threshold_crossed`, `challenge_pass`, `module_complete`, `admin_adjustment`, `rule_recalculation`
- `rankNameStyle`: `plain`, `original_game_flavored`

```json
{
  "$schema": "../../schemas/progression/rank-rules.schema.json",
  "schemaVersion": "1.0.0",
  "ruleSetVersion": "2026.05.mvp.1",
  "contentVersion": "dotnet-angular-2026.05.mvp.1",
  "rankNameStyle": "plain",
  "levelThresholds": [
    { "level": 1, "totalXpRequired": 0 },
    { "level": 2, "totalXpRequired": 100 },
    { "level": 3, "totalXpRequired": 250 },
    { "level": 4, "totalXpRequired": 450 }
  ],
  "rankPromotions": [
    {
      "fromRankId": "rank-0-onboarding",
      "toRankId": "rank-e-csharp-fundamentals",
      "promotionReason": "challenge_pass",
      "eligibleWhen": {
        "all": [
          { "fact": "challenge.passed", "operator": "contains", "value": "gate-first-loop" }
        ]
      }
    }
  ]
}
```

Validation:

- Level numbers start at `1`, are unique, and are ordered.
- `totalXpRequired` is monotonic non-decreasing; usually strictly increasing after level 1.
- Promotion rank IDs exist in `paths.json`.
- Promotion graph is acyclic.
- Each rank has at most one automatic promotion to avoid ambiguity.

### 5.6 `skills.json`

Purpose: skill definitions, categories, unlock/upgrade rules, contribution mappings.

Key enums:

- `skillCategory`: `csharp`, `dotnet_api`, `angular`, `typescript`, `debugging`, `data_modeling`, `testing`, `problem_solving`
- `skillStatus`: `locked`, `in_progress`, `unlocked`, `upgraded`
- `unlockReason`: `mission_complete`, `exercise_pass`, `challenge_pass`, `rule_recalculation`

```json
{
  "$schema": "../../schemas/progression/skills.schema.json",
  "schemaVersion": "1.0.0",
  "ruleSetVersion": "2026.05.mvp.1",
  "contentVersion": "dotnet-angular-2026.05.mvp.1",
  "skills": [
    {
      "id": "skill-dotnet-api-basics",
      "label": ".NET API Basics",
      "category": "dotnet_api",
      "description": "Can create and verify basic ASP.NET Core API endpoints.",
      "maxLevel": 3,
      "levels": [
        {
          "level": 1,
          "label": "Endpoint Initiate",
          "unlockReason": "mission_complete",
          "unlockWhen": {
            "all": [
              { "fact": "mission.completed", "operator": "contains", "value": "mission-create-health-endpoint" }
            ]
          }
        },
        {
          "level": 2,
          "label": "API Builder",
          "unlockReason": "challenge_pass",
          "unlockWhen": {
            "all": [
              { "fact": "challenge.passed", "operator": "contains", "value": "gate-first-loop" }
            ]
          }
        }
      ],
      "curriculumRefs": ["lesson-create-health-endpoint", "module-setup-first-loop"]
    }
  ]
}
```

Validation:

- Skill IDs are unique.
- Levels are `1..maxLevel`, unique, and ordered.
- `unlockWhen` uses allowed facts/operators.
- Curriculum refs exist in path/module/lesson config.
- Analytics `skillCategory` values must match event dictionary allowed values.

### 5.7 `challenge-gates.json`

Purpose: gate prerequisites, pass criteria, remediation, retry rules, rewards/unlocks.

Key enums:

- `challengeType`: `coding_task`, `quiz`, `debugging_prompt`, `project_milestone`
- `gateBehavior`: `strict_blocker`, `soft_recommendation`
- `challengeResult`: `pass`, `fail`, `partial`
- `remediationCategory`: `none`, `concept_review`, `syntax_practice`, `debugging_practice`, `project_structure`, `api_design`
- `verificationMethod`: `manual_dev_seed`, `quiz_score`, `exercise_pass`, `api_state_change`, `test_passed`, `challenge_pass`
- `unlockType`: `rank`, `module`, `skill`, `mission`, `badge`

```json
{
  "$schema": "../../schemas/progression/challenge-gates.schema.json",
  "schemaVersion": "1.0.0",
  "ruleSetVersion": "2026.05.mvp.1",
  "contentVersion": "dotnet-angular-2026.05.mvp.1",
  "gates": [
    {
      "id": "gate-first-loop",
      "pathId": "fullstack-dotnet-angular",
      "moduleId": "module-setup-first-loop",
      "title": "First Full-Stack Loop Gate",
      "challengeType": "project_milestone",
      "behavior": "strict_blocker",
      "difficulty": "intro",
      "estimatedMinutes": 30,
      "prerequisites": {
        "all": [
          { "fact": "mission.completed", "operator": "contains", "value": "mission-create-health-endpoint" }
        ]
      },
      "passCriteria": {
        "all": [
          { "fact": "exercise.passed", "operator": "contains", "value": "exercise-health-endpoint-check" }
        ]
      },
      "verification": {
        "method": "manual_dev_seed",
        "minScorePercent": 100
      },
      "retryPolicy": {
        "cooldownMinutes": 0,
        "maxAttempts": 5,
        "fullRewardAttempts": 1,
        "retryXpMultiplier": 0.5
      },
      "rewardBundleId": "reward-first-gate-clear",
      "unlocks": [
        { "type": "rank", "targetId": "rank-e-csharp-fundamentals" },
        { "type": "module", "targetId": "module-csharp-basics" }
      ],
      "remediation": [
        {
          "category": "api_design",
          "recommendedMissionIds": ["mission-create-health-endpoint"],
          "priority": "high"
        }
      ]
    }
  ]
}
```

Validation:

- Gate IDs are unique.
- `pathId`, `moduleId`, `rewardBundleId`, unlock targets, and remediation mission IDs exist.
- `prerequisites` and `passCriteria` use allowed facts/operators.
- Strict blocker gates must be referenced by path/module progression if they block rank/module unlock.
- `minScorePercent` is `0..100`.
- Remediation categories are bounded; no free-text weak concepts.

### 5.8 `streak-rules.json`

Purpose: streak continuation, grace/freeze/recovery rules.

Key enums:

- `streakPeriod`: `daily`, `weekly`
- `qualifyingAction`: `mission_complete`, `exercise_pass`, `challenge_pass`, `review_complete`
- `breakReason`: `missed_period`, `grace_expired`, `manual_reset`, `rule_recalculation`
- `recoveryMode`: `restart`, `grace`, `freeze`

```json
{
  "$schema": "../../schemas/progression/streak-rules.schema.json",
  "schemaVersion": "1.0.0",
  "ruleSetVersion": "2026.05.mvp.1",
  "contentVersion": "dotnet-angular-2026.05.mvp.1",
  "streaks": [
    {
      "id": "daily-meaningful-action",
      "period": "daily",
      "timezoneSource": "learner_profile_or_client_offset",
      "qualifyingActions": ["mission_complete", "exercise_pass", "challenge_pass", "review_complete"],
      "minimumVerifiedActions": 1,
      "grace": {
        "enabled": true,
        "graceDaysPerMonth": 1,
        "recoveryMode": "grace"
      },
      "freezeRewards": {
        "enabled": false,
        "maxStoredFreezes": 0
      },
      "xpBonus": {
        "enabled": true,
        "everyNDays": 7,
        "rewardBundleId": "reward-seven-day-streak"
      }
    }
  ]
}
```

Validation:

- Streak IDs are unique.
- `minimumVerifiedActions >= 1`.
- Grace/freeze counts are non-negative and capped.
- XP bonus reward references existing reward bundle.
- Timezone source is bounded; do not store precise location.

## 6. Backend loading and evaluation strategy

### 6.1 Startup load flow

1. Load `progression-manifest.json`.
2. Resolve file paths relative to the manifest directory.
3. Validate every file against its JSON Schema.
4. Build an in-memory config graph keyed by stable IDs.
5. Run cross-file semantic validation.
6. If validation fails in non-dev environments, fail startup or reject the config deployment.
7. Store/record active `ruleSetVersion` and `contentVersion` in the database for XP transactions, learner rewards, unlocks, and analytics outbox events.

### 6.2 Semantic validation pass

Beyond schema shape, validate cross-file consistency:

- all references resolve;
- no duplicate IDs across files where global uniqueness is required;
- mission reward bundles exist;
- reward skill/module/rank unlock targets exist;
- gate prerequisites do not create impossible/circular unlock paths;
- rank promotions are acyclic;
- XP thresholds are monotonic;
- manual/dev verification is not enabled in production configs;
- analytics enum mappings match `docs/phase-1-progression-event-dictionary.md`.

### 6.3 Runtime evaluation

Recommended service ownership:

- `ProgressionConfigLoader`: reads manifest/files and validates schema.
- `ProgressionConfigCatalog`: immutable in-memory lookup by ID and version.
- `RuleEvaluationService`: evaluates bounded condition AST against a `LearnerProgressFacts` snapshot.
- `MissionAssignmentService`: owns path-start, daily reset, progression unlock, and remediation assignment.
- `ProgressionService`: applies reward bundles, XP rules, rank/skill/streak changes.
- `ChallengeGateService`: evaluates gate prerequisites/pass criteria and remediation.

Rule evaluation should be pure and deterministic:

```csharp
public sealed record LearnerProgressFacts(
    string? ActivePathId,
    string? CurrentRankId,
    int CurrentLevel,
    int TotalXp,
    IReadOnlySet<string> CompletedMissionIds,
    IReadOnlySet<string> CompletedLessonIds,
    IReadOnlySet<string> PassedExerciseIds,
    IReadOnlySet<string> PassedChallengeGateIds,
    IReadOnlyDictionary<string, int> SkillLevels,
    int CurrentStreakDays);
```

Controllers should not evaluate conditions directly. Angular should never evaluate progression rules.

### 6.4 Persistence interaction

For MVP, configs can be loaded from files and seeded into tables, or referenced directly from an immutable file-backed catalog. The key historical rule is:

- Each `XpTransaction`, `LearnerReward`, `UnlockState`, `LearnerMission`, and analytics outbox event must record the `ruleSetVersion` and relevant `contentVersion` used at the time.

Do not recalculate historical XP using today’s config unless running an explicit migration/recalculation operation with audit logging.

## 7. Migration and extension strategy

### 7.1 Schema versioning

Use semantic schema versions:

- Patch version: additive descriptions/examples, no behavior change.
- Minor version: backward-compatible fields or new enum values supported by backend.
- Major version: breaking shape/semantic changes requiring migration code.

Each schema should include `additionalProperties: false` by default to catch typos. Add extension fields deliberately, e.g. `metadata` with bounded keys if needed.

### 7.2 Adding new functionality

When adding a new reward type, fact, operator, mission type, or gate behavior:

1. Update the relevant schema enum.
2. Add evaluator/backend handling.
3. Add validation tests and at least one valid/invalid config fixture.
4. Update analytics mapping if the new value appears in events.
5. Bump schema version and rule set version.
6. Document migration behavior if old learner state is affected.

### 7.3 File-to-database migration path

Initial file-based config is fine for Phase 2. If authoring needs grow:

- Keep JSON schemas as the import/export contract.
- Store validated configs in database tables by `ruleSetVersion` and `contentVersion`.
- Keep the same immutable catalog abstraction so runtime services do not care whether the source is files or DB.
- Add admin UI later as a schema-aware editor, not a separate rule model.

### 7.4 Deprecation

Config items should support optional lifecycle metadata later:

```json
{
  "id": "mission-old-example",
  "status": "deprecated",
  "deprecatedFromRuleSetVersion": "2026.06.mvp.2",
  "replacementId": "mission-new-example"
}
```

Do not remove referenced content while learner history or analytics still needs it. Prefer `inactive`/`deprecated` over deletion.

## 8. Invalid config examples

### 8.1 Unsupported operator

```json
{
  "fact": "xp.total",
  "operator": "eval",
  "value": "learner.TotalXp > 100"
}
```

Invalid because `eval` is not allowed and arbitrary code/string expressions are forbidden.

### 8.2 Missing reward reference

```json
{
  "id": "mission-broken-reward",
  "pathId": "fullstack-dotnet-angular",
  "moduleId": "module-setup-first-loop",
  "title": "Broken reward mission",
  "missionType": "lesson",
  "requirement": "required",
  "difficulty": "intro",
  "estimatedMinutes": 10,
  "rewardBundleId": "reward-does-not-exist"
}
```

Invalid because `rewardBundleId` does not exist in `rewards.json`.

### 8.3 Non-monotonic XP thresholds

```json
{
  "levelThresholds": [
    { "level": 1, "totalXpRequired": 0 },
    { "level": 2, "totalXpRequired": 100 },
    { "level": 3, "totalXpRequired": 90 }
  ]
}
```

Invalid because level 3 requires less XP than level 2.

### 8.4 Production config with manual verification

```json
{
  "verification": {
    "method": "manual_dev_seed",
    "required": true,
    "minCompletionPercent": 100
  }
}
```

Invalid for production/beta unless explicitly feature-flagged for internal/demo use. `manual_dev_seed` is acceptable for a seeded MVP demo, not real mastery validation.

### 8.5 Gate unlock cycle

```json
{
  "id": "gate-a",
  "unlocks": [{ "type": "module", "targetId": "module-b" }],
  "prerequisites": {
    "all": [{ "fact": "challenge.passed", "operator": "contains", "value": "gate-b" }]
  }
}
```

Invalid if `gate-b` also requires `gate-a`, because no learner can satisfy either gate first.

### 8.6 Unknown analytics enum

```json
{
  "id": "skill-superpower",
  "label": "Superpower",
  "category": "anime_power",
  "maxLevel": 1,
  "levels": []
}
```

Invalid because `anime_power` is not an allowed `skillCategory` and would break analytics dictionary expectations.

## 9. Implementation checklist for Phase 2

- [ ] Create `schemas/progression/*.schema.json` with `additionalProperties: false`.
- [ ] Add valid/invalid fixture tests for every config file.
- [ ] Implement manifest-driven loader.
- [ ] Implement cross-file semantic validation.
- [ ] Implement bounded condition evaluator with explicit fact registry.
- [ ] Persist `ruleSetVersion` and `contentVersion` on learner mission/reward/XP/outbox records.
- [ ] Enforce `manual_dev_seed` restrictions by environment/feature flag.
- [ ] Map config enums to analytics event dictionary enums.
- [ ] Keep Angular display-only: no XP/rank/gate/skill rule evaluation in frontend.

## 10. Dashboard/update note

I attempted to use `/root/projects/openclaw-team-dashboard/bin/agent-task` as required for task #29, but that path is not available inside this sandboxed subagent runtime (`/root/projects/openclaw-team-dashboard` is not mounted for `exec`).

Required dashboard follow-up by an agent with dashboard CLI access:

```bash
/root/projects/openclaw-team-dashboard/bin/agent-task log 29 --hours 2.0 --agent backend-dev --note "Completed Phase 1 progression JSON schema design; wrote docs/phase-1-progression-json-schemas.md. Dashboard CLI unavailable in sandbox for subagent."
/root/projects/openclaw-team-dashboard/bin/agent-task review 29 --note "Progression JSON schema design ready for review. Covers file layout, versioning, examples, operators/enums, validation, backend evaluation, migration strategy, and invalid configs."
```
