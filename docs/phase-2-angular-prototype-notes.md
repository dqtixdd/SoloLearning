# Phase 2 Angular/static visual prototype notes

**Task:** #35 `Phase 2 Angular prototype: visual mockup/screenshots for review`  
**Owner:** codex  
**Date:** 2026-05-02  
**Status:** ready for review

## What was built

A static/clickable HTML/CSS prototype for the Phase 2 base learning loop. It is intentionally visual/prototype-first rather than production Angular implementation.

Prototype files:

- `prototypes/phase-2-ui/index.html`
- `prototypes/phase-2-ui/styles.css`

Review screenshots / static review assets:

- `attachments/phase-2-ui/01-onboarding-path-selection.svg`
- `attachments/phase-2-ui/02-dashboard-next-action.svg`
- `attachments/phase-2-ui/03-mission-detail.svg`
- `attachments/phase-2-ui/04-reward-and-remediation.svg`

## Design inputs used

- `MASTERPLAN.md`
- `docs/phase-1-ux-flow-design.md`
- `docs/phase-1-angular-api-design.md`
- `docs/phase-1-canonical-api-event-contract.md`
- `docs/phase-1-wrap-up-review.md`

Task #33 (`docs/phase-2-ui-ux-mockup-spec.md`) was not available at build time, so this prototype follows the existing Phase 1 UX direction and Phase 1 wrap-up guidance:

- Duolingo-like friendliness and obvious next action
- Solo Leveling-inspired progression energy without dark-pattern pressure
- clean dashboard structure
- verified XP only after backend-accepted completion
- `manual_dev_seed` shown as a demo/internal verification method
- challenge gates shown as locked/deferred rather than implemented as a full first-slice flow

## Screens represented

1. **Onboarding / path selection** — C#/.NET + Angular path card and primary CTA.
2. **Dashboard / next action** — level, XP, rank, streak, daily missions, and recent rewards.
3. **Mission detail** — checklist, reward preview, verified completion CTA, API-contract learning framing.
4. **Reward + remediation states** — verified XP reward and friendly retry/remediation tone.

## How to view locally

Option A — open the file directly:

```bash
xdg-open prototypes/phase-2-ui/index.html
```

Option B — serve it from the repo root:

```bash
python3 -m http.server 4173
# then open http://localhost:4173/prototypes/phase-2-ui/
```

The top navigation and CTA buttons jump between the prototype sections.

## Notes for Phase 2 Angular implementation later

This prototype should map cleanly onto the Phase 1 Angular component plan:

- onboarding/path card → `PathSelectionPage`, `LearningPathCardComponent`
- dashboard stats/next action → `DashboardPage`, `ProgressSummaryComponent`, `NextActionComponent`, `ActiveMissionsComponent`
- mission detail/reward preview → `MissionDetailPage`, `MissionCompletionPanelComponent`
- reward and retry states → shared reward feedback and error/remediation UI

Angular should still use backend-owned progression state and the canonical `/api/learners/me/*` contract. The UI must not calculate XP, rank changes, skill unlocks, or analytics truth locally.

## Known limitation

The current review assets are SVG mockups generated from the same visual direction as the HTML prototype. If PNG screenshots are required for a specific channel, render the HTML in a browser and export the same four states, or convert the SVG files to PNG with a local image conversion tool.
