# Phase 1 Canonical API + Event Contract

**Task:** #28 `Phase 1 canonical API/event contract with functional rule config`  
**Owner:** codex  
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
- `docs/phase-1-final-design-review.md`

## 1. Purpose

This document is the canonical Phase 1 contract between the ASP.NET Core API, Angular client, backend progression services, analytics/outbox events, and functional JSON rule/config files.

It reconciles earlier backend, frontend/API, analytics, and review outputs into one stable design target for the first progression loop:

> learner selects the C#/.NET + Angular path → backend assigns first missions → learner starts/completes a verified mission → XP/rewards are granted once → profile/progression updates → canonical analytics events are emitted.

MVP can come later. The priority here is a clean, dynamic, maintainable base that supports future curriculum/rule expansion without scattering progression behavior across controllers, Angular components, or analytics code.

## 2. Canonical decisions and assumptions

### 2.1 API route style

Use `/api/learners/me/*` for learner-owned MVP and future auth readiness.

- `me` resolves server-side to the authenticated learner when auth exists.
- For demo/local MVP, `me` resolves to a seeded demo learner.
- Explicit `{learnerId}` learner routes should be reserved for protected admin/internal APIs, not normal Angular learner flows.

### 2.2 Analytics event names

Use the event dictionary names as canonical:

- `select_learning_path`
- `assign_mission`
- `start_mission`
- `complete_mission`
- `earn_xp`
- `change_level`
- `change_rank`
- `unlock_skill`
- `start_challenge`
- `complete_challenge`
- `continue_streak`
- `break_streak`
- `recommend_remediation`
- `view_progress_dashboard`

Older names such as `learning_path_selected`, `mission_completed`, or `xp_earned` are non-canonical aliases and should not be emitted in new implementation.

### 2.3 Retryable writes require `clientRequestId`

All retryable write DTOs include a top-level `clientRequestId`.

Required for:
- path selection
- mission start
- mission completion
- exercise attempt submission
- challenge start
- challenge submission/completion

`clientRequestId` is client-generated UUID v4 or another collision-resistant ID scoped to one user action. The backend stores it in idempotency records and/or the XP transaction/outbox source metadata. Analytics maps it to `client_request_id`.

### 2.4 Duplicate completion behavior

Canonical behavior:

1. **Same action + same `clientRequestId` replay:** return the original successful response when available. Do not grant XP/rewards again. Emit no duplicate authoritative analytics events. Response includes `idempotency.replay: true`.
2. **Different `clientRequestId` after mission is already completed:** return `409 MISSION_ALREADY_COMPLETED` with current mission/progression refresh data or safe refresh guidance. Do not grant XP/rewards.
3. **Backend safety net:** XP ledger uniqueness remains enforced by `(learner_id, idempotency_key)` and mission completion state.

Analytics `duplicate_completion_behavior` values:
- `idempotent_replay` for same request replay diagnostics, if an event receipt/debug record is needed.
- `ignored` or no event for blocked duplicate attempts.
- `new_attempt` only when the domain explicitly creates a valid new attempt.
- `retry_reward_capped` only when retry reward rules intentionally grant reduced XP.

### 2.5 Rule/config ownership

Backend owns all progression rule evaluation. Angular renders returned state, explanations, lock reasons, and reward previews only.

Use small functional JSON files rather than one generic rules blob:

- `paths.json`
- `missions.json`
- `rewards.json`
- `xp-rules.json`
- `rank-rules.json`
- `skills.json`
- `challenge-gates.json`
- `streak-rules.json`

Each file must be versioned, schema-validated, and referenced by stable external IDs. Config is read by specialized services, not by Angular.

## 3. Identifier conventions

Use stable external IDs in API DTOs and analytics. Internal database GUIDs may exist, but they should not leak into analytics unless they are intentionally the stable external ID.

| Concept | API field | Analytics field | Config source | Notes |
|---|---|---|---|---|
| Learning path | `pathId` | `learning_path_id` | `paths.json` | Stable ID, e.g. `path-dotnet-angular-fullstack`. |
| Module/rank unit | `moduleId` | `module_id` | `paths.json` | Stable module ID under a path. |
| Rank | `rankId` | `rank_before` / `rank_after` | `rank-rules.json`, `paths.json` | Stable rank ID. |
| Lesson/content | `lessonId` | `lesson_id` | `paths.json` or content catalog | Stable content ID and version. |
| Exercise | `exerciseId` | `exercise_id` | `missions.json` / content catalog | Stable exercise/check ID. |
| Mission template | `missionTemplateId` | `mission_template_id` | `missions.json` | Stable mission definition ID. |
| Assigned mission | `missionId` | `mission_id` | learner state | Learner-specific instance ID. |
| Reward definition | `rewardId` | `reward_id` when needed | `rewards.json` | Stable reward/bundle ID. |
| Skill | `skillId` | `skill_id` | `skills.json` | Stable competency ID. |
| Challenge gate | `gateId` | `challenge_id` | `challenge-gates.json` | Stable gate ID. |
| Rule version | `ruleVersion` | `progression_rule_version` | all rule files | Effective rules used for calculation. |
| Content version | `contentVersion` | `content_version` | config file versions | Versioned curriculum/config snapshot. |

## 4. Common API conventions

### 4.1 Base URL and transport

Base URL: `/api`

JSON only for Phase 2. All timestamps are ISO-8601 UTC strings unless a date-only field is explicitly documented.

### 4.2 Common request context

Angular should send safe analytics/request context headers on all requests when available:

| Header | Purpose |
|---|---|
| `X-Session-Id` | Maps to `session_id`. |
| `X-App-Version` | Maps to `app_version`. |
| `X-Platform` | `web` for MVP. |
| `X-Locale` | Maps to `locale`, e.g. `en-US`. |
| `X-Timezone-Offset-Minutes` | Maps to `timezone_offset_minutes`. |

Do not send names, email, raw code, free-text answers, secrets, tokens in query strings, or raw stack traces.

### 4.3 Common response envelope

Normal endpoints may return direct DTOs. Write endpoints that mutate progression should include idempotency metadata.

```ts
export interface IdempotencyDto {
  clientRequestId: string;
  replay: boolean;
  behavior: 'new_action' | 'idempotent_replay' | 'duplicate_rejected' | 'retry_reward_capped';
}

export interface AnalyticsEventReceiptDto {
  eventName: string;
  eventId: string;
  emittedAt: string;
}
```

`emittedEvents` is optional/debug-facing. UI behavior must not depend on analytics receipts.

### 4.4 Error DTO

Use ASP.NET Core `ProblemDetails` shape with stable app codes.

```ts
export interface ApiErrorDto {
  type?: string;
  title: string;
  status: number;
  code: string;
  message: string;
  traceId?: string;
  details?: Record<string, string[]>;
  currentState?: unknown;
}
```

Canonical codes:

| Code | HTTP | Meaning |
|---|---:|---|
| `VALIDATION_ERROR` | 400 | Request shape/field validation failed. |
| `ACTIVE_PATH_REQUIRED` | 409 | Learner must select a path first. |
| `PATH_NOT_FOUND` | 404 | Path does not exist or is inactive. |
| `MISSION_NOT_FOUND` | 404 | Mission unavailable for learner. |
| `MISSION_LOCKED` | 409 | Prerequisites not met. |
| `MISSION_ALREADY_COMPLETED` | 409 | Different request attempted already-completed mission. |
| `VERIFICATION_FAILED` | 422 | Submitted evidence did not satisfy bounded verification rule. |
| `IDEMPOTENCY_CONFLICT` | 409 | Same `clientRequestId` reused for different action/payload. |
| `GATE_LOCKED` | 409 | Challenge gate prerequisites not met. |
| `RETRY_COOLDOWN_ACTIVE` | 409 | Retry attempted before configured cooldown. |
| `SERVER_ERROR` | 500 | Unexpected safe error. |

