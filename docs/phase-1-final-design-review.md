# Phase 1 Final / Follow-up Design Review

**Task:** #27 `Phase 1 final/follow-up design review now that analytics event dictionary is available`  
**Owner:** reviewer  
**Date:** 2026-05-02  
**Status:** ready for review handoff; dashboard update blocked in sandbox  

## Reviewed artifacts

- `MASTERPLAN.md`
- `docs/learning-progression-system-requirements.md`
- `docs/dotnet-angular-learning-content-proposal.md`
- `docs/phase-1-backend-domain-design.md`
- `docs/phase-1-angular-api-design.md`
- `docs/phase-1-progression-event-dictionary.md`
- `docs/phase-1-early-design-review.md`
- `docs/analytics-discovery-handoff.md`

## Missing artifacts at review time

- UX/product flow output for task #22 was not present in `docs/`.
- QA/test design checklist was not present in `docs/`.
- A single canonical reconciled API contract document was not present.
- A concrete rule-schema appendix for progression JSON rules was not present.

Because the UX artifact is absent, this cannot be treated as full final approval for tester QA design. Tester can prepare backend/API/analytics validation themes from the existing docs, but should wait for UX flow/wireframe output and the API/analytics reconciliations below before writing the final QA design.

## 1. Review summary

The Phase 1 design has improved materially since the early review. The analytics event dictionary now supplies concrete event names, ownership guidance, required properties, privacy constraints, and QA checks. That closes one of the largest earlier blockers.

The architecture is still directionally strong: backend authority for XP/rewards, immutable XP ledger, outbox-based analytics, mission templates separated from assigned missions, stable curriculum IDs/content versions, lightweight Angular state, and explicit privacy exclusions. This is the right foundation for a dynamic/extensible progression product.

However, Phase 1 is **not ready for implementation or final tester QA design yet**. The remaining problems are not cosmetic; they will create integration churn or bad telemetry if left unresolved:

1. Backend, frontend/API, and analytics event names/properties are not fully aligned.
2. Retry/idempotency behavior is still not fully reflected in the frontend DTOs.
3. Rule JSON extensibility is still under-specified.
4. UX task #22 is missing, so screen states, learner flow, and QA expectations are incomplete.
5. Several MVP decisions remain open: guest/auth, duplicate completion behavior, strict vs soft gates, persistence target, rank naming, and verification method.

**Verdict:** wait before handing to tester for final QA design. Do not start Phase 2 implementation until the required changes are resolved.

## 2. Analytics alignment with backend/API design

### What aligns well

- The event dictionary correctly states that authoritative progression events must come from backend/outbox after server acceptance.
- Backend design already includes `OutboxEvent` and `AnalyticsEventService`, which matches the analytics implementation recommendation.
- Backend completion flow places analytics outbox insertion in the same transaction as mission completion, XP, rewards, unlocks, and profile updates. That is correct.
- Privacy constraints are consistent across requirements, backend, frontend/API, discovery handoff, and event dictionary: no PII, raw code, free-text answers, raw stack traces, private learner notes, secrets, or unbounded diagnostics.
- Event dictionary includes duplicate/idempotency diagnostics via `client_request_id` and `duplicate_completion_behavior`, which matches backend safety goals.
- KPI and QA checklist now directly support the MVP learning loop.

### Required alignment fixes

#### [Required] Canonical event names differ across docs

The backend/API docs use names like:

- `learning_path_selected`
- `mission_assigned`
- `mission_started`
- `mission_completed`
- `xp_earned`
- `level_changed`
- `rank_changed`
- `skill_unlocked`

The event dictionary uses:

- `select_learning_path`
- `assign_mission`
- `start_mission`
- `complete_mission`
- `earn_xp`
- `change_level`
- `change_rank`
- `unlock_skill`

Pick one set before implementation. Recommendation: use the event dictionary as canonical, then update backend/API docs and `AnalyticsEventReceiptDto` examples to match it.

#### [Required] `clientRequestId` is still missing from frontend completion DTO

`CompleteMissionRequestDto` lacks a top-level `clientRequestId`, while backend and analytics require idempotency. Add it to every retryable write:

- path selection if retryable
- mission start if persisted
- mission completion
- challenge start/submit/complete
- exercise attempt submit when added

Analytics should preserve the same value as `client_request_id`.

#### [Required] Required analytics properties need source mapping

The event dictionary requires common properties such as `session_id`, `anonymous_user_id`, `user_tier`, `locale`, `timezone_offset_minutes`, `is_internal`, `app_version`, and `environment`. Existing backend/API docs do not state where all of these come from.

