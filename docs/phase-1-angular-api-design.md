# Phase 1 Angular Frontend + API Design

**Task:** #24 `Phase 1 frontend/API design: Angular MVP architecture`  
**Owner:** codex  
**Date:** 2026-05-02  
**Phase:** Phase 1 — Base Product Design  
**Status:** ready for review

## 1. Purpose and scope

This document defines the Angular MVP architecture and frontend/API contract for the first usable learning loop:

> learner selects the C#/.NET + Angular path → app assigns first mission → learner completes a verified learning task → backend records completion → XP/reward is awarded → frontend shows updated progress → analytics event is emitted.

The design is intentionally small. It should support Phase 2 implementation without prematurely building the full curriculum, auth system, admin UI, or advanced personalization.

## 2. Assumptions

- First build is **web-only Angular + .NET API**.
- MVP can use a **demo learner profile** instead of full account/login unless product decides otherwise.
- Angular should use **standalone components** and modern Angular patterns.
- State should be simple and local to the frontend app at first; avoid NgRx until workflows become more complex.
- API contract should be stable enough for backend/frontend parallel work, but can be refined after backend domain modeling.
- XP must be awarded only from server-accepted completion actions, not passive page views.
- Analytics payloads must avoid PII, raw code, free-text answers, and stack traces.

## 3. Angular app structure

Recommended initial structure:

```text
src/app/
  app.config.ts
  app.routes.ts
  core/
    api/
      api-client.service.ts
      api-error.model.ts
    config/
      app-environment.token.ts
    layout/
      app-shell.component.ts
      top-nav.component.ts
    telemetry/
      analytics.service.ts
      analytics-event.model.ts
  features/
    onboarding/
      path-selection.page.ts
      learning-path-card.component.ts
      onboarding.service.ts
    dashboard/
      dashboard.page.ts
      progress-summary.component.ts
      active-missions.component.ts
      recent-rewards.component.ts
      next-action.component.ts
    missions/
      mission-detail.page.ts
      mission-card.component.ts
      mission-objective.component.ts
      mission-reward.component.ts
      mission-completion-panel.component.ts
    profile/
      profile.page.ts
      skill-list.component.ts
      attribute-list.component.ts
      rank-progress.component.ts
    challenge-gates/
      challenge-gate.page.ts
      gate-prerequisites.component.ts
      remediation-list.component.ts
  shared/
    ui/
      loading-state.component.ts
      empty-state.component.ts
      error-state.component.ts
      xp-bar.component.ts
      status-pill.component.ts
    models/
      learner.models.ts
      learning-path.models.ts
      mission.models.ts
      reward.models.ts
      challenge.models.ts
  state/
    learner-store.service.ts
    mission-store.service.ts
```

### Structure notes

- `core/` contains singleton app services and cross-cutting concerns.
- `features/` groups route-level pages and feature-specific presentational components.
- `shared/` contains reusable UI and DTO/domain TypeScript models.
- `state/` contains lightweight stores that compose API calls and expose view state.
- Keep teaching/content rendering minimal in MVP; mission details can link to simple content blocks or placeholder lesson steps until curriculum storage is designed.

## 4. Routing plan

Recommended routes:

| Route | Component | Purpose | MVP requirement |
| --- | --- | --- | --- |
| `/` | redirect | Send learner to dashboard or onboarding | yes |
| `/onboarding/path` | `PathSelectionPage` | Select C#/.NET + Angular path | yes |
| `/dashboard` | `DashboardPage` | Main learner home: level, XP, active missions, next action | yes |
| `/missions/:missionId` | `MissionDetailPage` | Mission objective, reward, completion action | yes |
| `/profile` | `ProfilePage` | Rank, XP, skills, attributes, recent rewards | useful in MVP; can be simple |
| `/challenge-gates/:gateId` | `ChallengeGatePage` | Gate status/prerequisites/remediation | optional for first slice, but route should be reserved |
| `**` | not-found/redirect | Safe fallback | yes |

MVP navigation should keep the learner loop obvious:

1. First visit with no active path → `/onboarding/path`.
2. After path selection → `/dashboard`.
3. Dashboard primary CTA → first active mission detail.
4. Mission completion → reward feedback on same page, then dashboard refresh.

## 5. Page/component responsibilities

### 5.1 Onboarding/path selection

