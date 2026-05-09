# C#/.NET + Angular Learning Content Proposal

**Project:** software-edu-app  
**Date:** 2026-05-02  
**Status:** draft for user review  
**Related requirements:** `docs/learning-progression-system-requirements.md`

## Product framing

The first learning path should train a learner to become a practical full-stack web developer using:

- **Backend:** C#, .NET, ASP.NET Core Web API, Entity Framework Core
- **Frontend:** Angular, TypeScript, components, routing, forms, HTTP client
- **Full-stack outcome:** build and ship a small production-shaped app with auth, CRUD, validation, API integration, tests, and deployment basics

The path should fit the progression-system concept: learners gain XP by completing verified lessons, missions, exercises, and challenge gates.

## Learning path: Full-Stack Hunter — C#/.NET + Angular

### Rank 0 — Onboarding / Setup

Goal: prepare the learner's environment and explain the journey.

Content:
- What we are building: a full-stack learning/project tracker app
- Install .NET SDK, Node.js, Angular CLI, VS Code/Rider, Git
- Create first C# console app
- Create first Angular app
- Understand frontend/backend responsibilities

Challenge gate:
- Run a .NET hello-world endpoint and Angular page locally

### Rank E — C# Fundamentals

Goal: understand enough C# to write backend code confidently.

Content:
- Variables, types, strings, numbers, booleans
- Conditionals and loops
- Methods and parameters
- Classes, objects, constructors
- Lists, dictionaries, LINQ basics
- Nullability and error handling basics
- Async/await fundamentals

Missions:
- Build small console exercises
- Transform and filter learner/task data with LINQ
- Write simple async method examples

Challenge gate:
- Build a console-based task manager with add/list/complete behavior

### Rank D — .NET Web API Basics

Goal: build a working backend API.

Content:
- ASP.NET Core project structure
- Controllers vs minimal APIs
- HTTP methods: GET, POST, PUT, DELETE
- Request/response models / DTOs
- Validation and error responses
- Dependency injection basics
- Swagger/OpenAPI

Missions:
- Create `/api/health`
- Create CRUD endpoints for learning missions
- Add validation for required fields

Challenge gate:
- Build a REST API for missions with create/list/update/complete endpoints

### Rank C — Data Persistence with EF Core

Goal: store and query real data.

Content:
- Entity Framework Core concepts
- DbContext and entities
- Migrations
- SQLite/PostgreSQL choice for MVP
- Relationships: learner, mission, skill, progress
- Repository/service pattern basics
- Seeding dev data

Missions:
- Save missions to database
- Query active/completed missions
- Add learner progress table

Challenge gate:
- Persist mission completion and XP transactions in a database

### Rank C+ — Angular Fundamentals

Goal: build usable frontend screens.

Content:
- TypeScript basics
- Angular project structure
- Components and templates
- Inputs/outputs
- Services
- Routing
- Signals or RxJS basics, depending Angular version
- Styling and layout basics

Missions:
- Create dashboard page
- Create mission card component
- Create profile/progression component
- Add routes for dashboard, missions, skills

Challenge gate:
- Build a static learner dashboard showing level, XP, missions, and skills

### Rank B — Angular + API Integration

Goal: connect frontend to backend.

Content:
- HttpClient
- API environment configuration
- Loading/error/empty states
- Forms for creating/updating data
- Client-side validation
- API error handling
- Basic state management patterns

Missions:
- Fetch missions from .NET API
- Complete a mission from Angular UI
- Show updated XP/progress after completion

Challenge gate:
- Complete a mission in Angular and verify backend state changes

### Rank B+ — Authentication and User Progression

Goal: make progression user-specific.

Content:
- Auth concepts: sessions/JWT/OAuth basics
- ASP.NET Core Identity or simpler MVP auth
- Protect API routes
- Store learner-specific progress
- Frontend login/register flow
- Role distinction: learner vs admin/content author

Missions:
- Create account/login flow
- Associate missions and XP with current learner
- Prevent one learner seeing another learner's data

Challenge gate:
- Logged-in learner can complete missions and see private progression state

### Rank A — Testing, Quality, and Reliability

Goal: make the app trustworthy.

Content:
- Unit tests in .NET
- API/integration tests
- Angular component/service tests
- Basic E2E test concept
- Error logging
- Validation test cases
- Accessibility basics