Before implementation, add a source map:

- frontend-provided per request/session
- backend-derived from auth/demo learner
- deployment config
- analytics middleware defaults
- unavailable/deferred for MVP

Without this, telemetry will either be sparse, inconsistent, or polluted with frontend-only assumptions.

#### [Required] Analytics-required fields are missing from mission APIs

`complete_mission` requires `time_spent_seconds`, `completion_percent`, `attempt_number`, `verified`, `verification_method`, and duplicate behavior. Current API contracts only partially cover these.

Decide whether these are:

- computed server-side,
- submitted in bounded request fields,
- stored in attempt entities,
- or temporarily defaulted for `manual_mvp`.

Do not let frontend submit untrusted analytics truth for verified progression outcomes.

#### [Required] Event receipts should not become UI logic

`emittedEvents` appears in path selection, mission start, and mission completion responses. This is acceptable as a debug receipt, but UI behavior must not depend on analytics receipts. Define it as optional/debug-only or remove from normal user-facing DTOs.

## 3. Extensibility / dynamic-structure findings

### Strong foundations

- Curriculum/rule configuration is separated from learner-specific state.
- `MissionTemplate` vs `LearnerMission` is the right abstraction for dynamic mission assignment.
- `RewardDefinition` vs `LearnerReward` supports future reward types without rewriting learner history.
- `ProgressionRuleSet` with rule versions protects historical XP/rank meaning.
- Backend service boundaries are clean: assignment, mission progress, progression, gate evaluation, rule evaluation, analytics, and query services are separate.
- Angular is presentation/API oriented and does not own XP or unlock rules.
- Analytics dictionary separates product events from raw domain entities.

### Required hardening for future functions

1. **Rule schemas must be explicit.** JSON config is only extensible if it is versioned, schema-validated, and bounded. Define JSON schemas for prerequisites, pass criteria, reward payloads, rank rules, retry rules, and streak rules.
2. **Mission assignment must stay pluggable.** Keep `MissionAssignmentService` as the only owner of path-start, daily reset, remediation, and unlock assignment behavior. Do not scatter assignment rules through controllers or Angular stores.
3. **Reward bundles need a cleaner structure.** `RewardDefinition.Kind` plus `PayloadJson` can work for MVP, but bundles should either use a schema-validated payload or normalized `RewardDefinitionItem` rows. Avoid switch statements that make every new reward type a cross-cutting rewrite.
4. **Stable ID mapping needs one convention.** Backend uses `Id`/`StableKey`; frontend uses `pathId`/`slug`; analytics uses stable IDs. Document which identifiers are internal database GUIDs vs external stable content IDs.
5. **Verification must be bounded.** `manual_mvp` must be feature-flagged or clearly isolated so it cannot silently become the long-term proof of mastery.
6. **Challenge gates should remain backend-owned.** Angular should display prerequisites, lock reasons, remediation, and results; it should not evaluate unlock logic.
7. **Analytics payload mapping should be explicit DTO code.** Do not serialize domain entities directly into analytics events.

## 4. Backend/frontend/API alignment findings

### Positive

- `/api/learners/me/*` in the Angular/API design is the better MVP/auth-readiness direction.
- Backend already recognizes that route learner ID must match authenticated learner once auth exists.
- Dashboard read endpoint and completion response are shaped well for Angular to refresh without owning progression logic.
- Backend transaction model is correct for mission completion.

### Required changes

1. **Choose canonical learner route style.** Recommendation: `/api/learners/me/*` for MVP and future auth compatibility. Avoid exposing route-controlled learner IDs except for protected admin/internal use.
2. **Resolve duplicate completion behavior.** Recommendation:
   - same `clientRequestId` replay returns the original success if available;
   - different request after completion returns `409 MISSION_ALREADY_COMPLETED` with safe refresh guidance/current summary;
   - XP transaction uniqueness remains the hard safety net.
3. **Map domain statuses to API statuses.** Backend `Assigned/Started/Completed/Expired/Skipped` does not equal frontend `locked/available/in_progress/completed`. Add explicit mapping and avoid leaking internal state accidentally.
4. **Freeze the Phase 2 vertical slice.** Implement the smallest seeded loop first; do not implement the entire future domain in one pass.
5. **Add API/schema examples.** Provide sample request/response payloads for path selection, dashboard, mission start, mission completion, and duplicate completion.

## 5. Privacy, safety, and abuse review

### Satisfactory direction

