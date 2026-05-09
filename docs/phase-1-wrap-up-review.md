# Phase 1 Wrap-up Design Review — MVP Learning Progression Loop

**Task:** #31 `Phase 1 wrap-up design review`  
**Owner:** reviewer  
**Date:** 2026-05-02  
**Phase:** Phase 1 — Base Product Design  
**Status:** ready for main/product handoff; dashboard update blocked in sandbox

## Reviewed artifacts

- `MASTERPLAN.md`
- `WAY_OF_WORKING.md`
- `docs/learning-progression-system-requirements.md`
- `docs/dotnet-angular-learning-content-proposal.md`
- `docs/analytics-discovery-handoff.md`
- `docs/phase-1-ux-flow-design.md`
- `docs/phase-1-backend-domain-design.md`
- `docs/phase-1-angular-api-design.md`
- `docs/phase-1-progression-event-dictionary.md`
- `docs/phase-1-canonical-api-event-contract.md`
- `docs/phase-1-progression-json-schemas.md`
- `docs/phase-1-qa-test-design.md`
- earlier review notes: `docs/phase-1-early-design-review.md`, `docs/phase-1-final-design-review.md`

## 1. Executive verdict

Phase 1 is now materially stronger than in the prior review pass. The previously missing UX flow, canonical API/event contract, JSON schema design, and QA test design are present. The core architecture is coherent enough to start **Phase 2 implementation planning** and a **narrow vertical slice**.

**Recommendation: CONDITIONAL GO for Phase 2 MVP implementation** with the conditions below.

Do **not** treat this as approval to build the full future progression system. The safe next step is one small loop:

1. demo learner selects the C#/.NET + Angular path;
2. backend assigns the first mission;
3. learner starts/completes a bounded verified action;
4. backend awards XP once;
5. dashboard/reward UI updates;
6. canonical analytics events are emitted from committed backend/outbox state.

## 2. Major improvements since prior review

- Canonical route style is settled around `/api/learners/me/*`.
- Canonical event names now follow the event dictionary (`select_learning_path`, `assign_mission`, `complete_mission`, etc.).
- Retryable writes require `clientRequestId`.
- Duplicate completion behavior is defined:
  - same `clientRequestId` replay returns original success with no duplicate side effects;
  - different request after completion returns `409 MISSION_ALREADY_COMPLETED`.
- JSON rule/config design now uses small functional files, manifest versioning, bounded condition expressions, stable IDs, and explicit validation expectations.
- QA design now covers UX, API, backend progression, config validation, analytics, privacy, idempotency, and error states.
- UX flow exists and covers onboarding, dashboard, mission detail, rewards, challenge gates, skills, profile, loading/error/empty states, and remediation.

## 3. Blocking / required fixes before coding starts

### [MAJOR] Resolve verification-method naming drift

The canonical API DTO enum includes `manual_mvp`, while the analytics dictionary and JSON schema design use or map to `manual_dev_seed`. This is small but dangerous because verification method appears in API DTOs, config, QA cases, and analytics.

**Recommendation:** make `manual_dev_seed` the persisted/config/analytics name and document any API alias explicitly, or standardize everything on `manual_mvp`. I prefer `manual_dev_seed` because it makes the non-production nature harder to miss. Either way, one canonical term should be used in Phase 2 code and tests.

### [MAJOR] Confirm MVP persistence target

The canonical contract leaves persistence open (`SQLite-first vs PostgreSQL-first`), while QA assumptions say SQLite is used for MVP. That mismatch will affect migrations, test setup, concurrency behavior, and CI fixtures.

**Recommendation:** use SQLite for the local/demo MVP slice, but keep EF Core mappings PostgreSQL-compatible and add a follow-up staging migration check before real multi-user testing.

### [MAJOR] Confirm identity scope for Phase 2

The contract and QA both lean toward a seeded demo learner, while `MASTERPLAN.md` still lists demo vs account/login as open.

**Recommendation:** Phase 2 should use a temporary local/demo learner resolved through `/api/learners/me`, with the route/security model designed so real auth can replace the resolver later. Do not build account/login in the first slice unless product explicitly changes MVP scope.

