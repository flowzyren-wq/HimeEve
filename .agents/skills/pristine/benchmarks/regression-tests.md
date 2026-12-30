# PRISTINE Regression Test Specification

Run `python3 scripts/self_optimize.py regression` after any edit to `SKILL.md`, reference modules, adapters, or scripts. All 8 regression suites below must return `PASS`.

---

## Suite `REG-01` — Strict `agentskills.io` Format & `strictyaml` Compliance
- **Checks:**
  - `SKILL.md` starts and closes with `---` YAML frontmatter.
  - Frontmatter contains **only** keys from `{name, description, license, compatibility, metadata, allowed-tools}`.
  - `name` is lowercase alphanumeric + single hyphens (`1–64` chars), matching normalized skill identifier `pristine`.
  - Frontmatter contains zero YAML flow sequences (`[...]`) or flow mappings (`{...}`) so `strictyaml` and `skills-ref` parse cleanly.
  - `description` is non-empty and `<= 1024` characters; `compatibility` is `<= 500` characters; `metadata` values are strings.

## Suite `REG-02` — Progressive Disclosure & Token Budget
- **Checks:**
  - Central `SKILL.md` is strictly `< 500` lines and `< 5,000` estimated tokens (`chars / 4`).
  - Every individual supporting markdown module is non-empty (`>= 20` lines of actionable rules, zero `TODO`/`TBD` stubs) and `< 400` lines so single-module loads remain compact.

## Suite `REG-03` — Referential Integrity & Hermes Bundle Completeness
- **Checks:**
  - Every relative path linked in `SKILL.md` (`\[...\]\(path\)`) exists on disk inside `PRISTINE/` with zero path traversal (`..`).
  - Every core module across `config/`, `core/`, `anti-slop/`, `design/`, `ux/`, `frontend/`, `motion/`, `mobile/`, `visual-qa/`, `accessibility/`, `benchmarks/`, `examples/`, `research/`, `adapters/`, and `scripts/` is reachable from `SKILL.md` so progressive-disclosure loaders and Hermes URL installers discover the complete tree.

## Suite `REG-04` — Contrast Engine Mathematical Accuracy
- **Checks:**
  - `scripts/contrast_checker.py --selftest` verifies exact WCAG 2.x relative luminance ratios (`#000000` on `#FFFFFF` = `21.00:1`, `#767676` on `#FFFFFF` = `4.54:1` PASS AA, `#777777` on `#FFFFFF` = `4.48:1` FAIL AA, `#9CA3AF` on `#F9FAFB` = `2.43:1` FAIL, alpha-blended scrims resolved accurately).

## Suite `REG-05` — Slop Detector True-Positive Sensitivity
- **Checks:**
  - Synthetic slop fixture containing gradient text (`background-clip: text`), indigo-purple-pink wash, `transition: all`, emoji nav icons (`🚀`), `Lorem ipsum`, `"Trusted by 10,000+ teams at AcmeCorp"`, `hover:scale-105`, and missing `prefers-reduced-motion` is flagged with `ASCI <= 45` and `P0 >= 3`.

## Suite `REG-06` — Craft False-Positive Immunity
- **Checks:**
  - Legitimate dark cinema interface (`#090A0F` canvas, contrast-verified scrim, SVG chart `<linearGradient>`, `OVERRIDE:` brand annotation, semantic status pills, `tabular-nums`, GPU transitions + `prefers-reduced-motion`) achieves `ASCI >= 90` and `0` false-positive `P0`/`HIGH` flags.

## Suite `REG-07` — Headless Visual QA & SHA-256 Receipt Verification
- **Checks:**
  - `scripts/visual_qa.py` renders multi-viewport HTML (`320px`, `390px`, `1440px`), accurately flags horizontal overflow (`width: 1200px` on `390px`) on a broken fixture while passing a responsive fixture, and produces valid PNG files whose on-disk SHA-256 hashes match `visual-qa-receipt.json`.

## Suite `REG-08` — Cross-Agent Installer Portability
- **Checks:**
  - `scripts/install_skill.py --dry-run` (and isolated `/tmp` staging test) installs cleanly into `.claude/skills/pristine`, `.agents/skills/pristine`, `.cursor/skills/pristine`, and `.hermes/skills/ui-ux/pristine` where target directory name `pristine` matches `name: pristine` with `0` `skills-ref` validation errors.

## Suite `REG-09` — Bilingual (`EN` + `ID`) Humanizer Linter & Anti-AI-Prose Verification
- **Checks:**
  - `scripts/humanize_audit.py --selftest` accurately flags robotic AI openers (`Certainly! Let's delve...`, `Tentu saja! Mari kita selami...`), buzzword soup, vague `"Click here"`/`"Klik di sini"` links, and confirmshaming (`HNI <= 75`, `FAIL`), while scoring crisp natural English & Bahasa Indonesia engineering/UX prose `HNI >= 95` (`PASS`).

## Suite `REG-10` — Progressive-Disclosure Context Router Accuracy
- **Checks:**
  - `scripts/skill_router.py --selftest` classifies English and Bahasa Indonesia user tasks into accurate Operating Mode, Surface Mode, Complexity Tier (`S/M/L/XL`), and minimal `< 6` primary module load sets.

## Suite `REG-11` — 8-Dimension Self-Evaluation Quality Gate
- **Checks:**
  - `scripts/quality_gate.py` evaluates all 8 Quality Control dimensions (*Accuracy, Completeness, Relevance, Consistency, Implementation Quality, Efficiency, Naturalness, Instruction Alignment*), passing verified production starters (`100.0/100`) and rejecting slop fixtures.

## Suite `REG-12` — Safe Feedback & Validated Knowledge Ratchet
- **Checks:**
  - `scripts/knowledge_learner.py selftest` blocks unsafe candidate lessons that violate WCAG contrast, `:focus-visible`, or `prefers-reduced-motion`, blocks duplicates (`>0.72` Jaccard), and accepts verified empirical lessons.

