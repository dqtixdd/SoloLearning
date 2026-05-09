# Phase 1 Early Design Review — Extensible MVP Architecture

**Task:** #26 `Phase 1 early design review for extensible MVP architecture`  
**Owner:** reviewer  
**Date:** 2026-05-02  
**Status:** early review ready for follow-up / final review required  
**Reviewed artifacts:**

- `MASTERPLAN.md`
- `docs/learning-progression-system-requirements.md`
- `docs/dotnet-angular-learning-content-proposal.md`
- `docs/phase-1-backend-domain-design.md`
- `docs/phase-1-angular-api-design.md`
- `docs/analytics-discovery-handoff.md`

**Not available at review time:**

- UX/product flow output for task #22.
- Concrete progression analytics event dictionary / task #25 output beyond the earlier analytics discovery handoff.
- QA/test design checklist; per `MASTERPLAN.md`, tester starts after specialist design outputs exist.

## 1. Review summary

The current Phase 1 design direction is strong: it explicitly separates curriculum/rule configuration from learner-specific progression state, keeps XP server-authoritative, uses idempotent XP transactions, plans for an analytics outbox, and avoids hardcoding most progression behavior into Angular. Those are the right architectural instincts for a dynamic learning/progression system.

However, this is not ready for unrestricted Phase 2 implementation. The backend and frontend/API designs are individually thoughtful but not fully reconciled. The biggest issues are API contract mismatches, unresolved MVP decisions, over-broad domain scope for the first slice, and rule/configuration details that are described as flexible JSON without enough validation shape. Missing UX, final analytics dictionary, and QA inputs mean this should be treated as an early design review, not final approval.

**Recommendation:** proceed toward tester/final review and limited implementation planning only after the required changes below are addressed. Do not start full feature implementation until backend/frontend contracts, duplicate completion behavior, guest/auth model, persistence choice, gate behavior, and analytics event dictionary are finalized.

## 2. Major risks

### [MAJOR] Backend and frontend API contracts are not yet aligned

The backend design outlines learner-specific routes like:

- `GET /api/learners/{learnerId}/progression-dashboard`
- `POST /api/learners/{learnerId}/missions/{missionId}/complete` with `clientRequestId`

The Angular/API design prefers:

- `GET /api/learners/me/dashboard`
- `POST /api/learners/me/missions/{missionId}/complete` without a top-level `clientRequestId`

This mismatch will create implementation churn and brittle integration tests. Pick one canonical contract before coding. My recommendation is `/api/learners/me/*` for MVP/demo/auth-readiness, with the backend resolving `me` to the authenticated or demo learner, and requiring `clientRequestId` on all retryable write requests.

### [MAJOR] The MVP domain scope is at risk of being too large

The backend model includes a broad future-ready set: ranks, modules, lessons, exercises, mission templates, challenge gates, skill definitions, attribute definitions, reward definitions, rule sets, enrollments, lesson progress, exercise attempts, challenge attempts, skill progress, attribute scores, XP transactions, rewards, unlock states, streak states, outbox events.

That is extensible, but implementing all of it up front would threaten MVP speed and increase defect risk. Phase 2 should use a deliberately small vertical slice:

1. `Learner` / demo learner
2. `LearnerProfile`
3. `LearningPath`
4. minimal `Module`/`Lesson`/`Exercise` references or seed metadata
5. `MissionTemplate`
6. `LearnerMission`
7. `RewardDefinition`
8. `XpTransaction`
9. `LearnerReward`
10. `OutboxEvent`
11. minimal rule set/version data

Challenge gates, attributes, unlock ledger generalization, and richer skill progression can be modeled but should not all be implemented in the first loop unless required by the approved MVP.

### [MAJOR] Rule JSON is flexible but under-specified

The design uses JSON for prerequisites, pass criteria, reward payloads, and rule sets. This is a good extensibility move for Phase 1, but it becomes brittle if schemas are not explicit.

Required before implementation:

