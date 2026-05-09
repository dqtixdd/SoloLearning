# Phase 2 Android APK Base UI Implementation

**Task:** #39 `Implement Phase 2 Android APK base UI direction`  
**Owner:** android-dev  
**Date:** 2026-05-03  
**Status:** implemented scaffold; debug APK build verified in main workspace

## Scope

This pass adds a minimal native Android scaffold under `android/` because the repository did not contain an Android project. The implementation targets the Phase 2 mobile APK direction and uses reusable Java UI primitives rather than one-off XML layouts.

## Implementation approach

- Native Android Activity built programmatically with standard views and custom drawing only.
- `SystemBackgroundView` provides the reusable cyber/system backdrop: dark blue-black base, grid lines, horizon glow, and floating interface rectangles.
- `SystemPanel`, `SystemButton`, and `ProgressBarView` provide reusable frame/panel/action/progression primitives.
- `MainActivity` composes the base Phase 2 flows from those primitives:
  - System Awakening / track selection
  - Daily quest dashboard
  - Quest info / mission detail
  - Rank E→S roadmap
  - Skills/stats
  - Reward notice
  - Friendly retry/remediation state
  - Bottom navigation shell
- Layout is one-column, scrollable, safe-area padded, and uses minimum 44–56dp touch/button targets.
- Text within buttons, rank nodes, chips, and cards is centered and allowed to wrap vertically instead of being trapped in fixed-height text containers.

## Backend ownership guardrail

`ProgressionModels` mirrors backend DTO concepts and documents the boundary: the app displays backend-owned progression state and must not derive XP, rank, unlocks, or analytics truth locally.

`DemoProgressionRepository` seeds review data so the app can render when the backend is unavailable. `ApiProgressionRepository` now provides the first backend adapter and falls back to demo data on API failure. The app consumes:

- `GET /api/learning-paths`
- `POST /api/learners/me/path-selection`
- `GET /api/learners/me/dashboard`
- `GET /api/learners/me/missions/{missionId}`
- `POST /api/learners/me/missions/{missionId}/start`
- `POST /api/learners/me/missions/{missionId}/complete`

## Dynamic/reusable component notes

Current reusable primitives map to the UI note as follows:

- `SystemBackgroundView` → `SystemBackground`
- `SystemPanel` → `SystemPanel` / panel shell
- `SystemButton` → primary/secondary actions
- `ProgressBarView` → backend-owned progress display
- MainActivity helper composition → temporary host for `LearningTrackSelector`, `RoadmapRankNode`, `QuestCard`, `SystemModal`, `ChecklistRow`, and bottom navigation patterns

A later cleanup can split the MainActivity helper methods into individual view classes once the API adapter and navigation routes are confirmed.

## Acceptance notes

- Rank roadmap nodes are vertical cards, not absolute-positioned labels, so rank text cannot overlap adjacent UI.
- Text inside buttons/chips/nodes is center-aligned.
- Background uses a system-like cyber grid with floating UI rectangles and cyan horizon glow.
- Reusable primitives are used across pages/states instead of hard-coded screen-only XML.
- Progression values are displayed as repository-provided values; there is no local rank/XP calculation.

## Verification

Main workspace installed the minimal Android build toolchain and verified the debug APK build.

Toolchain used:

- JDK 17
- Android SDK command-line tools
- Android SDK Platform 35
- Android SDK Build Tools 35.0.0
- Gradle wrapper 8.10.2

Commands verified:

```bash
cd android
ANDROID_HOME=/opt/android-sdk ANDROID_SDK_ROOT=/opt/android-sdk /opt/gradle/gradle-8.10.2/bin/gradle :app:assembleDebug --no-daemon
./gradlew :app:assembleDebug --no-daemon
```

Result: `BUILD SUCCESSFUL`.

APK output:

```text
android/app/build/outputs/apk/debug/app-debug.apk
```

Remaining follow-up:

1. Capture emulator screenshots at ~390×844 and validate long localized text cases.
2. Run backend-connected emulator smoke with the API available at `BuildConfig.PROGRESSION_API_BASE_URL`.
