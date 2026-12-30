# DESIGN.md — Repository UI/UX & Design System Contract

> Copy this file to the root of a product repository (`DESIGN.md`) so human engineers and AI coding agents maintain 100% visual, token, and microcopy consistency across every PR.

## 1. Product Domain & Surface Mode
- **Product:** `<Name & 1-sentence core job>`
- **Primary Surface Mode:** `Operate` | `Persuade` | `Read` | `Experience`
- **Aesthetic Archetype:** `<e.g., Precision Slate Cobalt — PAL-01 + TYP-01>`
- **Logo-Swap Signature:** `<What makes this product recognizable without its logo?>`

## 2. Semantic Token Contract
- **Stylesheet Source of Truth:** `src/styles/tokens.css`
- **Rule:** Never introduce raw hex codes (`#...`) inside feature components; reference `--bg-*`, `--ink-*`, `--accent-*`, and `--border-*`.

## 3. Control Heights & Spatial Grid
- Base unit: `4px` (`gap: 8px / 12px / 16px / 24px`).
- Control heights: `36px` desktop pointer (`>= 44px` `< 768px` mobile touch); mobile `<input>`/`<select>` `font-size >= 16px`.
- Concentric radius formula: `R_inner = max(4px, R_outer - padding)`.

## 4. Microcopy & Humanizer Register
- **Language & Pronoun:** `<English Sentence case / Bahasa Indonesia menggunakan 'Anda' & kata kerja aktif>`
- **Error Pattern:** `What happened + Safe state + Exact recovery action` (zero raw error codes).
- **Numbers:** `font-variant-numeric: tabular-nums` on all prices, timestamps, and KPIs.
