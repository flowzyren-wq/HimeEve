---
name: pristine
description: Autonomous anti-AI-slop UI/UX, design systems, frontend architecture, multi-framework implementation, accessible data visualization, motion, mobile, bilingual EN/ID humanizer, and headless visual QA system. Use when designing, building, refactoring, debugging, humanizing, or auditing web, product, mobile, AI-native, or screenshot-matched interfaces.
license: Apache-2.0
compatibility: Portable across Claude Code, OpenAI Codex, Cursor, and Hermes Agent. Optional Python 3.9+ CLI engines and Playwright headless Chromium for automated audits and visual QA.
metadata:
  author: PRISTINE Engineering
  version: "3.0.0"
  category: ui-ux-design-frontend-humanizer
  progressive-disclosure: enabled
allowed-tools: Read Write Edit Bash Glob Grep
---

# PRISTINE (`v3.0.0`) — Autonomous UI/UX, Frontend, Humanizer & Visual QA Intelligence

PRISTINE is a deterministic, evidence-backed engineering and communication skill (`Fundamental -> Expert`) that replaces generic AI UI/prose clichés ("AI slop") with domain-authentic art direction, semantic design tokens, accessible multi-framework engineering, natural bilingual (`EN`/`ID`) prose, and rendered visual verification.

- Full system map & directory guide: [ARCHITECTURE.md](ARCHITECTURE.md)
- **v3.0 deep execution references:** [Product-to-interface synthesis](core/product-to-interface-synthesis.md), [Design-system governance](design/design-system-governance.md), [Production-readiness contract](frontend/production-readiness-contract.md).

---

## 1. Instruction Modality & Context-Driven Discipline

Every rule across PRISTINE carries an explicit modality tag so the agent never guesses what is non-negotiable versus situational:
- **`[MUST]`** — Mandatory engineering, accessibility, truthfulness, or security invariant. Never skip.
- **`[SHOULD]`** — Default production best practice. Override only with an inline `OVERRIDE: <RULE-ID> -> <reason>` note.
- **`[OPTIONAL]`** — Situational craft enhancement. Apply **only** when Complexity Tier (`M`/`L`/`XL`) or user context warrants it; never over-engineer a `Tier-S` fix.

Full decision rules: [config/modality-and-override-rules.md](config/modality-and-override-rules.md).

---

## 2. 3-Tier Progressive Disclosure Router (Read Before Loading Modules!)

- **`[MUST]`** Do **not** read every file in `PRISTINE/`. Classify the task first (optionally run `python3 scripts/skill_router.py "<request>"`) and load **only `2–6` task-relevant Tier-3 modules** via the Tier-2 hub (`INDEX.md`) table below:

