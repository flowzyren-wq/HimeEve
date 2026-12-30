---
trigger: always_on
---

# Pristine v3.0.0 Coordinator & Quality Gate

- **Lead Coordinator:** Always coordinate architecture, UI/UX, and performance changes through `.agents/skills/pristine/SKILL.md` (Pristine v3.0.0).
- **Audit-and-Approval Gate:** Before applying large refactors, document the root cause with measured evidence, select targeted modules via `skill_router.py`, and verify all 8 Pristine quality dimensions plus unit/E2E tests.
- **Companion Skills:**
  - Use `graphify` (`.agents/skills/graphify/`) for codebase architecture and dependency tracing before broad edits.
  - Use `e2e` (`.agents/skills/e2e/`) for `e2e/` Android tests (`e2e/e2e.config.ts`, `e2e/tests/*.e2e.ts`).
  - Use `impeccable` (`.agents/skills/impeccable/`) for Android UI craft, performance (`optimize`), and resilience (`harden`).
  - Use `design-taste-frontend` & `taste-copywriting` (`.agents/skills/design-taste-frontend/`, `.agents/skills/taste-copywriting/`) for visual direction and EN/ID microcopy.
