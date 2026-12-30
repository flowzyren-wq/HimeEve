# Accessible Data-Viz Palettes, CVD Safety & Direct Labeling

**Difficulty:** Intermediate -> Advanced  
**Default Modality:** `[MUST]`  
**Related:** [chart-selection-and-perception.md](chart-selection-and-perception.md), [../design/color-systems.md](../design/color-systems.md)

---

## 1. Color-Vision Deficiency (CVD) Safe Categorical Scales (`DV-02`)

Roughly 8% of men and 0.5% of women experience red-green color blindness (Deuteranopia/Protanopia). Standard traffic-light charts (`#EF4444` Red vs `#22C55E` Green at equal lightness `L ≈ 0.62`) collapse into indistinguishable muddy olive!

### `[MUST]` Dual-Channel Redundancy & Verified Categorical Palette
1. **Separate Series by Lightness (`OKLCH L`) AND Hue:** Even in grayscale print, two series (`L=0.45` Cobalt `#1D4ED8` vs `L=0.72` Amber `#D97706`) remain distinct.
2. **Add Non-Color Encodings:**
   - Line charts (`>= 2` series): Pair color with **stroke pattern** (`solid` vs `stroke-dasharray="6 4"` vs `2 3`) and distinct point markers (`circle` vs `square` vs `diamond`).
   - Delta badges: Always include `+` / `-` or `↑` / `↓` glyphs plus explicit text (`+4.2%`, `Overdue`).
3. **Curated 5-Series CVD-Safe Categorical Set (Light & Dark Tested):**
   - Series 1 (Primary): `#2563EB` (Cobalt Blue) / Dark `#60A5FA`
   - Series 2 (Contrast): `#D97706` (Warm Amber) / Dark `#FBBF24`
   - Series 3 (Teal): `#0D9488` (Blue-Green) / Dark `#2DD4BF`
   - Series 4 (Plum): `#9333EA` (Violet-Magenta) / Dark `#C084FC`
   - Series 5 (Slate Baseline): `#64748B` (Neutral Reference) / Dark `#94A3B8`

---

## 2. Direct Labeling Beats Legend Ping-Pong (`[SHOULD]`)

When a chart has `<= 4` lines or segments, placing a tiny color-dot legend 300px away forces the reader's eyes to bounce back and forth to decode which line is which:
- Place the series label + final value **directly at the right endpoint** of each line (with simple `14px` vertical collision nudging if two endpoints converge).
- Keep gridlines ultra-quiet (`stroke: var(--border-subtle)`, `stroke-dasharray: 2 4` or `1px` solid at `8–10%` ink opacity)—**data ink must dominate grid ink** (Tufte's Data-Ink Ratio).

---

## 3. Screen-Reader Accessibility for Charts (`[MUST]`)

An `<svg>` full of `<rect>` and `<path>` nodes is silent or gibberish to VoiceOver/NVDA unless structured properly:
1. Give `<svg role="img" aria-labelledby="chart-title chart-desc">` a concise `<title id="chart-title">` AND a 1-sentence executive summary `<desc id="chart-desc">` stating trend, peak, and range (*"Monthly recurring revenue grew from $31k in Jan to $48.2k in Dec, peaking in Dec."*).
2. Provide either a toggleable **`View as table`** disclosure (`<details><summary>View data table</summary><table>...</table></details>`) or visually-hidden semantic `<table>` for analytical charts so keyboard and screen-reader users can inspect exact point values!