Error messages must be bounded and learner-safe. Do not expose exception text or raw diagnostics.

## 5. Canonical DTOs

### 5.1 Enums

```ts
export type Difficulty = 'intro' | 'beginner' | 'intermediate' | 'advanced';
export type MissionDifficulty = 'easy' | 'medium' | 'hard';
export type MissionStatus = 'locked' | 'available' | 'in_progress' | 'completed' | 'expired' | 'skipped';
export type MissionType = 'lesson' | 'exercise' | 'quiz' | 'project_task' | 'challenge_prep' | 'review' | 'challenge_gate';
export type VerificationMethod = 'manual_mvp' | 'quiz_score' | 'exercise_pass' | 'api_state_change' | 'test_passed' | 'challenge_pass';
export type GateStatus = 'locked' | 'available' | 'in_progress' | 'passed' | 'failed';
export type RewardType = 'xp' | 'badge' | 'skill_unlock' | 'skill_upgrade' | 'rank_unlock' | 'module_unlock' | 'title' | 'bundle';
```

Backend internal mission states map explicitly:

| Backend state | API status |
|---|---|
| `Assigned` | `available` |
| `Started` | `in_progress` |
| `Completed` | `completed` |
| `Expired` | `expired` |
| `Skipped` | `skipped` |
| unmet prerequisites | `locked` |

### 5.2 Shared DTOs

```ts
export interface RewardPreviewDto {
  rewardId: string;
  type: RewardType;
  label: string;
  amount?: number;
  skillId?: string;
  rankId?: string;
  moduleId?: string;
}

export interface RewardGrantedDto extends RewardPreviewDto {
  learnerRewardId: string;
  awardedAt: string;
  sourceType: 'mission' | 'challenge' | 'streak' | 'admin';
  sourceId: string;
  ruleVersion: string;
}

export interface ProgressSnapshotDto {
  level: number;
  currentXp: number;
  xpToNextLevel: number;
  totalXp: number;
  rankId: string;
  rankLabel: string;
  currentStreakDays: number;
}

export interface RankChangeDto {
  fromRankId: string;
  fromRankLabel: string;
  toRankId: string;
  toRankLabel: string;
}

export interface NextActionDto {
  type: 'select_path' | 'start_mission' | 'continue_mission' | 'attempt_gate' | 'review_remediation';
  label: string;
  route: string;
  missionId?: string;
  gateId?: string;
}
```

### 5.3 Learning path DTOs

```ts
export interface LearningPathSummaryDto {
  pathId: string;
  slug: string;
  title: string;
  subtitle: string;
  outcome: string;
  difficulty: Difficulty;
  estimatedWeeks?: number;
  contentVersion: string;
  rankPreview: RankPreviewDto[];
  isRecommended: boolean;
}

export interface RankPreviewDto {
  rankId: string;
  label: string;
  goal: string;
  order: number;
}

export interface LearningPathsResponseDto {
  paths: LearningPathSummaryDto[];
}
```

### 5.4 Learner/profile DTOs

```ts
export interface LearnerProfileDto {
  learnerId: string;
  displayName: string;
  userTier: 'guest' | 'free' | 'trial' | 'paid' | 'internal_test';
  isInternal: boolean;
  activePath?: ActivePathDto;
  level: number;
  currentXp: number;
  xpToNextLevel: number;
  totalXp: number;
  rank: RankDto;
  streak: StreakDto;
  skills: SkillProgressDto[];
  attributes: AttributeProgressDto[];
  recentRewards: RewardGrantedDto[];
  nextAction?: NextActionDto;
}

export interface ActivePathDto {
  pathId: string;
  slug: string;
  title: string;
  currentRankId: string;
  currentModuleId?: string;
  contentVersion: string;
}

export interface RankDto {
  rankId: string;
  label: string;
  order: number;
  progressPercent: number;
}

export interface StreakDto {
  currentDays: number;
  lastMeaningfulActionDate?: string;
  graceAvailable: boolean;
  freezeAvailable: boolean;
}

export interface SkillProgressDto {
  skillId: string;
  label: string;
  category: 'csharp' | 'dotnet_api' | 'angular' | 'typescript' | 'debugging' | 'data_modeling' | 'testing' | 'problem_solving';
  level: number;
  status: 'locked' | 'in_progress' | 'unlocked' | 'upgraded';
  progressPoints: number;
  curriculumRefs: string[];
}

export interface AttributeProgressDto {
  attributeId: string;
  label: string;
  score: number;
  description: string;
}
```

### 5.5 Mission DTOs

```ts
export interface MissionSummaryDto {
  missionId: string;
  missionTemplateId: string;
  title: string;
  summary: string;
  type: MissionType;
  status: MissionStatus;
  difficulty: MissionDifficulty;
  estimatedMinutes: number;
  requirement: 'required' | 'optional' | 'bonus' | 'remediation';
  rewardPreview: RewardPreviewDto[];
  pathId: string;
  rankId: string;
  moduleId?: string;
  lessonId?: string;
  exerciseId?: string;
  contentVersion: string;
  assignedForDate?: string;
  dueDate?: string;
}

export interface MissionDetailDto extends MissionSummaryDto {
  objective: string;
  instructions: string[];
  learningContentRefs: ContentRefDto[];
  verification: VerificationRuleDto;
  prerequisites: PrerequisiteDto[];
  completion?: MissionCompletionSummaryDto;
}

export interface ContentRefDto {
  contentId: string;
  title: string;
  type: 'lesson' | 'exercise' | 'quiz' | 'external_link';
  route?: string;
  url?: string;
  version: string;
}

export interface VerificationRuleDto {
  method: VerificationMethod;
  description: string;
  requiredScorePercent?: number;
  requiredCheckId?: string;
}

export interface PrerequisiteDto {
  id: string;
  label: string;
  met: boolean;
  route?: string;
}

export interface MissionCompletionSummaryDto {
  completedAt: string;
  xpAwarded: number;
  rewardsGranted: RewardGrantedDto[];
  clientRequestId: string;
}
```

### 5.6 Challenge gate DTOs

```ts
export interface ChallengeGateSummaryDto {
  gateId: string;
  title: string;
  status: GateStatus;
  difficulty: MissionDifficulty;
  estimatedMinutes: number;
  rewardPreview: RewardPreviewDto[];
  pathId: string;
  moduleId: string;
  route: string;
}

export interface ChallengeGateDetailDto extends ChallengeGateSummaryDto {
  objective: string;
  prerequisites: PrerequisiteDto[];
  retryPolicy: RetryPolicyDto;
  remediation?: RemediationDto[];
}

export interface RetryPolicyDto {
  maxAttempts?: number;
  cooldownMinutes?: number;
  retryXpMultiplier: number;
  nextRetryAvailableAt?: string;
}

export interface RemediationDto {
  conceptId: string;
  label: string;
  recommendedMissionIds: string[];
}
```

## 6. Canonical endpoints

### 6.1 Learning paths

#### `GET /api/learning-paths`

Returns selectable active paths from `paths.json`.

**Events emitted:** none. Optional frontend `view_*` UI analytics can be added later, but not required for authoritative progression.

**Response:** `LearningPathsResponseDto`

#### `POST /api/learners/me/path-selection`

Selects active path, initializes enrollment/profile state as needed, assigns first missions.

