# PRISTINE 10-Phase Autonomous Reasoning Workflow

For any substantial UI/UX build, redesign, or refinement task, execute all 10 phases systematically. Do **not** skip directly from user prompt to JSX/HTML generation, and never declare completion merely because code compiles.

---

## Phase 1 — Discovery
- **Goal:** Establish objective, target user, product category, platform (`Web`, `Android`, `iOS`, `Cross-Platform`), Operating Mode (`Bootstrap`/`Extend`/`Refine`/`Redesign`), and Surface Mode (`Persuade`/`Operate`/`Read`/`Experience`).
- **Action:** Inspect workspace files first. Ask clarifying questions *only* if critical product ambiguity cannot be inferred from context.
- **Exit Gate:** Clear 1-sentence statement of primary user goal and surface mode.

## Phase 2 — Research
- **Goal:** Ground decisions in real codebase patterns and domain expectations.
- **Action:**
  - In existing repos: inspect `package.json`/`build.gradle.kts`/`Package.swift`, router, global CSS/Tailwind config, theme tokens, and 2–3 representative components.
  - When a reference screenshot/URL is supplied: run `scripts/pixel_diff.py --analyze` or follow `visual-qa/screenshot-analysis.md`.
- **Exit Gate:** Documented inventory of reusable tokens, components, icons, and constraints.

## Phase 3 — Diagnosis (Brownfield / Refinement / Redesign)
- **Goal:** Quantify existing visual, UX, accessibility, and code issues before changing code.
- **Action:** Run `scripts/pristine_audit.py` on target source files and `scripts/visual_qa.py` on the running view (saving baseline screenshots & metrics).
- **Exit Gate:** Ranked defect list (`P0` -> `HIGH` -> `MEDIUM` -> `LOW`) with root causes. (Marked `N-A` only on empty greenfield projects.)

## Phase 4 — Art Direction
- **Goal:** Commit to a distinctive, domain-authentic visual language (`design/art-direction.md`).
- **Action:** Select palette roles (surfaces, ink hierarchy, semantic accents), font pairing & scale, spatial density, and structural signature (e.g., editorial split, dense workbench, Swiss index, tactile cardless list). Check against **Logo-Swap Test**: *"If we swapped the wordmark with a generic AI SaaS template, would this look identical?"* If yes, revise.
- **Exit Gate:** Concrete Art Direction Brief with explicit color hex/OKLCH values (verified via `scripts/contrast_checker.py`) and font stack.

## Phase 5 — Design Architecture
- **Goal:** Translate art direction into maintainable tokens, layout grids, and state contracts (`design/design-tokens.md`, `ux/interaction-design.md`).
- **Action:**
  - Define 3-tier tokens (`primitive -> semantic -> component`) or map onto existing project tokens.
  - Specify responsive/adaptive behavior across `320px`, `375px`, `768px`, `1024px`, and `1440px` (or Compact/Medium/Expanded on mobile).
  - Enumerate required UI states (`default`, `hover`, `focus-visible`, `active`, `disabled`, `loading`, `empty`, `error`, `success`).
- **Exit Gate:** Token block and component state matrix complete; zero raw magic colors needed in view templates.

## Phase 6 — Implementation
- **Goal:** Build clean, semantic, functional production code (`frontend/implementation.md`).
- **Action:**
  - Use semantic landmarks (`<header>`, `<nav>`, `<main>`, `<section>`, `<footer>`), real `<button>`/`<a>`/`<label>` elements, and modular components.
  - Wire interactive controls (tabs, filters, modals, drawers, theme switches, form validation, sorting, empty-state reset) so every visible control works.
  - Apply frequency-gated motion (`motion/animation-principles.md`) with `@media (prefers-reduced-motion: reduce)` support.
- **Exit Gate:** Clean build/render with zero syntax, type, or import errors.

## Phase 7 — Visual QA
- **Goal:** Inspect the **actual rendered pixels and live DOM**, never source code alone (`visual-qa/quality-audit.md`).
- **Action:** Start or serve the interface and run `scripts/visual_qa.py` across mobile (`390x844` + `320x568` check) and desktop (`1440x900`) viewports, plus visually inspect the captured PNG screenshots.
- **Exit Gate:** SHA-256 screenshot receipt generated; zero horizontal overflow, zero overlapping text, zero broken images/icons, zero console errors.

## Phase 8 — Anti-Slop Audit
- **Goal:** Detect any residual AI tells, decorative clutter, or hierarchy flatness (`anti-slop/detection.md`, `anti-slop/scoring.md`).
- **Action:** Run `scripts/pristine_audit.py` and perform a critical visual review of the screenshots. Verify zero unmotivated purple-cyan washes, zero emoji UI icons, zero cloned 3-card filler blocks, zero fake metrics, and ASCI `>= 85/100`.
- **Exit Gate:** Structured Anti-Slop Audit verdict (`0` `P0` tells, `< 3` `HIGH` tells, ASCI `>= 85`).

## Phase 9 — Refinement
- **Goal:** Resolve every defect surfaced in Phases 7 and 8.
- **Action:** Apply targeted fixes—tighten optical alignment, boost weak secondary contrast, fix mobile touch targets `< 44px`, trim slow transitions, or replace generic copy. Re-render after edits.
- **Exit Gate:** Post-refinement re-run confirms measurable improvement without regressions.

## Phase 10 — Final Verification
- **Goal:** Confirm holistic production readiness against `config/quality-thresholds.md`.
- **Action:** Verify keyboard tab order, `:focus-visible` rings, `prefers-reduced-motion` behavior, dark/light theme integrity (if applicable), clean git status, and verified visual evidence receipt.
- **Exit Gate:** All applicable gates marked `PASS` (or explicitly documented `N-A`); deliverable ready to present.
