# Tailwind CSS (v3/v4) & Modern Native CSS Architecture

**Difficulty:** Fundamental -> Expert  
**Default Modality:** `[MUST]` when styling web interfaces  
**Related:** [../design/design-tokens.md](../design/design-tokens.md), [../templates/tokens/tailwind-v4-theme.css](../templates/tokens/tailwind-v4-theme.css), [../troubleshooting/css-layout-and-overflow-bugs.md](../troubleshooting/css-layout-and-overflow-bugs.md)

---

## 1. Fundamental: Semantic Tokens Over Raw Utility Soup

The #1 cause of AI-looking Tailwind code is scattering hardcoded palette shades (`bg-slate-900 text-indigo-400 border-slate-800 dark:bg-slate-950`) across 60 JSX files without semantic mapping.

### `[MUST]` Route Utilities Through Semantic CSS Variables
- **Tailwind v4 (`@import "tailwindcss";` + `@theme`):**
  ```css
  @import "tailwindcss";

  :root {
    --bg-canvas: oklch(0.984 0.003 247.8);
    --bg-surface: oklch(1.0 0 0);
    --ink-primary: oklch(0.208 0.042 265.7);
    --ink-secondary: oklch(0.372 0.044 257.2);
    --accent-primary: oklch(0.488 0.217 264.4);
    --ink-on-accent: oklch(1.0 0 0);
    --border-subtle: oklch(0.208 0.042 265.7 / 0.12);
  }

  [data-theme="dark"] {
    --bg-canvas: oklch(0.145 0.024 264.1);
    --bg-surface: oklch(0.195 0.028 264.1);
    --ink-primary: oklch(0.968 0.007 247.9);
    --ink-secondary: oklch(0.845 0.018 252.4);
    --accent-primary: oklch(0.707 0.165 254.6);
    --ink-on-accent: oklch(0.145 0.024 264.1);
    --border-subtle: oklch(0.968 0.007 247.9 / 0.12);
  }

  @theme inline {
    --color-canvas: var(--bg-canvas);
    --color-surface: var(--bg-surface);
    --color-ink: var(--ink-primary);
    --color-ink-secondary: var(--ink-secondary);
    --color-accent: var(--accent-primary);
    --color-on-accent: var(--ink-on-accent);
    --color-line: var(--border-subtle);
  }
  ```
  Now components write clean, theme-automatic classes (`bg-surface text-ink border-line`) with **zero `dark:` duplication** on every element!

---

## 2. Intermediate: High-Leverage Modern Native CSS Features (2025–2026 Baseline)

Replace fragile JavaScript resize listeners and wrapper hacks with native browser primitives:

| Native CSS Feature | Problem Solved | Production Pattern |
|---|---|---|
| **`@container` Queries** | Reusable card/widget adapts to its *column* width (`280px` sidebar vs `800px` main) rather than global window width. | `.widget-host { container-type: inline-size; }` + `@container (min-width: 480px) { ... }` |
| **CSS `subgrid`** | Aligning titles, descriptions, prices, and bottom CTAs horizontally across sibling pricing/product cards. | `.card { display: grid; grid-row: span 4; grid-template-rows: subgrid; }` |
| **`:has()` Relational Selector** | Styling a form card or table row when its inner checkbox is `:checked` or input is `:user-invalid`—zero JS! | `.row:has(input[type="checkbox"]:checked) { background: var(--bg-selected); }` |
| **`:user-invalid`** | Native CSS validation styling that waits until *after* user interaction (fixing `:invalid`'s premature red border on page load!). | `input:user-invalid { border-color: var(--status-danger); }` |
| **Popover API + `<dialog>`** | Top-layer rendering that escapes `overflow: hidden` and `z-index` wars natively with light-dismiss (`popover="auto"`). | `<button popovertarget="menu-1">Filter</button><div id="menu-1" popover="auto">...</div>` |
| **`grid-template-rows: 0fr -> 1fr`** | Smooth intrinsic-height accordion transitions without `max-height: 9999px` timing bugs. | `.panel { display: grid; grid-template-rows: 0fr; transition: grid-template-rows 180ms var(--ease-out); }` |

---

## 3. Advanced: Cascade Layers (`@layer`) & Specificity Flatness

Never fight specificity wars with `!important` or 4-class chains (`.sidebar .nav ul li.active a`). Organize native stylesheets in explicit layers:
```css
@layer reset, tokens, base, layouts, components, utilities, overrides;
```
Keep component selectors at `0,1,0` single-class specificity (`.btn-primary`, `.data-table__cell[data-numeric="true"]`) so state modifiers and utility overrides compose predictably.
