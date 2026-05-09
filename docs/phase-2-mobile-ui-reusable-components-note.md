# Phase 2 Mobile UI Reusable Components Note

When implementing the Android APK UI, do not hard-code each screen as separate one-off layouts. The Solo-Leveling-inspired system UI relies on repeated visual primitives that should be dynamic and reusable across the app.

## Reusable components to extract

- `SystemFrame` / screen shell: dark background, safe-area padding, top system label, bottom navigation slot.
- `SystemPanel`: glowing cyan bordered card with configurable title, body, actions, density, and status tone.
- `QuestCard`: mission title, objective, reward, duration, status, primary CTA.
- `SystemButton`: primary/secondary/destructive variants, loading/disabled states, icon slot.
- `BottomNavigation`: Quest, Skills, Rank, Profile items; active/inactive states.
- `ProgressBar`: XP/rank progress with backend-owned values.
- `StatChip` / `RewardChip`: compact reusable chips for XP, time, streak, rank, skills.
- `SystemModal`: reward, retry, confirmation, and system notice states.
- `ChecklistRow`: reusable goal/requirement rows with status icon.

## Implementation guidance

- Keep content data-driven from backend/API DTOs where possible.
- UI must not calculate XP, rank, skill unlocks, or analytics truth locally.
- Enforce mobile constraints centrally: safe areas, 16–20px padding equivalent, 44–56px touch targets, text wrapping, max lines where appropriate.
- Test components with long mission titles and translated/expanded text to prevent overlap.
- Theme tokens should control colors, glow intensity, typography scale, radii, and spacing.

## Additional reusable components from roadmap/content flow

- `SystemBackground`: reusable animated/static cyber grid background layer with configurable intensity.
- `LearningTrackSelector`: reusable selectable chip/card list for tracks like C#/.NET, Angular, TypeScript, SQL.
- `RoadmapRankNode`: reusable node for Rank E→S states: locked, current, completed, challenge-gated.
- `RoadmapPath`: dynamic vertical/branching rank roadmap, backed by config/content data.
- `LessonCard` and `QuestionCard`: reusable learning-content containers for concept, quiz, exercise, and review states.