| Domain Hub (`Tier 2`) | Load When Task Involves... | Key `Tier 3` Modules Inside Hub |
|---|---|---|
| [config/INDEX.md](config/INDEX.md) | Thresholds, complexity sizing, modality rules | `quality-thresholds.md`, `modality-and-override-rules.md`, `capability-map.md` |
| [core/INDEX.md](core/INDEX.md) | 8-stage workflow, evidence-bounded product framing, self-evaluation, safe learning | `product-to-interface-synthesis.md`, `end-to-end-workflows.md`, `quality-control-and-evaluation.md` |
| [humanizer/INDEX.md](humanizer/INDEX.md) | Any UI microcopy, docs, technical prose (`EN`/`ID`) | `anti-ai-prose.md`, `ux-microcopy.md`, `indonesian-naturalness.md`, `truthfulness-and-epistemics.md` |
| [anti-slop/INDEX.md](anti-slop/INDEX.md) | Auditing/preventing 1st & 2nd-gen AI visual/code slop | `detection.md`, `prevention.md`, `remediation.md`, `domain-slop-profiles.md` |
| [design/INDEX.md](design/INDEX.md) | Palette, typography, tokens, design-system governance, dark mode, i18n/RTL | `color-systems.md`, `typography.md`, `design-tokens.md`, `design-system-governance.md` |
| [ux/INDEX.md](ux/INDEX.md) | IA, flows, forms, destructive actions, onboarding | `information-architecture.md`, `forms-and-validation.md`, `destructive-and-recovery-ux.md` |
| [frontend/INDEX.md](frontend/INDEX.md) | HTML/CSS architecture, state machines, security, performance, production readiness | `implementation.md`, `state-async-and-resilience.md`, `security-and-privacy-frontend.md`, `production-readiness-contract.md` |
| [frameworks/INDEX.md](frameworks/INDEX.md) | React/Next, Vue/Nuxt, Svelte 5, Tailwind v4, Web Components | `react-nextjs.md`, `vue-nuxt.md`, `svelte-kit.md`, `tailwind-architecture.md` |
| [data-viz/INDEX.md](data-viz/INDEX.md) | Dashboards, charts, KPI cards, dense enterprise tables | `chart-selection-and-integrity.md`, `accessible-svg-charts.md`, `enterprise-data-tables.md` |
| [patterns/INDEX.md](patterns/INDEX.md) | Command palettes, RBAC, billing, AI/LLM streaming UI | `ai-native-and-streaming-ux.md`, `command-palette-and-shortcuts.md`, `multi-tenant-and-rbac-ux.md` |
| [motion/INDEX.md](motion/INDEX.md) | Easing, choreography, springs, view transitions | `easing-and-timing.md`, `micro-interactions.md`, `scroll-and-view-transitions.md` |
| [mobile/INDEX.md](mobile/INDEX.md) | Responsive web, Android M3, iOS HIG, PWA offline | `responsive-systems.md`, `android.md`, `ios.md`, `touch-and-pwa.md` |
| [accessibility/INDEX.md](accessibility/INDEX.md) | WCAG 2.2 AA, APCA, keyboard focus, screen readers | `wcag-compliance.md`, `keyboard-and-focus.md`, `screen-reader-and-aria.md` |
| [visual-qa/INDEX.md](visual-qa/INDEX.md) | Screenshot matching, Playwright visual diff, audits | `screenshot-analysis.md`, `pixel-comparison.md`, `visual-regression.md`, `quality-audit.md` |
| [troubleshooting/INDEX.md](troubleshooting/INDEX.md) | Fixing overflow, hydration, contrast, z-index, jank | `css-layout-and-overflow.md`, `hydration-and-state-bugs.md`, `contrast-and-dark-mode-bugs.md` |
| [templates/INDEX.md](templates/INDEX.md) | Copy-ready CSS/DTCG tokens, icons, components, starters | `tokens/pristine-tokens.css`, `icons/pristine-sprite.svg`, `components/`, `starters/` |
| [knowledge-base/INDEX.md](knowledge-base/INDEX.md) | Verified JSON palettes, OKLCH+CVD ramps, ARIA specs | `oklch-perceptual-ramps.json`, `html-aria-conformance-matrix.json`, `domain-palettes.json` |
| [examples/INDEX.md](examples/INDEX.md) | Worked S->XL walkthroughs, Slop-vs-PRISTINE diffs | `end-to-end-walkthroughs.md`, `slop-vs-pristine-cases.md`, `visual-specimen-atlas.md` |
| [benchmarks/INDEX.md](benchmarks/INDEX.md) | 12-task benchmark suite & 12 regression gates | `benchmark-suite.md`, `evaluation-rubric.md`, `regression-tests.md` |
| [research/INDEX.md](research/INDEX.md) | 34-repo ecosystem audit & conflict resolutions | `ecosystem-research-report.md`, `capability-matrix.md`, `conflict-resolutions.md` |
| [adapters/INDEX.md](adapters/INDEX.md) | Claude Code, Codex, Cursor & Hermes host adapters | `claude-code.md`, `codex.md`, `hermes.md`, `hermes-metadata.yaml`, `openai.yaml` |

---

## 3. Mandatory 8-Stage Execution Workflow

Follow this exact sequence on every task ([core/end-to-end-workflows.md](core/end-to-end-workflows.md)):

1. **Understand Request & Context (`[MUST]`):** Detect existing design tokens (`package.json`, `:root`, `tailwind.config.*`), language (`EN`/`ID`), user audience, and scope (`Tier S/M/L/XL`). Honor the host repo's design system before inventing a new one.
2. **Identify Goals & Constraints (`[MUST]`):** Lock surface mode (`Product`, `Editorial`, `Technical`, `Cinema/Media`, `Mobile`) and hard gates (`WCAG 2.2 AA`, `320px–1440px` zero overflow, preservation of existing event handlers/routes).
3. **Select Relevant Techniques (`[MUST]`):** Load `2–6` targeted modules from Section 2. Skip unrequested complexity.
4. **Plan Architecture & Tokens (`[SHOULD]`):** Define semantic surface/ink/border/accent tokens (`--bg-canvas`, `--bg-surface`, `--ink-primary`, `--accent-primary`), typographic scale (`tabular-nums` on metrics), and explicit async/error/empty states.
5. **Execute with Craft & Natural Prose (`[MUST]`):**
   - Semantic landmarks (`<header>`, `<nav>`, `<main id="main-content">`), native `<button type="...">`, explicit `<label for="...">`, and `:focus-visible` rings. Preserve logical keyboard focus across filter/async rerenders; never focus a detached or disabled control.
   - Zero dead `href="#"` links, zero emoji UI icons, zero `transition: all`, zero gradient-clipped headlines, zero fabricated metrics/testimonials, and zero robotic AI filler (`Certainly!`, `Let's delve`, `Tentu saja!`, `Mari kita selami`).