- Analytics privacy exclusions are repeated and specific.
- Backend authority prevents users from granting their own XP through UI manipulation.
- Idempotent XP transactions protect against double-clicks/retries.
- Outbox emission after commit prevents analytics from reporting uncommitted progression.

### Required before public/beta exposure

- Add basic rate limiting or abuse throttling to completion/attempt endpoints.
- Ensure demo/internal users are marked with `is_internal` or `user_tier` and filtered from product dashboards.
- Never emit `DisplayName` to analytics.
- Ensure API errors sent to frontend and analytics use bounded codes, not raw exception messages.
- Define retention/deletion expectations for analytics identifiers and demo learner state before real users.

## 6. Required changes before implementation

1. Create or update a canonical API contract that reconciles backend, Angular, and analytics.
2. Make event dictionary names the canonical analytics names, or explicitly revise the dictionary and all docs to another naming set.
3. Add `clientRequestId` to all retryable write DTOs and document replay behavior.
4. Decide duplicate completion behavior.
5. Define source mapping for all common analytics properties.
6. Add schema/version validation for progression JSON rules.
7. Decide MVP identity model: demo learner only vs account/login.
8. Decide MVP persistence target: SQLite-first vs PostgreSQL-first.
9. Decide challenge gate behavior: strict blocker vs soft recommendation.
10. Decide `manual_mvp` vs real quiz/exercise verification for first mission.
11. Freeze the Phase 2 vertical slice and explicitly defer nonessential future entities.
12. Add UX flow/wireframe output and reconcile frontend DTO/UI states with it.

## 7. Required changes before tester QA design

Tester should not write the final QA design until these are available:

1. UX task #22 output: onboarding, path selection, dashboard, mission detail, reward feedback, challenge gate/locked states, error/empty/loading states.
2. Canonical API contract with sample payloads.
3. Final analytics event names and required property source map.
4. Duplicate completion/idempotency decision.
5. MVP verification method decision.
6. Demo/auth decision and learner identity rules.
7. Initial rule schema/validation expectations.

Once those are present, tester should cover:

- onboarding/path selection → first mission assignment;
- dashboard progression display;
- mission start/complete;
- XP/reward/profile updates;
- duplicate click/retry behavior;
- locked/failed verification paths;
- analytics event payload correctness and privacy exclusions;
- internal/demo user filtering;
- backend/frontend consistency after refresh.

## 8. Missing inputs / blockers

| Blocker | Impact | Owner / next action |
|---|---|---|
| UX flow/wireframe doc absent | Final QA design cannot safely cover screen states and learner flow | UX task #22 must deliver doc |
| Canonical API contract absent | Backend/frontend integration and tests will drift | codex/backend/front-end reconciliation |
| Event naming mismatch | Telemetry implementation will fragment | analytics/backend/API docs update |
| Rule schemas absent | Config-driven design can become unsafe arbitrary JSON | backend/design follow-up |
| Duplicate completion undecided | XP safety and QA expected results unclear | product/backend/API decision |
| Demo/auth undecided | Route security and analytics identity unclear | product/backend decision |
| Persistence undecided | Migration/testing assumptions unclear | product/backend decision |
| Challenge strict/soft undecided | Unlock flow and QA expectations unclear | product decision |

## 9. Final recommendation: ready for tester or wait?

**Recommendation: WAIT for final tester QA design.**

The analytics dictionary is now strong enough for reconciliation work, but Phase 1 still lacks UX output and a canonical API/analytics alignment pass. Tester should not be asked to produce final QA design from incomplete screen-flow and contract information.

**Allowed now:** limited tester pre-reading or a rough QA risk outline based on backend/API/analytics docs.  
**Not ready now:** final QA checklist/test cases, implementation start, or full Phase 2 build.

## 10. Dashboard/update note

I attempted to use `/root/projects/openclaw-team-dashboard/bin/agent-task` as required, but that path is not available inside this sandboxed subagent runtime (`/root/projects` is not mounted for `exec`). I could not start/log/review task #27 via the dashboard CLI from here.

Required dashboard follow-up by an agent with dashboard access:

```bash
/root/projects/openclaw-team-dashboard/bin/agent-task log 27 --hours 1.25 --agent reviewer --note "Completed Phase 1 final/follow-up design review; wrote docs/phase-1-final-design-review.md. Dashboard CLI unavailable in sandbox for subagent."
/root/projects/openclaw-team-dashboard/bin/agent-task review 27 --note "Final/follow-up design review doc ready. Recommendation: wait for UX/canonical API alignment before tester final QA design."
```