**Request:**

```ts
export interface SelectPathRequestDto {
  clientRequestId: string;
  pathId: string;
  selectionSource: 'onboarding' | 'settings' | 'admin_seed';
  skillLevel?: 'beginner' | 'intermediate' | 'advanced' | 'unknown';
}
```

**Response:**

```ts
export interface SelectPathResponseDto {
  idempotency: IdempotencyDto;
  learner: LearnerProfileDto;
  assignedMissions: MissionSummaryDto[];
  emittedEvents?: AnalyticsEventReceiptDto[];
}
```

**Backend services/config:**
- `LearningPathService` reads active path/module/rank ordering from `paths.json`.
- `MissionAssignmentService` selects initial missions from `missions.json` using path-start assignment rules.
- `ProgressionService` initializes profile state using `rank-rules.json`, `streak-rules.json`, and path defaults.
- `AnalyticsEventService` writes outbox events.

**Events emitted:**
- `select_learning_path`
- one `assign_mission` per created assigned mission

### 6.2 Dashboard/profile reads

#### `GET /api/learners/me/dashboard`

Recommended first Angular read endpoint.

**Response:**

```ts
export interface DashboardResponseDto {
  learner: LearnerProfileDto;
  activeMissions: MissionSummaryDto[];
  availableGates: ChallengeGateSummaryDto[];
}
```

**Backend services/config:**
- `ProgressionQueryService` reads learner state.
- It enriches labels/reward previews from `paths.json`, `missions.json`, `rewards.json`, `skills.json`, and `challenge-gates.json`.
- It does not evaluate new rewards or mutate progression.

**Events emitted:** none from backend. Angular may emit frontend-only `view_progress_dashboard` after successful render.

#### `GET /api/learners/me/profile`

Returns fuller profile/progression history for profile page.

**Response:** `LearnerProfileDto`

**Events emitted:** none by backend.

### 6.3 Missions

#### `GET /api/learners/me/missions?status=active|completed|all`

Returns learner missions.

**Response:**

```ts
export interface MissionsResponseDto {
  missions: MissionSummaryDto[];
}
```

**Events emitted:** none.

#### `GET /api/learners/me/missions/{missionId}`

Returns mission detail.

**Response:** `MissionDetailDto`

**Events emitted:** none. Angular may call mission start explicitly rather than treating detail view as authoritative start.

#### `POST /api/learners/me/missions/assign-daily`

Assigns or refreshes daily missions. Can be called on session start, daily reset, or by a backend job. For MVP this may be internal-only or called after path selection.

**Request:**

```ts
export interface AssignDailyMissionsRequestDto {
  clientRequestId: string;
  assignmentReason: 'daily_reset' | 'session_start' | 'manual_seed';
}
```

**Response:**

```ts
export interface AssignDailyMissionsResponseDto {
  idempotency: IdempotencyDto;
  assignedMissions: MissionSummaryDto[];
  emittedEvents?: AnalyticsEventReceiptDto[];
}
```

**Backend services/config:**
- `MissionAssignmentService` reads mission templates and assignment constraints from `missions.json`.
- Prerequisites are evaluated with `paths.json`, `skills.json`, `challenge-gates.json`, and learner state.
- Reward previews are read from `rewards.json` and XP preview values from `xp-rules.json`.

**Events emitted:**
- `assign_mission` for each newly assigned mission
- no event for idempotent replay/no-op assignment unless debug instrumentation is explicitly enabled

#### `POST /api/learners/me/missions/{missionId}/start`

Persists mission start state and emits `start_mission`.

**Request:**

```ts
export interface StartMissionRequestDto {
  clientRequestId: string;
  source: 'dashboard' | 'mission_detail' | 'notification' | 'remediation';
}
```

**Response:**

```ts
export interface StartMissionResponseDto {
  idempotency: IdempotencyDto;
  mission: MissionDetailDto;
  emittedEvents?: AnalyticsEventReceiptDto[];
}
```

**Backend services/config:**
- `MissionProgressService` validates ownership/status.
- It does not award XP.

**Events emitted:**
- `start_mission`

#### `POST /api/learners/me/missions/{missionId}/complete`

Completes a mission after bounded verification. Server is authoritative for XP/reward/progression.

**Request:**

```ts
export interface CompleteMissionRequestDto {
  clientRequestId: string;
  verificationMethod: VerificationMethod;
  verificationPayload?: {
    quizAttemptId?: string;
    exerciseAttemptId?: string;
    manualConfirmation?: boolean;
    checkId?: string;
  };
  timeSpentSeconds?: number;
}
```

`timeSpentSeconds` is UI-observed and bounded. It may be used for analytics context, not as trusted proof of mastery. Server computes or validates `attemptNumber`, `completionPercent`, `verified`, reward amounts, and duplicate behavior.

**Response:**

```ts
export interface CompleteMissionResponseDto {
  idempotency: IdempotencyDto;
  mission: MissionDetailDto;
  progressionBefore: ProgressSnapshotDto;
  progressionAfter: ProgressSnapshotDto;
  xpAwarded: number;
  rewardsGranted: RewardGrantedDto[];
  skillsUnlocked: SkillProgressDto[];
  skillsUpgraded: SkillProgressDto[];
  rankChanged?: RankChangeDto;
  levelChanged?: { fromLevel: number; toLevel: number };
  streakChanged?: { before: number; after: number; graceUsed: boolean };
  nextMissions: MissionSummaryDto[];
  nextAction?: NextActionDto;
  emittedEvents?: AnalyticsEventReceiptDto[];
}
```

**Backend services/config:**
- `MissionProgressService` validates state, ownership, prerequisites, duplicate rules, and verification evidence.
- `ProgressionService` applies rewards, XP, rank/level/streak/skill changes.
- `RuleEvaluationService` reads `xp-rules.json`, `rewards.json`, `rank-rules.json`, `skills.json`, `streak-rules.json`, and possibly `challenge-gates.json` for unlock side effects.
- `MissionAssignmentService` may assign next/remediation missions from `missions.json`.
- `AnalyticsEventService` writes outbox events in the same transaction.

**Events emitted after committed successful new completion:**
- `complete_mission`
- `earn_xp` if XP transaction created
- `change_level` if level changed
- `change_rank` if rank changed
- `unlock_skill` for each new skill unlock/upgrade
- `continue_streak` if this action qualifies and extends streak
- `assign_mission` for newly assigned next/remediation missions
- `recommend_remediation` if completion fails/partial outcome recommends remediation

**Events not emitted:**
- No duplicate `complete_mission`/`earn_xp` on idempotent replay.
- No XP/rank/skill events before server acceptance.

### 6.4 Exercise attempts

Exercise attempts may be implemented after the first manual MVP loop, but the contract is reserved because mission completion can reference exercise evidence.

#### `POST /api/learners/me/exercises/{exerciseId}/attempts`

**Request:**

```ts
export interface SubmitExerciseAttemptRequestDto {
  clientRequestId: string;
  verificationMethod: 'quiz_score' | 'exercise_pass' | 'api_state_change' | 'test_passed';
  result: 'pass' | 'fail' | 'partial';
  scorePercent?: number;
  boundedErrorCode?: string;
  weakConceptIds?: string[];
  timeSpentSeconds?: number;
}
```

Do not submit raw code or free-text answers in analytics/progression payloads. If future code evaluation needs source code, it must use a separate secure exercise evaluation channel with its own retention and privacy design.

**Response:**

