# PRISTINE Ecosystem Research Report

**Inspection Date:** 2026-12-11  
**Methodology:** Direct shallow-clone source inspection (`--depth 1`, git hooks disabled, read-only static inspection) of all 31 specified repositories plus 3 discovered ecosystem references (`ibelick/skills`, `agentskills/agentskills`, `NousResearch/hermes-agent`). No README claims were accepted without verifying actual `SKILL.md` files, reference docs, licenses, and scripts. Zero copyrighted prose or code was copied wholesale; PRISTINE is an original MIT-licensed clean-room synthesis.

---

## 1. Complete Verification & Inventory Matrix (31 Specified + 3 Discovered)

All 31 specified GitHub repositories returned HTTP `200` and were inspected at HEAD.

| # | Category | Repository | Verified HEAD | License | Files | `SKILL.md` Count | Scripts | Spec Frontmatter Valid? | Disposition |
|---|---|---|---|---|---:|---:|---:|---|---|
| 1 | Anti-AI-Slop | `miqdadbadjuber/anti-slop` | `823aa67` | MIT | 87 | 7 | 24 | Partial (`allowed-tools` comma list) | **Adopt concepts & improve** (Craftsmanship Standard + pixel diff concept) |
| 2 | Anti-AI-Slop | `muris11/anti-ai-slop` | `5768372` | MIT | 54 | 17 | 8 | Yes | **Selective conceptual adopt; reject blanket bans & 17-skill eager loader** |
| 3 | Anti-AI-Slop | `Vanszs/AntiSlopUI` | `3972e17` | MIT | 56 | 1 | 9 | Yes | **Adopt & improve** (`PASS`/`FAIL`/`N-A`/`UNVERIFIED` gate + anti-fabrication rules; reject blanket purple P0 ban) |
| 4 | Anti-AI-Slop | `ALVZ93/anti-slop` | `958c457` | MIT | 20 | 2 | 4 | Yes | **Improve** (`MUST`/`SHOULD`/`AVOID` RFC severity; eliminate v1.2.1 duplicate subfolder) |
| 5 | Anti-AI-Slop | `wwewtech/anti-slop-design` | `071fd3c` | MIT | 25 | 3 | 0 | No (`zzprobe` has invalid keys `category`, `risk`, `source`) | **Selective UX axiom synthesis; reject probe artifacts & rigid bans** |
| 6 | Anti-AI-Slop | `taylorwinfield/ux-ui-skills` | `cac4dff` | MIT | 38 | 11 | 2 | Yes | **Strongly adopt methodology** (anti-fiction grounding, state-first design, heuristic-anchored zero-false-positive audit) |
| 7 | Anti-AI-Slop | `voyager67/Pixelcraft` | `4ce391a` | **CC-BY-NC-4.0** | 136 | 51 | 5 | Yes | **Reject code/text reuse (Non-Commercial license); independently redesign density & regression workflows** |
| 8 | Anti-AI-Slop | `erkamyaman/unslop-anything` | `e56ffb1` | MIT | 195 | 1 | 38 | No (`argument-hint` key) | **Improve** (task-friction focus + static AST/lexer scanning; reject roleplay persona) |
| 9 | Anti-AI-Slop | `nattergabriel/unslop` | `d3af981` | MIT | 19 | 1 | 0 | Yes | **Adopt pattern** (lean progressive router + Prevent vs De-slop dual mode) |
| 10 | Anti-AI-Slop | `uizze/uizze` | `63e3b09` | MIT / Apache-2.0 | 467 | 12 | 62 | Yes | **Adopt SHA-256 visual evidence receipt concept; reject commercial SaaS upsell & 6x duplicated plugin trees** |
| 11 | UI/UX & Design | `pbakaus/impeccable` | `e6b98ea` | Apache-2.0 | 5,272 | 27 | 501 | Partial (`metadata.version` float in YAML) | **Strongly adopt concepts & redesign leanly** (Surface Modes: Persuade/Operate/Read/Experience; Refinement vs Redesign; 5-axis technical audit) |
| 12 | UI/UX & Design | `nextlevelbuilder/ui-ux-pro-max-skill` | `dc79809` | MIT | 794 | 13 | 218 | No (`argument-hint` key) | **Improve** (Master + Page Overrides token persistence; reject canned CSV style-picker templates) |
| 13 | UI/UX & Design | `leonxlnx/taste-skill` | `952435f` | MIT | 1,665 | 1 | 157 | No (`hooks:` key) | **Selective adopt; reject rigid House Rules** (adopt business-kind grounding so cafes don't get WebGL shaders; reject "no image captions" and "1 section per screen" rules) |
| 14 | UI/UX & Design | `Nutlope/hallmark` | `04977e1` | MIT | 860 | 1 | 50 | No (`version`, `argument-hint` top-level) | **Adopt & improve** (CSS Floor hygiene `overflow-x: clip`, token-only colors, before/after state preservation; remove greenfield-only restriction) |
| 15 | UI/UX & Design | `Owl-Listener/designer-skills` | `42241ae` | MIT | 208 | 111 | 8 | Yes | **Consolidate concepts** (entry point, eye flow, affordance, density critique; reject 111-skill fragmentation) |
| 16 | UI/UX & Design | `plugin87/ux-ui-agent-skills` | `d0ee2fa` | MIT | 2,721 | 27 | 125 | Yes | **Adopt UX writing & token unit-testing discipline** (`What -> Why -> How` error copy; consolidate sprawling 2,275 docs) |
| 17 | UI/UX & Design | `T-Milind/design-skills` | `9ecffb8` | **None (ARR)** | 174 | 7 | 91 | Mixed | **Reject completely** (unlicensed third-party aggregator bundling copies of `impeccable`, `taste-skill`, `ui-ux-pro-max`, `frontend-design`) |
| 18 | Frontend Eng | `anthropics/skills` | `c82f95b` | Per-skill / Spec | 469 | 20 | 80 | Yes (defines spec) | **Adopt standard & concepts** (2nd-gen slop awareness in `frontend-design`, Playwright verification in `webapp-testing`, `<500` line `SKILL.md`) |
| 19 | Frontend Eng | `vercel-labs/agent-skills` | `18e8440` | None at root | 445 | 9 | 164 | Yes | **Independently synthesize engineering checks** (no async waterfalls, no redundant `useEffect`, URL state, `tabular-nums`, offline deterministic rules instead of remote URL fetch) |
| 20 | Frontend Eng | `tech-leads-club/agent-skills` | `790fa0e` | MIT | 1,227 | 97 | 273 | Yes | **Adopt skill validation & security hygiene** (`validate-skills` checks, clean `/tmp` Playwright scripts) |
| 21 | Frontend Eng | `sukirman1901/frontend-expert` | `c662818` | MIT | 174 | 34 | 7 | Yes | **Adopt & improve** (Token Decision Tree: project tokens -> explicit brief -> domain synthesis; reject coupling to external `Plasma Studio`) |
| 22 | Frontend Eng | `ibelick/ui-skills` | `bbe29a2` | MIT | 318 | **0** | 116 | N/A (Web registry app) | **Important verification finding:** Repo is an Astro website/CLI (`ui-skills.com`), not a skill folder; its README points to `ibelick/skills` (inspected below) |
| 23 | Mobile & Android | `charliesbot/android-design` | `b58e682` | **None (ARR)** | 1,371 | 2 | 33 | Yes | **Reject code reuse (no license); independently design M3 adaptive phone/foldable/tablet guidelines** |
| 24 | Mobile & Android | `rshzrh/ui-design-skills` | `370e440` | MIT | 43 | 3 | 1 | Yes | **Adopt workflow** (Step 0 Bootstrap vs Extend project scan + Token Gate before UI across Web, iOS SwiftUI, Android Compose) |
| 25 | Mobile & Android | `ivan-magda/mobile-design-skills` | `dfd45bf` | MIT | 9 | 2 | 0 | Yes | **Adopt & resolve conflict** (native mobile slop markers; partition iOS system materials from web decorative glassmorphism) |
| 26 | Mobile & Android | `gdlbo/material-skill` | `2e5acea` | **None (ARR)** | 16 | 1 | 0 | Yes | **Reject text reuse (no license); reference official Google Material 3 public token architecture directly** |
| 27 | Mobile & Android | `zhanziyang/react-native-design-skills` | `98c1766` | MIT | 21 | 7 | 0 | Yes | **Adopt principles** (Reanimated UI-thread 60/120fps verification vs JS-thread assumptions, native gesture/haptic fidelity) |
| 28 | Motion | `emilkowalski/skills` | `8660ace` | MIT | 41 | 22 | 0 | No (`disable-model-invocation`) | **Strongly adopt motion craft principles** (10 Standards + 9-step Remedial Hierarchy: Delete -> Reduce -> Fix easing -> Fix origin -> Interruptible -> GPU -> Asymmetric -> Polish -> Reduced motion) |
| 29 | Motion | `greensock/gsap-skills` | `aed9cfd` | MIT | 44 | 8 | 6 | Yes | **Adopt scoped integration** (`useGSAP` cleanup, `gsap.matchMedia()` reduced-motion/viewport scoping, timeline choreography ONLY when warranted) |
| 30 | Motion | `kylezantos/design-motion-principles` | `4a9ca87` | MIT | 18 | 1 | 0 | Yes | **Strongly adopt context matrix** (Frequency Gate + Productivity vs Consumer vs Editorial motion calibration) |
| 31 | Motion | `romanticamaj/awesome-ui-motion-skills` | `434eb2c` | CC0-1.0 | 9 | 1 | 0 | Yes | **Verified as curated catalog** (`data/tools.json` + `skill-scout` curator skill, not an implementation skill) |
| D1 | *Discovered* | `ibelick/skills` | `9cbc21e` | MIT | 45 | 15 | 21 | Yes | **Adopt & refine** (`baseline-ui`, `fixing-accessibility`, `fixing-motion-performance`; soften overly absolute gradient ban) |
| D2 | *Discovered* | `agentskills/agentskills` | `83021e2` | Apache-2.0 | 146 | 0 | 7 | Canonical Spec | **Adopt strict `skills-ref` validator rules** (6 allowed frontmatter fields, lowercase `name` matching directory, block YAML without flow sequences, `<500` line `SKILL.md`) |
| D3 | *Discovered* | `NousResearch/hermes-agent` (docs) | `2026-11` | MIT | Docs | N/A | N/A | Compatible | **Adopt 3-level progressive disclosure** (metadata under `metadata:`, explicit relative Markdown links so URL installers bundle all referenced files) |

---

## 2. Critical Ecosystem Weaknesses Identified

1. **First-Gen Ban-List Overcorrection (The "Beige/Flat Slop" Trap):**
   Early anti-slop skills ban *every* gradient, card, rounded corner, pill badge, or backdrop blur. As `anthropics/skills/skills/frontend-design` notes, unguided reactions against purple SaaS gradients created **Second-Generation AI Slop**: interchangeable `#F4F1EA` warm-cream backgrounds with terracotta serifs, acid-green-on-black brutalist clones, or sterile hairline grids applied blindly to every product.
2. **Severe Cross-Domain Rule Collisions:**
   - `leonxlnx/taste-skill` mandates *"No caption under any image"* and *"Every section 1–2 screens tall at 1440x900"*, which breaks semantic `<figure>/<figcaption>` accessibility, editorial journalism, documentation, and high-density operational SaaS dashboards.
   - `muris11/anti-ai-slop` (`slop/SKILL.md`) bans *all* capsule badges and status dots, breaking real DevOps/fintech status tables.
   - `ivan-magda/mobile-design-skills` promotes iOS 26 Liquid Glass translucency while web anti-slop skills ban `backdrop-filter` globally.
3. **Context Window Bloat vs Extreme Fragmentation:**
   - Monolithic skills (`miqdadbadjuber/anti-slop` at 711 lines / 56 KB, `muris11/slop` loading 17 skills simultaneously) burn tens of thousands of tokens on irrelevant rules.
   - Hyper-fragmented catalogs (`Owl-Listener/designer-skills` with 111 skills, `voyager67/Pixelcraft` with 51 micro-skills) overwhelm agent Level-0 skill-list budgets (`~1–2%` of context in Claude Code and Codex).
4. **Frontmatter Incompatibility Across Agents:**
   Many skills (`erkamyaman/unslop-anything`, `Nutlope/hallmark`, `leonxlnx/taste-skill`, `emilkowalski/skills`, `wwewtech/anti-slop-design`) put agent-specific fields (`argument-hint`, `hooks`, `disable-model-invocation`, `version`, `category`) at top-level YAML frontmatter or use YAML flow arrays `[a, b]`. The official `agentskills.io` `skills-ref` parser (`strictyaml`) and Claude API `/v1/skills` hard-reject non-standard top-level fields and flow sequences.
5. **Subjective "Vibe Checks" Without Rendered Verification:**
   Most skills rely purely on prompt exhortations ("make it award-winning") without inspecting rendered DOM boxes, actual computed contrast ratios, responsive horizontal overflow at `320px`/`375px`, console errors, or dead interactive elements.
6. **License & Provenance Hazards:**
   `voyager67/Pixelcraft` uses `CC-BY-NC-4.0` (Non-Commercial), and `T-Milind/design-skills`, `charliesbot/android-design`, `gdlbo/material-skill`, and `vercel-labs/agent-skills` lack root `LICENSE` files. `T-Milind/design-skills` redistributes copies of multiple third-party skills without a root license.

---

## 3. Summary of What PRISTINE Adopts, Improves, Rejects, and Redesigns

### Adopted & Synthesized Principles (Clean-Room)
- **Surface-Mode Calibration** (inspired by `impeccable`): Classify every screen into **Persuade**, **Operate**, **Read**, or **Experience** before choosing density, typography, and motion budgets.
- **Anti-Fiction Grounding** (inspired by `taylorwinfield/ux-ui-skills` & `rshzrh/ui-design-skills`): Always scan existing project tokens, components, routing, and framework conventions first (**Extend/Refine Mode**) vs establishing a fresh 3-tier token architecture (**Bootstrap Mode**).
- **Evidence-Anchored Gates & Anti-Fabrication** (inspired by `AntiSlopUI` & `uizze`): Closed verdict vocabulary (`PASS`, `FAIL`, `N-A`, `UNVERIFIED`), strict ban on invented metrics/logos/testimonials, and SHA-256 visual evidence receipts for rendered screenshots.
- **Frequency-Gated & Physically Grounded Motion** (inspired by `emilkowalski/skills` & `kylezantos/design-motion-principles`): Zero animation on keyboard/100+-per-day actions; `ease-out` entrances from trigger `transform-origin`; `scale(0.96)` instead of `scale(0)`; GPU-only `transform`/`opacity`; mandatory `prefers-reduced-motion` preservation.

### Improved & Independently Redesigned in PRISTINE
- **Dual-Generation Anti-Slop Engine (`anti-slop/` + `scripts/pristine_audit.py`):** Detects both 1st-gen AI tells (purple-cyan glow soup, 3-equal-card icon boxes, emoji UI icons, `transition: all`, fake buttons) AND 2nd-gen AI clichés (unjustified `#F4F1EA` cream+terracotta clones, gratuitous tracked-out eyebrow labels above every heading, decorative pseudo-terminal chrome), while explicitly permitting **documented contextual intent** via `OVERRIDE` annotations.
- **Deterministic Visual & Accessibility Tooling (`scripts/`):** Clean-room Python suite (`pristine_audit.py`, `contrast_checker.py`, `visual_qa.py`, `pixel_diff.py`, `validate_skill.py`, `self_optimize.py`) that executes real headless Chromium multi-viewport rendering, overflow/touch-target/landmark/dead-button inspection, WCAG + perceptual contrast checks, and masked pixel diffing.
- **Strict Universal Portability (`SKILL.md` + `adapters/`):** 100% compliant with `agentskills.io` `skills-ref` (`strictyaml`-clean frontmatter, `<500` lines orchestrator, explicit relative Markdown links for Hermes Agent, optional thin adapters for Codex, Claude Code, and Cursor).
- **Controlled Self-Optimization Engine (`core/self-optimization.md` + `scripts/self_optimize.py`):** Versioned snapshot backups, 9-task benchmark suite, regression testing, and quantitative comparison gates before promoting any skill revision.
