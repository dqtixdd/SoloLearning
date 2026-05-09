# Phase 2 Android build/API integration notes

**Tasks:** #41 Android APK build path, #42 backend API integration layer  
**Owner:** android-dev  
**Date:** 2026-05-03

## Problem framing

Task #39 created the native Android scaffold, but this environment has no Android-capable toolchain. The immediate goal for #41 is to make the APK build path reproducible and preserve the UI acceptance criteria. The follow-on goal for #42 is to begin replacing the local `DemoProgressionRepository` with a backend-authoritative integration layer without losing demo fallback.

## Implementation decisions

- Kept the existing native Java/Android Gradle structure; no global package installs or unsafe generated wrapper artifacts were added.
- Added `android/README.md` with the exact reproducible build commands and environment requirements. A Gradle wrapper should be generated only from a trusted Gradle installation because no wrapper JAR exists in this sandbox.
- Added `BuildConfig.PROGRESSION_API_BASE_URL`, defaulting to emulator host URL `http://10.0.2.2:5166`.
- Added `ApiProgressionRepository`, a minimal `HttpURLConnection`/`org.json` adapter for:
  - `GET /api/learning-paths`
  - `POST /api/learners/me/path-selection`
  - `GET /api/learners/me/dashboard`
  - `GET /api/learners/me/missions/{missionId}`
  - `POST /api/learners/me/missions/{missionId}/start`
  - `POST /api/learners/me/missions/{missionId}/complete`
- `MainActivity` now renders demo state immediately, refreshes from backend asynchronously, and wires path cards / mission buttons to backend calls.
- Backend remains authoritative: Android maps DTOs into display state and does not calculate XP, rank, mission status, or unlock state locally.
- Demo fallback remains in place for offline/local visual review.

## UI acceptance criteria preservation

- Rank nodes remain vertical reusable cards, not absolute-positioned labels, so ranks cannot overlap.
- Button/chip/card text stays center-aligned through `SystemButton`, `SystemPanel.label`, and helper composition.
- Existing reusable components remain the primary UI building blocks: `SystemBackgroundView`, `SystemPanel`, `SystemButton`, `ProgressBarView`, plus reusable MainActivity composition helpers.

## Risks and follow-ups

- This sandbox cannot run `gradle`, `./gradlew`, Java compilation, emulator screenshots, or Android lint because no JDK/Android SDK/Gradle are installed.
- The backend currently exposes compact dashboard/mission DTOs; full E→S roadmap still uses demo roadmap nodes until a backend roadmap/config endpoint is exposed.
- A real Gradle wrapper should be committed after generation/verification in an Android-capable environment.
- API smoke validation should be run against the backend using an emulator after `scripts/smoke-backend.sh` passes.