```ts
export interface SubmitExerciseAttemptResponseDto {
  idempotency: IdempotencyDto;
  exerciseAttemptId: string;
  attemptNumber: number;
  result: 'pass' | 'fail' | 'partial';
  scorePercent?: number;
  verified: boolean;
  remediation?: RemediationDto[];
}
```

**Events emitted:**
- Later taxonomy may include exercise-specific events.
- For Phase 1 progression events, successful attempt data primarily feeds `complete_mission` or `complete_challenge`.

### 6.5 Challenge gates

#### `GET /api/learners/me/challenge-gates/{gateId}`

Returns gate status, prerequisites, reward preview, retry/remediation info.

**Response:** `ChallengeGateDetailDto`

**Backend services/config:**
- `ChallengeGateService` reads `challenge-gates.json`.
- Prerequisites reference `paths.json`, `missions.json`, `skills.json`, and learner state.
- Rewards preview comes from `rewards.json` and `xp-rules.json`.

**Events emitted:** none.

#### `POST /api/learners/me/challenge-gates/{gateId}/start`

**Request:**

```ts
export interface StartChallengeRequestDto {
  clientRequestId: string;
  source: 'dashboard' | 'gate_detail' | 'mission_detail';
}
```

**Response:**

```ts
export interface StartChallengeResponseDto {
  idempotency: IdempotencyDto;
  gate: ChallengeGateDetailDto;
  challengeAttemptId: string;
  attemptNumber: number;
  emittedEvents?: AnalyticsEventReceiptDto[];
}
```

**Events emitted:**
- `start_challenge`

#### `POST /api/learners/me/challenge-gates/{gateId}/submit`

**Request:**

```ts
export interface SubmitChallengeRequestDto {
  clientRequestId: string;
  challengeAttemptId: string;
  result: 'pass' | 'fail' | 'partial';
  scorePercent?: number;
  weakConceptIds?: string[];
  timeSpentSeconds?: number;
}
```

**Response:**

```ts
export interface SubmitChallengeResponseDto {
  idempotency: IdempotencyDto;
  gate: ChallengeGateDetailDto;
  progressionBefore: ProgressSnapshotDto;
  progressionAfter: ProgressSnapshotDto;
  xpAwarded: number;
  rewardsGranted: RewardGrantedDto[];
  skillsUnlocked: SkillProgressDto[];
  rankChanged?: RankChangeDto;
  remediation?: RemediationDto[];
  nextMissions: MissionSummaryDto[];
  nextAction?: NextActionDto;
  emittedEvents?: AnalyticsEventReceiptDto[];
}
```

**Events emitted:**
- `complete_challenge`
- `earn_xp` if XP transaction created
- `change_rank` / `change_level` / `unlock_skill` as applicable
- `recommend_remediation` for failed/partial outcomes with recommendations
- `assign_mission` for generated remediation or unlocked next missions
- `continue_streak` if qualifying

### 6.6 Rewards, XP, and skills reads

#### `GET /api/learners/me/rewards/recent?limit=20`

**Response:**

```ts
export interface RecentRewardsResponseDto {
  rewards: RewardGrantedDto[];
}
```

#### `GET /api/learners/me/xp-transactions?limit=20`

**Response:**

```ts
export interface XpTransactionDto {
  xpTransactionId: string;
  amount: number;
  reason: 'mission_complete' | 'exercise_pass' | 'quiz_complete' | 'challenge_pass' | 'streak_bonus' | 'remediation_complete' | 'admin_adjustment';
  sourceType: 'mission' | 'challenge' | 'streak' | 'admin';
  sourceId: string;
  ruleVersion: string;
  createdAt: string;
}

export interface XpTransactionsResponseDto {
  transactions: XpTransactionDto[];
}
```

#### `GET /api/learners/me/skills`

**Response:**

```ts
export interface SkillsResponseDto {
  skills: SkillProgressDto[];
}
```

**Events emitted for read endpoints:** none.

### 6.7 Internal config validation endpoint

Protected/internal-only.

#### `POST /api/admin/progression-config/validate`

Validates config files and cross-file references before release/seed.

**Request:**

```ts
export interface ValidateProgressionConfigRequestDto {
  configVersion?: string;
  files?: Array<'paths' | 'missions' | 'rewards' | 'xp-rules' | 'rank-rules' | 'skills' | 'challenge-gates' | 'streak-rules'>;
}
```

**Response:**

```ts
export interface ValidateProgressionConfigResponseDto {
  valid: boolean;
  errors: Array<{
    file: string;
    code: string;
    path: string;
    message: string;
  }>;
  warnings: Array<{
    file: string;
    code: string;
    path: string;
    message: string;
  }>;
}
```

**Events emitted:** none.

## 7. Event emission map by API action

| API action | Backend events | Frontend events | Notes |
|---|---|---|---|
| `GET /learning-paths` | none | optional UI view later | Read only. |
| `POST /path-selection` | `select_learning_path`, `assign_mission` | none required | Backend authoritative after save. |
| `GET /dashboard` | none | `view_progress_dashboard` after render | UI event only, not progression state. |
| `GET /profile` | none | optional UI view later | Read only. |
| `POST /missions/assign-daily` | `assign_mission` per new mission | none | No duplicate events for existing missions. |
| `POST /missions/{id}/start` | `start_mission` | none required | Backend persisted start. |
| `POST /missions/{id}/complete` | `complete_mission`, `earn_xp`, `change_level`, `change_rank`, `unlock_skill`, `continue_streak`, `assign_mission`, `recommend_remediation` as applicable | none required | All authoritative; transaction/outbox. |
| `POST /exercises/{id}/attempts` | none required for Phase 1 progression dictionary | optional exercise UI events later | Attempt can feed mission/gate completion. |
| `GET /challenge-gates/{id}` | none | optional UI view later | Read only. |
| `POST /challenge-gates/{id}/start` | `start_challenge` | none required | Backend persisted start preferred. |
| `POST /challenge-gates/{id}/submit` | `complete_challenge`, `earn_xp`, `change_level`, `change_rank`, `unlock_skill`, `continue_streak`, `assign_mission`, `recommend_remediation` as applicable | none required | Backend authoritative. |
| Rewards/XP/skills reads | none | none required | Read only. |
| Config validation | none | none | Internal-only. |

## 8. Analytics property source map

### 8.1 Common required properties

| Property | Source | Notes |
|---|---|---|
| `event_version` | analytics event mapper | `1` for Phase 1 events. |
| `event_id` | backend outbox / frontend analytics service | UUID. Backend authoritative events use server-generated IDs. |
| `occurred_at` | backend clock / frontend clock for UI-only | Use backend commit time for authoritative events. |
| `environment` | deployment config | `dev`, `staging`, `prod`. |
| `platform` | request header/default | `web` for MVP. |
| `app_version` | `X-App-Version` or deployment default | Required when available; fallback `unknown-dev` allowed in local only. |
| `session_id` | `X-Session-Id` | Client-generated session UUID; backend validates shape/defaults if absent. |
| `anonymous_user_id` | backend learner analytics identity | Never email/name. For demo, stable demo analytics ID marked internal/test. |
| `user_tier` | backend learner/auth state | `guest`, `free`, `trial`, `paid`, `internal_test`. |
| `locale` | `X-Locale` | Fallback app default. |
| `timezone_offset_minutes` | `X-Timezone-Offset-Minutes` | Used for streak/context; numeric only. |
| `is_internal` | backend learner/auth state | Internal/demo users filterable from dashboards. |

### 8.2 Domain/context properties

