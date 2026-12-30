# Information Architecture & Navigation Systems

Information architecture determines whether users always know **where they are, what they can do here, and where they can go next**.

---

## 1. Navigation Topology Selection Matrix

Choose the shell architecture from item count, hierarchy depth, and platform:

| Product Shape | Desktop Pattern | Mobile / Compact Pattern | Anti-Pattern to Avoid |
|---|---|---|---|
| **Marketing / Editorial (`4–6` top routes)** | Sticky horizontal top bar (`56–64px`) + clear right-aligned primary CTA | Top bar with wordmark + primary CTA + clean full-height sheet menu | Hamburger menu on desktop (`1024px+`) hiding core links |
| **SaaS Workspace (`6–15` routes + workspace switcher)** | Left vertical navigation rail (`220–256px`, collapsible to `64px` icon rail with tooltips) | Bottom tab bar (`4–5` core destinations) + `"More"` sheet or top workspace switcher | Stacking 2 horizontal navbars + 2 sidebars simultaneously |
| **Complex Settings / Docs (`15–60` items)** | Categorized left sub-nav (`220px`) + sticky search/filter (`⌘K` / `/`) + anchor spy | Master-detail drill-down list with sticky back header | 14 horizontal tabs wrapping onto 3 rows or scrolling off-screen |
| **Focused Transactional Flow (Checkout, Onboarding)** | Minimal distraction-free header (Logo + Step progress `Step 2 of 3` + `Save & Exit`) | Same compact header + sticky bottom primary action bar | Full marketing mega-menu inside a payment flow |

---

## 2. State-in-URL & Deep-Linkable Views

In web applications, **navigation state belongs in the URL** whenever practical:
- Active tab (`?tab=security`), search query (`?q=invoice`), sort order (`?sort=amount_desc`), pagination, and selected detail drawer (`?item=inv_204`) should reflect in URL search params or routes when the framework supports it, or maintain deterministic back/reset behavior in standalone prototypes.
- Always display a visible **"Clear filters"** action alongside filtered result counts (`Showing 4 of 128 deployments`).

---

## 3. Scannable Content Grouping & Landmarks

1. **Semantic HTML5 Landmarks:** Every full screen requires `<header>`, `<nav aria-label="...">`, `<main id="main-content">`, and (where applicable) `<aside>` / `<footer>`, plus a visually hidden-until-focused **Skip to main content** link at top of DOM.
2. **Heading Outline Integrity:** Exactly one `<h1>` naming the current screen/subject, followed by logical `<h2>` -> `<h3>` nesting without skipping levels for visual sizing (style size via CSS classes, not wrong `<h*>` tags).
3. **Table & List Scannability:** Left-align text/names/statuses; **right-align numeric amounts, durations, and percentages** (matching right-aligned `<th>` headers) with `tabular-nums` so magnitude comparison is instantaneous.
