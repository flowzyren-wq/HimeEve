# PRISTINE v3.0.0 — System Architecture & Progressive-Disclosure Reference

**Identity:** **PRISTINE** (*Premium Refinement, Intelligent Systems, Taste, Research, Interaction, Navigation, and Engineering*) is a modular, progressive-disclosure, humanized UI/UX, anti-AI-slop, design systems, multi-framework frontend, mobile, accessibility, data-viz, and visual QA skill engineered for autonomous AI coding agents. Version 3.0 adds evidence-bounded product framing, design-system governance, and explicit production-readiness contracts.

---

## 1. Architectural Philosophy: Maximum Depth, Minimum Context Overhead

Large monolithic prompts (`> 50 KB` dumped into context at once) degrade AI Agent reasoning through **instruction dilution** ("lost in the middle"). Tiny 2 KB skills lack the concrete code blueprints, edge-case playbooks, W3C ARIA matrices, and bilingual UX copy needed for complex real-world engineering.

PRISTINE resolves both problems via a **3-Tier Directed Acyclic Graph (DAG)**:

```text
Tier 0: SKILL.md (< 300 lines, ~3.8k tokens)
  |-- Classifies Operating Mode x Surface Mode x Complexity Tier (S/M/L/XL)
  |-- Enforces 12 Always-On Craft & Humanizer Invariants ([MUST])
  |-- Routes agent to 1-3 Tier-1 Domain Hubs (or via scripts/skill_router.py)
  v
Tier 1: 21 Domain INDEX.md Hubs (config, core, humanizer, anti-slop, design, ux,
        frontend, frameworks, patterns, data-viz, motion, mobile, visual-qa,
        accessibility, troubleshooting, templates, knowledge-base, benchmarks,
        examples, adapters, research)
  |-- Separates modules by Function, Difficulty (Fundamental -> Expert), and
  |   Modality ([MUST] / [SHOULD] / [OPTIONAL])
  v
Tier 2: Deep Domain Manuals, Multi-Framework Components, Production Starters,
        Deterministic JSON Knowledge Bases & Rendered Visual QA Baselines
  |-- Loaded strictly on demand (< 3% of repository read per task!)
```

---

## 2. Directory Responsibilities & Cross-Module Dependency Map