**Primary components**
- `PathSelectionPage`
- `LearningPathCardComponent`

**Responsibilities**
- Fetch available learning paths.
- Show the C#/.NET + Angular path with outcome, difficulty, rank/module preview, and estimated commitment.
- Submit selected path.
- Transition learner to dashboard with first assigned mission visible.

### 5.2 Dashboard

**Primary components**
- `DashboardPage`
- `ProgressSummaryComponent`
- `ActiveMissionsComponent`
- `MissionCardComponent`
- `RecentRewardsComponent`
- `NextActionComponent`

**Responsibilities**
- Load learner profile/progress summary.
- Load 1–3 active missions.
- Show level, XP progress, rank, streak, active path, unlocked skills summary, and recent rewards.
- Highlight the recommended next action.
- Support loading, empty, and API error states.

### 5.3 Mission detail

**Primary components**
- `MissionDetailPage`
- `MissionObjectiveComponent`
- `MissionRewardComponent`
- `MissionCompletionPanelComponent`

**Responsibilities**
- Show mission title, objective, difficulty, estimate, verification method, and advertised reward.
- Provide start action if mission is not started.
- Provide completion action for MVP verification.
- Display completion result: XP earned, level/rank changes, skills unlocked, next mission/gate unlocked.
- Prevent duplicate completion button behavior once completed or while request is pending.

### 5.4 Profile/progression

**Primary components**
- `ProfilePage`
- `RankProgressComponent`
- `SkillListComponent`
- `AttributeListComponent`

**Responsibilities**
- Show progression details with brief explanations.
- Show skills and attributes mapped to real competencies.
- Show recent XP/reward history.
- Support empty/new-user state.

### 5.5 Challenge gate placeholder

**Primary components**
- `ChallengeGatePage`
- `GatePrerequisitesComponent`
- `RemediationListComponent`

**Responsibilities**
- Display gate lock/unlock status and prerequisites.
- Show pass/fail/remediation status when gate mechanics are implemented.
- In the first MVP slice, this may be read-only or linked from dashboard only when a gate exists.

## 6. Services and API layer

Recommended services:

| Service | Responsibility |
| --- | --- |
| `ApiClientService` | Thin wrapper around Angular `HttpClient`; base URL, headers, common error mapping |
| `OnboardingService` | Learning path list and path selection |
| `LearnerStoreService` | Load/cache learner summary, refresh after rewards |
| `MissionStoreService` | Load active missions, mission detail, start/complete mission |
| `AnalyticsService` | Emit safe client-side analytics events or forward events where appropriate |

### API client behavior

- Use environment-configured API base URL, e.g. `https://localhost:5001/api` in local dev.
- Use typed DTOs for every request/response.
- Map API errors into a small UI-friendly shape:

```ts
export interface ApiErrorView {
  status: number;
  code: string;
  message: string;
  retryable: boolean;
}
```

- Never expose raw backend exception details to the learner.

## 7. State management recommendation

Use **Angular signals with small feature stores** for MVP.

Recommended pattern:

```ts
@Injectable({ providedIn: 'root' })
export class LearnerStoreService {
  readonly profile = signal<LearnerProfileDto | null>(null);
  readonly loading = signal(false);
  readonly error = signal<ApiErrorView | null>(null);

  async loadProfile(): Promise<void> { /* call API, set signals */ }
  applyCompletion(result: CompleteMissionResponseDto): void { /* update profile/rewards */ }
}
```

Why this is preferred for MVP:

- Simple enough for a small app and teaching context.
- Avoids NgRx setup overhead before workflows justify it.
- Works well with standalone components and route-level data loading.
- Easy to replace later with NgRx/ComponentStore if mission generation, auth, offline work, or admin state grows.

Use RxJS where `HttpClient` naturally returns observables, but expose simple view state to components. Do not introduce global event buses or complex reducers in Phase 2 unless required.

## 8. DTO/API contract draft

Base URL: `/api`

### 8.1 Common types