| Property | Source | Notes |
|---|---|---|
| `learning_path_id` | learner enrollment / path config | Stable `pathId`. |
| `module_id` | mission/gate/path config | Stable module ID. |
| `lesson_id` | mission/content config | Optional when applicable. |
| `exercise_id` | mission/attempt config | Optional when applicable. |
| `mission_id` | learner mission state | Assigned mission instance. |
| `mission_template_id` | `missions.json` via learner mission | Stable template ID. |
| `challenge_id` | `challenge-gates.json` | Stable gate ID. |
| `skill_id` | `skills.json` + learner skill update | Stable skill ID. |
| `content_version` | config version | From path/mission/content config snapshot. |
| `progression_rule_version` | effective rule evaluator | Must match XP/reward/rank/streak decision. |
| `difficulty` | mission/gate/path config | Bounded enum. |
| `rank_before` / `rank_after` | progression snapshot | Stable rank IDs. |
| `level_before` / `level_after` | progression snapshot | Numeric. |
| `xp_total_before` / `xp_total_after` | XP ledger/profile snapshot | Numeric. |
| `source` | request DTO or UI event context | Bounded enum only. |

### 8.3 Outcome properties

| Property | Source | Trust level |
|---|---|---|
| `attempt_number` | backend attempt/mission service | Authoritative. |
| `result` | backend verification result | Authoritative for progression. |
| `completion_percent` | backend or bounded verification service | Do not trust arbitrary frontend truth. |
| `time_spent_seconds` | frontend observed, backend bounded | Analytics context only. |
| `verified` | backend verification service | Authoritative. |
| `verification_method` | request + mission verification rule validation | Must match allowed rule for mission/gate. |
| `reward_xp_granted` / `xp_amount` | `xp-rules.json` + backend XP transaction | Authoritative. |
| `client_request_id` | request `clientRequestId` | Stored for idempotency/diagnostics. |
| `duplicate_completion_behavior` | idempotency/mission service | Authoritative. |
| `reward_capped` / `cap_reason` | `xp-rules.json` evaluator | Authoritative. |
| `remediation_category` | bounded weak concept/remediation mapping | No free text. |

### 8.4 Deferred or optional in MVP

| Property | MVP handling |
|---|---|
| `network_type` | Deferred unless frontend can provide safely. |
| acquisition/campaign fields | Optional; not needed for Phase 1 contract. |
| monetization properties | Deferred. |
| raw exercise diagnostics | Explicitly excluded from analytics. |

## 9. Functional JSON config contract

Config files should live wherever Phase 2 implementation chooses for seeded data, but this document assumes logical names and service ownership. Each file has:

```json
{
  "schemaVersion": 1,
  "configVersion": "2026.05.phase1.1",
  "effectiveFrom": "2026-05-02T00:00:00Z",
  "items": []
}
```

All configs must be validated at startup/seed time and by the internal validation endpoint. Rules should use bounded operators only; do not evaluate arbitrary code or untrusted expressions.

### 9.1 `paths.json`

**Owner service:** `LearningPathService`, `ProgressionQueryService`  
**Purpose:** learning paths, module/rank ordering, content references, initial path defaults.

API usage:
- `GET /learning-paths` reads path summaries/rank previews.
- `POST /path-selection` validates `pathId` and initializes enrollment.
- Dashboard/profile enrich active path/current module labels.

Events:
- supplies `learning_path_id`, `module_id`, `content_version`, rank/module context.

Sample:

```json
{
  "schemaVersion": 1,
  "configVersion": "2026.05.phase1.1",
  "paths": [
    {
      "pathId": "path-dotnet-angular-fullstack",
      "slug": "dotnet-angular-fullstack",
      "title": "C#/.NET + Angular Full-Stack Path",
      "difficulty": "beginner",
      "contentVersion": "dotnet-angular-2026.05.1",
      "initialRankId": "rank-onboarding",
      "modules": [
        {
          "moduleId": "module-onboarding-setup",
          "rankId": "rank-onboarding",
          "order": 1,
          "title": "Onboarding / Setup",
          "lessonIds": ["lesson-setup-tooling"],
          "challengeGateId": "gate-local-hello-world"
        }
      ]
    }
  ]
}
```

Validation:
- path IDs unique
- module order unique and acyclic
- referenced rank/gate/lesson IDs exist in loaded config/catalog
- inactive paths cannot be selected

### 9.2 `missions.json`

**Owner service:** `MissionAssignmentService`, `MissionProgressService`  
**Purpose:** mission templates, objectives, prerequisites, verification method, assignment rules, reward references.

API usage:
- mission list/detail DTOs
- path selection / daily assignment / remediation assignment
- mission completion verification rule lookup

Events:
- supplies `mission_template_id`, `mission_type`, `mission_requirement`, `assignment_reason`, `estimated_minutes`, `difficulty`.

Sample:

```json
{
  "schemaVersion": 1,
  "configVersion": "2026.05.phase1.1",
  "missions": [
    {
      "missionTemplateId": "mission-first-api-health-check",
      "pathId": "path-dotnet-angular-fullstack",
      "moduleId": "module-onboarding-setup",
      "lessonId": "lesson-setup-tooling",
      "exerciseId": "exercise-api-health-check",
      "title": "Run your first .NET health endpoint",
      "summary": "Start the API and verify a healthy response.",
      "type": "exercise",
      "requirement": "required",
      "difficulty": "easy",
      "estimatedMinutes": 20,
      "rewardId": "reward-first-health-check",
      "assignmentRules": ["path_start"],
      "prerequisites": { "all": [] },
      "verification": {
        "method": "manual_mvp",
        "requiredCheckId": "check-health-endpoint-started"
      }
    }
  ]
}
```

Validation:
- reward references exist in `rewards.json`
- path/module/lesson/exercise references exist
- verification methods are bounded
- prerequisite operators are only `all`, `any`, `not`, `completed_mission`, `unlocked_skill`, `passed_gate`, `min_rank`, `min_level`
- no circular prerequisite chains

### 9.3 `rewards.json`

**Owner service:** `ProgressionService`, `RewardService`  
**Purpose:** reward definitions and bundles. Rewards reference XP rules and unlock targets.

API usage:
- reward previews in path/mission/gate DTOs
- reward feedback in completion responses
- recent rewards history labels

Events:
- supplies `reward_kind`, `reward_id`; combined with XP rules for `reward_xp_available` / `reward_xp_granted`.

Sample:

```json
{
  "schemaVersion": 1,
  "configVersion": "2026.05.phase1.1",
  "rewards": [
    {
      "rewardId": "reward-first-health-check",
      "label": "First API XP Bundle",
      "type": "bundle",
      "items": [
        { "type": "xp", "xpRuleId": "xp-first-verified-mission" },
        { "type": "skill_progress", "skillId": "skill-dotnet-api-basics", "points": 10 }
      ]
    }
  ]
}
```

Validation:
- bundle item types bounded
- XP items reference `xp-rules.json`
- skill/rank/module unlock targets exist
- no reward bundle recursively references itself

### 9.4 `xp-rules.json`

**Owner service:** `ProgressionService`, `RuleEvaluationService`  
**Purpose:** XP awards, retry/cap behavior, anti-farming rules.

API usage:
- reward previews
- mission/challenge completion XP transaction creation
- duplicate/retry/cap behavior

Events:
- supplies `xp_amount`, `xp_reason`, `reward_capped`, `cap_reason`, `progression_rule_version`.

Sample:

```json
{
  "schemaVersion": 1,
  "configVersion": "2026.05.phase1.1",
  "rules": [
    {
      "xpRuleId": "xp-first-verified-mission",
      "reason": "mission_complete",
      "baseAmount": 50,
      "requiresVerified": true,
      "fullRewardAttempts": 1,
      "retryMultiplier": 0.25,
      "dailyCap": 300,
      "duplicatePolicy": "same_request_replay_only"
    }
  ]
}
```

