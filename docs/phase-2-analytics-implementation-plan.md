# Phase 2 Analytics Implementation Plan — Backend Outbox Events

**Task:** #36 `Phase 2 analytics implementation plan`  
**Owner:** analytics-release / main completion assist  
**Date:** 2026-05-02  
**Phase:** Phase 2 — Base Slice Design + Implementation  
**Status:** ready for implementation review  
**Related docs:**
- `docs/phase-1-progression-event-dictionary.md`
- `docs/phase-1-canonical-api-event-contract.md`
- `docs/phase-1-wrap-up-review.md`
- `docs/phase-1-backend-domain-design.md`
- `docs/phase-1-qa-test-design.md`

## 1. Scope

This plan covers analytics for the **Phase 2 narrow vertical slice only**:

1. demo learner selects the C#/.NET + Angular path;
2. backend assigns the first mission;
3. learner starts the mission;
4. learner completes a bounded verified action;
5. backend awards XP/reward once;
6. profile/progression updates;
7. backend writes canonical analytics events through an outbox.

Out of scope for this base loop:

- challenge gate attempts/pass/fail events;
- frontend-only dashboard view analytics;
- exercise-specific standalone analytics;
- real auth/account analytics;
- production analytics provider integration beyond an outbox dispatcher seam;
- rank promotion unless the tiny fixture explicitly needs it.

## 2. Phase 2 event set

### Required happy-path events

Emit these for the base loop:

1. `select_learning_path`
2. `assign_mission`
3. `start_mission`
4. `complete_mission`
5. `earn_xp`

### Conditional side-effect events

Emit only when the committed backend state actually changes:

6. `change_level`
7. `unlock_skill`
8. `continue_streak`
9. `assign_mission` for a newly assigned next mission after completion

### Failure/remediation event

10. `recommend_remediation` only when a failed/partial verified completion produces bounded remediation.

### Deferred from the base loop

Do not emit these in the first Phase 2 slice unless product explicitly expands scope:

- `start_challenge`
- `complete_challenge`
- `change_rank`, unless the tiny fixture supports rank change without challenge gates
- `break_streak`
- `view_progress_dashboard`

Recommendation: keep `change_rank` out of the first base-loop fixture. Phase 1 wrap-up recommends deferring challenge gates and rank promotion complexity until the path-selection → mission-completion → XP/reward loop is stable.

## 3. Backend/outbox emission points

### `POST /api/learners/me/path-selection`

After transaction commits learner path/enrollment and first mission assignment:

- `select_learning_path`
- one `assign_mission` per newly created learner mission

No duplicate events on idempotent replay.

### `POST /api/learners/me/missions/{missionId}/start`

After mission state changes from assigned/available to started/in-progress:

- `start_mission`

No event if mission was already started and the request is an idempotent replay.

### `POST /api/learners/me/missions/{missionId}/complete`

In the same transaction as mission completion, XP ledger, rewards, profile updates, skill/streak updates, and next mission assignment:

- `complete_mission`
- `earn_xp` if an XP transaction is created
- `change_level` if level changes
- `unlock_skill` for each new skill unlock/upgrade
- `continue_streak` if the action qualifies for streak continuation
- `assign_mission` for each newly assigned next/remediation mission
- `recommend_remediation` if result is `fail`/`partial` and remediation is generated

Do not emit `complete_mission`, `earn_xp`, or side-effect events on:

- same `clientRequestId` replay;
- different `clientRequestId` after an already completed mission;
- failed transaction rollback;
- verification failure with no accepted completion.

## 4. Outbox write model

Recommended table/entity: `outbox_events`.

Minimum fields:

| Field | Notes |
|---|---|
| `id` / `event_id` | UUID; also used in payload common properties |
| `event_name` | canonical event name |
| `event_version` | `1` for Phase 2 |
| `occurred_at` | backend transaction time |
| `aggregate_type` | e.g. `LearnerPathEnrollment`, `LearnerMission`, `XpTransaction` |
| `aggregate_id` | stable aggregate/public ID |
| `learner_id` | internal learner ID, not emitted externally if provider should not receive it |
| `anonymous_user_id` | analytics-safe learner identity |
| `payload_json` | bounded analytics payload DTO |
| `status` | `pending`, `published`, `failed`, `dead_letter` |
| `attempt_count` | dispatcher retry count |
| `last_error_code` | bounded error/category code only |
| `created_at` | row creation time |
| `published_at` | nullable successful publish time |

Write outbox rows in the same database transaction as progression state changes. Dispatch can be a later background worker; Phase 2 acceptance only requires durable, queryable pending outbox records plus tests.

Do not serialize domain entities directly. Use dedicated analytics DTOs/mappers.

## 5. Common property source map

