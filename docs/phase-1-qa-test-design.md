# Phase 1 QA Test Design — Base Learning Progression Loop

**Task:** #30 `Phase 1 QA test design for the base learning progression loop`  
**Owner:** tester  
**Date:** 2026-05-02  
**Phase:** Phase 1 — Base Product Design  
**Status:** ready for review  
**Related docs:**
- `MASTERPLAN.md`
- `WAY_OF_WORKING.md`
- `docs/learning-progression-system-requirements.md`
- `docs/dotnet-angular-learning-content-proposal.md`
- `docs/phase-1-ux-flow-design.md`
- `docs/phase-1-backend-domain-design.md`
- `docs/phase-1-angular-api-design.md`
- `docs/phase-1-progression-event-dictionary.md`
- `docs/phase-1-canonical-api-event-contract.md`
- `docs/phase-1-progression-json-schemas.md`
- `docs/phase-1-final-design-review.md`

---

## 1. Test Scope and Assumptions

### 1.1 Scope (In Scope)
This QA test design covers the **Phase 1 MVP base learning progression loop** for the C#/.NET + Angular path:
- Learner onboarding/path selection
- Dashboard initialization with first mission assignment
- Mission start/completion with verified actions
- XP/reward/progression updates (level, rank, skills, streak)
- Challenge gate prerequisites and completion (strict blocker behavior per MVP recommendation)
- Analytics event emission for authoritative progression actions
- Config-driven rule validation (JSON schemas)
- Idempotency/duplicate completion behavior
- Privacy exclusions in API/analytics payloads
- Error states (locked missions, verification failure, rate limits)

### 1.2 Out of Scope (Deferred to Later Phases)
- Full account/login/auth flows (MVP uses demo learner)
- Advanced adaptive mission generation
- Social/party/guild features
- Monetization experiments
- AI tutor integration
- Full admin UI for rule authoring
- Cross-browser/device compatibility beyond modern Chrome/Edge
- Performance/load testing (MVP single-user demo)

### 1.3 Core Assumptions
- MVP uses a **demo/guest learner** (`/api/learners/me` resolves to seeded demo user)
- Backend is **server-authoritative** for all XP, rewards, progression, and analytics events
- Angular renders backend-returned state only; no frontend rule evaluation
- Progression rules are stored in versioned JSON config files (not hardcoded)
- Mission verification for MVP uses `manual_mvp` (seeded demo confirmation)
- Challenge gates use `strict_blocker` behavior for MVP
- Analytics events exclude PII, raw code, free-text answers, and stack traces
- `clientRequestId` is required for all retryable write operations
- SQLite is used for MVP persistence (migration to PostgreSQL deferred to staging)

---

## 2. Test Matrix

### 2.1 UX Flow Testing
| Test Case ID | Test Scenario | Expected Result | Priority |
|--------------|---------------|-----------------|----------|
| UX-01 | New learner visits app with no active path | Redirected to `/onboarding/path` | P0 |
| UX-02 | Path selection screen renders C#/.NET + Angular path as recommended | Path card shows title, outcome, difficulty, rank preview | P0 |
| UX-03 | Learner selects C#/.NET + Angular path | Redirected to `/dashboard`; first mission visible | P0 |
| UX-04 | Dashboard renders learner profile (level, XP, rank, streak) | Profile summary matches backend state | P0 |
| UX-05 | Dashboard shows 1–3 active mission cards with title, objective, reward preview | Mission cards match assigned missions from API | P0 |
| UX-06 | Mission detail page shows objective, verification method, prerequisites | Content matches `MissionDetailDto` | P0 |
| UX-07 | Mission completion shows reward feedback (XP, level/rank change, skill unlock) | Feedback matches `CompleteMissionResponseDto` | P0 |
| UX-08 | Locked challenge gate shows unmet prerequisites | Gate status `locked`; CTA disabled with explanation | P1 |
| UX-09 | Loading/error/empty states render correctly | Skeleton loaders, error messages, empty state copy per UX design | P1 |
| UX-10 | Duplicate completion click does not grant double XP | Button disabled after first click; UI shows completed state | P0 |