Validation:
- XP amounts non-negative unless explicit admin adjustment rule
- retry multiplier between `0` and `1`
- caps non-negative
- duplicate policy bounded

### 9.5 `rank-rules.json`

**Owner service:** `ProgressionService`  
**Purpose:** level thresholds, rank thresholds, promotion rules.

API usage:
- profile level/rank summary
- completion responses with level/rank changes
- gate unlock checks when rank-gated

Events:
- supplies `level_before/after`, `rank_before/after`, `change_reason`, `progression_rule_version`.

Sample:

```json
{
  "schemaVersion": 1,
  "configVersion": "2026.05.phase1.1",
  "levelThresholds": [
    { "level": 1, "minimumTotalXp": 0 },
    { "level": 2, "minimumTotalXp": 100 },
    { "level": 3, "minimumTotalXp": 250 }
  ],
  "ranks": [
    {
      "rankId": "rank-onboarding",
      "label": "Onboarding",
      "order": 0,
      "minimumTotalXp": 0,
      "promotionRule": { "all": [] }
    },
    {
      "rankId": "rank-csharp-fundamentals",
      "label": "C# Fundamentals",
      "order": 1,
      "minimumTotalXp": 100,
      "promotionRule": { "passed_gate": "gate-local-hello-world" }
    }
  ]
}
```

Validation:
- level thresholds monotonic
- rank order unique
- promotion rules reference valid gates/skills/missions
- no impossible prerequisite cycles

### 9.6 `skills.json`

**Owner service:** `ProgressionService`, `SkillProgressService`  
**Purpose:** skill definitions, categories, progress mappings, unlock/upgrade rules.

API usage:
- profile skills
- completion response skill unlock/upgrade feedback
- mission/gate prerequisite explanations

Events:
- supplies `skill_id`, `skill_category`, `skill_level_before/after`, `unlock_reason`.

Sample:

```json
{
  "schemaVersion": 1,
  "configVersion": "2026.05.phase1.1",
  "skills": [
    {
      "skillId": "skill-dotnet-api-basics",
      "label": ".NET API Basics",
      "category": "dotnet_api",
      "contentVersion": "dotnet-angular-2026.05.1",
      "levels": [
        { "level": 1, "requiredPoints": 10 },
        { "level": 2, "requiredPoints": 30 }
      ]
    }
  ]
}
```

Validation:
- skill IDs/categories bounded
- level thresholds monotonic
- mission/reward references target valid skills

### 9.7 `challenge-gates.json`

**Owner service:** `ChallengeGateService`, `RuleEvaluationService`  
**Purpose:** gate prerequisites, pass criteria, retry rules, remediation mappings, unlock/reward references.

API usage:
- gate detail/status
- challenge start/submit
- rank/module unlocks
- remediation mission generation

Events:
- supplies `challenge_id`, `challenge_type`, prerequisites, remediation category, reward data.

Sample:

```json
{
  "schemaVersion": 1,
  "configVersion": "2026.05.phase1.1",
  "gates": [
    {
      "gateId": "gate-local-hello-world",
      "pathId": "path-dotnet-angular-fullstack",
      "moduleId": "module-onboarding-setup",
      "title": "Local Full-Stack Hello World",
      "challengeType": "project_milestone",
      "behavior": "strict_blocker",
      "difficulty": "easy",
      "estimatedMinutes": 30,
      "prerequisites": { "completed_mission": "mission-first-api-health-check" },
      "passCriteria": { "method": "manual_mvp", "requiredCheckId": "check-angular-api-running" },
      "rewardId": "reward-gate-local-hello-world",
      "retryPolicy": { "cooldownMinutes": 0, "fullRewardAttempts": 1, "retryXpMultiplier": 0.25 },
      "remediation": [
        {
          "category": "project_structure",
          "recommendedMissionTemplateIds": ["mission-review-local-setup"]
        }
      ]
    }
  ]
}
```

Validation:
- gate behavior bounded: `strict_blocker` or `soft_recommendation`
- pass criteria bounded and versioned
- remediation references valid mission templates
- retry rules valid and non-negative

### 9.8 `streak-rules.json`

**Owner service:** `ProgressionService`, `StreakService`  
**Purpose:** streak continuation, grace/freeze/recovery behavior, qualifying actions.

API usage:
- profile streak summary
- completion responses with streak changes

Events:
- supplies `continue_streak`, `break_streak`, `grace_used`, `grace_available`, streak period.

Sample:

```json
{
  "schemaVersion": 1,
  "configVersion": "2026.05.phase1.1",
  "streaks": {
    "period": "daily",
    "qualifyingActions": ["mission_complete", "exercise_pass", "challenge_pass", "review_complete"],
    "graceDaysPerMonth": 1,
    "freezeEnabled": true,
    "timezoneSource": "client_offset"
  }
}
```

Validation:
- qualifying actions bounded
- grace/freeze counts non-negative
- timezone source bounded

## 10. Sample payloads

### 10.1 Path selection

Request:

```http
POST /api/learners/me/path-selection
Content-Type: application/json
X-Session-Id: 7c3f6b13-7f6d-4b64-a28d-c57ef1f0e912
X-App-Version: 0.1.0-dev
X-Platform: web
X-Locale: en-US
X-Timezone-Offset-Minutes: -300
```

```json
{
  "clientRequestId": "9d73c90d-591e-477a-92f0-f75aa994f530",
  "pathId": "path-dotnet-angular-fullstack",
  "selectionSource": "onboarding",
  "skillLevel": "beginner"
}
```

Response:

```json
{
  "idempotency": {
    "clientRequestId": "9d73c90d-591e-477a-92f0-f75aa994f530",
    "replay": false,
    "behavior": "new_action"
  },
  "learner": {
    "learnerId": "learner-demo",
    "displayName": "Learner",
    "userTier": "internal_test",
    "isInternal": true,
    "activePath": {
      "pathId": "path-dotnet-angular-fullstack",
      "slug": "dotnet-angular-fullstack",
      "title": "C#/.NET + Angular Full-Stack Path",
      "currentRankId": "rank-onboarding",
      "currentModuleId": "module-onboarding-setup",
      "contentVersion": "dotnet-angular-2026.05.1"
    },
    "level": 1,
    "currentXp": 0,
    "xpToNextLevel": 100,
    "totalXp": 0,
    "rank": { "rankId": "rank-onboarding", "label": "Onboarding", "order": 0, "progressPercent": 0 },
    "streak": { "currentDays": 0, "graceAvailable": true, "freezeAvailable": true },
    "skills": [],
    "attributes": [],
    "recentRewards": [],
    "nextAction": {
      "type": "start_mission",
      "label": "Start your first .NET API mission",
      "route": "/missions/lm-001",
      "missionId": "lm-001"
    }
  },
  "assignedMissions": [
    {
      "missionId": "lm-001",
      "missionTemplateId": "mission-first-api-health-check",
      "title": "Run your first .NET health endpoint",
      "summary": "Start the API and verify a healthy response.",
      "type": "exercise",
      "status": "available",
      "difficulty": "easy",
      "estimatedMinutes": 20,
      "requirement": "required",
      "rewardPreview": [{ "rewardId": "reward-first-health-check", "type": "xp", "label": "50 XP", "amount": 50 }],
      "pathId": "path-dotnet-angular-fullstack",
      "rankId": "rank-onboarding",
      "moduleId": "module-onboarding-setup",
      "lessonId": "lesson-setup-tooling",
      "exerciseId": "exercise-api-health-check",
      "contentVersion": "dotnet-angular-2026.05.1",
      "assignedForDate": "2026-05-02"
    }
  ],
  "emittedEvents": [
    { "eventName": "select_learning_path", "eventId": "evt-001", "emittedAt": "2026-05-02T14:55:00Z" },
    { "eventName": "assign_mission", "eventId": "evt-002", "emittedAt": "2026-05-02T14:55:00Z" }
  ]
}
```

