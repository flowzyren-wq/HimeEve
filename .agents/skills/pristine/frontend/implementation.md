# Production Frontend Implementation Standards

Every PRISTINE implementation must behave like real, durable product software—semantic, interactive, resilient to messy real-world content, and free of fake controls.

---

## 1. Semantic HTML & Native Element Priority

Use native browser elements before reaching for ARIA-patched `<div>` soup:
- **Form Control Box-Sizing & Height Reset (Critical UA Guard):** Unstyled `<select>` and `<input>` elements default to `19px–21px` tall in Linux/Chromium user-agent stylesheets, violating WCAG 2.5.8 (`24x24px` floor). Always normalize `button, input, select, textarea { font: inherit; font-size: 1rem; min-height: 40px; }` (`>= 44px` on touch surfaces).
- **Actions** (open modal, submit form, sort column, filter list, toggle theme) -> `<button type="button">` (always set explicit `type="button"` inside or near forms so buttons don't accidentally submit!).
- **Navigation** (change URL, jump to section, external link) -> `<a href="...">`.
- **Modals / Confirmations** -> `<dialog>` with `.showModal()` (gives top-layer stacking, `::backdrop`, Escape handling, and focus management natively) or an existing accessible Radix/Aria dialog primitive.
- **Disclosures / Accordions** -> `<details>` + `<summary>` when single-item native disclosure suffices, or `aria-expanded` + `aria-controls` button pairs.
- **Data Comparisons** -> `<table>`, `<thead>`, `<th scope="col">`, `<tbody>` with `caption` or `aria-label`.

---

## 2. Content Resilience (Surviving Real Production Data)

AI-generated layouts often look clean with 2-word titles and explode on real data. Harden every component against extremes:
1. **Long Unbroken Strings:** Emails, UUIDs, webhook URLs, and German/Indonesian compound words must not blow out cards—set `min-width: 0` on flex/grid children and apply `overflow-wrap: anywhere` or single-line truncation (`white-space: nowrap; overflow: hidden; text-overflow: ellipsis` + `title` attribute where helpful).
2. **Zero, One, and Hundred Items:** Test how grids/lists render with `0` items (empty state), `1` item (must not stretch awkwardly to `100%` height/width if meant as a card—use `auto-fill` instead of `auto-fit` when cards have max width), and `50+` items (sticky headers, pagination, or scroll containment).
3. **Image & Media Fallbacks:** Always specify intrinsic `width`/`height` or `aspect-ratio` to prevent Cumulative Layout Shift (`CLS = 0`). Provide deterministic SVG, monogram, or CSS surface fallbacks if external images fail or render inside offline sandboxed viewers.

---

## 3. Environment & Preview Portability

- **Sandboxed / Offline HTML Deliverables:** When producing standalone `.html` previews or workspace artifacts that may be viewed without internet access, embed inline CSS tokens, inline crisp `<svg>` icons, and deterministic system/offline font fallbacks so zero broken images or unstyled flashes occur.
- **Dev Server & Full-Stack Proxying:** Bind dev servers to `0.0.0.0`, configure host allowlists for proxied preview domains, and use relative browser paths (`/api/...`) rather than hardcoded `http://localhost:...`.

---

## 4. Functional Integrity Mandate

Every visible interactive element on screen **must work**:
- Search input -> filters visible items live (with clear button & zero-match empty state).
- Sort / Filter tabs -> reorders or subsets real state and updates active `aria-selected` / count badges.
- Theme toggle -> switches `data-theme="light" | "dark"` cleanly across all semantic tokens.
- Settings / Form controls -> tracks dirty state, validates inputs, updates live preview or state, and provides clear save/reset feedback.
