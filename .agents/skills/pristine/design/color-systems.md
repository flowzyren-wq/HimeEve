# Intelligent Color Systems & Perceptual Contrast

Color in PRISTINE is an **information and atmosphere architecture**, never arbitrary decoration. Every color value must belong to a named semantic role and satisfy perceptual contrast rules across both Light and Dark themes.

---

## 1. The 4-Layer Surface & 3-Tier Ink Architecture

Avoid pure `#000000` text on pure `#FFFFFF` (harsh halation on high-brightness displays) and avoid pure `#000000` dark-mode cards with black drop shadows (invisible elevation).

### Light Theme Structural Polarity
- **`--bg-canvas`**: Subtle tinted off-white (`98–99%` lightness, e.g., `#F8F9FB` cool slate or `#FAF9F6` warm stone).
- **`--bg-surface`**: Crisp primary workspace card/table surface (`#FFFFFF`).
- **`--bg-subtle`**: Muted grouping well, table header, or secondary pill (`#F1F4F8` / `#F3F2EE`).
- **`--bg-elevated`**: Floating popover, dropdown, modal (`#FFFFFF` + crisp `1px` border + subtle ambient shadow).

### Dark Theme Structural Polarity (Lightness-Step Elevation)
In dark mode, **higher elevation = slightly higher surface lightness + crisp inner/outer top hairline**, never dark shadows alone:
- **`--bg-canvas`**: Deep tinted obsidian/ink (`#0B0D12` or `#0E0E10`, lightness `~5–7%`).
- **`--bg-surface`**: Primary panel/card (`#12161F` or `#16161A`, lightness `~9–11%`).
- **`--bg-subtle`**: Recessed input well or code block (`#080A0E`, lightness `~4%`) OR hover row (`#1A1F2B`).
- **`--bg-elevated`**: Modal/popover (`#1B202C` or `#202026`, lightness `~14–16%` + `1px solid rgba(255,255,255,0.10)`).

### 3-Tier Ink Hierarchy (Must Pass `scripts/contrast_checker.py`)
1. **`--ink-primary`**: Headlines, primary values, active nav (`>= 11:1` contrast against canvas/surface).
2. **`--ink-secondary`**: Supporting body copy, table cells, descriptions (`>= 6.0:1` contrast).
3. **`--ink-muted`**: Timestamps, axis labels, helper hints (`>= 4.5:1` contrast for text `< 24px`; **never** use `#9CA3AF` on light gray!).

---

## 2. Contextual Accent Selection (Beyond Purple/Blue/Orange Defaults)

Choose primary and secondary accents from **domain semantics**, keeping neutral chromatic tint subtle (`chroma <= 0.015` in OKLCH or `saturation <= 8%` in HSL) so neutrals harmonize with the accent:

| Domain / Category | Primary Accent Direction | Supporting / Secondary Hue | Surface Tint Character |
|---|---|---|---|
| **Fintech / Accounting / Institutional** | Deep forest emerald (`#0F6E56`), navy slate (`#1D4ED8`), or oxidized bronze | Cool slate / muted gold | Crisp cool-neutral paper (`#F7F9FA`) |
| **Developer Tools / Observability / Infra** | Cobalt (`#2563EB`), amber signal (`#D97706`), or crisp monochrome high-contrast ink | Semantic status (`emerald`, `amber`, `rose`) | Cool graphite (`#0C0F14` dark / `#F8FAFC` light) |
| **Clinical Healthcare / Biotech** | Cerulean (`#0284C7`) or deep teal (`#0D9488`) | Soft sage / slate | Clean high-luminance daylight (`#F9FBFC`) |
| **Editorial / Publishing / Research** | Vermilion (`#C2410C`), Prussian blue (`#1E3A5F`), or pure typographic ink (`#141413`) | Warm ochre / archival gray | Warm paper (`#FAF8F5`) |
| **Commerce / Culinary / Local Place** | Olive (`#3F6212`), espresso (`#432818`), burgundy (`#881337`), or mineral blue | Warm sand / linen | Natural stone (`#FBF9F6`) |
| **Cinema / Audio / High-End Media** | Warm tungsten gold (`#EAB308`), crimson (`#E11D48`), or artwork-sampled dynamic accent | Neutral silverchrome (`#A1A1AA`) | True darkroom (`#090A0D`) |

---

## 3. Semantic Status Colors (Never Rely on Hue Alone)

Define dedicated foreground + subtle surface-tint + border triplets for all four semantic roles, verified separately in Light and Dark themes:
- **Success:** `--status-success-ink`, `--status-success-bg`, `--status-success-border` (pair with checkmark icon or explicit text label `"Healthy"` / `"Paid"`).
- **Warning:** `--status-warn-ink`, `--status-warn-bg`, `--status-warn-border` (**Trap Warning:** raw yellow `#EAB308` text on white fails miserably at `1.9:1`! Use dark amber `#92400E` ink on `#FEF3C7` surface in light mode, and `#FCD34D` ink on `#451A03` in dark mode).
- **Danger / Error:** `--status-danger-ink`, `--status-danger-bg`, `--status-danger-border` (pair with actionable error message).
- **Info:** `--status-info-ink`, `--status-info-bg`, `--status-info-border`.

---

## 4. Color Allocation & Anti-Monotony Rules

1. **85 / 12 / 3 Budget:** Neutral surfaces & ink (`~85%`), structural borders & subtle secondary wells (`~12%`), high-chroma primary accent (`<= 3%`).
2. **Section Rhythm Without Rainbow Chaos:** Vary long-page pacing by alternating `--bg-canvas`, `--bg-surface`, and at most **one** high-contrast inverted band (e.g., deep ink section with light tokens)—never paint every section with the same accent tint.
3. **Automated Contrast Gate:** Every foreground/background token pair must be verified with `python3 scripts/contrast_checker.py` (`>= 4.5:1` normal text, `>= 3.0:1` large text & interactive borders).