### 10.2 Dashboard

Request:

```http
GET /api/learners/me/dashboard
```

Response:

```json
{
  "learner": {
    "learnerId": "learner-demo",
    "displayName": "Learner",
    "userTier": "internal_test",
    "isInternal": true,
    "activePath": {
      "pathId": "path-dotnet-angular-fullstack",
      "slug": "dotnet-angular-fullstack",
      "title": "C#/.NET + Angular Full-Stack Path",
      "currentRankId": "rank-onboarding",
      "currentModuleId": "module-onboarding-setup",
      "contentVersion": "dotnet-angular-2026.05.1"
    },
    "level": 1,
    "currentXp": 0,
    "xpToNextLevel": 100,
    "totalXp": 0,
    "rank": { "rankId": "rank-onboarding", "label": "Onboarding", "order": 0, "progressPercent": 0 },
    "streak": { "currentDays": 0, "graceAvailable": true, "freezeAvailable": true },
    "skills": [],
    "attributes": [],
    "recentRewards": [],
    "nextAction": { "type": "start_mission", "label": "Start your first .NET API mission", "route": "/missions/lm-001", "missionId": "lm-001" }
  },
  "activeMissions": [
    {
      "missionId": "lm-001",
      "missionTemplateId": "mission-first-api-health-check",
      "title": "Run your first .NET health endpoint",
      "summary": "Start the API and verify a healthy response.",
      "type": "exercise",
      "status": "available",
      "difficulty": "easy",
      "estimatedMinutes": 20,
      "requirement": "required",
      "rewardPreview": [{ "rewardId": "reward-first-health-check", "type": "xp", "label": "50 XP", "amount": 50 }],
      "pathId": "path-dotnet-angular-fullstack",
      "rankId": "rank-onboarding",
      "moduleId": "module-onboarding-setup",
      "contentVersion": "dotnet-angular-2026.05.1"
    }
  ],
  "availableGates": []
}
```

### 10.3 Mission start

Request:

```json
{
  "clientRequestId": "db380a88-a1c2-4b19-b0ff-c319a9bd7445",
  "source": "mission_detail"
}
```

Response:

```json
{
  "idempotency": {
    "clientRequestId": "db380a88-a1c2-4b19-b0ff-c319a9bd7445",
    "replay": false,
    "behavior": "new_action"
  },
  "mission": {
    "missionId": "lm-001",
    "missionTemplateId": "mission-first-api-health-check",
    "title": "Run your first .NET health endpoint",
    "summary": "Start the API and verify a healthy response.",
    "type": "exercise",
    "status": "in_progress",
    "difficulty": "easy",
    "estimatedMinutes": 20,
    "requirement": "required",
    "rewardPreview": [{ "rewardId": "reward-first-health-check", "type": "xp", "label": "50 XP", "amount": 50 }],
    "pathId": "path-dotnet-angular-fullstack",
    "rankId": "rank-onboarding",
    "moduleId": "module-onboarding-setup",
    "lessonId": "lesson-setup-tooling",
    "exerciseId": "exercise-api-health-check",
    "contentVersion": "dotnet-angular-2026.05.1",
    "objective": "Start the local API and confirm the health endpoint responds.",
    "instructions": ["Run the API project.", "Open the health endpoint.", "Confirm a successful response."],
    "learningContentRefs": [{ "contentId": "lesson-setup-tooling", "title": "Setup Tooling", "type": "lesson", "route": "/lessons/lesson-setup-tooling", "version": "dotnet-angular-2026.05.1" }],
    "verification": { "method": "manual_mvp", "description": "Confirm the endpoint responds locally.", "requiredCheckId": "check-health-endpoint-started" },
    "prerequisites": []
  },
  "emittedEvents": [{ "eventName": "start_mission", "eventId": "evt-003", "emittedAt": "2026-05-02T15:00:00Z" }]
}
```

### 10.4 Mission completion

Request:

```json
{
  "clientRequestId": "163d42e2-1904-4ab7-82ab-1990956323dc",
  "verificationMethod": "manual_mvp",
  "verificationPayload": {
    "manualConfirmation": true,
    "checkId": "check-health-endpoint-started"
  },
  "timeSpentSeconds": 820
}
```

Response:

```json
{
  "idempotency": {
    "clientRequestId": "163d42e2-1904-4ab7-82ab-1990956323dc",
    "replay": false,
    "behavior": "new_action"
  },
  "mission": {
    "missionId": "lm-001",
    "missionTemplateId": "mission-first-api-health-check",
    "title": "Run your first .NET health endpoint",
    "summary": "Start the API and verify a healthy response.",
    "type": "exercise",
    "status": "completed",
    "difficulty": "easy",
    "estimatedMinutes": 20,
    "requirement": "required",
    "rewardPreview": [{ "rewardId": "reward-first-health-check", "type": "xp", "label": "50 XP", "amount": 50 }],
    "pathId": "path-dotnet-angular-fullstack",
    "rankId": "rank-onboarding",
    "moduleId": "module-onboarding-setup",
    "lessonId": "lesson-setup-tooling",
    "exerciseId": "exercise-api-health-check",
    "contentVersion": "dotnet-angular-2026.05.1",
    "objective": "Start the local API and confirm the health endpoint responds.",
    "instructions": [],
    "learningContentRefs": [],
    "verification": { "method": "manual_mvp", "description": "Confirm the endpoint responds locally.", "requiredCheckId": "check-health-endpoint-started" },
    "prerequisites": [],
    "completion": {
      "completedAt": "2026-05-02T15:12:00Z",
      "xpAwarded": 50,
      "rewardsGranted": [
        {
          "rewardId": "reward-first-health-check",
          "learnerRewardId": "lr-001",
          "type": "xp",
          "label": "50 XP",
          "amount": 50,
          "awardedAt": "2026-05-02T15:12:00Z",
          "sourceType": "mission",
          "sourceId": "lm-001",
          "ruleVersion": "2026.05.phase1.1"
        }
      ],
      "clientRequestId": "163d42e2-1904-4ab7-82ab-1990956323dc"
    }
  },
  "progressionBefore": { "level": 1, "currentXp": 0, "xpToNextLevel": 100, "totalXp": 0, "rankId": "rank-onboarding", "rankLabel": "Onboarding", "currentStreakDays": 0 },
  "progressionAfter": { "level": 1, "currentXp": 50, "xpToNextLevel": 50, "totalXp": 50, "rankId": "rank-onboarding", "rankLabel": "Onboarding", "currentStreakDays": 1 },
  "xpAwarded": 50,
  "rewardsGranted": [
    {
      "rewardId": "reward-first-health-check",
      "learnerRewardId": "lr-001",
      "type": "xp",
      "label": "50 XP",
      "amount": 50,
      "awardedAt": "2026-05-02T15:12:00Z",
      "sourceType": "mission",
      "sourceId": "lm-001",
      "ruleVersion": "2026.05.phase1.1"
    }
  ],
  "skillsUnlocked": [],
  "skillsUpgraded": [
    {
      "skillId": "skill-dotnet-api-basics",
      "label": ".NET API Basics",
      "category": "dotnet_api",
      "level": 1,
      "status": "upgraded",
      "progressPoints": 10,
      "curriculumRefs": ["exercise-api-health-check"]
    }
  ],
  "streakChanged": { "before": 0, "after": 1, "graceUsed": false },
  "nextMissions": [],
  "nextAction": { "type": "attempt_gate", "label": "Try the local hello-world gate", "route": "/challenge-gates/gate-local-hello-world", "gateId": "gate-local-hello-world" },
  "emittedEvents": [
    { "eventName": "complete_mission", "eventId": "evt-004", "emittedAt": "2026-05-02T15:12:00Z" },
    { "eventName": "earn_xp", "eventId": "evt-005", "emittedAt": "2026-05-02T15:12:00Z" },
    { "eventName": "unlock_skill", "eventId": "evt-006", "emittedAt": "2026-05-02T15:12:00Z" },
    { "eventName": "continue_streak", "eventId": "evt-007", "emittedAt": "2026-05-02T15:12:00Z" }
  ]
}
```

