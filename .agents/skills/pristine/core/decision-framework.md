# Context-Driven Decision Framework for AI Agents

**Difficulty:** Fundamental -> Advanced  
**Default Modality:** `[MUST]`  
**Related:** [../config/modality-and-override-rules.md](../config/modality-and-override-rules.md), [end-to-end-workflows.md](end-to-end-workflows.md), [../scripts/skill_router.py](../scripts/skill_router.py)

---

## 1. Step 1 — Complexity Sizing Matrix (`Tier S` .. `Tier XL`)

Before loading deep modules or writing code, size the task accurately so effort matches scope:

| Complexity Tier | Typical Task Signature | Modules to Load | Token & Diff Discipline | Verification Depth |
|---|---|---|---|---|
| **`Tier S` (Surgical)** | Fix 1 CSS bug, contrast fail, button alignment, broken focus ring, or microcopy string. | `1–2` targeted modules (e.g., `troubleshooting/` or `humanizer/`). | Minimal diff (`< 30` lines); touch only affected selector/component. | Static check + `contrast_checker.py` or targeted DOM check. |
| **`Tier M` (Component / View)** | Build or refactor 1 interactive component (Modal, Data Table, Form, Chart) or polish 1 screen. | `2–4` modules (`patterns/` + `frameworks/` + `accessibility/`). | Reuse project tokens; implement all 9 interactive states cleanly. | `pristine_audit.py` + `humanize_audit.py` + responsive check. |
| **`Tier L` (Feature / Multi-View)** | Build a full landing page, SaaS dashboard, multi-step checkout, settings console, or screenshot-to-UI. | `4–6` modules (`design/` + `ux/` + `frontend/` + `humanizer/` + `visual-qa/`). | Full 3-tier semantic tokens, Light/Dark parity, wired interactive controls. | Full Playwright `visual_qa.py` (`320px–1440px`) + `quality_gate.py`. |
| **`Tier XL` (System / Platform)** | Architect a multi-screen application, cross-platform design system, or full product redesign. | `5–8` modules loaded progressively across phases (`core/end-to-end-workflows.md`). | Shared token foundation (`DESIGN.md`), reusable primitives, zero-duplication layout shells. | Baseline snapshot + multi-route Playwright QA + ASCI & HNI `>= 90`. |

---

## 2. Step 2 — Technical Method Selection Matrices

### Matrix A: State Location Decision Tree
Never dump all state into one bucket. Route each piece of state by **lifetime and shareability**:

| Question | If YES -> Choose This Mechanism | Why |
|---|---|---|
| Should refreshing the browser or sharing the link preserve this state? (search query, active tab, sort column, page `#`, selected ID) | **URL Search / Route Params** (`?q=...&sort=desc&tab=billing`) | Deep-linkable, supports browser Back/Forward for free, survives reload. |
| Does this state mirror remote backend entities? (user profile, invoice list, metrics) | **Server-State / Async Cache** (RSC fetch, TanStack Query, SWR, Nuxt `useFetch`, SvelteKit `load`) | Handles caching, background revalidation, deduplication, and error/loading states cleanly. |
| Is it transient UI state inside one widget? (dropdown open, input draft, hover tooltip) | **Local Component State** (`useState`, Vue `ref()`, Svelte `$state()`, native `<details>`/`<dialog>`) | Zero global coupling; garbage-collected automatically on unmount. |
| Is it cross-tree client state not suited for URL? (audio player queue, undo stack, unsaved canvas graph, toast queue) | **Scoped Context / Lightweight Store** (React Context + reducer, Pinia, Svelte module `$state`) | Clean cross-component sync without prop-drilling 6 levels deep. |

### Matrix B: Responsive Data Presentation Selector
| Column Count & Task | Mobile (`320px–639px`) Strategy | Desktop (`>=1024px`) Strategy |
|---|---|---|
| **`2–4` compact columns** (`Name`, `Status`, `Amount`, `Action`) | **Native Compact Table (`width: 100%`):** Reduce cell padding (`8px 6px`), keep `tabular-nums`, fit 100% without horizontal scroll! | Standard full-width semantic `<table>`. |
| **`5–8` columns** where row-to-row comparison across one metric matters | **Priority Column Hiding + Row Expand** OR **Contained Horizontal Scroll** (`overflow-x: auto` + right scroll-fade + sticky 1st column). | Full `<table>` with sticky `<thead>` and sortable `<th scope="col">`. |
| **`8+` dense attributes** inspected one entity at a time (e.g., Shipment or Ticket triage) | **Structured Summary Cards** on `<640px` (showing top 4 fields + tap to open detail sheet), switched from `<table>` via CSS/container query. | Split-pane Data Grid + right Inspector Drawer. |

### Matrix C: Overlay vs Inline Surface Selector
| User Task Complexity | Choose... | Avoid... |
|---|---|---|
| **Binary destructive confirmation** (`<= 2` sentences + 2 buttons) | **Compact `<dialog role="alertdialog">`** (`max-width: 420px`) | Full-page redirect or non-modal toast that disappears. |
| **Quick creation (`1–4` simple inputs)** | **Modal `<dialog>`** (`max-width: 480px`) or **Inline Row Creation** | 4-step wizard modal! |
| **Inspecting/editing `5–15` fields while referencing underlying table** | **Slide-Over Drawer / Split Inspector Panel** (`380px–520px` wide) | Center modal that blocks the background data the user needs to read! |
| **Complex workflow (`15+` fields, file uploads, rich editor, sub-tables)** | **Dedicated Route / Full Page** with URL & draft autosave | Giant scrolling modal inside a modal (*modal-on-modal is strictly banned!*). |
