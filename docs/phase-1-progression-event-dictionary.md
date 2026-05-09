# Phase 1 Progression Event Dictionary

**Task:** #25 `Phase 1 analytics design: progression event dictionary`  
**Owner:** analytics-release / main completion assist  
**Date:** 2026-05-02  
**Phase:** Phase 1 — Base Product Design  
**Status:** ready for implementation/QA review  
**Related docs:**
- `docs/analytics-discovery-handoff.md`
- `docs/learning-progression-system-requirements.md`
- `docs/dotnet-angular-learning-content-proposal.md`
- `docs/phase-1-backend-domain-design.md`
- `docs/phase-1-angular-api-design.md`
- `docs/phase-1-early-design-review.md`

## 1. Purpose

This dictionary defines MVP analytics events for the first progression loop:

> learner selects the C#/.NET + Angular path → first mission assigned → learner starts/completes mission → XP/reward granted → progress updates → analytics event emitted

Analytics must measure verified learning progress, not passive attention. The MVP should be able to answer:

- Do learners choose a path and receive a clear first mission?
- Do learners start and complete verified learning actions?
- Which missions/challenges cause failure, retry, or drop-off?
- Are XP, level, rank, skill, and streak changes happening as expected?
- Does the progression loop improve activation and return behavior?

## 2. Naming and versioning rules

- Event names use `{verb}_{noun}` or `{verb}_{noun}_{qualifier}`.
- MVP events use `event_version: 1`.
- Do not change the meaning or type of an existing property without incrementing the event version.
- Prefer stable IDs and bounded enums over display labels or free text.
- Events that represent authoritative progression state should be emitted from the backend/outbox after server acceptance, not from optimistic UI state.
- Client/UI events may be used for screen interaction, but they must not be the source of truth for XP, mission completion, rank, skill, or challenge outcomes.

## 3. Privacy and safety constraints

Never send:

- names, emails, usernames, phone numbers, or direct identifiers
- raw source code
- free-text answers
- chat/tutor messages
- raw stack traces
- sensitive demographics
- unbounded error text
- secrets, tokens, environment variables, or connection strings

Use:

- anonymous/stable analytics IDs
- internal content IDs
- normalized enum values
- numeric scores/counts/timing
- bounded error/category codes
- server-generated event IDs for authoritative events

## 4. Common required properties

Required on every event:

| Property | Type | Allowed values / notes |
|---|---:|---|
| `event_version` | number | `1` |
| `event_id` | string | UUID; server-generated for authoritative events |
| `occurred_at` | string | ISO-8601 timestamp |
| `environment` | string | `dev`, `staging`, `prod` |
| `platform` | string | `web` for MVP |
| `app_version` | string | semantic/build version if available |
| `session_id` | string | generated session UUID |
| `anonymous_user_id` | string | stable analytics ID; no email/name |
| `user_tier` | string | `guest`, `free`, `trial`, `paid`, `internal_test` |
| `locale` | string | e.g. `en-US` |
| `timezone_offset_minutes` | number | client offset when available |
| `is_internal` | boolean | exclude internal/test users from product dashboards |

Common context properties when applicable:

| Property | Type | Notes |
|---|---:|---|
| `learning_path_id` | string | e.g. `fullstack-dotnet-angular` |
| `module_id` | string | stable module/rank grouping ID |
| `lesson_id` | string | stable lesson ID |
| `exercise_id` | string | stable exercise ID |
| `mission_id` | string | assigned mission instance ID |
| `mission_template_id` | string | stable mission definition ID |
| `challenge_id` | string | stable challenge gate ID |
| `skill_id` | string | stable skill ID |
| `content_version` | string | curriculum/rule content version |
| `progression_rule_version` | string | rule set version used for awards/unlocks |
| `difficulty` | string | `intro`, `beginner`, `intermediate`, `advanced` |
| `rank_before` / `rank_after` | string | rank/tier IDs |
| `level_before` / `level_after` | number | learner level |
| `xp_total_before` / `xp_total_after` | number | total XP |
| `source` | string | bounded screen/action origin |

## 5. MVP event definitions

### 5.1 `select_learning_path`

**Purpose:** learner chooses the C#/.NET + Angular path.  
**Trigger:** path selection is confirmed during onboarding or setup.  
**Emitter:** backend after saved selection, or frontend only if no persistence exists yet.

Required properties:

- common required properties
- `learning_path_id`
- `path_family`: `full_stack`, `backend`, `frontend`, `fundamentals`
- `skill_level`: `beginner`, `intermediate`, `advanced`, `unknown`
- `selection_source`: `onboarding`, `settings`, `admin_seed`

Do not include free-text learner goals.

### 5.2 `assign_mission`

**Purpose:** system assigns a mission to guide the next action.  
**Trigger:** backend creates/refreshes active mission list after path selection, session start, daily reset, remediation, or completion.  
**Emitter:** backend/outbox.

Required properties:

