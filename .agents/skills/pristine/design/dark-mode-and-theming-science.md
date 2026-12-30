# Dark Mode Perceptual Science, Elevation & Multi-Theme Architecture

**Difficulty:** Intermediate -> Expert  
**Modality:** `[MUST]` whenever implementing Dark Mode or dual-theme systems  
**Related:** [color-systems.md](color-systems.md), [../scripts/contrast_checker.py](../scripts/contrast_checker.py), [../knowledge-base/color-palettes-wcag.json](../knowledge-base/color-palettes-wcag.json)

---

## 1. Why Naive Color Inversion Fails Human Vision

Simply swapping `#FFFFFF <-> #000000` and keeping the exact same saturated brand blue (`#1D4ED8`) breaks dark mode in three ways:
1. **Halation & Astigmatism Blur (`VS-07`):** Pure `#FFFFFF` text on pure `#000000` (`21:1` contrast) causes iris dilation bleed ("halation") for ~40% of readers with mild astigmatism, making thin white letters shimmer and blur.
   - **Fix:** Use deep tinted charcoal/obsidian canvas (`#090D16` / `oklch(0.15 0.02 260)`) with off-white primary ink (`#F1F5F9` / `oklch(0.96 0.007 250)`, `~16.5:1` WCAG, `APCA Lc ~ -101`).
2. **Saturated Primary Blues Fail Dark Contrast:** `#1D4ED8` has `6.7:1` contrast on `#FFFFFF`, yet drops to **`2.8:1` (FAIL!)** as text/links on `#090D16`!
   - **Fix:** Lift dark-mode accent lightness (`L: 0.49 -> 0.71`) and slightly reduce chroma (`#60A5FA` or `#38BDF8`), switching `--ink-on-accent` from white to dark `#090D16` (`9.2:1` contrast!).
3. **Black Drop-Shadows Are Invisible on Dark Surfaces:** In light mode, elevation uses subtle shadows; in dark mode, `rgba(0,0,0,0.4)` disappears against `#090D16`.
   - **Fix (`Lightness-Stepped Elevation`):** Higher Z-layers become **progressively lighter** + receive a crisp top-edge/all-around semi-transparent white hairline:
     - Level 0 (`--bg-canvas`): `#090D16` (`L = 0.15`)
     - Level 1 (`--bg-surface` card): `#111827` (`L = 0.20`) + `border: 1px solid rgba(248, 250, 252, 0.09)`
     - Level 2 (`--bg-elevated` dropdown/modal): `#1E293B` (`L = 0.27`) + `border: 1px solid rgba(248, 250, 252, 0.14)`

---

## 2. Native Browser Integration (`color-scheme`)

**`[MUST]` Declare `color-scheme: light` / `color-scheme: dark`** on `:root` and `[data-theme="dark"]`! Without `color-scheme`, native browser scrollbars, datepicker popups, `<select>` menus, and autofill backgrounds stay glaring light grey on dark pages.
