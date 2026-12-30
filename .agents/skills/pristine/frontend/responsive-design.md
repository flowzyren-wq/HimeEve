# Responsive, Fluid & RTL-Ready Design

Responsive design is **not** stacking three desktop columns into an endless mobile scroll. It is re-optimizing density, navigation ergonomics, and scan hierarchy for every viewport from `320px` to `2560px`.

---

## 1. Mandatory Viewport Verification Matrix

Every web interface must reflow cleanly with **zero horizontal page scroll** (`document.documentElement.scrollWidth <= window.innerWidth`) across five canonical widths:

| Width | Device Class | Layout Adaptation Contract |
|---|---|---|
| **`320px`** | Compact phone / split-screen zoom | Single column; button pairs wrap cleanly (`flex-wrap: wrap`); KPI grids collapse to `1` or compact `2` col; zero clipped badges. |
| **`375px – 390px`** | Standard mobile (`iPhone` / `Android`) | `16px–20px` inline screen padding; primary actions `>= 44px` tall; desktop sidebars convert to bottom bar or slide-over `<dialog>` drawer; `<input>` `font-size >= 16px` (prevents iOS auto-zoom). |
| **`768px`** | Tablet portrait / half-screen | `2-col` grids, compact `64px` icon rail or collapsible drawer; split headers keep search + primary CTA on one row. |
| **`1024px`** | Laptop / Tablet landscape | Persistent navigation rail (`220px`) + fluid main content; multi-column tables visible without cramming. |
| **`1440px+`** | Desktop / Ultrawide | Constrain reading prose (`<= 68ch`) and marketing shells (`<= 1320px`) or cap ultra-wide dashboard workspaces (`<= 1680px` centered or multi-pane inspector) so left/right elements don't drift `2000px` apart. |

---

## 2. Defensive Responsive CSS Rules

1. **Ban `width: 100vw`:** On OSes with classic scrollbars, `100vw` includes the scrollbar width and causes permanent horizontal overflow. Use `width: 100%` and set `overflow-x: clip` on `html, body` (`clip` prevents horizontal bleed *without* breaking `position: sticky`, unlike `overflow-x: hidden`!).
2. **Intrinsic Grid & Container Queries:**
   - Prefer `grid-template-columns: repeat(auto-fill, minmax(min(100%, 280px), 1fr))`—note `min(100%, 280px)` prevents overflow on `320px` screens!
   - Use `@container (min-width: 480px)` on reusable cards/widgets whose width depends on parent slot (sidebar vs main column) rather than viewport width alone.
3. **Responsive Data Tables (Never Squeeze 8 Columns into `375px` — Nor Clip 4 Columns Unnecessarily):**
   - For **`<= 4` concise columns**, omit rigid `min-width: 520px+` overrides so the table fits `375px–390px` natively without clipping trailing headers.
   - For **`>= 5` dense columns**, choose one deliberate strategy:
     - Wrap the table in a dedicated scroll container (`overflow-x: auto; tabindex="0"`) with a **visible right-edge scroll-fade cue** and sticky first identifier column (`position: sticky; inset-inline-start: 0; background: var(--bg-surface)`); OR
     - Transform rows below `640px` into compact structured summary cards showing the top 4 critical fields + expand detail.
4. **Logical CSS Properties (Automatic RTL Compatibility):**
   Prefer `margin-inline`, `padding-inline`, `inset-inline-start`, `border-inline-start`, and `text-align: start` over physical `left`/`right` for directional UI layout so `dir="rtl"` works cleanly.
5. **Safe-Area Insets:** On mobile web apps (`viewport-fit=cover`), pad sticky bottom bars and drawers with `padding-bottom: max(0.75rem, env(safe-area-inset-bottom))`.
