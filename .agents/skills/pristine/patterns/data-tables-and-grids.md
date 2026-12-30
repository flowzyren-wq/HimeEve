# Enterprise Data Tables & Interactive Grids Architecture

**Difficulty:** Fundamental -> Expert  
**Default Modality:** `[MUST]` for tabular views  
**Related:** [../core/decision-framework.md](../core/decision-framework.md), [../templates/components/data-table-accessible.tsx](../templates/components/data-table-accessible.tsx)

---

## 1. Fundamental: Alignment, Typography & Visual Calm

Most AI-generated tables fail basic typographic scanning because every column is center-aligned or left-aligned indiscriminately with jittering proportional digits:

| Column Data Type | Horizontal Alignment (`[MUST]`) | Typography Rule | Formatting Example |
|---|---|---|---|
| **Text, Names, Descriptions, Badges** | **Start (`text-align: start`)** | Normal weight (`500` on primary identifier) | `PT Sinar Logistik` |
| **Currency, Quantities, Percentages, Latency** | **End (`text-align: end`)** — both `<th>` AND `<td>`! | `font-variant-numeric: tabular-nums` | `Rp 14.250.000` / `142.8 ms` |
| **Fixed-Length Codes, Dates, Hashes, IPs** | **Start (`text-align: start`)** | `tabular-nums` or monospace (`--font-mono`) | `2026-12-11 14:05` / `INV-0094` |
| **Row Actions (`...` menu / Edit)** | **End (`text-align: end`)**, fixed narrow width | Icon button `>= 32x32px` desktop / `44x44px` touch | `aria-label="Actions for INV-0094"` |

### Visual Restraint Rules
- **Horizontal hairlines only (`border-bottom: 1px solid var(--border-subtle)`)** by default; omit vertical cell borders unless building a spreadsheet editor (`8+` numeric columns).
- **Avoid heavy zebra striping:** High-contrast alternating grey rows create visual vibration ("barber-pole effect"). Prefer clean uniform surfaces with subtle row hover (`background: var(--bg-subtle)`).

---

## 2. Intermediate: Accessible Sorting, Filtering & Bulk Selection

1. **Sortable Column Headers (`[MUST]`):**
   - Never attach `onClick` directly to `<th>`! Put a `<button type="button" class="th-sort-btn">` inside `<th scope="col" aria-sort="ascending | descending | none">`.
   - Keep sort indicator space reserved (`width: 16px`) even on unsorted columns so clicking to sort doesn't shift header text horizontally!
2. **Tri-State Bulk Selection + Floating Action Bar:**
   - Header "Select all" checkbox sets `inputEl.indeterminate = selectedCount > 0 && selectedCount < totalVisible` (`aria-checked="mixed"`).
   - When `selectedCount > 0`, reveal a contextual **Bulk Action Bar** (`24 selected · [Export CSV] [Mark paid] [Clear selection]`) anchored cleanly without shifting table row vertical positions!
3. **Filter Bar Hygiene:**
   - Persist active search, status, sort, and page in URL query parameters (`?q=...&status=overdue&sort=amount_desc`).
   - Show active filter count and a 1-click **`Reset filters`** button whenever `activeFilterCount > 0`.

---

## 3. Advanced: Sticky Headers, Pinned Columns & Scroll Shadows

When a wide table (`>= 6` columns) scrolls horizontally inside `.table-scroll { overflow-x: auto }`:
- Pin the primary identifier column (`position: sticky; inset-inline-start: 0; background: var(--bg-surface); z-index: 2`) so scrolling right to column 9 never hides *which* customer row you're reading!
- Use pure CSS `background-attachment: local, local, scroll, scroll` scroll shadows (or IntersectionObserver edge sentinels) to display a subtle `1px` elevation shadow on the pinned column **only** when horizontally scrolled (`scrollLeft > 0`).

---

## 4. Expert: Virtualizing 50,000+ Rows Without Breaking Accessibility

- **Threshold:** Only virtualize above `~250` simultaneous rows (`[OPTIONAL]`).
- **`[MUST]` Explicit ARIA Indices on Virtualized DOM:** Because offscreen rows are unmounted from the DOM, screen readers will falsely announce *"Row 3 of 18"* instead of *"Row 4,210 of 50,000"* unless you set:
  - `aria-rowcount={totalRows}` on `<table>` / `[role="grid"]`
  - `aria-rowindex={absoluteIndex + 1}` on every rendered `<tr>`!
- Maintain fixed or measured row heights in an offset prefix-sum array so scrollbar thumb size remains stable without jumpiness.