```ts
export type MissionStatus = 'locked' | 'available' | 'in_progress' | 'completed';
export type MissionType = 'lesson' | 'exercise' | 'quiz' | 'project_task' | 'challenge_gate';
export type VerificationMethod = 'manual_mvp' | 'quiz_passed' | 'exercise_passed' | 'api_check' | 'test_passed';
export type GateStatus = 'locked' | 'available' | 'passed' | 'failed';

export interface ApiErrorDto {
  code: string;
  message: string;
  details?: Record<string, string[]>;
  traceId?: string;
}

export interface RewardDto {
  rewardId: string;
  type: 'xp' | 'badge' | 'skill_unlock' | 'rank_unlock' | 'title';
  label: string;
  amount?: number;
  skillId?: string;
  rankId?: string;
}
```

### 8.2 Learning paths

#### `GET /api/learning-paths`

Returns selectable paths.

```ts
export interface LearningPathSummaryDto {
  pathId: string;
  slug: string;
  title: string;
  subtitle: string;
  outcome: string;
  difficulty: 'beginner' | 'intermediate' | 'advanced';
  estimatedWeeks?: number;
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

#### `POST /api/learners/me/path-selection`

Selects active path and assigns first missions.

```ts
export interface SelectPathRequestDto {
  pathId: string;
}

export interface SelectPathResponseDto {
  learner: LearnerProfileDto;
  assignedMissions: MissionSummaryDto[];
  emittedEvents: AnalyticsEventReceiptDto[];
}
```

MVP backend can resolve `learners/me` to a demo learner until auth exists.

### 8.3 Learner profile/progress

#### `GET /api/learners/me/profile`

```ts
export interface LearnerProfileDto {
  learnerId: string;
  displayName: string;
  activePath?: ActivePathDto;
  level: number;
  currentXp: number;
  xpToNextLevel: number;
  totalXp: number;
  rank: RankDto;
  streak: StreakDto;
  skills: SkillProgressDto[];
  attributes: AttributeProgressDto[];
  recentRewards: RewardHistoryDto[];
  nextAction?: NextActionDto;
}

export interface ActivePathDto {
  pathId: string;
  slug: string;
  title: string;
  currentRankId: string;
  currentModuleId?: string;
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
}

export interface SkillProgressDto {
  skillId: string;
  label: string;
  level: number;
  status: 'locked' | 'unlocked' | 'upgraded';
  curriculumRefs: string[];
}

export interface AttributeProgressDto {
  attributeId: string;
  label: string;
  score: number;
  description: string;
}

export interface RewardHistoryDto {
  rewardId: string;
  label: string;
  type: RewardDto['type'];
  amount?: number;
  earnedAt: string;
  sourceMissionId?: string;
}

export interface NextActionDto {
  type: 'select_path' | 'start_mission' | 'continue_mission' | 'attempt_gate';
  label: string;
  route: string;
  missionId?: string;
  gateId?: string;
}
```

### 8.4 Dashboard summary

#### `GET /api/learners/me/dashboard`

This endpoint is recommended for first frontend integration to reduce round trips.

```ts
export interface DashboardResponseDto {
  learner: LearnerProfileDto;
  activeMissions: MissionSummaryDto[];
  availableGates: ChallengeGateSummaryDto[];
}
```

### 8.5 Missions

#### `GET /api/learners/me/missions?status=active`

```ts
export interface MissionSummaryDto {
  missionId: string;
  title: string;
  summary: string;
  type: MissionType;
  status: MissionStatus;
  difficulty: 'easy' | 'medium' | 'hard';
  estimatedMinutes: number;
  required: boolean;
  rewardPreview: RewardDto[];
  pathId: string;
  rankId: string;
  moduleId?: string;
  dueDate?: string;
}

export interface MissionsResponseDto {
  missions: MissionSummaryDto[];
}
```

#### `GET /api/learners/me/missions/{missionId}`

```ts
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
  rewardsGranted: RewardDto[];
}
```

#### `POST /api/learners/me/missions/{missionId}/start`

Optional for MVP but useful for analytics and status.

```ts
export interface StartMissionResponseDto {
  mission: MissionDetailDto;
  emittedEvents: AnalyticsEventReceiptDto[];
}
```

#### `POST /api/learners/me/missions/{missionId}/complete`

Server validates whether completion is acceptable and returns authoritative progression changes.

```ts
export interface CompleteMissionRequestDto {
  verificationMethod: VerificationMethod;
  verificationPayload?: {
    quizAttemptId?: string;
    exerciseAttemptId?: string;
    manualConfirmation?: boolean;
  };
}

