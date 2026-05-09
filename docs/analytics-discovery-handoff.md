# Analytics Discovery Handoff — Software Education App

**Task:** #19 `Analytics discovery: analytics foundation for software education app`  
**Owner:** codex  
**Date:** 2026-05-02  
**Phase:** analysis → ready for implementation planning

## Scope and assumptions

This handoff defines the analytics foundation for a software education product: onboarding learners, guiding them through lessons/coding exercises, validating learning outcomes, and helping the team improve activation, retention, and curriculum quality.

Current repository evidence is mostly an OpenClaw team dashboard shell and coordination docs; I did not find a concrete learner-facing app implementation. Treat the taxonomy below as the product analytics contract to refine during implementation planning once the actual platform, screens, and analytics SDK are confirmed.

## Core product questions

1. **Activation:** Do new users reach a meaningful first learning outcome quickly?
2. **Learning progress:** Which lessons/exercises move users forward, and where do they stall?
3. **Practice quality:** Are users completing exercises correctly or just attempting without understanding?
4. **Retention:** What learning behaviors predict D1/D7/D30 return?
5. **Curriculum health:** Which modules have unusually high drop-off, repeated failures, long time-to-complete, or low quiz scores?
6. **Conversion/readiness:** If monetized later, which learning milestones correlate with trial start, paid conversion, or subscription retention?
7. **Reliability:** Are crashes, API errors, slow loads, or execution failures interrupting learning?

## Activation and core learning events

Use consistent event names in `{verb}_{noun}_{qualifier}` style. Avoid PII in event properties.

### Acquisition and onboarding

- `view_screen_onboarding`
- `start_onboarding`
- `complete_onboarding_step`
- `complete_onboarding`
- `select_learning_goal`
- `select_skill_level`
- `create_account` or `sign_in`

### Activation milestone

Recommended activation definition:

> A learner completes onboarding, starts the first recommended lesson, submits at least one coding exercise/knowledge check, and receives feedback in the first session or within 24 hours of signup.

Events:

- `start_lesson`
- `view_learning_content`
- `start_exercise`
- `submit_exercise`
- `receive_exercise_feedback`
- `complete_first_learning_loop` — derived or explicit milestone event

### Core learning loop

- `start_module`
- `complete_module`
- `start_lesson`
- `complete_lesson`
- `start_exercise`
- `run_code`
- `submit_exercise`
- `pass_exercise`
- `fail_exercise`
- `request_hint`
- `view_solution`
- `start_quiz`
- `submit_quiz_answer`
- `complete_quiz`
- `earn_badge`
- `continue_streak`

### Retention and engagement

- `start_session`
- `resume_learning_path`
- `return_after_notification`
- `set_learning_reminder`
- `complete_daily_goal`
- `break_streak` or derived churn-risk signal

### Reliability and quality

- `app_error`
- `api_error`
- `code_execution_error`
- `content_load_failed`
- `crash_detected` if supported by crash tooling

## Required event properties

### Common properties on every event

- `event_version`
- `platform` — web, ios, android, etc.
- `app_version` / `build_number`
- `environment` — prod, staging, dev
- `session_id`
- `anonymous_user_id` or analytics user ID; no email/name/PII
- `user_tier` — guest, free, trial, paid, internal/test
- `acquisition_source` / `campaign` when available
- `locale`
- `timezone_offset_minutes`
- `network_type` where available

### Learner/context properties

- `skill_level` — beginner/intermediate/advanced; do not infer sensitive demographics
- `learning_goal` — e.g. frontend, backend, interview prep, fundamentals
- `learning_path_id`
- `module_id`
- `lesson_id`
- `exercise_id`
- `quiz_id`
- `content_version`
- `difficulty`

### Outcome properties

- `attempt_number`
- `result` — pass/fail/partial/skipped
- `score` or `score_percent`
- `time_spent_seconds`
- `hint_count`
- `solution_viewed` boolean
- `error_type` / `error_code` for failures
- `completion_percent`

### Privacy constraints