### 10.5 Idempotent replay of same completion request

Same mission, same `clientRequestId`, same payload.

Response: `200 OK` with original response body except:

```json
{
  "idempotency": {
    "clientRequestId": "163d42e2-1904-4ab7-82ab-1990956323dc",
    "replay": true,
    "behavior": "idempotent_replay"
  }
}
```

No new XP/rewards/outbox events are created.

### 10.6 Duplicate completion with different request ID

Different `clientRequestId` after completion.

Response: `409 Conflict`

```json
{
  "title": "Mission already completed",
  "status": 409,
  "code": "MISSION_ALREADY_COMPLETED",
  "message": "This mission has already been completed. Refresh progress to see the latest rewards and next action.",
  "traceId": "00-safe-trace-id",
  "currentState": {
    "missionId": "lm-001",
    "status": "completed",
    "completedAt": "2026-05-02T15:12:00Z",
    "progression": { "level": 1, "currentXp": 50, "xpToNextLevel": 50, "totalXp": 50, "rankId": "rank-onboarding", "rankLabel": "Onboarding", "currentStreakDays": 1 }
  }
}
```

No new XP/rewards/outbox events are created.

### 10.7 `complete_mission` event payload example

```json
{
  "event_version": 1,
  "event_id": "evt-004",
  "occurred_at": "2026-05-02T15:12:00Z",
  "environment": "dev",
  "platform": "web",
  "app_version": "0.1.0-dev",
  "session_id": "7c3f6b13-7f6d-4b64-a28d-c57ef1f0e912",
  "anonymous_user_id": "anon-demo-learner",
  "user_tier": "internal_test",
  "locale": "en-US",
  "timezone_offset_minutes": -300,
  "is_internal": true,
  "learning_path_id": "path-dotnet-angular-fullstack",
  "module_id": "module-onboarding-setup",
  "lesson_id": "lesson-setup-tooling",
  "exercise_id": "exercise-api-health-check",
  "mission_id": "lm-001",
  "mission_template_id": "mission-first-api-health-check",
  "content_version": "dotnet-angular-2026.05.1",
  "progression_rule_version": "2026.05.phase1.1",
  "difficulty": "intro",
  "mission_type": "exercise",
  "attempt_number": 1,
  "result": "pass",
  "completion_percent": 100,
  "time_spent_seconds": 820,
  "verified": true,
  "verification_method": "manual_dev_seed",
  "reward_xp_granted": 50,
  "client_request_id": "163d42e2-1904-4ab7-82ab-1990956323dc",
  "duplicate_completion_behavior": "new_attempt"
}
```

Note: for analytics, `manual_mvp` may map to `manual_dev_seed` while the MVP is demo/internal only. If real users are allowed, manual verification must be feature-flagged or replaced with a stronger bounded proof.

## 11. Transaction and consistency rules

Mission completion and challenge submission must be atomic:

1. Load learner state and config versions.
2. Validate ownership, state, prerequisites, and idempotency.
3. Validate bounded verification evidence.
4. Compute progression before snapshot.
5. Apply XP/rewards using `rewards.json` + `xp-rules.json`.
6. Update profile totals, level/rank using `rank-rules.json`.
7. Update skills using `skills.json`.
8. Update streak using `streak-rules.json`.
9. Apply unlocks/gate/remediation/next mission assignment using `paths.json`, `missions.json`, and `challenge-gates.json`.
10. Insert analytics outbox events using the same committed state.
11. Save idempotency result for replay.
12. Commit.
13. Return authoritative DTO.

If any step fails before commit, no progression events should be emitted.

## 12. Privacy and safety constraints

Never include in API analytics payloads:

- email, name, phone, username, or display name
- raw code
- free-text answers
- raw stack traces
- tutor/chat messages
- secrets, API keys, environment variables, tokens
- unbounded exception messages
- sensitive demographics

Allowed:

- stable content/config IDs
- learner analytics ID that is not PII
- bounded enum result/category codes
- numeric counts/scores/timing
- safe trace IDs for support correlation

Before public/beta exposure:
- add basic throttling/rate limiting to attempt/completion endpoints
- keep demo/internal users filterable with `is_internal` / `user_tier`
- define retention/deletion expectations for analytics identity and demo learner state

## 13. QA/design validation checklist

Before Phase 2 implementation starts, reviewers/testers should validate:

- [ ] All retryable writes include `clientRequestId`.
- [ ] Same `clientRequestId` replay returns original success without duplicate XP/events.
- [ ] Different request after completed mission returns `409 MISSION_ALREADY_COMPLETED`.
- [ ] Canonical event names match the event dictionary.
- [ ] API DTO fields can source every required analytics property or explicitly default/defer it.
- [ ] Backend, not Angular, computes XP/rewards/rank/skills/streaks.
- [ ] Config files are split by function and schema-validated.
- [ ] Reward previews and granted rewards come from `rewards.json` + `xp-rules.json`.
- [ ] Mission assignment rules live in `MissionAssignmentService`, not controllers/UI.
- [ ] Challenge gate lock/pass/remediation rules remain backend-owned.
- [ ] Analytics outbox events are inserted only after server acceptance and in the same transaction.
- [ ] No analytics payload contains PII, raw code, free-text answers, or raw stack traces.
- [ ] Demo/internal users are filterable from product dashboards.

## 14. Open decisions that remain product/implementation choices

These are no longer contract blockers if default assumptions above are accepted, but product should still decide before public MVP:

1. Demo learner only vs account/login from the start. Contract assumes `/me` works for both.
2. SQLite-first vs PostgreSQL-first. Contract is persistence-agnostic.
3. Strict vs soft challenge gates. Config supports both; first full-stack gate recommendation is `strict_blocker` unless product chooses otherwise.
4. Rank naming tone. IDs stay stable; labels are configurable.
5. `manual_mvp` vs real quiz/exercise verification. Contract supports `manual_mvp` only as bounded/demo/internal seed behavior.
6. Analytics provider. Contract assumes backend outbox can map to whichever provider is selected.

## 15. Implementation sequencing recommendation

1. Define JSON schemas and seed minimal valid files for the first C#/.NET + Angular loop.
2. Implement config loader/validator with cross-file reference checks.
3. Implement learner demo identity and `/api/learners/me` resolver.
4. Implement path selection + first mission assignment.
5. Implement dashboard read model.
6. Implement mission start and complete with idempotency.
7. Implement XP ledger, reward history, profile summary update, and analytics outbox events.
8. Add tests for config validation, duplicate completion, XP/reward once-only behavior, and event payload source mapping.
9. Add challenge gate APIs after mission loop is stable.