6. **Evaluate Across 8 Quality Dimensions (`[MUST]`):** Audit *Accuracy, Completeness, Relevance, Consistency, Implementation Quality, Efficiency, Naturalness, and Instruction Alignment* ([core/quality-control-and-evaluation.md](core/quality-control-and-evaluation.md)).
7. **Remediate Identified Weaknesses (`[MUST]`):** Fix every `P0`/`HIGH` contrast, overflow, unlabeled control, broken state, or robotic prose defect **before** presenting work.
8. **Verify Alignment with User Intent (`[MUST]`):** Confirm exact scope match, clean epistemology (*Fact vs Assumption vs Recommendation vs Illustration*), and honest verification status.

---

## 4. Non-Negotiable Quality Thresholds (`[MUST]`)

Full numeric gates: [config/quality-thresholds.md](config/quality-thresholds.md).
- **Contrast:** Body text `>= 4.5:1` (`|Lc| >= 60`); large text (`>=24px` or `>=18.66px` bold) & UI borders/icons `>= 3.0:1`.
- **Responsive & Touch:** `0px` horizontal page overflow at `320px`, `390px`, `768px`, and `1440px`; touch targets `>= 44x44px` (`48x48dp` Android); mobile form inputs `>= 16px` (`1rem`) to prevent iOS auto-zoom.
- **Motion:** GPU-composited `transform`/`opacity` only (`120–240ms` ease-out); mandatory `@media (prefers-reduced-motion: reduce)` fallback; `0ms` instant open on high-frequency keyboard menus.
- **Audit Scores:** `ASCI >= 90/100` (`0` `P0`), `HNI >= 90/100` (`0` `P0`), `QCS >= 90/100`.

---

## 5. Executable CLI Verification Suite (`scripts/`)

Run deterministic verification whenever Python 3 is available:
- Context Router: `python3` [scripts/skill_router.py](scripts/skill_router.py) `"<user prompt>"`
- Contrast, Dynamic OKLCH Ramp & CVD Verifier: `python3` [scripts/contrast_checker.py](scripts/contrast_checker.py) `--audit-css <file>` / `--ramp "#HEX"` / `--cvd-pair <c1> <c2>`
- Static Anti-Slop Auditor (`ASCI`): `python3` [scripts/pristine_audit.py](scripts/pristine_audit.py) `<file-or-dir>`
- Bilingual EN/ID Humanizer (`HNI`): `python3` [scripts/humanize_audit.py](scripts/humanize_audit.py) `<file-or-dir>`
- Headless Multi-Viewport Visual QA: `python3` [scripts/visual_qa.py](scripts/visual_qa.py) `<url-or-html> --out-dir <dir>`
- Screenshot Analysis & Pixel Diff: `python3` [scripts/pixel_diff.py](scripts/pixel_diff.py) `--analyze <ref.png>` / `--compare <ref.png> <cand.png>`
- Unified 8-Dimension Quality Gate: `python3` [scripts/quality_gate.py](scripts/quality_gate.py) `<target>`
- Validated Feedback Ratchet: `python3` [scripts/knowledge_learner.py](scripts/knowledge_learner.py) `list`
- Skill Spec & Uniqueness Validator: `python3` [scripts/validate_skill.py](scripts/validate_skill.py) `. --repo-root`
- Cross-Agent Installer: `python3` [scripts/install_skill.py](scripts/install_skill.py) `--target all --project-dir <repo>`
- Benchmark Runner (`BM-01..BM-12`): `python3` [scripts/run_benchmarks.py](scripts/run_benchmarks.py) `--out benchmarks/results/v2.0.0.json`
- Regression & Snapshot Controller: `python3` [scripts/self_optimize.py](scripts/self_optimize.py) `regression`
