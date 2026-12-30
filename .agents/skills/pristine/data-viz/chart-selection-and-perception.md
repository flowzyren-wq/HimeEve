# Chart Selection, Perceptual Accuracy & KPI Anatomy

**Difficulty:** Fundamental -> Advanced  
**Default Modality:** `[MUST]` whenever rendering quantitative charts or KPI metrics  
**Related:** [accessible-palettes-and-direct-labeling.md](accessible-palettes-and-direct-labeling.md), [../anti-slop/detection.md](../anti-slop/detection.md)

---

## 1. Fundamental: Cleveland & McGill Perceptual Hierarchy

Human visual judgment decodes encodings with vastly different accuracy (ranked highest to lowest):
1. **Position along a common aligned scale** (Bar chart, Dot plot, Line chart, Scatter plot) — *Most accurate!*
2. **Length on non-aligned scales** (Stacked bar middle segments — harder to compare!).
3. **Direction / Slope** (Line trend).
4. **Angle & Area** (Pie/Donut slices, Bubble charts — humans systematically underestimate large circles and struggle to compare `23%` vs `26%` pie wedges!).
5. **Color Luminance / Saturation** (Heatmaps — good for macro patterns, poor for exact numbers).

### Analytical Question -> Right Chart Selector

| Analytical Question | Choose This Chart | Avoid This Trap |
|---|---|---|
| **Trend over continuous time (`1–4` series)** | **Line Chart** (subtle area fill only for *single* series or true cumulative sum) | Overlapping semi-transparent area charts that create muddy third colors; spline smoothing (`monotone`/`cardinal`) on financial/latency spikes where overshoot invents fake negative values! |
| **Comparing magnitudes across discrete categories** | **Horizontal Bar Chart** (especially when labels exceed 8 chars—zero rotated `45°` neck-tilting labels!) | Donut/Pie chart with `> 3` slices, or 3D bars. |
| **Part-to-whole composition** | **Single Stacked Progress Bar** (`2–4` segments) or **Sorted Horizontal Bars with `%` column** | Donut chart with 8 tiny slices and an external color legend. |
| **Distribution & outliers (`p50`, `p95`, `p99`)** | **Histogram**, **Quantile Band**, or **Box/Strip Plot** | Plotting only Arithmetic Mean (`avg`), which hides bimodal latency failures! |
| **Correlation between 2 metrics** | **Scatter Plot** with reference quadrant lines | Dual-axis line chart with arbitrary independent Y-scales! |

---

## 2. Non-Negotiable Integrity Rules (`DV-01`)

1. **`[MUST]` Zero Baseline on All Bar & Area Charts:** Bars encode magnitude by **length**. Starting a bar chart Y-axis at `90` instead of `0` makes `98` look `4x` larger than `92`—a `HIGH` perceptual distortion (`DV-01`). If small variations around `99.9%` must be magnified, use a **Line Chart** or **Cleveland Dot Plot** with clearly labeled min/max gridlines.
2. **`[MUST]` Complete KPI Card Anatomy:** Never render an orphaned `"$48,200"` + `"↑ 12%"` with zero context (`12%` compared to *what*?). Every metric card states:
   - **Clear Noun Label + Unit:** `Net Revenue (USD)` or `API Latency (p95)`
   - **Primary Value (`tabular-nums`):** `$48,210` or `142 ms`
   - **Directional Semantic Delta + Baseline Window:** `+11.8% vs Nov 2026` (remember: for **Error Rate / Churn / Latency**, `↑` is **bad/danger**, while `↓` is **good/success**—never blindly paint every `+` green!).
3. **`[MUST]` Never Hardcode Fake Meaningless Sparklines:** AI slop dashboards frequently paste the exact same decorative wavy `<path d="M0 20 Q 25 5 ...">` into all 4 KPI cards. Derive every SVG polyline mathematically from the actual dataset array!