- Do not send code contents, free-text answers, names, emails, chat text, or raw stack traces as analytics properties.
- Use IDs, normalized categories, and bounded enums.
- Separate product analytics from support/debug logs if detailed diagnostic payloads are needed.

## KPIs and North Star candidate

### North Star candidate

**Weekly Active Learners who complete at least one verified learning loop**

Definition: unique learners per week with `complete_first_learning_loop` or a later equivalent loop: lesson content viewed + exercise/quiz submitted + feedback received + success/progress recorded.

Why: it balances activity with actual learning progress instead of counting passive opens.

### Supporting KPIs

- Activation rate: % new users completing first learning loop within 24h / 7d.
- D1, D7, D30 retention by signup cohort and acquisition source.
- Weekly active learners and DAU/WAU/MAU.
- Lesson completion rate and median time-to-complete.
- Exercise pass rate, fail rate, retry rate, hint rate, solution-view rate.
- Module drop-off by lesson/exercise.
- Streak creation and continuation rate.
- Crash-free/session-error-free rate; target >99% crash-free sessions.
- If monetized: trial start rate, free→paid conversion, MRR/ARR, churn, LTV:CAC.

## Reporting cadence

- **Daily during implementation/beta:** event volume, ingestion health, crash/error spikes, activation funnel sanity.
- **Weekly product review:** activation, retention cohorts, learning loop completions, top curriculum drop-offs, experiment notes.
- **Per release:** compare pre/post release funnels, event schema changes, regressions, and data quality issues.
- **Monthly strategy:** retention cohorts, curriculum health by path, monetization/readiness metrics if applicable.

Segment every report by platform, app version, acquisition source, user tier, learning path, and install/signup cohort where possible.

## Data quality and validation plan

1. Maintain an event dictionary with owner, purpose, trigger, required properties, allowed values, and sample payload.
2. Version events with `event_version`; avoid breaking property meaning in place.
3. Add debug/staging validation before production: trigger each core event once and inspect payloads in analytics debug view or warehouse.
4. Create automated/QA checklist for the activation funnel: onboarding → lesson start → exercise submit → feedback → first learning loop.
5. Validate event counts against backend/app source-of-truth where possible: lesson completions, quiz submissions, paid conversions.
6. Add data quality alerts for sudden zero-volume events, schema drift, invalid enum values, duplicate submissions, and high null rates on required properties.
7. Exclude internal/test users from product dashboards using `user_tier` or an `is_internal` property.
8. Define identity rules: anonymous ID before signup, stable user ID after signup, and alias/merge behavior.

## Dependencies and blockers

- Confirm actual target platform(s): web, Android, iOS, or cross-platform.
- Choose analytics stack: Firebase, PostHog, Mixpanel, Amplitude, warehouse-first, or another tool.
- Confirm authentication/identity model and guest-user behavior.
- Confirm curriculum data model: learning paths, modules, lessons, exercises, quizzes, content versions.
- Confirm consent/privacy requirements, especially if mobile ATT/GDPR/CCPA applies.
- Confirm whether monetization exists now; otherwise keep revenue events optional.
- Current repo does not expose a learner-facing app flow, so implementation planning needs product/app owner confirmation before instrumentation.

## Recommended next implementation-plan phase

Create or assign the next `implementation_plan` phase to `analytics-release` with this output:

1. Convert this handoff into a concrete event dictionary table.
2. Pick the analytics provider and SDK integration target.
3. Map each event to exact app screens/functions/API actions.
4. Define source-of-truth validation queries or debug-view checks.
5. Split implementation into the smallest safe instrumentation slice:
   - activation funnel first,
   - then core learning loop,
   - then retention/reliability,
   - then monetization if needed.
6. Hand off implementation to the right owner: `android-dev` for mobile-only, `backend-dev` for server/warehouse ingestion, or `codex` if ownership remains broad/unclear.

## Acceptance criteria for the next phase

- Event dictionary exists and has required properties/allowed values.
- Provider/platform choice is documented.
- First implementation slice has clear files/screens/endpoints to change.
- QA has a validation checklist and expected event evidence.
- Known blockers are either resolved or represented as explicit dashboard blockers.