export interface CompleteMissionResponseDto {
  mission: MissionDetailDto;
  progressionBefore: ProgressSnapshotDto;
  progressionAfter: ProgressSnapshotDto;
  xpAwarded: number;
  rewardsGranted: RewardDto[];
  skillsUnlocked: SkillProgressDto[];
  rankChanged?: RankChangeDto;
  nextMissions: MissionSummaryDto[];
  nextAction?: NextActionDto;
  emittedEvents: AnalyticsEventReceiptDto[];
}

export interface ProgressSnapshotDto {
  level: number;
  currentXp: number;
  xpToNextLevel: number;
  totalXp: number;
  rankId: string;
  rankLabel: string;
}

export interface RankChangeDto {
  fromRankId: string;
  fromRankLabel: string;
  toRankId: string;
  toRankLabel: string;
}
```

Duplicate completion behavior:

- If already completed, backend should return `409` with code `MISSION_ALREADY_COMPLETED`, or return an idempotent success with `xpAwarded: 0`. Choose one behavior before implementation.
- Frontend should disable completion once local state says completed.

### 8.6 Challenge gates

#### `GET /api/learners/me/challenge-gates/{gateId}`

```ts
export interface ChallengeGateSummaryDto {
  gateId: string;
  title: string;
  status: GateStatus;
  difficulty: 'easy' | 'medium' | 'hard';
  estimatedMinutes: number;
  rewardPreview: RewardDto[];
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
}

export interface RemediationDto {
  conceptId: string;
  label: string;
  recommendedMissionIds: string[];
}
```

Gate attempt/pass/fail APIs can wait until gates are implemented, but reserve paths:

- `POST /api/learners/me/challenge-gates/{gateId}/start`
- `POST /api/learners/me/challenge-gates/{gateId}/submit`

### 8.7 Analytics receipts

Backend may emit progression events directly. Frontend can also emit UI lifecycle events, but reward/progression events should be backend-authoritative.

```ts
export interface AnalyticsEventReceiptDto {
  eventName: string;
  eventId: string;
  emittedAt: string;
}
```

Recommended MVP backend-authoritative events:

- `learning_path_selected`
- `mission_assigned`
- `mission_started`
- `mission_completed`
- `xp_earned`
- `level_changed`
- `rank_changed`
- `skill_unlocked`

## 9. MVP screen-data mapping

| Screen | Data needed | Endpoint(s) | Writes |
| --- | --- | --- | --- |
| Path selection | available learning paths | `GET /api/learning-paths` | `POST /api/learners/me/path-selection` |
| Dashboard | learner profile, active missions, gate summaries | `GET /api/learners/me/dashboard` | none |
| Mission detail | mission detail, verification rule, reward preview | `GET /api/learners/me/missions/{missionId}` | `POST /start`, `POST /complete` |
| Reward feedback | completion result, XP, rewards, next missions | response from `POST /complete` | none |
| Profile | full learner profile and recent rewards | `GET /api/learners/me/profile` | none |
| Challenge gate | gate status, prereqs, remediation | `GET /api/learners/me/challenge-gates/{gateId}` | later: start/submit |

## 10. MVP user flow

1. App boots and calls `GET /api/learners/me/dashboard`.
2. If no `activePath`, redirect to `/onboarding/path`.
3. Learner selects `C#/.NET + Angular` via `POST /api/learners/me/path-selection`.
4. Backend creates/updates active path, assigns initial missions, emits `learning_path_selected` and `mission_assigned`.
5. Frontend routes to `/dashboard` and displays first active mission.
6. Learner opens `/missions/:missionId`.
7. Optional: frontend calls `POST /start`; backend emits `mission_started`.
8. Learner completes MVP verification action.
9. Frontend calls `POST /complete`.
10. Backend validates completion, creates XP transaction, updates progression, grants rewards/unlocks, emits progression events.
11. Frontend displays reward feedback and updates dashboard/profile state from the completion response.

## 11. Integration sequence for Phase 2

Recommended implementation order:

1. **Backend mock contract / static seed**
   - Implement DTOs and endpoints with seeded demo learner/path/missions.
   - Keep completion server-authoritative even if verification is `manual_mvp`.

2. **Angular shell + routes**
   - Create app shell, route config, loading/error/empty UI primitives.

3. **Path selection flow**
   - Fetch paths and select the full-stack path.
   - Verify first missions appear after selection.

