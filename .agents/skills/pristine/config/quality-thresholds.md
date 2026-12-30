# PRISTINE Quantitative Quality Thresholds & Release Gates

Every substantial UI deliverable must be evaluated against measurable thresholds before completion. Unmeasured items must be marked `UNVERIFIED` (never `PASS`), and any `P0` failure or `UNVERIFIED` `P0` gate blocks completion.

---

## 1. Release Gate Summary

| Dimension | Metric / Check | Blocking Failure (`P0`) | Warning (`HIGH` / `MEDIUM`) | Target Pass Standard |
|---|---|---|---|---|
| **Anti-Slop & Craft Index (ASCI)** | `scripts/pristine_audit.py` composite score (`0–100`) | `< 70` or any `P0` tell | `70–84` or `>= 3` `HIGH` tells | **>= 85 / 100** (`0` `P0`, `<= 1` `HIGH`) |
| **Text Contrast (WCAG 2.2 AA)** | Normal text (`< 18pt` / `< 24px`, or `< 14pt` / `< 18.66px` bold) | `< 4.5 : 1` | `4.5 : 1 – 4.8 : 1` on muted text | **>= 4.5 : 1** (AAA `>= 7.0 : 1` for long-form `Read`) |
| **Large Text & UI Control Contrast** | Large text (`>= 24px` or `>= 18.66px` bold) & interactive borders/icons | `< 3.0 : 1` | `3.0 : 1 – 3.4 : 1` | **>= 3.0 : 1** across all themes & states |
| **Viewport Overflow** | Horizontal scroll (`scrollWidth > innerWidth`) at `320px`, `375px`, `768px`, `1024px`, `1440px` | Any unintended horizontal page scroll | Clipped text without ellipsis/wrap | **`scrollWidth <= innerWidth`** at all 5 widths |
| **Interactive Target Size** | Rendered bounding box (`width x height`) | `< 24x24 CSS px` (WCAG 2.5.8 floor) without spacing exception | `< 44x44 CSS px` on primary mobile touch controls | **>= 44x44px** mobile/touch (`48x48dp` Android, `44x44pt` iOS); **>= 32x32px** dense desktop |
| **Keyboard & Focus Visibility** | Tab reachability + `:focus-visible` indicator | Unreachable interactive control, keyboard trap, or `outline: none` with no replacement | Illogical focus jump | **100% reachable** with `>= 2px` high-contrast focus ring (`>= 3:1`) |
| **Semantic Landmarks & Labels** | `<main>`, `<h1>` hierarchy, `<label>`/accessible name on inputs & icon buttons | Interactive `<div onClick>` without role/tabIndex/key handler; unlabeled input/icon button | Skipped heading levels (`h1 -> h4`) | **Zero unlabeled controls**, valid heading tree |
| **Functional Completeness** | Dead buttons/links (`href="#"` with no handler, `<button>` with no action/type) | Primary or secondary CTA does nothing or fabricates fake submission | Unimplemented tertiary filter without disabled/planned note | **100% interactive controls wired** with real state feedback |
| **State Coverage** | Interactive & async views | Happy-path only on data-fetching/form views | Partial empty state with no next action | **Default, Hover, Focus, Active, Disabled, Loading, Empty, Error, Success** covered as applicable |
| **Motion Hygiene** | Animated CSS properties, duration, `prefers-reduced-motion` | `transition: all`, layout-thrashing animation (`width`/`height`/`top`/`left` in loops), or missing `prefers-reduced-motion` when motion exists | UI micro-interaction `> 300ms` or `ease-in` on entrance | **`transform`/`opacity` only**, `120–240ms ease-out` for UI, reduced-motion respected |
| **Token Discipline** | Color, font, spacing, radius declarations | Systemic raw hex/magic pixel sprawl bypassing existing or declared tokens | `> 2` ad-hoc one-off hex values outside SVG illustrations | **>= 95% styling routed through CSS variables / theme tokens** |
| **Content Integrity** | Copy, metrics, social proof | Invented customer logos, fake testimonials, `Lorem ipsum`, `[TODO]` | Vague AI hype clichés ("Revolutionize your workflow seamlessly") | **Domain-accurate copy**; sample metrics explicitly marked (`data-sample="true"`) |

---

## 2. Typographic & Spatial Guardrails

- **Body Line Length (Measure):** `45–75ch` (`60–68ch` optimal) for prose; never full-bleed `100%` text across `1440px`.
- **Body Line Height:** `1.45–1.65` for body copy; `1.05–1.22` for large display headings (`>= 32px`).
- **Minimum Font Size:** `>= 14px` (`0.875rem`) for primary/secondary UI text (`>= 16px` on mobile `<input>` fields to prevent iOS Safari auto-zoom); `12px` (`0.75rem`) strictly reserved for compact metadata/captions/badges with `>= 4.5:1` contrast.
- **Numeric Alignment:** `font-variant-numeric: tabular-nums` required on all KPIs, prices, counters, timestamps, and data-table numeric columns.
- **Distinct Font Families:** `1–2` families standard (`max 3` when monospace is needed for code/metrics).

---

## 3. Visual Regression & Screenshot Comparison Thresholds

- **Before/After Regression (`Refine` Mode):** Zero broken landmarks, zero lost copy/controls unless explicitly requested, SHA-256 screenshot receipts verified at desktop (`1440x900`) and mobile (`390x844`).
- **Reference-to-Implementation (`Screenshot` Mode):**
  - When replicating an authorized design spec/mock: target `< 5%` masked pixel mismatch at matching viewport & font availability, or `< 12%` structural block/layout delta when proprietary fonts/photos are substituted.
  - Always report whether measurements come from **exact DOM/pixel inspection** vs **visual estimation**. Never claim "1:1 pixel match" without running `scripts/pixel_diff.py`.
