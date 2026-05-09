# Phase 2 Backend Blocker Resolution

**Task:** #34 Phase 2 backend implementation: config foundation and progression base loop  
**Date:** 2026-05-03  
**Status:** ready for reviewer re-check after Docker smoke verification

## Blockers addressed

1. **Concurrent duplicate completion / double award risk**
   - Wrapped mission completion mutation, XP/reward writes, outbox writes, idempotency response write, and completion response persistence in a database transaction.
   - Added source-level uniqueness guards:
     - `XpTransaction`: unique `(LearnerId, SourceType, SourceId, Reason)`
     - `LearnerReward`: unique `(LearnerId, SourceType, SourceId, RewardId)`
   - Completion now rejects already-completed missions or already-applied reward sources with `409 MISSION_ALREADY_COMPLETED`.

2. **Mission verification not bound to template**
   - Completion now loads the mission/template before verification.
   - Requires `request.VerificationMethod == template.Verification.Method`.
   - Enforces `VerificationPayload.CheckId == template.Verification.RequiredCheckId` when configured.
   - Bounds `timeSpentSeconds` to `0..86400` when supplied.

3. **XP-to-next-level API semantics**
   - `ApplyLevel` now stores remaining XP to the next threshold in `XpToNextLevel`.
   - Example: 40 XP into a 100 XP level returns `xpToNextLevel = 60`.

4. **Config foundation incompleteness**
   - Manifest-declared `challenge-gates.json` and `streak-rules.json` are now read during catalog load.
   - Catalog validation now checks envelope consistency, IDs/uniqueness, path/rank/module/reward/skill references, supported enum values, monotonic level thresholds, XP caps, duplicate completion behavior, streak rules, and `manual_dev_seed` production restrictions.

5. **Duplicate start analytics**
   - Repeated mission start with a different `clientRequestId` against an already-started mission now returns current mission state with `idempotency.behavior = already_started_noop` and emits no duplicate `start_mission` event.

## Verification run

Command:

```bash
scripts/smoke-backend.sh
```

Result: pass.

The smoke test now verifies:

- Docker-based .NET 8 restore/build succeeds.
- `GET /api/learning-paths` succeeds.
- Path selection assigns a mission.
- Starting a mission succeeds.
- Duplicate start with a different `clientRequestId` emits no duplicate analytics event.
- Completion with wrong template `checkId` returns `422`.
- Completion with correct `manual_dev_seed` check succeeds.
- Duplicate completion with a different `clientRequestId` returns `409`.
- Successful completion grants XP and emits `complete_mission`, `earn_xp`, `continue_streak`, and `unlock_skill`.

## Remaining follow-up

- Reviewer should re-check task #34.
- These are still smoke/integration checks; focused unit/API tests can be added next if we want stronger regression coverage.

## Reviewer re-check follow-up — challenge gate validation

Date: 2026-05-03

The reviewer re-check identified one remaining config-validation gap. `ProgressionConfigCatalog` now validates each `challenge-gates.json` gate for:

- non-blank `pathId` referencing an existing path
- non-blank `rankId` referencing a rank inside that path
- optional `moduleId` referencing a module inside that rank when supplied
- non-negative `requiredXp`
- supported `behavior` values: `strict_blocker`, `soft_recommendation`

`schemas/progression/challenge-gates.schema.json` was also tightened from envelope-only validation to require the `gates` array and validate the gate field shapes/enums/non-negative XP at JSON-schema level.

Verification update: `scripts/smoke-backend.sh` was rerun successfully in the main workspace on 2026-05-03. Docker-based restore/build passed, and the smoke flow verified path selection, mission start, duplicate-start no-op analytics behavior, wrong `checkId` rejection, successful completion, duplicate-completion rejection, XP award, and expected analytics/outbox events.
