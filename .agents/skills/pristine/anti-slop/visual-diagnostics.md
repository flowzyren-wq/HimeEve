# Measurable Visual Diagnostics

Subjective "this looks AI-generated" critiques fail because they are unrepeatable. PRISTINE pairs design critique with **six deterministic visual & DOM measurements** implemented in `scripts/pristine_audit.py` and `scripts/visual_qa.py`.

---

## 1. Structural & Geometric Diagnostics

### D-1: Sibling Card Homogeneity Ratio (`LS-01`, `LS-03`)
- **Measurement:** Inspect grid/flex containers with `>= 3` child cards. Compare each child's tag sequence (e.g., `div.icon > svg + h3 + p`), bounding-box aspect ratio, border-radius, and character count.
- **Slop Signal:** `>= 3` consecutive sibling containers with identical `[icon-box + heading + 2-line paragraph]` structure repeated in `>= 2` page sections.
- **Intentional Craft Signal:** Asymmetric emphasis (primary workflow showcase + compact specification rows, or real heterogeneous data cards with varied controls/metrics).

### D-2: Concentric Radius & Shape Consistency (`LS-04`)
- **Measurement:** Compare parent container `border-radius` (`R_outer`) and `padding` (`P`) against nested child `border-radius` (`R_inner`).
- **Optical Law:** `R_inner ≈ max(4px, R_outer - P)`.
- **Slop Signal:** Outer card `border-radius: 16px`, padding `16px`, inner button/badge `border-radius: 9999px` or `16px` everywhere without semantic distinction.

### D-3: Container Nesting Depth & Padding Tax (`LS-03`)
- **Measurement:** Count ancestor elements with visible borders or distinct background fills around leaf text nodes (`bordered_ancestors`). Compute horizontal padding consumed relative to viewport width on `375px` mobile.
- **Slop Signal:** `bordered_ancestors >= 3` (card inside card inside panel) OR horizontal padding consumes `> 28%` of `375px` mobile width (`< 270px` remaining for content).

---

## 2. Color & Contrast Diagnostics

### D-4: Accent Over-Allocation & Default Hue Fingerprint (`VS-01`, `VS-06`)
- **Measurement:**
  1. Scan stylesheets/classes for canonical LLM gradient pairs (`indigo-500`/`purple-500`/`pink-500`/`cyan-400`, `#6366f1`, `#8b5cf6`, `#a855f7`, `#ec4899` without brand token provenance).
  2. Measure viewport pixel distribution (`scripts/pixel_diff.py --analyze`): Neutral surfaces (`S < 12%`) should typically occupy `75–92%` of UI area in `Operate`/`Read` modes, primary brand/accent `3–12%`, and semantic status hues `< 5%`.
- **Slop Signal:** High-chroma accent covers `> 25%` of an `Operate` dashboard, OR `background-clip: text` gradient appears on headings.

### D-5: Computed Foreground/Background Contrast (`config/quality-thresholds.md`)
- **Measurement:** Resolve actual rendered `color` against effective ancestor `backgroundColor` (alpha-compositing translucent layers up to `<body>` canvas in `scripts/visual_qa.py`).
- **Slop Signal:** Muted gray text (`#9CA3AF` on `#F9FAFB` = `2.43:1`, or `#64748B` on `#0F172A` = `3.75:1`) failing `4.5:1` AA normal text threshold.

---

## 3. Typography, Rhythm & Density Diagnostics

### D-6: Scale Progression & Measure Discipline (`TC-06`)
- **Measurement:**
  - Extract computed `fontSize`, `fontWeight`, `lineHeight`, and `letterSpacing` for `h1`, `h2`, `h3`, `body`, and `caption`.
  - Compute paragraph width in `ch` / pixels (`width / (fontSize * 0.5)`).
- **Slop Signal:**
  - `h1 / body` ratio `< 1.35` on `Persuade` pages (flat hierarchy) OR `> 4.5` inside compact `Operate` panels (oversized hero inside tool).
  - Prose paragraphs wider than `80ch` (`> ~720px` at `16px` font) without column constraint.
  - Numeric `<td>` or KPI elements missing `font-variant-numeric: tabular-nums`.

---

## 4. Distinguishing Intentional Design from Slop (Decision Matrix)

Before flagging any visual trait, apply this **3-Question Intent Test**:

1. **Does it carry semantic or spatial meaning?**
   - *Gradient encoding temperature on a weather heatmap* -> **Intentional (Keep)**.
   - *Purple-pink gradient behind "Welcome to Dashboard"* -> **Slop (Remove)**.
2. **Does it match the Surface Mode and Domain?**
   - *Dark `#090A0F` canvas with subtle atmospheric spotlight on a cinema streaming platform (`Experience`)* -> **Intentional (Keep)**.
   - *Dark neon glass cards on an B2B payroll tax form (`Operate`)* -> **Slop (Replace with crisp high-contrast neutral surface)**.
3. **Is it governed by systematic tokens?**
   - *3 elevation steps (`--shadow-xs`, `--shadow-sm`, `--shadow-lg`) used consistently by z-layer* -> **Intentional (Keep)**.
   - *Arbitrary `shadow-xl`, `shadow-2xl`, `drop-shadow-[0_0_25px_...]` scattered across sibling elements* -> **Slop (Normalize to tokens)**.