| Property | Source |
|---|---|
| `event_version` | analytics mapper constant, `1` |
| `event_id` | outbox row UUID |
| `occurred_at` | backend transaction/commit time |
| `environment` | deployment/app config |
| `platform` | `X-Platform`, default `web` |
| `app_version` | `X-App-Version`, fallback `unknown-dev` in local only |
| `session_id` | `X-Session-Id`, validated UUID or generated safe fallback |
| `anonymous_user_id` | learner analytics identity; never display name/email |
| `user_tier` | learner type/auth state; demo uses `internal_test` |
| `locale` | `X-Locale`, fallback app default |
| `timezone_offset_minutes` | `X-Timezone-Offset-Minutes`, numeric bounded fallback |
| `is_internal` | learner type/auth state; demo learner must be `true` |

## 6. Event-specific payload mapping

### `select_learning_path`

Emission point: path selection after saved enrollment.

| Property | Source |
|---|---|
| `learning_path_id` | request `pathId` validated against `paths.json` |
| `path_family` | path config family, e.g. `full_stack` |
| `skill_level` | request `skillLevel`, default `unknown` |
| `selection_source` | request `selectionSource`, bounded enum |

### `assign_mission`

Emission point: mission assignment service after new learner mission insert.

| Property | Source |
|---|---|
| `learning_path_id` | learner enrollment/path config |
| `mission_id` | new `LearnerMission` stable/public ID |
| `mission_template_id` | `missions.json` mission template |
| `module_id` | mission template/path config |
| `content_version` | path/mission config version |
| `mission_type` | mission template type |
| `mission_requirement` | mission template requirement |
| `assignment_reason` | `path_start`, `daily_reset`, `progression_unlock`, `remediation`, `manual_seed` |
| `reward_xp_available` | reward preview from `rewards.json` + `xp-rules.json` |
| `estimated_minutes` | mission template |
| `difficulty` | event enum; prefer `intro`/`beginner` for the first fixture |

### `start_mission`

Emission point: persisted mission start.

| Property | Source |
|---|---|
| `learning_path_id` | learner mission/template/path |
| `mission_id` | learner mission |
| `mission_template_id` | mission template |
| `module_id` | mission template |
| `lesson_id` | mission template, when applicable |
| `mission_type` | mission template |
| `attempt_number` | mission/attempt service |
| `source` | request `source`, bounded enum |

### `complete_mission`

Emission point: accepted mission completion after verification.

| Property | Source |
|---|---|
| `learning_path_id` | learner enrollment/path |
| `mission_id` | learner mission |
| `mission_template_id` | mission template |
| `module_id` | mission template |
| `lesson_id` | mission template, when applicable |
| `exercise_id` | mission template/evidence, when applicable |
| `mission_type` | mission template |
| `attempt_number` | mission progress service |
| `result` | backend verification result |
| `completion_percent` | backend verification result, bounded 0–100 |
| `time_spent_seconds` | request hint bounded by backend |
| `verified` | backend verification service |
| `verification_method` | canonical Phase 2 value; use `manual_dev_seed` unless product freezes `manual_mvp` instead |
| `reward_xp_granted` | XP transaction amount |
| `client_request_id` | request `clientRequestId` |
| `duplicate_completion_behavior` | mission/idempotency service; normally `new_attempt` for accepted first completion |

### `earn_xp`

Emission point: XP transaction insert.

| Property | Source |
|---|---|
| `xp_transaction_id` | XP ledger row ID |
| `xp_amount` | XP ledger amount |
| `xp_reason` | XP service reason, e.g. `mission_complete` |
| `xp_total_before` | profile snapshot before transaction |
| `xp_total_after` | profile snapshot after transaction |
| `source_event` | `complete_mission` |
| `source_id` | mission ID or XP source ID |
| `reward_capped` | XP rule evaluation |
| `cap_reason` | `none`, `retry_limit`, `daily_limit`, `duplicate_prevention`, `manual_override` |
| `progression_rule_version` | loaded rule set version |

### `change_level`

Emit only if XP crosses a level threshold.

| Property | Source |
|---|---|
| `level_before` | profile snapshot before XP application |
| `level_after` | profile after XP application |
| `xp_total_before` | profile snapshot before transaction |
| `xp_total_after` | profile after transaction |
| `change_reason` | `xp_threshold_crossed` for base loop |
| `progression_rule_version` | loaded rule set version |

### `unlock_skill`

Emit only if mission completion unlocks/upgrades a skill.

| Property | Source |
|---|---|
| `skill_id` | `skills.json` stable ID |
| `skill_category` | skill config enum |
| `skill_level_before` | previous learner skill state |
| `skill_level_after` | new learner skill state |
| `unlock_reason` | `mission_complete` |
| `learning_path_id` | learner enrollment/path |
| `module_id` | mission/module config |
| `content_version` | content config version |
| `progression_rule_version` | loaded rule set version |

### `continue_streak`

Emit only when completion qualifies as the first meaningful action in the current streak period.