4. **Dashboard read model**
   - Implement `GET /dashboard` integration.
   - Render progress summary and mission cards.

5. **Mission detail + completion**
   - Implement mission detail page and complete action.
   - Render reward feedback from `CompleteMissionResponseDto`.

6. **Profile/progression page**
   - Render skills, attributes, rank, streak, and recent rewards.

7. **Analytics plumbing**
   - Ensure backend emits progression events.
   - Add frontend UI events only where useful and safe.

8. **Hardening pass**
   - Duplicate completion behavior.
   - API error mapping.
   - Refresh/retry behavior.
   - Acceptance tests for first learning loop.

## 12. API error and validation rules

Recommended error codes:

| Code | HTTP | Meaning | Frontend behavior |
| --- | --- | --- | --- |
| `ACTIVE_PATH_REQUIRED` | 409 | Mission/dashboard requires path selection | route to onboarding |
| `MISSION_NOT_FOUND` | 404 | Mission unavailable for learner | show error and dashboard link |
| `MISSION_LOCKED` | 409 | Prerequisites not met | show missing prerequisites |
| `MISSION_ALREADY_COMPLETED` | 409 | Duplicate completion attempt | refresh mission/dashboard |
| `VERIFICATION_FAILED` | 422 | Completion did not meet verification rule | show remediation/retry guidance |
| `VALIDATION_ERROR` | 400 | Request shape invalid | show safe message |
| `SERVER_ERROR` | 500 | Unexpected backend failure | show retryable error |

## 13. Testing and acceptance hooks

Frontend acceptance checks for Phase 2:

- New/demo learner without active path is routed to path selection.
- Selecting the C#/.NET + Angular path shows dashboard with first mission.
- Dashboard displays level, XP, rank, streak, active path, active mission, and reward preview.
- Mission detail displays objective, estimated time, verification method, and reward.
- Completing a mission updates mission status, XP, level/progress display, recent rewards, and next action.
- Duplicate click on complete does not grant duplicate XP in UI.
- API failure states are visible and recoverable.
- No analytics payload contains PII, raw code, free-text answers, or raw stack traces.

## 14. Open questions

1. Should MVP use a demo learner (`/learners/me`) or implement account/login from the start?
2. Should mission completion duplicate behavior be idempotent success with `xpAwarded: 0` or `409 MISSION_ALREADY_COMPLETED`?
3. Should Angular MVP use `manual_mvp` completion first, or should the first mission include a real quiz/exercise verification?
4. Should challenge gates be strict blockers or soft recommendations for the MVP?
5. Should rank names be plain (`Novice`, `Apprentice`) or original game-flavored names?
6. Should backend use minimal APIs or controllers for teaching clarity?
7. Should persistence start with SQLite for local simplicity or PostgreSQL for production realism?
8. What exact Angular version should Phase 2 target, and should the curriculum explicitly teach standalone components/signals from day one?

## 15. Handoff notes

### Backend implementation notes

- Implement `/api/learners/me/*` against a seeded demo learner if auth is deferred.
- Keep XP awards and progression changes server-authoritative.
- Persist XP transactions separately from learner profile totals when persistence is added.
- Return complete mission responses with enough data for frontend to update without extra immediate refetch.
- Emit progression analytics from backend for authoritative events.
- Keep progression rules configurable by data, even if initial data is seeded JSON or database seed rows.

### Frontend implementation notes

- Start with standalone Angular pages and signals-based stores.
- Build UI around the `DashboardResponseDto` and `CompleteMissionResponseDto` first.
- Treat backend DTOs as external contracts; avoid mutating them deeply in components.
- Disable completion actions while pending and after completion.
- Centralize API error mapping so pages do not duplicate backend error handling.
- Use route-level lazy loading once components grow, but do not over-optimize initial scaffolding.

### QA/tester handoff

- This doc defines the expected frontend/API behavior for the first learning loop.
- QA should validate onboarding → path selection → dashboard → mission detail → mission completion → reward/progress update → analytics event receipts.
- QA should include duplicate completion, locked mission, verification failure, and safe analytics payload scenarios.

## 16. Review readiness

This document is ready for Phase 1 review. It should be reconciled with backend domain/data model design and UX flow/wireframe outputs before Phase 2 implementation begins.