- Define versioned JSON schemas for `PrerequisiteExpressionJson`, `PassCriteriaJson`, `RewardDefinition.PayloadJson`, and rule-set fields.
- Define allowed operators and bounded values, not arbitrary expression evaluation.
- Add seed/startup validation and test cases for invalid references, circular prerequisites, non-monotonic XP thresholds, missing rewards, and unsupported operators.
- Keep a migration path from JSON blobs to normalized tables if rule querying/reporting becomes important.

### [MAJOR] Duplicate mission completion behavior is unresolved

Frontend notes say duplicate completion should either return `409 MISSION_ALREADY_COMPLETED` or idempotent success with `xpAwarded: 0`. Backend emphasizes idempotency via `clientRequestId` and unique XP transaction keys.

This must be decided before implementation. Recommendation:

- Same `clientRequestId` retry after a successful completion returns the original successful response if possible.
- Different request after completed mission returns `409 MISSION_ALREADY_COMPLETED` with current mission/progression summary or a safe refresh hint.
- XP transaction uniqueness remains the hard safety net.

### [MAJOR] Missing UX and final analytics inputs block final review

The current frontend design describes routes/components but no UX flow/wireframe doc is available. The analytics discovery handoff provides a taxonomy, but not the concrete progression event dictionary requested in Phase 1. A final review is required after those arrive because UI state, event triggers, and acceptance criteria can change API/DTO needs.

## 3. Extensibility / dynamic-structure findings

### What is working well

- Static curriculum/rule config is separated from learner state.
- Stable keys and content versions are explicitly included.
- XP awarding is designed as server-authoritative and ledger-based.
- Mission templates are distinct from assigned learner missions.
- Reward definitions are modeled separately from awarded rewards.
- Gate behavior is configurable as strict blocker vs soft recommendation.
- Angular is not expected to calculate XP or progression rules.
- API responses include enough summary data for UI updates without making the UI own progression logic.

### Required hardening

- Avoid making `RewardDefinition.Kind` too restrictive if bundles can contain multiple reward item types. Prefer `RewardDefinition` + `RewardItems` now or a clearly schema-validated bundle payload.
- Define stable IDs and slugs consistently across backend and frontend: `Id`, `StableKey`, `slug`, `contentVersion`, and external DTO IDs need a documented mapping.
- Keep mission generation pluggable behind `MissionAssignmentService`; do not scatter “first mission”, daily reset, remediation, or rank-order rules across controllers or Angular stores.
- Keep challenge gate rules entirely backend/rule-service owned. Angular should render lock reasons and prerequisites only.
- Treat rule versions as part of every XP/reward decision so future tuning does not rewrite historical progression meaning.

## 4. Backend design findings

### Positive findings

- The service boundary proposal is clean: learning path, mission assignment, mission progress, progression, gate, rule evaluation, analytics, and query services are separated.
- Immutable `XpTransaction` plus denormalized profile totals is the right consistency/performance tradeoff.
- One transaction for mission completion, XP, rewards, unlocks, profile update, and outbox insert is correct.
- Privacy constraints are repeated in the persistence and analytics sections.
- Idempotency and optimistic concurrency are called out early.

### Concerns

- `[MAJOR]` The entity set is more comprehensive than the MVP needs. Implementing too much will slow the first learning loop and make tests harder.
- `[MAJOR]` Auth/guest ownership is unresolved. If demo learner is used, clearly isolate demo data and design the transition to real auth so learner IDs do not become insecure route-controlled identifiers.
- `[MAJOR]` Verification evidence is vague. `manual_mvp` may be acceptable for the first demo, but the backend still needs a bounded verification model that cannot be confused with real mastery validation later.
- `[MINOR]` `DisplayName` defaults to `Learner`; safe for UI, but keep it out of analytics and logs unless explicitly classified as safe.
- `[MINOR]` SQLite is reasonable for local MVP, but PostgreSQL compatibility should be tested before any production-like multi-user work.

## 5. Frontend/API design findings

### Positive findings

- Angular structure is cleanly separated into `core`, `features`, `shared`, and lightweight `state` services.
- Signals-based stores are appropriate for the MVP; avoiding NgRx is sensible.
- UI components are mostly presentational and should not own backend progression logic.
- Loading/error/empty states are planned early.
- Completion buttons are expected to be disabled while pending/after completion.

### Concerns