Missions:
- Test XP calculation rules
- Test mission completion endpoint
- Test Angular service fetching missions

Challenge gate:
- Automated tests cover mission completion and XP reward logic

### Rank A+ — Deployment and Production Basics

Goal: ship a usable MVP.

Content:
- Build Angular app
- Publish .NET API
- Environment variables/config
- Database migration in deployment
- CI basics
- Hosting options
- Observability basics

Missions:
- Create production build
- Configure API URL
- Run deployment checklist

Challenge gate:
- Deploy MVP to a staging environment and complete one learning loop

## User stories for learning content

### Story 1 — Choose the first learning path

As a learner, I want to select the C#/.NET + Angular full-stack path so the app gives me relevant missions and progression.

Acceptance criteria:
- Learner can choose the full-stack path during onboarding.
- The path explains expected outcome, estimated difficulty, and major ranks/modules.
- Choosing the path creates the first set of missions.

### Story 2 — Follow a rank-based curriculum

As a learner, I want the curriculum split into ranks so I feel clear progression from beginner to capable builder.

Acceptance criteria:
- Content is grouped into ordered ranks/modules.
- Each rank has a learning goal, lessons, missions, and a challenge gate.
- Later ranks unlock only when prerequisite gates are passed or intentionally skipped.

### Story 3 — Complete backend missions

As a learner, I want hands-on .NET backend missions so I can build APIs instead of only reading theory.

Acceptance criteria:
- Backend lessons include executable coding tasks.
- Missions verify meaningful outcomes such as endpoint response, validation, database persistence, or tests.
- Completing a backend mission grants XP and updates relevant skills.

### Story 4 — Complete frontend missions

As a learner, I want Angular missions that build real UI screens so I can connect concepts to a working product.

Acceptance criteria:
- Angular lessons include component, routing, form, and API integration tasks.
- Missions produce visible UI changes.
- Completion criteria are objective and tied to the project app.

### Story 5 — Build one project across the whole path

As a learner, I want every module to improve the same full-stack project so my progress feels cumulative.

Acceptance criteria:
- Each rank adds a real capability to the project.
- Learner can see the app becoming more complete over time.
- Final MVP includes backend API, Angular UI, persistence, auth, tests, and deployment basics.

### Story 6 — Prove mastery with challenge gates

As a learner, I want challenge gates after each rank so I can prove I am ready for the next level.

Acceptance criteria:
- Each gate has prerequisites, expected output, and pass/fail criteria.
- Failed gates show remediation content.
- Passing a gate unlocks the next rank and grants a meaningful reward.

### Story 7 — Track real skill growth

As a learner, I want my skills to increase based on completed work so my profile reflects real capability.

Acceptance criteria:
- Backend missions improve skills such as C#, API Design, Data Modeling, Testing.
- Frontend missions improve skills such as TypeScript, Angular Components, Forms, API Integration.
- Skill unlocks are tied to curriculum IDs and verified completions.

### Story 8 — Get remediation when stuck

As a learner, I want the system to recommend targeted review when I fail or struggle so I know how to recover.

Acceptance criteria:
- Failed exercises/gates identify weak concepts.
- System recommends 1–3 lessons/missions to retry.
- Retry rewards are fair but prevent XP farming.

## MVP content recommendation

For MVP, do not build the full curriculum at once. Start with one vertical slice:

1. Onboarding/setup
2. C# fundamentals mini-rank
3. .NET Web API basics
4. Angular dashboard basics
5. Angular-to-.NET API integration
6. One challenge gate: complete a mission from Angular, persist it in .NET, award XP, and show updated progress

This gives the product its first complete learning loop:

> mission assigned → lesson/practice → code/API/UI action → feedback → XP/reward → progress visible

## Open questions for user review

1. Should the app teach absolute beginners, people with some programming knowledge, or both?
2. Should C# fundamentals come before Angular, or should backend/frontend alternate from the beginning?
3. Should the first project be a learning tracker, task manager, habit tracker, RPG profile, or something else?
4. Should challenge gates be strict blockers or soft recommendations?
5. Should the content include video/text only, interactive coding, local project tasks, or all three?
6. Should we use latest Angular standalone components/signals from the start?
7. Should the backend use minimal APIs or controllers for teaching clarity?
8. Which database should MVP use: SQLite for simplicity or PostgreSQL for production realism?