| Directory | Role in Execution Pipeline | Key Upstream / Downstream Links |
|---|---|---|
| `config/` | Capability map, release gates (`ASCI >= 85`, `HNI >= 85`), `[MUST]/[SHOULD]/[OPTIONAL]` modality rules. | Governs `core/` and `scripts/quality_gate.py`. |
| `core/` | 14-role studio orchestration, `Tier S..XL` decision trees, 8-stage practical workflow, evidence-bounded product-to-interface synthesis, 8-dimension self-evaluation, safe feedback learning. | Routes into all domain directories. |
| `humanizer/` | Natural EN & ID technical communication, UX microcopy, 50 anti-AI-prose tells, humane error recovery, epistemic honesty, domain voice. | Backed by `knowledge-base/humanizer-lexicon.json` & `scripts/humanize_audit.py`. |
| `anti-slop/` | 40-tell 1st & 2nd-gen visual, structural, copy, motion, data-viz & prose slop detection + surgical repair playbooks. | Backed by `knowledge-base/anti-slop-catalog.json` & `scripts/pristine_audit.py`. |
| `design/` | 18 aesthetic archetypes, OKLCH + WCAG 2.x + APCA color science, fluid typography, grids, 3-tier tokens, dark mode, optical polish, token/component governance. | Backed by `color-palettes-wcag.json`, `oklch-perceptual-ramps.json`, `typography-pairings.json`. |
| `ux/` | JTBD research, IA & URL state, onboarding/empty/destructive flows, 9-state matrix, cognitive load, ethical UX, enterprise RBAC. | Feeds `patterns/` and `humanizer/`. |
| `frontend/` | Brownfield repo inspection, semantic HTML, `320px–2560px` responsive layout, CWV performance, async resilience, security, testing, risk-scaled production readiness. | Specialized per stack in `frameworks/`. |
| `frameworks/` | Idiomatic React 19/Next.js, Vue 3.5/Nuxt, Svelte 5/SvelteKit, Tailwind v3/v4 + Modern CSS, React Native/Expo, Vanilla Web Components. | Instantiated in `templates/components/`. |
| `patterns/` | Data tables/grids, forms/wizards, `Cmd+K` search, workspace shells, editors/undo, auth/billing, AI-native streaming/diff UIs. | Instantiated in `templates/starters/`. |
| `data-viz/` | Perceptual chart selection, CVD-safe Okabe-Ito palettes, distortion-free SVG/Canvas, real-time LTTB telemetry. | Verified against `DV-01` & `DV-02` gates. |
| `motion/` | Frequency × Surface motion gate, easing/spring math, micro-interactions, View Transitions & scroll choreography. | Audited by `MF-02..MF-07` rules. |
| `mobile/` | Adaptive thumb-zone layouts, native Android (Material 3 Compose), native iOS (SwiftUI HIG), mobile web `100dvh`/PWA. | Paired with `frameworks/react-native-and-expo.md`. |
| `accessibility/` | WCAG 2.2 AA/AAA checklist, W3C ARIA APG widget contracts, roving `tabindex`, `aria-live`, `forced-colors`. | Backed by `aria-widget-contracts.json` & `html-aria-conformance-matrix.json`. |
| `visual-qa/` | Screenshot decomposition, headless Chromium multi-viewport rendering, SHA-256 receipts, masked pixel diffing. | Executed via `scripts/visual_qa.py` & `scripts/pixel_diff.py`. |
| `troubleshooting/` | Rapid root-cause diagnosis for CSS overflow/sticky, SSR hydration/FOUC, focus traps, animation jank, iOS/Android quirks. | Backed by `css-diagnostic-rules.json`. |
| `templates/` | Copy-ready CSS/Tailwind/DTCG tokens, MIT SVG sprite, React/Vue/Svelte/WC components, 6 full interactive HTML starters, spec templates. | Verified `100/100` on `quality_gate.py`. |
| `knowledge-base/` | Deterministic JSON lookup databases + `learned-patterns/validated-lessons.json` continuous learning store. | Queried by `scripts/` and agents on demand. |
| `benchmarks/` | 12-task comparative benchmark suite (`BM-01..BM-12`), 12 regression suites (`REG-01..REG-12`), JSON results, rendered baseline plates. | Executed via `scripts/run_benchmarks.py` & `self_optimize.py`. |
| `examples/` | Annotated Good vs Bad code, redesign walkthroughs, bilingual humanizer studies, and rendered visual specimen atlas. | Links directly to `benchmarks/reference-renders/`. |
| `adapters/` | Portable manifests & guides for Claude Code, OpenAI Codex, Cursor, Hermes Agent, and `agentskills.io`. | Installed via `scripts/install_skill.py`. |
| `research/` | Source-verified audit of 34 ecosystem repositories, conflict-resolution matrix, and perceptual/HCI math foundations. | Architectural provenance. |
| `scripts/` | 12 executable Python CLI tools for routing, auditing, contrast/CVD math, humanizer linting, browser QA, learning, and installation. | Invoked from `SKILL.md` & CI. |

---

## 3. Rule Selection Protocol (Avoiding Blind Over-Application)

1. **Always Enforce `[MUST]` Rules:** Safety, WCAG `4.5:1`/`3.0:1` contrast, `320px` reflow, semantic controls, zero fake buttons, reduced-motion, and preserving user intent.
2. **Apply `[SHOULD]` Rules Contextually:** Default to PRISTINE token/component patterns in greenfield (`Bootstrap`/`Redesign`), while deferring to established project conventions in brownfield (`Extend`/`Refine`).
3. **Gate `[OPTIONAL]` Techniques by Threshold:** Load virtualization (`>250` rows), LTTB/Canvas (`>1,500` chart points), View Transitions, or enterprise RBAC flows **only** when the user's task crosses those complexity thresholds.