- common required properties
- `learning_path_id`
- `mission_id`
- `mission_template_id`
- `module_id`
- `content_version`
- `mission_type`: `lesson`, `exercise`, `quiz`, `project_task`, `challenge_prep`, `review`
- `mission_requirement`: `required`, `optional`, `bonus`
- `assignment_reason`: `path_start`, `daily_reset`, `progression_unlock`, `remediation`, `manual_seed`
- `reward_xp_available` number
- `estimated_minutes` number
- `difficulty`

### 5.3 `start_mission`

**Purpose:** learner actively begins a mission.  
**Trigger:** learner opens mission detail or presses start.  
**Emitter:** frontend; backend may enrich if mission state is persisted.

Required properties:

- common required properties
- `learning_path_id`
- `mission_id`
- `mission_template_id`
- `module_id`
- `lesson_id` when applicable
- `mission_type`
- `attempt_number` number
- `source`: `dashboard`, `mission_detail`, `notification`, `remediation`

### 5.4 `complete_mission`

**Purpose:** verified mission objective is completed.  
**Trigger:** backend accepts completion after validation.  
**Emitter:** backend/outbox.

Required properties:

- common required properties
- `learning_path_id`
- `mission_id`
- `mission_template_id`
- `module_id`
- `lesson_id` when applicable
- `exercise_id` when applicable
- `mission_type`
- `attempt_number` number
- `result`: `pass`, `partial`, `fail`, `skipped`
- `completion_percent` number from 0 to 100
- `time_spent_seconds` number
- `verified` boolean
- `verification_method`: `quiz_score`, `exercise_pass`, `api_state_change`, `manual_dev_seed`, `challenge_pass`
- `reward_xp_granted` number
- `client_request_id` string for idempotent/retryable completion requests
- `duplicate_completion_behavior`: `ignored`, `idempotent_replay`, `retry_reward_capped`, `new_attempt`

Notes:

- Passive content views must not emit successful `complete_mission` unless paired with a verified check.
- This event should align with the final API contract decision around `clientRequestId`.

### 5.5 `earn_xp`

**Purpose:** XP transaction is created.  
**Trigger:** backend records an XP ledger entry.  
**Emitter:** backend/outbox.

Required properties:

- common required properties
- `xp_transaction_id`
- `xp_amount` number
- `xp_reason`: `mission_complete`, `exercise_pass`, `quiz_complete`, `challenge_pass`, `streak_bonus`, `remediation_complete`, `admin_adjustment`
- `xp_total_before`
- `xp_total_after`
- `source_event`: `complete_mission`, `complete_challenge`, `continue_streak`, `admin_adjustment`
- `source_id`
- `reward_capped` boolean
- `cap_reason`: `none`, `retry_limit`, `daily_limit`, `duplicate_prevention`, `manual_override`
- `progression_rule_version`

### 5.6 `change_level`

**Purpose:** learner level changes after XP update.  
**Trigger:** backend progression calculation crosses a level threshold.  
**Emitter:** backend/outbox.

Required properties:

- common required properties
- `level_before`
- `level_after`
- `xp_total_before`
- `xp_total_after`
- `change_reason`: `xp_threshold_crossed`, `admin_adjustment`, `rule_recalculation`
- `progression_rule_version`

### 5.7 `change_rank`

**Purpose:** rank/tier changes after verified progression.  
**Trigger:** backend unlocks a new rank/tier.  
**Emitter:** backend/outbox.

Required properties:

- common required properties
- `rank_before`
- `rank_after`
- `learning_path_id`
- `module_id`
- `change_reason`: `challenge_pass`, `module_complete`, `admin_adjustment`, `rule_recalculation`
- `progression_rule_version`

### 5.8 `unlock_skill`

**Purpose:** learner unlocks or upgrades a skill mapped to real competency.  
**Trigger:** backend confirms requirements are met.  
**Emitter:** backend/outbox.

Required properties:

- common required properties
- `skill_id`
- `skill_category`: `csharp`, `dotnet_api`, `angular`, `typescript`, `debugging`, `data_modeling`, `testing`, `problem_solving`
- `skill_level_before` number
- `skill_level_after` number
- `unlock_reason`: `mission_complete`, `exercise_pass`, `challenge_pass`, `rule_recalculation`
- `learning_path_id`
- `module_id`
- `content_version`
- `progression_rule_version`

### 5.9 `start_challenge`

**Purpose:** learner begins a challenge gate.  
**Trigger:** learner starts the challenge.  
**Emitter:** frontend or backend if challenge attempt is persisted at start.

Required properties:

- common required properties
- `challenge_id`
- `learning_path_id`
- `module_id`
- `challenge_type`: `coding_task`, `quiz`, `debugging_prompt`, `project_milestone`
- `attempt_number` number
- `rank_before`
- `difficulty`
- `prerequisites_met` boolean

### 5.10 `complete_challenge`

**Purpose:** challenge gate attempt finishes.  
**Trigger:** backend accepts/scored challenge outcome.  
**Emitter:** backend/outbox.

Required properties:

