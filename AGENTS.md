# HimeEve Engineering & Agent Coordination Guide

## Lead Coordinator & Quality Gate: Pristine v3.0.0

**Pristine v3.0.0** (`.agents/skills/pristine/SKILL.md`) acts as the lead coordinator and audit-and-approval quality gate for every change in **HimeEve**. Before large architectural, UI/UX, networking, or playback changes are applied:

1. Run Pristine's context router (`python3 .agents/skills/pristine/scripts/skill_router.py --task "<request>" --json`) and load only the 2-6 task-relevant Tier-3 modules.
2. Follow Pristine's 8-stage execution workflow and enforce its `[MUST]` quality invariants (explicit loading/empty/error/partial states, race-free async cancellation, zero main-thread blocking, `48dp` Android touch targets, stable `LazyColumn`/`LazyRow` keys).
3. Coordinate the 4 companion skills installed in `.agents/skills/`:
   - **`graphify`** (`.agents/skills/graphify/SKILL.md`): Structural dependency mapping (`graphify-out/graph.json`) for Kotlin repositories, provider adapters, ViewModels, and player pipelines.
   - **`e2e`** (`.agents/skills/e2e/SKILL.md`): End-to-end Android verification (`e2e/e2e.config.ts`, `e2e/tests/*.e2e.ts`) using `@e2e-dev/mobile` and `e2e` CLI (`npx --no-install e2e`).
   - **`impeccable`** (`.agents/skills/impeccable/SKILL.md`): Native Android UI/UX critique, optimization, and hardening (`reference/audit.native.md`, `reference/optimize.md`, `reference/harden.md`).
   - **`design-taste-frontend`** & **`taste-copywriting`** (`.agents/skills/design-taste-frontend/SKILL.md`, `.agents/skills/taste-copywriting/SKILL.md`): Visual hierarchy, cinema/media aesthetics, and natural EN/ID microcopy.
4. Pass verification gates (`./gradlew testDebugUnitTest`, E2E checks, and Pristine 8-dimension quality audit) before concluding any task.