- `[MAJOR]` DTO statuses differ from backend domain statuses. Frontend uses `locked | available | in_progress | completed`; backend uses `Assigned | Started | Completed | Expired | Skipped`. Add explicit API status mapping and do not leak internal state names accidentally.
- `[MAJOR]` `CompleteMissionRequestDto` lacks a required `clientRequestId`, despite backend retry/idempotency rules. Add it.
- `[MAJOR]` `emittedEvents` in user-facing responses may couple UI to analytics internals. If kept, define it as a debug/receipt concept only and do not require UI behavior to depend on it.
- `[MINOR]` `LearnerProfileDto` is large for every dashboard/profile use. This is okay for MVP, but consider separate compact dashboard and full profile DTOs as the app grows.
- `[MINOR]` Reserve challenge routes, but avoid implementing challenge UI before the first mission loop is stable.

## 6. Privacy / analytics / security concerns

- `[MAJOR]` The analytics discovery handoff is not yet a concrete event dictionary. Before implementation, define event owner, trigger, required properties, allowed values, source of truth, and sample payload for each MVP event.
- `[MAJOR]` Backend-authoritative progression events should come from the outbox, not from Angular. Angular can emit safe UI events, but XP/rank/mission completion analytics should reflect committed backend state.
- `[MAJOR]` Route learner identity must not be trusted once auth exists. Prefer `/learners/me`; if `{learnerId}` routes exist, enforce authenticated ownership server-side.
- `[MAJOR]` Do not send raw code, free-text answers, raw stack traces, private learner notes, email/name/display name, or unbounded failure text to analytics.
- `[MINOR]` Add rate limiting or abuse protection around completion/attempt endpoints before public exposure, even if advanced anti-cheat is later scope.
- `[MINOR]` Define internal/test user filtering from day one using `user_tier` or equivalent.

## 7. Required changes before implementation

1. Reconcile the backend and frontend API contracts into one canonical document.
2. Choose `/api/learners/me/*` vs `/api/learners/{learnerId}/*`; recommendation: `/me` for MVP/auth-readiness.
3. Add `clientRequestId` to all retryable writes and document idempotency behavior.
4. Decide duplicate completion behavior.
5. Freeze the smallest Phase 2 vertical slice and defer nonessential entities/mechanics.
6. Define JSON rule schemas and validation rules.
7. Decide demo learner vs account/login for MVP.
8. Decide challenge gate strict vs soft behavior for MVP.
9. Decide SQLite vs PostgreSQL for the first implementation target.
10. Produce the concrete progression analytics event dictionary.
11. Add UX flow/wireframe output and reconcile UI states with DTOs.
12. Have tester produce QA acceptance checklist after the above docs are available.

## 8. Optional improvements

- Add a `docs/phase-1-api-contract-canonical.md` that becomes the single source of truth for backend/frontend integration.
- Add Mermaid sequence diagrams for path selection and mission completion.
- Add a small rule-schema appendix with sample valid/invalid configs.
- Add an implementation feature flag for `manual_mvp` verification so it cannot silently ship as real validation.
- Add a dashboard read-model projection explicitly shaped for Angular rather than exposing domain entities.
- Add data quality tests comparing XP transactions, profile totals, and analytics outbox events.

## 9. Final recommendation / go-no-go

**Go for:** continued Phase 1 reconciliation, tester preparation, and a narrow Phase 2 implementation plan.

**Conditional go for implementation:** only the smallest seeded demo loop after required contract/idempotency/rule-schema decisions are resolved.

**No-go for full Phase 2 build:** until UX task #22, analytics task #25/event dictionary, and QA/test design are available and a final design review confirms that all artifacts agree.

The architecture is heading in the right direction. The main thing to protect now is cleanliness: keep progression rules configurable, keep backend authority clear, keep Angular presentation-focused, and keep the first implementation slice much smaller than the full future model.

## 10. Dashboard/update note

I attempted to use `/root/projects/openclaw-team-dashboard/bin/agent-task` as instructed, but that CLI path was not available inside this sandboxed subagent environment and direct access outside the workspace was blocked. The durable review document is complete; task #26 still needs dashboard status/time/notes updated by an agent or environment with access to the dashboard CLI.
