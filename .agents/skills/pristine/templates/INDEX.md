# PRISTINE Reusable Production Templates, Tokens & Starters — Index

**Purpose:** Copy-ready, zero-placeholder, accessible production codebases, 3-tier token foundations, multi-framework UI primitives, and structured engineering report templates.

---

## 1. Design Token Foundations (`tokens/`)
- [tokens/pristine-tokens.css](tokens/pristine-tokens.css) — Complete 3-tier Light, Dark & `forced-colors` CSS custom-property foundation (`WCAG AA` + `APCA` verified).
- [tokens/pristine-color-scales.css](tokens/pristine-color-scales.css) — 23 gamut-safe `OKLCH` + Hex perceptual color ramps (`25..950`).
- [tokens/tailwind-v4-theme.css](tokens/tailwind-v4-theme.css) — Tailwind CSS v4 `@theme inline` semantic mapping.
- [tokens/tailwind.config.ts](tokens/tailwind.config.ts) — Tailwind CSS v3 TypeScript semantic token configuration.
- [tokens/tokens.dtcg.json](tokens/tokens.dtcg.json) — W3C Design Tokens Community Group (`$value` / `$type`) exchange file.
- [tokens/DESIGN-SYSTEM-TEMPLATE.md](tokens/DESIGN-SYSTEM-TEMPLATE.md) — Drop-in `DESIGN.md` repository contract template.

## 2. Clean-Room MIT Vector Icons (`icons/`)
- [icons/pristine-sprite.svg](icons/pristine-sprite.svg) — 39 optical-grid `24x24` inline SVG `<symbol>` definitions (`currentColor`, zero CDN).
- [icons/pristine-icons.json](icons/pristine-icons.json) — JSON map of inline `<svg>` snippets for static/scripted UI generation.

## 3. Multi-Framework Accessible Components (`components/`)
- [components/dialog-modal.tsx](components/dialog-modal.tsx) — React 19 native `<dialog>` modal with focus restoration & Escape/backdrop handling.
- [components/command-palette.tsx](components/command-palette.tsx) — React `Cmd+K` / `Ctrl+K` combobox launcher with prefix ranking & `aria-activedescendant`.
- [components/data-table-accessible.tsx](components/data-table-accessible.tsx) — Sortable, selectable, `tabular-nums` enterprise React data table with empty/loading/error states.
- [components/form-field-system.tsx](components/form-field-system.tsx) — Accessible `<label>` + helper + `Reward Early, Validate on Blur` React field primitive.
- [components/toast-live-region.tsx](components/toast-live-region.tsx) — Pre-mounted `aria-live="polite"` toast queue with Undo support & reduced-motion guard.
- [components/vue-accessible-modal.vue](components/vue-accessible-modal.vue) — Vue 3.5 `<script setup lang="ts">` accessible `<dialog>` component.
- [components/svelte5-data-grid.svelte](components/svelte5-data-grid.svelte) — Svelte 5 Runes (`$state`, `$derived`, `$props`) sortable filterable data table.
- [components/vanilla-web-components.js](components/vanilla-web-components.js) — Zero-dependency Custom Elements (`<pristine-tabs>`, `<pristine-Copy-Button>`).

## 4. Standalone Interactive Reference Starters (`starters/`)
- [starters/saas-analytics-workspace.html](starters/saas-analytics-workspace.html) — Multi-state SaaS Observability & Revenue Workspace (Light/Dark + EN/ID + SVG Chart + Table).
- [starters/technical-product-landing.html](starters/technical-product-landing.html) — Asymmetric Developer Product Landing Page with live interactive benchmark calculator.
- [starters/enterprise-rbac-settings.html](starters/enterprise-rbac-settings.html) — Multi-section RBAC Permissions, API Keys & Type-to-Confirm Danger Zone console.
- [starters/editorial-docs-reader.html](starters/editorial-docs-reader.html) — `65ch` Documentation & Technical Essay Reader with sticky TOC & copyable code tabs.
- [starters/ai-diff-review-studio.html](starters/ai-diff-review-studio.html) — AI-Native Streaming, Smart Scroll-Lock, Citation Chips & Hunk Diff Review Studio.
- [starters/mobile-fintech-checkout.html](starters/mobile-fintech-checkout.html) — Mobile-First (`390px`–`1440px`) Bilingual FinTech QRIS / Transfer Sheet with state simulator.

## 5. Engineering & Audit Spec Templates (`workflows/`)
- [workflows/art-direction-brief.md](workflows/art-direction-brief.md)
- [workflows/ux-and-slop-audit-report.md](workflows/ux-and-slop-audit-report.md)
- [workflows/component-9-state-spec.md](workflows/component-9-state-spec.md)
- [workflows/self-evaluation-scorecard.md](workflows/self-evaluation-scorecard.md)