### 2.2 API Contract Testing
| Test Case ID | Test Scenario | Expected Result | Priority |
|--------------|---------------|-----------------|----------|
| API-01 | `GET /api/learning-paths` returns active paths | Response matches `LearningPathsResponseDto`; no PII | P0 |
| API-02 | `POST /api/learners/me/path-selection` with valid `clientRequestId` | Returns `SelectPathResponseDto`; emits `select_learning_path` and `assign_mission` events | P0 |
| API-03 | `GET /api/learners/me/dashboard` returns profile + active missions | Response matches `DashboardResponseDto` | P0 |
| API-04 | `POST /api/learners/me/missions/{id}/start` with valid `clientRequestId` | Mission status changes to `in_progress`; emits `start_mission` | P0 |
| API-05 | `POST /api/learners/me/missions/{id}/complete` with valid `clientRequestId` | Returns `CompleteMissionResponseDto` with XP/rewards; emits authoritative events | P0 |
| API-06 | Same `clientRequestId` replay returns original response (idempotent) | No duplicate XP/events; `idempotency.replay: true` | P0 |
| API-07 | Different `clientRequestId` after completion returns `409 MISSION_ALREADY_COMPLETED` | No duplicate XP/events; current state returned | P0 |
| API-08 | `GET /api/learners/me/missions/{id}` returns mission detail | Prerequisites, verification rules match config | P1 |
| API-09 | Invalid `clientRequestId` format rejected with `400 VALIDATION_ERROR` | Error code matches canonical list | P1 |
| API-10 | Unauthenticated request (if auth added) returns `401` | No progression state leaked | P2 |

### 2.3 Backend Progression Logic Testing
| Test Case ID | Test Scenario | Expected Result | Priority |
|--------------|---------------|-----------------|----------|
| BE-01 | XP transaction created on mission completion | `XpTransaction` record exists; `totalXp` denormalized to profile | P0 |
| BE-02 | Level up triggers `change_level` event | Level thresholds from `rank-rules.json` respected | P0 |
| BE-03 | Rank promotion triggers `change_rank` event | Rank unlock via challenge gate pass per `paths.json` | P0 |
| BE-04 | Skill unlock/upgrade triggers `unlock_skill` event | Skill progress matches `skills.json` rules | P0 |
| BE-05 | Streak continuation triggers `continue_streak` event | Streak rules from `streak-rules.json` applied | P1 |
| BE-06 | Mission completion in transaction with XP/rewards/events | All changes committed atomically; outbox events inserted | P0 |
| BE-07 | Duplicate completion blocked by `(learner_id, idempotency_key)` unique constraint | No duplicate XP transactions | P0 |
| BE-08 | Remediation missions assigned on failure | `recommend_remediation` event emitted; mission added to learner state | P1 |
| BE-09 | Reward bundles applied correctly (XP + skill points + badges) | `LearnerReward` records match `rewards.json` bundle | P0 |
| BE-10 | Profile summary updates after completion | `LearnerProfile` totals match computed values | P0 |

### 2.4 JSON Rule/Schema Validation Testing
| Test Case ID | Test Scenario | Expected Result | Priority |
|--------------|---------------|-----------------|----------|
| JSON-01 | `progression-manifest.json` loads valid file list | All referenced files exist and match schema versions | P0 |
| JSON-02 | `paths.json` validates unique path/rank/module IDs | No duplicate IDs; rank order monotonic; module references valid | P0 |
| JSON-03 | `missions.json` validates reward/skill references | All `rewardBundleId` and `skillContributionIds` exist | P0 |
| JSON-04 | `xp-rules.json` validates retry multipliers (0–1) | No negative XP; `fullRewardAttempts <= maxRewardedAttempts` | P0 |
| JSON-05 | `rank-rules.json` validates level thresholds monotonic | No decreasing `totalXpRequired` between levels | P0 |
| JSON-06 | `challenge-gates.json` validates no circular prerequisites | Gate A cannot require Gate B which requires Gate A | P0 |
| JSON-07 | Invalid operator (e.g., `eval`) rejected during validation | Startup fails; validation error logged | P0 |
| JSON-08 | `manual_mvp` verification only allowed in dev/demo configs | Production config validation fails if `manual_mvp` present | P0 |
| JSON-09 | Cross-file reference check (e.g., mission pathId exists in paths.json) | Broken references rejected during semantic validation | P0 |
| JSON-10 | Schema versioning: invalid minor/major version changes rejected | Backend enforces schema compatibility rules | P1 |

### 2.5 Analytics Event Testing
| Test Case ID | Test Scenario | Expected Result | Priority |
|--------------|---------------|-----------------|----------|
| ANA-01 | `select_learning_path` event emitted on path selection | Event includes all required properties; no PII | P0 |
| ANA-02 | `complete_mission` event emitted after server-accepted completion | `client_request_id` matches request; `verified: true` | P0 |
| ANA-03 | `earn_xp` event includes `xp_reason`, `xp_amount`, `rule_version` | No raw code/free-text in payload | P0 |
| ANA-04 | `change_level`/`change_rank` events emitted on threshold cross | `rank_before`/`rank_after` match stable IDs | P0 |
| ANA-05 | No duplicate events on idempotent replay | Same `clientRequestId` replay emits no new events | P0 |
| ANA-06 | Frontend UI events (e.g., `view_progress_dashboard`) exclude PII | `anonymous_user_id` used; no display name | P1 |
| ANA-07 | Internal/demo users filtered via `is_internal: true` | Product dashboards exclude internal users by default | P1 |
| ANA-08 | Event versioning: old event versions still processable | Backend handles multiple `event_version` values | P2 |
| ANA-09 | Outbox events inserted in same transaction as progression changes | No events emitted for uncommitted changes | P0 |
| ANA-10 | Analytics receipt DTO (`emittedEvents`) optional/debug-only | UI does not depend on receipts for behavior | P1 |

