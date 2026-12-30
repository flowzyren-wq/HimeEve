# Layout Composition, Grids & Spatial Rhythm

Great layout makes hierarchy effortless before a single word is read. Sloppy AI layouts fail by treating every piece of content as a centered `max-w-6xl` 3-column card row with identical padding.

---

## 1. Grid Systems by Surface Mode

| Surface Mode | Primary Grid Architecture | Max Container / Gutter | Key Composition Rule |
|---|---|---|---|
| **`Operate` (SaaS, Dashboards, Settings)** | Persistent Navigation Rail (`220–260px`, collapsible to `64px`) + Fluid `12-col` Workspace (`gap: 16px` or `24px`). | Fluid (`100%` up to `1600px` max optional), `16–24px` outer padding. | Keep primary data table, editor, or action bar **above `220px` Y-offset** on desktop. Never center-align operational workspaces. |
| **`Persuade` (Landing, Product Launch)** | `12-col` Asymmetric Grid (`gap: 24–32px`), alternating `7/5` split, full-bleed specimen showcase, and `4/8` sticky narrative index. | `1200px – 1320px` max container, `20–48px` fluid inline padding. | Never repeat the exact same column split in 2 consecutive sections. |
| **`Read` (Docs, Editorial, Reports)** | `3-zone` Docs Grid: Left TOC (`240px`) + Prose Column (`65ch` / `~680px`) + Right "On this page" anchor rail (`200px`). | `1280px` shell; prose strictly `<= 68ch`. | Generous vertical margin above headings (`margin-top: 2.2em`, `margin-bottom: 0.6em`) so headings bind to the paragraph **below** them (Law of Proximity). |
| **`Experience` (Media, Showcases, Galleries)** | Edge-to-edge or minimal-frame spatial grid, variable-aspect masonry or `16:9` stage + receding HUD controls. | `1440px+` or full viewport (`overflow-x: clip`). | Chrome recedes (`opacity`/`subtle border`); artwork and primary playback/filter controls anchor ergonomics. |

---

## 2. Spatial Scale & Proximity Math

Use a disciplined **4px base unit** (`4, 8, 12, 16, 24, 32, 48, 64, 96px`). Avoid arbitrary intermediate values (`13px`, `19px`, `27px`) unless performing a `1px–2px` optical alignment correction.

### The Proximity Ratio Rule (`Internal <= 0.5 x External`)
- Padding *inside* a component or gap *within* a related group must always be noticeably smaller than the gap *between* separate groups:
  - Label to input: `6px`
  - Input field to next input field: `16px`
  - Form group to next form group: `32px`
  - Major page section to next section: `64–96px` (`Persuade`) or `32–40px` (`Operate`)

---

## 3. Optical Alignment Corrections (What Separates Senior Designers)

Mathematical geometric centering often looks visually off-balance. Apply these optical adjustments:
1. **Concentric Nested Radii:** When an element with `border-radius` sits inside a padded container, set `R_inner = max(4px, R_outer - padding)` so corners share a common center of curvature.
2. **Icon + Text Pairing:** Align `16px–20px` SVG icons to the **cap-height / optical center** of adjacent text (`display: inline-flex; align-items: center; gap: 0.5rem;`), and shrink trailing chevron/external-link icons slightly (`14–16px`) so they don't outweigh label text.
3. **Asymmetric Button Padding:** Buttons with a leading icon look lopsided with equal left/right padding—use slightly tighter padding on the icon side (`padding: 0.5rem 1rem 0.5rem 0.75rem`).
4. **Play Triangle & Asymmetric Glyph Centering:** A right-pointing triangle inside a circular play button has its center of mass on the left—nudge the glyph `+1.5px` to `+2px` inline-end so it looks centered.
5. **Large Display Headline Alignment:** `48px+` sans-serif capitals have built-in left side-bearing whitespace; nudge `-0.03em` inline-start when flush-aligned above a sharp `1px` rule or badge.

---

## 4. Eliminating Card Monotony (Structural Alternatives)

Before wrapping content in a bordered card, ask whether one of these cleaner structures communicates relationships better:
- **Divided Specification Rows:** `border-top: 1px solid var(--border-subtle)` rows with label left (`4 cols`) and value/control right (`8 cols`)—ideal for settings, pricing details, and technical specs.
- **Data Table with Sticky Header:** Superior to card grids whenever users compare `>= 4` items across shared attributes.
- **Interactive Tabbed / Split Workbench:** Left vertical trigger list updating a live right-hand preview stage.
- **Tonal Surface Band:** Subtle background shift (`--bg-subtle`) without any border or shadow.
