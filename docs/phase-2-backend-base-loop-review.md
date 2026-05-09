# Phase 2 Backend Base Loop Review

**Task:** #34 `Phase 2 backend implementation for config foundation and progression base loop`  
**Reviewer:** reviewer subagent  
**Date:** 2026-05-03  
**Verdict:** conditional / changes required before marking done

## Verification

- Read reviewed scope: `backend/SoftwareEdu.Api`, `config/progression`, `schemas/progression`, `docs/phase-2-backend-base-loop-implementation.md`, `backend/README.md`, and relevant Phase 1 contract docs.
- Could not run `dotnet restore`, `dotnet build`, API smoke tests, or EF/runtime tests because `dotnet` is not installed in this sandbox.
- Could not update dashboard task #34 because `/root/projects/openclaw-team-dashboard/bin/agent-task` is not mounted/available in this sandboxed runtime, and host override is blocked by policy.

## Blocking / required issues

1. **[MAJOR] Completion mutations are not transactionally safe against concurrent duplicate completion.**  
   `ProgressionService.CompleteMissionAsync` checks `mission.Status`, then mutates mission/profile/rewards/XP/outbox across multiple operations without an explicit transaction, concurrency token, conditional update, or uniqueness on `(learnerId, sourceId)` for XP/rewards. Two different `clientRequestId`s racing against the same assigned mission can both observe a non-completed mission and award XP/rewards. The existing unique index on `(learnerId, idempotencyKey)` only protects same-key retries, not different-key duplicate completions. Required: wrap progression mutation/outbox writes in one transaction and add a source-level guard/unique constraint or optimistic concurrency check for mission completion.

2. **[MAJOR] Mission verification is not validated against the mission template.**  
   Completion accepts any `manual_dev_seed` request with `manualConfirmation=true` before loading the mission/template, and it ignores `verificationPayload.checkId`. This works for the one demo fixture but breaks the config-driven contract once any other verification method/check exists. Required: load the mission/template first, require `request.VerificationMethod == template.Verification.Method`, enforce `RequiredCheckId` when configured, bound/validate analytics-only fields such as `timeSpentSeconds`, and keep `manual_dev_seed` gated to internal/dev/demo contexts.

3. **[MAJOR] XP-to-next-level math is wrong for API semantics.**  
   `ApplyLevel` sets `profile.XpToNextLevel = level.XpToNextLevel`; with 40 XP on a 100-XP level, the API returns `xpToNextLevel=100` instead of the expected remaining `60`. This also distorts rank `progressPercent`. Required: compute remaining XP to the next threshold (or rename the field if it intentionally means level span, but that would diverge from the Phase 1 DTO/sample contract).

4. **[MAJOR] Config foundation is incomplete: manifest files and schemas do not actually validate most config.**  
   The manifest requires `challengeGates` and `streakRules`, but `ProgressionConfigCatalog` never reads or validates those files. The schema files are placeholders with only envelope fields and `additionalProperties: true`, so malformed domain arrays/enums/references are not caught by JSON Schema. Required: at least read all manifest-declared files, fail on missing/invalid files, and either implement strict schemas or explicitly downgrade/remove schema readiness claims from task completion.

5. **[MAJOR] Repeated start calls with different request IDs emit duplicate `start_mission` events.**  
   `StartMissionAsync` emits `start_mission` whenever the mission is not completed, even if it was already started by a previous request. Different `clientRequestId`s against an already-started mission should not create duplicate authoritative start analytics. Required: return current state without a new event or use a clear conflict/idempotent behavior.

## Non-blocking observations

- `MissionDetailDto` always returns `completion: null`, including immediately after completion, so completion response detail does not fully match the canonical DTO. This may be acceptable for the narrow scaffold but should be fixed before UI depends on mission detail completion summaries.
- `EnsureCreated()` is correctly documented as local/demo only; migrations remain a required follow-up before broader sharing.
- Error handling uses safe `ProblemDetails` for known `ApiException`s and avoids raw exception text for unknown failures.

## Required next steps

1. Run `dotnet restore && dotnet build backend/SoftwareEdu.Api/SoftwareEdu.Api.csproj` in an environment with .NET 8 SDK.
2. Add focused tests/smoke checks for: path selection idempotency, start replay/duplicate start, completion replay, duplicate completion with different request IDs, XP remaining math, verification method/check mismatch, and config validation failures.
3. Address the blocking issues above, then move task #34 back to review.

## Dashboard update attempt

Requested dashboard CLI is unavailable here. From a host/session with dashboard access, log the review and keep task #34 in review or move it back to in progress/blocked until fixes land, for example:

```bash
/root/projects/openclaw-team-dashboard/bin/agent-task log 34 --hours 0.9 --agent reviewer --note "Reviewed Phase 2 backend base loop. Conditional/changes required: concurrency/idempotency safety, template-bound verification, XP remaining math, incomplete config/schema validation, duplicate start analytics. dotnet unavailable in sandbox; build not run."
/root/projects/openclaw-team-dashboard/bin/agent-task review 34 --note "Review complete with blocking backend issues; do not mark done until fixes are implemented and dotnet build/smoke tests run in SDK environment. See docs/phase-2-backend-base-loop-review.md."
```
