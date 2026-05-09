# Phase 2 Backend Base Loop Implementation Notes

**Task:** #34 `Phase 2 backend implementation for config foundation and progression base loop`  
**Owner:** backend-dev  
**Date:** 2026-05-02  
**Status:** ready for review / scaffolded in repo

## Scope implemented

Created a narrow ASP.NET Core backend scaffold under `backend/SoftwareEdu.Api` plus minimal progression config fixtures under `config/progression`.

The slice follows the Phase 1 contract and Phase 2 guardrails:

- `/api/learners/me` resolves to a seeded internal demo learner (`learner-demo-internal`).
- SQLite is configured for local/demo persistence through EF Core.
- EF model includes relational constraints for:
  - learner + mission template uniqueness,
  - XP transaction uniqueness by `(learnerId, idempotencyKey)`,
  - idempotency record uniqueness by `(learnerId, clientRequestId)`.
- Progression config uses small functional files loaded from a manifest.
- The canonical dev/demo verification name is `manual_dev_seed`; deprecated `manual_mvp` fails config validation.
- Backend emits canonical analytics outbox rows for accepted progression mutations.

## Files added

- `backend/SoftwareEdu.Api/SoftwareEdu.Api.csproj`
- `backend/SoftwareEdu.Api/Program.cs`
- `backend/SoftwareEdu.Api/appsettings.json`
- `backend/SoftwareEdu.Api/Domain/Entities.cs`
- `backend/SoftwareEdu.Api/Data/ProgressionDbContext.cs`
- `backend/SoftwareEdu.Api/Config/ProgressionConfigCatalog.cs`
- `backend/SoftwareEdu.Api/Dtos/ProgressionDtos.cs`
- `backend/SoftwareEdu.Api/Services/*`
- `backend/SoftwareEdu.Api/Endpoints/EndpointMappings.cs`
- `config/progression/*.json`
- `schemas/progression/*.schema.json`
- `backend/README.md`

## API base loop

Implemented/scaffolded routes:

1. `GET /api/learning-paths`
   - reads active path summaries from `paths.json`.
2. `POST /api/learners/me/path-selection`
   - validates `clientRequestId`, selects the active path, initializes profile path/rank/module, assigns first mission(s), writes `select_learning_path` and `assign_mission` events.
3. `GET /api/learners/me/dashboard`
   - returns profile and active missions without mutating progression.
4. `GET /api/learners/me/missions/{missionId}`
   - returns mission detail enriched from config.
5. `POST /api/learners/me/missions/{missionId}/start`
   - transitions assigned mission to in progress and writes `start_mission` event.
6. `POST /api/learners/me/missions/{missionId}/complete`
   - accepts `manual_dev_seed` + `manualConfirmation: true`, grants XP once, updates profile/streak, unlocks the configured skill, records reward and XP transaction, and writes canonical outbox events.

## Config fixture

Tiny fixture only:

- Path: `fullstack-dotnet-angular`
- Rank: `rank-e-onboarding`
- Module: `module-orientation`
- Mission: `mission-meet-your-stack`
- Reward: `reward-first-stack-map` (`+40 XP`, unlocks `.NET API Basics`)
- Skill: `skill-dotnet-api-basics`

## Intentional deferrals

- Full auth/account login.
- Broad curriculum seeding.
- Challenge attempt/pass/fail flows.
- Full JSON Schema validation library integration; current startup validation is semantic/in-code and schema files are present as initial contracts.
- Real analytics dispatcher; outbox rows are persisted only.
- Production-grade migration files and PostgreSQL test pass.

## Verification attempted

The sandbox does not include `dotnet`, `python`, `python3`, `node`, `sqlite3`, or the dashboard `agent-task` binary, so I could not run `dotnet build`, execute the API, validate JSON with a schema tool, or update dashboard task #34 through the requested CLI.

Smallest available gate run instead:

- repo inspection via `find`/`grep`;
- direct file inspection with shell tools;
- command availability checks for `dotnet`, `python`, `node`, `sqlite3`.

## Blockers / follow-up for reviewer

1. Run `dotnet restore && dotnet build backend/SoftwareEdu.Api/SoftwareEdu.Api.csproj` in an environment with the .NET 8 SDK.
2. Smoke-test the base loop with real HTTP requests.
3. Replace `EnsureCreated()` with migrations before sharing the DB schema outside the local/demo slice.
4. Wire proper JSON Schema validation if strict schema compliance becomes a Phase 2 gate.
5. Update dashboard task #34 to `in_review` from a host/session where `/root/projects/openclaw-team-dashboard/bin/agent-task` is available.
