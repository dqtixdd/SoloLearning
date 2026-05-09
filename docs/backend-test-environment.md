# Backend Test Environment

This project can test the Phase 2 backend without installing .NET on the host by using Docker and the official .NET 8 SDK image.

## Prerequisites

- Docker with Compose v2 (`docker compose`)
- Host `curl` and `python3` for the smoke script

## One-command smoke test

From the repo root:

```bash
scripts/smoke-backend.sh
```

The script:

1. Restores NuGet packages in a .NET 8 SDK container.
2. Builds `backend/SoftwareEdu.Api/SoftwareEdu.Api.csproj`.
3. Starts the API on `http://127.0.0.1:5088`.
4. Runs the narrow Phase 2 happy path:
   - `GET /api/learning-paths`
   - `POST /api/learners/me/path-selection`
   - `POST /api/learners/me/missions/{missionId}/start`
   - `POST /api/learners/me/missions/{missionId}/complete`
5. Verifies mission completion produced XP and a `complete_mission` event.
6. Tears the container down automatically.

## Manual API environment

Start the backend and leave it running:

```bash
docker compose -f docker-compose.test.yml up backend-api
```

Then call:

```bash
curl http://127.0.0.1:5088/api/learning-paths
```

Stop it:

```bash
docker compose -f docker-compose.test.yml down --remove-orphans
```

## Notes

- The container uses SQLite at `/tmp/software-edu-progress-test.db`, reset on every `backend-api` start.
- `ProgressionConfig__RootPath` is set to `/workspace/config/progression`, so config is loaded from the checked-out repo.
- NuGet packages are cached in the Docker volume `dotnet-nuget-cache`.
- This is a smoke/integration setup, not a substitute for focused unit/API tests for the reviewer’s required fixes in `docs/phase-2-backend-base-loop-review.md`.
