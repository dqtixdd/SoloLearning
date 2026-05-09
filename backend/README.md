# Backend MVP scaffold

Phase 2 backend base loop scaffold for the software edu app.

## Project

- `SoftwareEdu.Api` — ASP.NET Core 8 minimal API.
- Persistence: EF Core + SQLite for local/demo (`ProgressionDbContext`). Mappings use string stable IDs and relational constraints that can move to PostgreSQL later.
- Identity: `/api/learners/me/*` resolves to seeded `learner-demo-internal` through `DemoLearnerResolver`.
- Verification: the tiny dev fixture uses canonical `manual_dev_seed`; `manual_mvp` is intentionally rejected during config validation.

## Implemented routes

- `GET /api/learning-paths`
- `POST /api/learners/me/path-selection`
- `GET /api/learners/me/dashboard`
- `GET /api/learners/me/profile`
- `GET /api/learners/me/missions/{missionId}`
- `POST /api/learners/me/missions/{missionId}/start`
- `POST /api/learners/me/missions/{missionId}/complete`

## Notes

This is intentionally narrow: one active path, one starting mission, one XP reward, one skill unlock, and outbox rows for canonical analytics events. Challenge gates, auth, broad curriculum, admin config APIs, and production verification are deferred.