### 2.6 Privacy Exclusion Testing
| Test Case ID | Test Scenario | Expected Result | Priority |
|--------------|---------------|-----------------|----------|
| PRI-01 | API responses exclude email, name, display name from analytics | `anonymous_user_id` only in events | P0 |
| PRI-02 | No raw code, free-text answers, or stack traces in payloads | Payloads use bounded IDs/enums only | P0 |
| PRI-03 | `GET /api/learners/me/profile` excludes sensitive fields | No secrets, tokens, environment variables | P0 |
| PRI-04 | Error responses use bounded `code`/`message`; no exception details | `SERVER_ERROR` returns safe message | P0 |
| PRI-05 | Demo learner marked `is_internal: true` | Filtered from production analytics dashboards | P1 |

### 2.7 Idempotency/Duplicate Completion Testing
| Test Case ID | Test Scenario | Expected Result | Priority |
|--------------|---------------|-----------------|----------|
| IDE-01 | Same `clientRequestId` replay returns original response | `idempotency.replay: true`; no new XP/events | P0 |
| IDE-02 | Different `clientRequestId` after completion returns `409` | `MISSION_ALREADY_COMPLETED` code; no new XP | P0 |
| IDE-03 | Double-click completion button sends one request | Frontend disables button on pending; backend enforces uniqueness | P0 |
| IDE-04 | Network retry with same `clientRequestId` succeeds idempotently | No duplicate side effects | P0 |
| IDE-05 | XP transaction uniqueness constraint enforces idempotency | Database-level safety net | P0 |

### 2.8 Error State Testing
| Test Case ID | Test Scenario | Expected Result | Priority |
|--------------|---------------|-----------------|----------|
| ERR-01 | Mission completion with invalid verification payload | Returns `422 VERIFICATION_FAILED`; no XP awarded | P0 |
| ERR-02 | Start mission with locked prerequisites | Returns `409 MISSION_LOCKED`; status unchanged | P0 |
| ERR-03 | Challenge gate start with unmet prerequisites | Returns `409 GATE_LOCKED`; no attempt created | P0 |
| ERR-04 | Invalid `clientRequestId` format | Returns `400 VALIDATION_ERROR` | P1 |
| ERR-05 | Rate limit exceeded on completion endpoint | Returns `429 TOO_MANY_REQUESTS` (if implemented) | P2 |
| ERR-06 | Backend error during completion | Returns `500 SERVER_ERROR`; transaction rolled back; no events emitted | P0 |
| ERR-07 | Missing `pathId` in path selection | Returns `404 PATH_NOT_FOUND` | P0 |

### 2.9 Config Validation Testing
| Test Case ID | Test Scenario | Expected Result | Priority |
|--------------|---------------|-----------------|----------|
| CFG-01 | Valid config files load successfully | Backend starts; config catalog populated | P0 |
| CFG-02 | Invalid JSON syntax in config file | Startup fails with validation error | P0 |
| CFG-03 | Missing required field in config (e.g., no `id` in mission) | Semantic validation fails | P0 |
| CFG-04 | Unsupported enum value (e.g., `skillCategory: anime_power`) | Validation error with pointer to invalid field | P0 |
| CFG-05 | `POST /api/admin/progression-config/validate` detects errors | Returns `valid: false` with error list | P1 |

---

## 3. Acceptance Criteria for the Base Loop

The MVP base learning progression loop is **accepted** only if all P0 test cases pass and the following end-to-end flow works:

1. **Onboarding:** Learner selects C#/.NET + Angular path → backend assigns first mission → dashboard renders mission
2. **Mission Execution:** Learner starts mission → completes verified action → backend awards XP → profile updates (level, rank, skills, streak)
3. **Reward Feedback:** Frontend shows XP gain, level/rank change, skill unlock → next action recommended
4. **Idempotency:** Duplicate completion requests do not grant double XP or emit duplicate events
5. **Analytics:** All authoritative progression events emitted with required properties and no PII
6. **Privacy:** No sensitive data in API/analytics payloads
7. **Config Safety:** JSON rules validate at startup; no arbitrary code evaluation

---

## 4. Manual vs Automated Test Recommendations