- common required properties
- `challenge_id`
- `learning_path_id`
- `module_id`
- `challenge_type`: `coding_task`, `quiz`, `debugging_prompt`, `project_milestone`
- `attempt_number` number
- `result`: `pass`, `fail`, `partial`
- `score_percent` number from 0 to 100 when applicable
- `time_spent_seconds` number
- `remediation_recommended` boolean
- `remediation_category`: `none`, `concept_review`, `syntax_practice`, `debugging_practice`, `project_structure`, `api_design`
- `reward_xp_granted` number
- `client_request_id` string for idempotent/retryable completion requests

### 5.11 `continue_streak`

**Purpose:** learner extends a meaningful-action streak.  
**Trigger:** backend records first verified learning action for a streak period.  
**Emitter:** backend/outbox.

Required properties:

- common required properties
- `streak_count_before` number
- `streak_count_after` number
- `streak_period`: `daily`, `weekly`
- `qualifying_action`: `mission_complete`, `exercise_pass`, `challenge_pass`, `review_complete`
- `grace_used` boolean
- `timezone_offset_minutes`

### 5.12 `break_streak`

**Purpose:** learner loses an active streak.  
**Trigger:** backend streak calculation determines the streak is broken.  
**Emitter:** backend/outbox or derived analytics job.

Required properties:

- common required properties
- `streak_count_before` number
- `streak_period`: `daily`, `weekly`
- `break_reason`: `missed_period`, `grace_expired`, `manual_reset`, `rule_recalculation`
- `grace_available` boolean

### 5.13 `recommend_remediation`

**Purpose:** system recommends focused review after a failed/partial attempt.  
**Trigger:** backend maps failure outcome to remediation content.  
**Emitter:** backend/outbox.

Required properties:

- common required properties
- `learning_path_id`
- `source_event`: `complete_mission`, `complete_challenge`, `submit_exercise`
- `source_id`
- `remediation_category`: `concept_review`, `syntax_practice`, `debugging_practice`, `project_structure`, `api_design`
- `recommended_mission_template_id`
- `recommended_module_id`
- `priority`: `low`, `medium`, `high`

### 5.14 `view_progress_dashboard`

**Purpose:** learner views progression dashboard/status.  
**Trigger:** dashboard route/screen renders successfully.  
**Emitter:** frontend.

Required properties:

- common required properties
- `learning_path_id` when available
- `rank_before` as current rank
- `level_before` as current level
- `active_mission_count` number
- `unread_reward_count` number
- `source`: `route_load`, `nav_click`, `post_completion_redirect`

Use this only for engagement/UX; it must not drive progression state.

## 6. Derived metrics and KPIs

Primary activation metric:

- **First learning loop completed:** learner selects a path, starts first mission, completes a verified mission, and receives feedback/XP within the first session or 24 hours.

Recommended metrics:

- Path selection rate
- First mission assignment success rate
- First mission start rate
- First mission verified completion rate
- Mission completion rate by mission type/module/difficulty
- Challenge pass/fail/retry rate
- XP earned per active learner per day/week
- Level/rank progression distribution
- Skill unlock rate by module
- Streak continuation rate and streak break rate
- Remediation recommendation acceptance/completion rate
- D1/D7/D30 return by first-loop completion cohort

## 7. Implementation recommendations

- Use a backend outbox for server-authoritative events: `assign_mission`, `complete_mission`, `earn_xp`, `change_level`, `change_rank`, `unlock_skill`, `complete_challenge`, `continue_streak`, `break_streak`, and `recommend_remediation`.
- Emit frontend-only interaction events for screen/view/start events where server persistence is not needed.
- Include `clientRequestId` / `client_request_id` on retryable write flows and preserve it in analytics for duplicate-completion diagnosis.
- Keep analytics payloads separate from domain objects; map domain entities into bounded event DTOs.
- Add schema tests that fail when required properties are missing or enum values drift.
- Exclude `is_internal = true` from product dashboards by default.

## 8. QA checklist

Before Phase 2 implementation is considered ready:

- [ ] Every MVP event has an owner/emitter: frontend, backend, or derived job.
- [ ] Required properties exist in API/domain DTOs or can be derived safely.
- [ ] No event includes PII, raw code, free text answers, or raw stack traces.
- [ ] Duplicate mission/challenge completion requests produce idempotent analytics behavior.
- [ ] XP/rank/skill/streak events are emitted only after server acceptance.
- [ ] Event names and enum values are covered by automated schema tests.
- [ ] Internal/demo users can be filtered from product dashboards.
- [ ] Analytics implementation is reconciled with the final backend/frontend API contract.

## 9. Open decisions

- Final analytics provider/SDK and whether events flow directly to provider, internal API, or both.
- Canonical route/API contract for learner identity: `/api/learners/me/*` vs explicit learner IDs.
- Final duplicate completion behavior for retries, replay, and XP caps.
- Exact streak grace/freeze rules and whether streak breaks are emitted immediately or derived daily.
- Which challenge results need score percentages versus pass/fail only.
- Whether `view_progress_dashboard` and other UI engagement events belong in MVP or can wait until later.