### [MAJOR] Keep challenge gates out of the first implementation slice unless needed for the demo loop

Docs support challenge gates well, but including gates in the first implementation pass risks expanding the build beyond MVP.

**Recommendation:** implement gate data/config contracts and locked-state rendering only if cheap; defer full challenge attempt/pass/fail flows until after the path-selection → mission-completion → XP/reward loop is stable. If a first gate is included, use `strict_blocker` as the configured behavior.

## 4. UX guidance: Duolingo-like, without dark patterns

The updated product direction is important and should become a Phase 2 design constraint, not just copy polish.

The app should feel **approachable, playful, low-friction, encouraging, habit-forming, and obvious about the next action** — closer to Duolingo’s friendly learning loop than a dense LMS dashboard.

Phase 2 UI/UX should prioritize:

- **Obvious next action:** the dashboard should answer “what do I do now?” in one glance. One primary mission CTA beats a crowded mission board.
- **Visible progress:** level, XP-to-next-level, rank, streak, current mission progress, and recent reward should be visible but not overwhelming.
- **Short daily loop:** favor 1–3 focused missions with estimated time and clear payoff.
- **Playful but legible reward feedback:** XP, skill unlocks, and level-ups should feel satisfying, but the UI must remain fast and skippable.
- **Friendly failure/remediation:** failed verification or challenge attempts should say what to try next, recommend 1–3 concrete remediation actions, and avoid shame language.
- **Low-friction recovery:** retry, resume, and refresh states should be easy to understand; duplicate-completion errors should quietly refresh state rather than scold the learner.
- **Healthy streak design:** streaks should motivate consistency without guilt-heavy pressure. Avoid punitive copy, anxiety timers, manipulative loss framing, or dark-pattern notifications.
- **Beginner-safe language:** explain backend/API/Angular concepts in plain language near actions, not buried in docs.

Recommended Phase 2 UI acceptance checks:

- A new learner can identify the first action in under 5 seconds.
- Failure states include a positive next step and remediation, not just an error code.
- Streak copy celebrates continuation and frames breaks as restartable.
- Reward feedback can be dismissed or continued through quickly.
- No screen requires understanding the full progression model to proceed.

## 5. Backend/API/security review

### Strong direction

- Server-authoritative XP/rewards/progression is correct.
- Immutable XP transactions plus denormalized profile totals are the right consistency pattern.
- Outbox-based analytics after commit is the right source of truth.
- `/api/learners/me/*` avoids IDOR-prone learner IDs in normal routes.
- Idempotency behavior is now specific enough for implementation and tests.

### Required implementation guardrails

- [MAJOR] Add database constraints for idempotency and XP uniqueness, not only service-level checks.
- [MAJOR] Ensure `clientRequestId` reuse with a different payload returns `IDEMPOTENCY_CONFLICT`.
- [MAJOR] Do not expose raw exception text through API errors or analytics.
- [MAJOR] Mark demo/internal learner events with `is_internal: true` / `user_tier: internal_test` so dashboards can filter them.
- [MINOR] Add basic throttling/rate-limit hooks around completion/attempt endpoints before any public beta.

## 6. Analytics/privacy review

### Strong direction

- Canonical event names and common properties are defined.
- Authoritative progression events are backend/outbox-owned.
- Privacy exclusions are explicit: no PII, raw code, free-text answers, raw stack traces, secrets, or unbounded diagnostics.
- QA includes analytics payload and duplicate-event checks.

### Required implementation guardrails

- [MAJOR] Create a single mapping layer from domain/result DTOs to analytics payloads; do not serialize domain entities directly.
- [MAJOR] Keep `emittedEvents` optional/debug-facing; UI must not depend on event receipts.
- [MAJOR] Bound timing/score/completion fields and document when the server computes them vs accepts client hints.
- [MINOR] Define how unavailable common context fields are defaulted in local/dev mode (`app_version`, `session_id`, locale, timezone offset).