| Property | Source |
|---|---|
| `streak_count_before` | streak state before update |
| `streak_count_after` | streak state after update |
| `streak_period` | `daily` for base loop unless product freezes otherwise |
| `qualifying_action` | `mission_complete` |
| `grace_used` | streak service |
| `timezone_offset_minutes` | request/header common context |

### `recommend_remediation`

Emit only when failed/partial verified completion creates bounded remediation.

| Property | Source |
|---|---|
| `learning_path_id` | learner enrollment/path |
| `source_event` | `complete_mission` |
| `source_id` | mission ID |
| `remediation_category` | bounded backend category |
| `recommended_mission_template_id` | generated remediation mission template |
| `recommended_module_id` | module config |
| `priority` | `low`, `medium`, `high` |

## 7. Idempotency and duplicate behavior

Analytics must follow the canonical API contract:

- Same action + same `clientRequestId` replay returns original success when available.
- Replays must not create new XP, rewards, profile changes, or outbox rows.
- Same `clientRequestId` reused for a different payload/action returns `409 IDEMPOTENCY_CONFLICT`.
- Different `clientRequestId` after mission already completed returns `409 MISSION_ALREADY_COMPLETED`.
- Blocked duplicate attempts should not emit new authoritative analytics events.

For `complete_mission`, accepted first completion maps to `duplicate_completion_behavior: new_attempt`. Same-request replay should return the original response but not insert another event. If the system later emits diagnostic duplicate-attempt analytics, that should be a separate non-authoritative event and is out of Phase 2 base-loop scope.

## 8. Privacy and safety requirements

Analytics payloads must not include:

- names, emails, usernames, phone numbers, or direct identifiers;
- raw source code;
- free-text answers;
- chat/tutor messages;
- raw stack traces;
- secrets, tokens, environment variables, or connection strings;
- unbounded backend error text.

Use stable IDs, bounded enums, numeric scores/counts/timing, and bounded error/category codes.

Demo/local learner events should include:

- `user_tier: internal_test`
- `is_internal: true`

Product dashboards should exclude internal/test events by default.

## 9. Implementation sequence

1. Add `OutboxEvent` EF Core entity and migration for SQLite/local MVP.
2. Add analytics DTOs for the Phase 2 event set.
3. Add `AnalyticsContext` builder for common properties from learner/request/config.
4. Add `AnalyticsEventMapper` methods per event.
5. Add `OutboxWriter` that inserts pending outbox rows inside the caller transaction.
6. Wire path-selection service to emit `select_learning_path` and initial `assign_mission` events.
7. Wire mission-start service to emit `start_mission` only when state changes.
8. Wire mission-completion service to emit accepted completion, XP, and side-effect events in the same transaction.
9. Add query/dev inspection endpoint or CLI/test helper for pending outbox rows if helpful for QA.
10. Add unit/integration tests for payloads, privacy, idempotency, and rollback behavior.

## 10. Acceptance tests

Minimum tests before task completion:

- Path selection creates exactly one `select_learning_path` and one `assign_mission` for the first mission.
- Idempotent path-selection replay creates no additional outbox rows.
- Mission start creates one `start_mission` when state changes.
- Idempotent mission-start replay creates no additional outbox rows.
- Accepted mission completion creates `complete_mission` and `earn_xp` in the same transaction as mission/XP/profile updates.
- Completion that changes level emits `change_level`; completion that does not change level does not emit it.
- Skill unlock emits `unlock_skill` only when a new unlock/upgrade occurs.
- Streak continuation emits `continue_streak` only for qualifying first action in period.
- Same `clientRequestId` replay returns original success and creates no duplicate events.
- Different `clientRequestId` after completed mission returns `MISSION_ALREADY_COMPLETED` and creates no new XP/events.
- Transaction rollback creates no durable outbox rows.
- Analytics payloads contain no PII/raw code/free-text answers/raw stack traces.
- Demo learner events include `is_internal: true` and `user_tier: internal_test`.

## 11. Open decisions / freezes needed

Before or during the first analytics implementation PR, freeze these decisions:

1. Verification method canonical value: recommend `manual_dev_seed` for persisted/config/analytics naming, with any `manual_mvp` API alias documented explicitly if retained.
2. SQLite is the Phase 2 local/demo persistence target, with EF Core mappings kept PostgreSQL-compatible.
3. Challenge gates and rank promotion are deferred from first analytics slice unless product explicitly adds them.
4. Manual verification is dev/demo/internal only and must not become a production learner proof mechanism.
5. Analytics provider is deferred; outbox pending rows and tests are sufficient for Phase 2 base-loop acceptance.

## 12. Handoff notes

Recommended next assignee: backend-dev.

This plan should be implemented after or alongside the Phase 2 backend vertical slice. Frontend should not emit optimistic progression events. Angular can pass safe common context headers (`X-Platform`, `X-App-Version`, `X-Session-Id`, `X-Locale`, `X-Timezone-Offset-Minutes`) and render server-returned progression/reward state.
