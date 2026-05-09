# SoloLearning / Software Edu App

A gamified software-education MVP inspired by progression loops: learning paths, missions, XP, ranks, skills, rewards, streak rules, and analytics-ready progression events.

## Repository layout

- `android/` — native Android demo app for the learner progression experience.
- `backend/` — ASP.NET Core 8 minimal API with EF Core + SQLite local/demo persistence.
- `config/progression/` — seed progression catalog JSON.
- `schemas/progression/` — JSON schemas for progression configuration.
- `docs/` — product, architecture, API/event, UX, QA, and implementation notes.
- `prototypes/` — lightweight UI prototypes.
- `scripts/` — smoke-test helpers.

## Quick checks

Backend build:

```bash
cd backend/SoftwareEdu.Api
dotnet build
```

Backend smoke test requires Docker:

```bash
./scripts/smoke-backend.sh
```

Android debug build requires JDK 17 and Android SDK Platform 35:

```bash
cd android
./gradlew :app:assembleDebug
```

## Notes

This repo intentionally excludes local agent state, generated APKs, dependency folders, build outputs, and machine-specific configuration such as `android/local.properties`.
