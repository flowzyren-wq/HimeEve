# Design Systems & Component Architecture

A real design system is defined by **predictable behavioral and visual contracts across components**, not a folder of styled divs.

---

## 1. Component Variant Matrix Discipline

Design reusable primitives along three orthogonal props (`variant`, `size`, `state`) with strict visual hierarchy:

### Buttons (Maximum 1 Primary CTA Per Viewport Region)
| Variant | Visual Role | Usage Constraint |
|---|---|---|
| **`primary`** | Solid `--accent-primary` fill, `--ink-on-accent` label | **1 per focal container/header.** Represents the single primary forward action. |
| **`secondary`** | `--bg-surface` fill, `1px solid var(--border-strong)`, `--ink-primary` | Secondary actions alongside a primary CTA (`Export`, `Filter`, `Cancel`). |
| **`ghost` / `tertiary`** | Transparent at rest, `--bg-subtle` on `:hover`, `--ink-secondary` | High-repetition toolbar icons, table row actions, navigation triggers. |
| **`danger`** | Semantic `--status-danger` fill or subtle danger outline | Destructive operations (`Delete project`, `Revoke key`). |

### Size Scale Alignment (Inputs & Buttons Must Share Exact Heights!)
A classic slop bug is placing a `42px`-tall `<input>` next to a `38px`-tall `<button>`. Lock shared control heights:
- **`sm`:** `32px` height (`padding-inline: 10px`, `font-size: 13px`, `--radius-xs`/`sm`) — dense toolbars/tables.
- **`md`:** `38px–40px` height (`padding-inline: 14px`, `font-size: 14px` desktop / `16px` mobile inputs, `--radius-sm`) — standard web forms.
- **`lg`:** `44px–48px` height (`padding-inline: 18px`, `font-size: 15–16px`, `--radius-md`) — primary hero actions & mobile touch controls.

---

## 2. Elevation & Z-Index Scale

Never invent random z-indices (`z-index: 99999`). Enforce a closed 6-layer stack:
1. **`--z-base: 0`** — Document flow, cards, tables.
2. **`--z-sticky: 20`** — Sticky table headers, sticky filter bars, mobile bottom bars.
3. **`--z-nav: 30`** — Persistent app shell header / navigation rail.
4. **`--z-popover: 40`** — Dropdowns, comboboxes, datepickers, tooltips.
5. **`--z-modal: 50`** — Dialog scrims, slide-over drawers, command palettes.
6. **`--z-toast: 60`** — Transient notifications & skip-to-content focus banner.

---

## 3. Compound Components & Slot Hygiene

- Prefer **composable subcomponents** (`Card`, `CardHeader`, `CardBody`, `CardFooter` or `<Dialog>`, `<DialogTrigger>`, `<DialogContent>`) over monolithic 25-prop components (`showFooterButton2IconLeft={true}`).
- Keep spacing **parent-owned**: components should have `0` outer margin (`margin: 0`); parent flex/grid containers own layout gaps (`gap: var(--space-4)`).
- Enforce text truncation resilience: flex children holding user-generated titles/emails must set `min-width: 0` so `overflow: hidden; text-overflow: ellipsis;` does not blow out parent grids.

---

## 4. Documenting / Extracting `DESIGN.md`

When creating or codifying a project's design system, maintain a concise `DESIGN.md` at the repo root containing:
1. **Product Surface Mode & Art Direction Summary** (3–5 lines).
2. **Semantic Token Table** (Light & Dark hex/OKLCH values + verified contrast ratios).
3. **Typography Scale & Font Stack** (sizes, line-heights, tracking, `tabular-nums` rules).
4. **Control Height, Radius & Spacing Contract**.
5. **Component Do / Don't Guardrails** (specific to the domain).