### 4.1 Automated Tests (Priority)
- **Backend unit/integration tests:** XP calculation, level/rank promotion, idempotency, config validation (P0-P1)
- **API contract tests:** Request/response DTO validation, error codes, idempotency behavior (P0)
- **Analytics payload tests:** Required properties, privacy exclusions, event naming (P0)
- **JSON schema tests:** Valid/invalid config fixtures, cross-file reference checks (P0)
- **Database constraint tests:** XP transaction uniqueness, mission state transitions (P0)

### 4.2 Manual Tests (Supplementary)
- **UX flow validation:** Onboarding, dashboard, mission detail, reward feedback, loading/error states (P0)
- **Challenge gate UI:** Locked state, prerequisites, remediation links (P1)
- **Cross-browser/device checks:** Modern Chrome/Edge rendering (P2)
- **Demo learner lifecycle:** Full loop from path selection to first gate completion (P0)

### 4.3 Test Automation Strategy
- Use xUnit/NUnit for .NET backend tests
- Use Jasmine/Karma for Angular component tests
- Use Supertest for API integration tests
- Use JSON Schema validation libraries for config tests
- Mock external dependencies; use in-memory SQLite for repository tests

---

## 5. Test Data/Config Fixtures Needed

### 5.1 Config Fixtures (JSON)
- `paths.json`: Minimal C#/.NET + Angular path with onboarding rank and first module
- `missions.json`: 1 required mission (`mission-create-health-endpoint`), 1 remediation mission
- `rewards.json`: 1 XP bundle, 1 skill points bundle, 1 rank unlock bundle
- `xp-rules.json`: 1 rule for intro project task, 1 rule for challenge completion
- `rank-rules.json`: 4 level thresholds, 2 ranks with promotion rules
- `skills.json`: 1 skill (.NET API Basics) with 2 levels
- `challenge-gates.json`: 1 strict blocker gate with prerequisites
- `streak-rules.json`: 1 daily streak rule with grace enabled

### 5.2 Test Data
- Demo learner record with seeded profile (level 1, 0 XP, onboarding rank)
- 1 assigned mission in `available` status
- 1 completed mission with XP transaction
- Invalid config files (broken references, invalid operators, unsupported enums)
- Idempotency test fixtures (same/different `clientRequestId` payloads)

---

## 6. Blockers/Open Questions

### 6.1 Resolved Blockers (Now Available)
- ✅ UX flow/wireframe doc (`phase-1-ux-flow-design.md`) is present
- ✅ Canonical API/event contract (`phase-1-canonical-api-event-contract.md`) is present
- ✅ JSON schema design (`phase-1-progression-json-schemas.md`) is present
- ✅ Analytics event dictionary (`phase-1-progression-event-dictionary.md`) is present

### 6.2 Remaining Open Questions (Non-Blocking for QA Design)
| Question | Impact | Owner |
|----------|--------|-------|
| Final MVP persistence target: SQLite vs PostgreSQL? | Test environment setup | Product/Backend |
| Exact `manual_mvp` replacement timeline for real verification | Test coverage for verification methods | Product/Backend |
| Streak freeze/grace days in MVP? | Test cases for streak rules | Product |
| Rank name tone (plain vs game-flavored)? | UI copy validation | Product |
| Analytics provider/SDK selection? | Event emission validation | Product/Backend |

### 6.3 No Critical Blockers
All required design artifacts for QA test design are now present. Testing can proceed pending Phase 2 implementation.

---

## 7. Go/No-Go Recommendation for Final Reviewer Pass

### Recommendation: ✅ GO (Ready for Final Reviewer Pass)

**Rationale:**
1. All required Phase 1 design artifacts are complete and reconciled:
   - UX flow design present
   - Canonical API/event contract finalized
   - JSON schemas defined with validation rules
   - Analytics event dictionary aligned with API contract
   - Backend domain model and Angular architecture defined
2. Test scope, matrix, and acceptance criteria are fully defined
3. No critical blockers remain for QA design
4. Open questions are non-blocking product decisions that can be resolved during Phase 2 implementation
5. The base loop is small enough for focused testing and implementation

**Condition for Implementation Start:**
Final reviewer should confirm:
- Event naming aligns to dictionary (canonical names selected)
- `clientRequestId` behavior finalized (same replay vs different 409)
- MVP identity model (demo only vs auth) confirmed
- `manual_mvp` usage scoped to dev/demo only

---

## 8. Tester Notes
- This test design covers the **base loop only** per task scope; no implementation code is included
- Test cases prioritize P0 (critical path) over P1/P2 (edge cases/supplementary)
- Manual UX validation should be performed by tester once Angular MVP build is available
- Automated test implementation should begin in Phase 2 parallel to backend/frontend development

**Next Steps:**
1. Final reviewer approves design
2. Phase 2 implementation starts (backend first, then Angular)
3. Tester executes P0 automated + manual tests as implementation completes
4. Defects tracked via dashboard with `new` → `assigned` → `in_progress` → `migrated_to_test` → `done` flow
