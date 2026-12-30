# PRISTINE (`v2.1.0` — Lightweight High-Density Edition)

**Autonomous Anti-AI-Slop UI/UX, Design Systems, Multi-Framework Frontend, Accessible Data-Viz, Bilingual (`EN`/`ID`) Humanizer & Headless Visual QA Skill**

PRISTINE (`name: pristine`) is an open, `agentskills.io`-compliant AI Agent skill (`Apache-2.0`) portable across **Claude Code**, **OpenAI Codex**, **Cursor**, and **Hermes Agent**. It combines **3-tier progressive disclosure** (`SKILL.md` at `104` lines / `~2,680` tokens) with **`~1.16 MB` (`~335 KB` `.zip`)** of pure high-density engineering manuals (`Fundamental -> Expert`), algorithmic OKLCH/APCA/CVD engines, multi-framework templates, 6 interactive HTML starter apps, and 12 Python CLI verification tools—zero binary bloat.

---

## 1. Core Capabilities

1. **Anti-AI-Slop Detection & Remediation (`anti-slop/`, `scripts/pristine_audit.py`):** Eliminates both 1st-gen clichés (gradient-clipped headlines, purple/neon glow cards, emoji UI icons, cloned 3-card grids, `transition: all`, fake social proof) and 2nd-gen reactionary clichés (ungrounded warm-cream/terracotta swaps, nested box-in-box borders).
2. **Bilingual (`EN` + `ID`) Humanizer (`humanizer/`, `scripts/humanize_audit.py`):** Strips robotic AI preambles (`"Certainly! Let's delve..."`, `"Tentu saja! Mari kita selami..."`), marketing buzzword soup, vague `"Click here"`/`"Klik di sini"` anchors, and dead-end `"Invalid input"`/`"Input tidak valid"` errors while preserving exact user intent and epistemic honesty (*Fact vs Assumption vs Recommendation vs Illustration*).
3. **Colorimetric & Token Engineering (`design/`, `knowledge-base/`, `scripts/contrast_checker.py`):** Ships a `720`-token gamut-clamped OKLCH atlas across `40` hue families with Machado (`Protanopia`, `Deuteranopia`, `Tritanopia`) simulations, WCAG 2.2 relative luminance, and APCA `Lc` perceptual contrast verification.
4. **Multi-Framework, Data-Viz & Enterprise UX (`frameworks/`, `data-viz/`, `patterns/`, `mobile/`, `accessibility/`):** Production blueprints for React 19 / Next.js, Vue 3.5 / Nuxt, Svelte 5, Tailwind v4, Web Components, Android Material 3, iOS 18 HIG, CVD-safe zero-baseline SVG charts, enterprise RBAC consoles, and AI-native diff/streaming workspaces.
5. **Closed-Loop Quality Control & Safe Self-Learning (`core/`, `scripts/quality_gate.py`, `scripts/knowledge_learner.py`):** Evaluates deliverables across 8 dimensions (*Accuracy, Completeness, Relevance, Consistency, Implementation Quality, Efficiency, Naturalness, Instruction Alignment*) and records validated empirical lessons without weakening hard accessibility/security gates.

---

## 2. Repository Structure & Progressive Disclosure

AI Agents **never** load the entire repository at once:
1. **Tier 1 (`SKILL.md` — `~2,680` tokens):** Enforces `[MUST]`/`[SHOULD]`/`[OPTIONAL]` modality, the 8-stage execution workflow, and routes the task to the relevant hub.
2. **Tier 2 (`21` `INDEX.md` Hubs):** Maps problem symptoms and difficulty tiers (`Fundamental -> Expert`) to exact specialist manuals.
3. **Tier 3 (`Specialist Manuals`, `JSON Databases`, `Templates`, `Scripts`):** Loaded selectively (`2–6` modules per task; optionally planned via `python3 scripts/skill_router.py "<prompt>"`).

Full directory map and cross-module contracts: [ARCHITECTURE.md](ARCHITECTURE.md).

---

## 3. Quick Installation Across Coding Agents

```bash
# Install and validate across Claude Code (.claude/skills/pristine),
# Codex/Universal (.agents/skills/pristine + agents/openai.yaml),
# and Cursor (.cursor/skills/pristine)
python3 scripts/install_skill.py --target all --scope project --project-dir /path/to/your/repo

# Install into personal home directories (including ~/.hermes/skills/ui-ux/pristine)
python3 scripts/install_skill.py --target all --scope personal
```

---

## 4. Executable Verification CLI Suite (`scripts/`)

```bash
# 1. Classify a user prompt (EN or ID) and get the minimal progressive-disclosure load plan
python3 scripts/skill_router.py "Buat halaman checkout transfer BI-FAST yang responsif di mobile"

# 2. Run the unified 8-Dimension Quality Control Gate (ASCI + HNI + WCAG/APCA Contrast)
python3 scripts/quality_gate.py templates/starters/saas-analytics-workspace.html

# 3. Audit CSS/HTML token pairs & OKLCH/APCA contrast
python3 scripts/contrast_checker.py --audit-css templates/tokens/pristine-tokens.css

# 4. Audit prose, docs, or UI microcopy for naturalness (EN + ID)
python3 scripts/humanize_audit.py SKILL.md

# 5. Render multi-viewport Playwright Chromium screenshots + DOM overflow/target audit
python3 scripts/visual_qa.py templates/starters/ai-diff-review-studio.html --out-dir /tmp/qa

# 6. Validate strict agentskills.io format, 100% link reachability & prose uniqueness
python3 scripts/validate_skill.py . --repo-root

# 7. Run all 12 regression suites (REG-01..REG-12) and 12 comparative benchmarks (BM-01..BM-12)
python3 scripts/self_optimize.py regression
python3 scripts/run_benchmarks.py --out benchmarks/results/v2.0.0.json
```

---

## 5. Verified Empirical Results (`v2.1.0`)

| Metric | Unassisted Baseline | PRISTINE `v2.1.0` | Evidence Artifact |
|---|---|---|---|
| **12-Task Benchmark Mean (`BM-01..BM-12`)** | `38.8 / 100` | **`100.0 / 100`** (`+61.2`) | `benchmarks/results/v2.1.0.json` |
| **Automated Slop/Defect Recall** | — | **`100.0%`** (`44 / 44` defects caught) | `benchmarks/results/v2.1.0.json` |
| **False-Positive Rate on Craft UIs** | — | **`0.0%`** (`0` false positives) | `benchmarks/results/v2.1.0.json` |
| **Automated Regression Suites** | — | **`12 / 12 PASS`** (`REG-01..REG-12`) | `benchmarks/results/v2.1.0-regression.json` |
| **Active Footprint / Distributable ZIP** | — | **`1.16 MB` / `~335 KB` `.zip`** (`100%` unique prose) | `scripts/validate_skill.py` |
| **Version History & Snapshots** | — | `v1.0.0`, `v1.1.0`, `v2.0.0`, `v2.1.0` preserved | `versions/` & `CHANGELOG.md` |