## 7. JSON rule/config review

### Strong direction

- Functional config files are a good fit: `paths`, `missions`, `rewards`, `xp-rules`, `rank-rules`, `skills`, `challenge-gates`, `streak-rules`.
- Manifest-based loading protects against mixed rule releases.
- Bounded condition AST avoids arbitrary eval-like behavior.
- Stable IDs and rule/content versions support analytics and migration safety.

### Required implementation guardrails

- [MAJOR] Validate config at startup and fail fast in dev/test when references or schemas are invalid.
- [MAJOR] Add semantic validation beyond JSON Schema: duplicate IDs, broken references, circular prerequisites, non-monotonic XP thresholds, unsupported facts/operators.
- [MAJOR] Restrict manual/dev verification methods by environment or feature flag.
- [MINOR] Keep the first config fixture tiny; do not seed the whole future curriculum before the loop works.

## 8. QA/test design review

The QA design is strong and broad enough for Phase 2 planning. It correctly emphasizes P0 coverage for onboarding, path selection, dashboard, mission start/complete, XP/reward updates, idempotency, analytics, privacy, and config validation.

Adjustments before test implementation:

- [MAJOR] Align QA assumptions with final decisions on persistence and verification naming.
- [MAJOR] If challenge gates are deferred from the first slice, split gate tests into a later suite instead of blocking the base loop.
- [MINOR] Add explicit UX acceptance cases for the Duolingo-like product direction: obvious next action, friendly remediation, healthy streak tone, dismissible rewards, low-friction retry/resume.

## 9. Recommended Phase 2 implementation sequence

1. **Decisions freeze:** verification method name, SQLite/demo learner, first slice scope, gate deferral/strict behavior.
2. **Config foundation:** manifest + minimal valid config fixtures + schema/semantic validation tests.
3. **Backend base loop:** demo learner resolver, path selection, mission assignment, mission start/complete, XP transaction, reward/profile update, idempotency.
4. **Analytics outbox:** emit canonical events only after committed progression changes; add privacy tests.
5. **Angular happy path:** onboarding/path selection → dashboard → mission detail → completion → reward feedback.
6. **Friendly UX states:** loading, empty, error, duplicate completion refresh, verification failure/remediation.
7. **QA P0 pass:** run API/progression/config/analytics/privacy/idempotency tests and manual UX checks.
8. **Only then:** expand challenge gate attempts, richer skills/attributes, streak grace/freeze behavior, and real verification beyond demo/manual seed.

## 10. Go / no-go summary

**GO for Phase 2 narrow vertical slice if:**

- verification method naming is standardized;
- SQLite/demo learner assumptions are explicitly accepted or revised;
- first slice excludes nonessential future mechanics;
- `manual_dev_seed`/manual verification is restricted to dev/demo/internal use;
- Duolingo-like UX principles are incorporated into UI acceptance criteria.

**NO-GO for broad implementation if:**

- the team tries to implement full gates, skills, attributes, streak freezes, real auth, full curriculum, and all analytics in one pass;
- frontend starts calculating XP/progression rules;
- analytics emits frontend-optimistic progression events as source of truth;
- dark-pattern streak pressure or shame-based failure copy appears in product UI.

## 11. Dashboard/update note

I attempted to use the dashboard CLI from this sandboxed subagent environment, but the expected dashboard binary is not mounted for `exec`. Durable review output is complete in this document.

Requested dashboard follow-up by an agent with dashboard access:

```bash
/root/projects/openclaw-team-dashboard/bin/agent-task log 31 --hours 1.5 --agent reviewer --note "Completed Phase 1 wrap-up design review; wrote docs/phase-1-wrap-up-review.md including Duolingo-like UX guidance and Phase 2 recommendations. Dashboard CLI unavailable in sandbox."
/root/projects/openclaw-team-dashboard/bin/agent-task review 31 --note "Phase 1 wrap-up review complete. Recommendation: conditional GO for Phase 2 narrow vertical slice after verification naming, persistence/demo learner, and scope decisions are frozen."
```
