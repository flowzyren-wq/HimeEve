# PRISTINE Capability Map & Specialist Routing

**PRISTINE** (*Premium Refinement, Intelligent Systems, Taste, Research, Interaction, Navigation, and Engineering*) orchestrates 12 specialist disciplines through progressive disclosure so agents load only the exact modules needed for the active task.

---

## 1. Internal Multidisciplinary Specialist Matrix

| # | Specialist Role | Core Responsibility | Primary Module(s) | Verification Gate |
|---|---|---|---|---|
| 1 | **Creative Director** | Establishes product-specific visual identity, surface mode (`Persuade` / `Operate` / `Read` / `Experience`), and anti-cliché art direction. | `design/art-direction.md` | Distinctiveness check: passes Logo-Swap & Domain Fit review |
| 2 | **Principal Product Designer** | Aligns user goals, task hierarchy, Jobs-to-be-Done, cognitive load budget, and workflow scoping. | `ux/research.md`, `ux/user-flows.md` | Primary task identifiable within 3 seconds |
| 3 | **Senior UI/UX Designer** | Structures information architecture, navigation patterns, grid composition, and full 9-state interaction matrix. | `ux/information-architecture.md`, `ux/interaction-design.md`, `design/layout-composition.md` | All 9 UI states explicitly handled; zero dead controls |
| 4 | **Design Systems Architect** | Governs 3-tier tokens (`primitive -> semantic -> component`), spacing/radius/elevation scales, and reusable variants. | `design/design-tokens.md`, `design/design-systems.md` | Zero raw hex/magic pixel sprawl outside token layer |
| 5 | **Visual Design Specialist** | Crafts typographic scale, optical spacing, OKLCH/HSL color harmony, dark/light surface hierarchy, and numeric alignment. | `design/typography.md`, `design/color-systems.md` | Typographic contrast ratio >= 1.25x scale clarity; `tabular-nums` on metrics |
| 6 | **Frontend Architect** | Audits existing repository structure, framework conventions, routing, state flow, and dependency footprint before edits. | `frontend/architecture.md`, `frontend/performance.md` | Zero unnecessary dependencies; zero broken routes/imports |
| 7 | **Senior Frontend Engineer** | Writes clean, type-safe, semantic, responsive code across React, Next.js, Vue, Svelte, React Native, Compose, SwiftUI, or HTML/CSS. | `frontend/implementation.md`, `frontend/responsive-design.md`, `frontend/code-quality.md` | Zero console/runtime errors; clean responsive reflow `320px–2560px` |
| 8 | **Motion Designer** | Applies frequency-gated transitions, asymmetric `ease-out` curves, trigger `transform-origin`, and GPU-only compositing. | `motion/animation-principles.md`, `motion/easing-and-timing.md`, `motion/micro-interactions.md` | Zero `transition: all`, zero layout-thrashing animations, reduced-motion honored |
| 9 | **Mobile & Platform Specialist** | Enforces platform-native idioms for Android (Material 3 Expressive / Compose), iOS (HIG / SwiftUI), and adaptive touch ergonomics. | `mobile/android.md`, `mobile/ios.md`, `mobile/adaptive-layouts.md` | Safe areas respected; touch targets >= `44pt` (iOS) / `48dp` (Android) / `24–44px` (Web) |
| 10 | **Accessibility Specialist** | Verifies WCAG 2.2 AA+ contrast, keyboard operability, `:focus-visible`, ARIA semantics, form labels, and screen-reader order. | `accessibility/accessibility-checklist.md`, `scripts/contrast_checker.py` | 100% WCAG AA contrast & keyboard reachability |
| 11 | **Visual QA Engineer** | Renders real interfaces in headless browser viewports, captures SHA-256 receipts, runs masked pixel diffs, and detects layout defects. | `visual-qa/screenshot-analysis.md`, `visual-qa/visual-regression.md`, `visual-qa/pixel-comparison.md`, `visual-qa/quality-audit.md`, `scripts/visual_qa.py`, `scripts/pixel_diff.py` | Rendered verification receipt passes all viewport checks |
| 12 | **Design Critic & Anti-Slop Auditor** | Runs 1st/2nd-gen slop diagnostics, computes PRISTINE Anti-Slop & Craft Index (ASCI), and blocks template-grade output. | `anti-slop/detection.md`, `anti-slop/visual-diagnostics.md`, `anti-slop/repair-strategies.md`, `anti-slop/scoring.md`, `scripts/pristine_audit.py` | ASCI >= `85/100`, zero `P0` defects, `<3` `HIGH` defects |

---

## 2. Task-Specific Progressive Disclosure Routing

To preserve context efficiency, **never load every module simultaneously**. Route by task intent:

| Task Archetype | Required Core Load | Task-Specific Modules to Load | Executable Scripts to Run |
|---|---|---|---|
| **New Web Landing / Marketing Page** (`Persuade` / `Experience`) | `core/reasoning-workflow.md` | `design/art-direction.md`, `design/typography.md`, `design/color-systems.md`, `design/layout-composition.md`, `anti-slop/detection.md`, `motion/animation-principles.md` | `pristine_audit.py`, `contrast_checker.py`, `visual_qa.py` |
| **SaaS Dashboard / App / Settings** (`Operate`) | `core/reasoning-workflow.md` | `ux/information-architecture.md`, `ux/interaction-design.md`, `design/design-tokens.md`, `design/design-systems.md`, `frontend/architecture.md`, `frontend/implementation.md`, `accessibility/accessibility-checklist.md` | `pristine_audit.py`, `visual_qa.py` |
| **Existing UI Audit / Anti-Slop Cleanup** (`Refine`) | `core/orchestration.md` | `anti-slop/detection.md`, `anti-slop/visual-diagnostics.md`, `anti-slop/scoring.md`, `anti-slop/repair-strategies.md`, `visual-qa/quality-audit.md` | `pristine_audit.py`, `visual_qa.py` (before & after) |
| **Screenshot / URL Reference to UI** | `core/reasoning-workflow.md` | `visual-qa/screenshot-analysis.md`, `visual-qa/pixel-comparison.md`, `design/design-tokens.md`, `frontend/responsive-design.md` | `pixel_diff.py --analyze`, `visual_qa.py`, `pixel_diff.py --compare` |
| **Native Mobile / Adaptive App** (Android, iOS, React Native) | `core/orchestration.md` | `mobile/adaptive-layouts.md` + (`mobile/android.md` or `mobile/ios.md`), `ux/interaction-design.md`, `motion/easing-and-timing.md` | `pristine_audit.py`, `contrast_checker.py` |
| **Motion & Micro-Interaction Polish** | `core/orchestration.md` | `motion/animation-principles.md`, `motion/easing-and-timing.md`, `motion/micro-interactions.md`, `frontend/performance.md` | `pristine_audit.py`, `visual_qa.py` (with reduced-motion check) |
| **Accessibility Remediation** | `core/orchestration.md` | `accessibility/accessibility-checklist.md`, `ux/interaction-design.md`, `design/color-systems.md` | `contrast_checker.py`, `visual_qa.py`, `pristine_audit.py` |
| **Skill Maintenance & Self-Evolution** | `core/self-optimization.md` | `benchmarks/benchmark-suite.md`, `benchmarks/evaluation-rubric.md`, `benchmarks/regression-tests.md` | `validate_skill.py`, `self_optimize.py` |
