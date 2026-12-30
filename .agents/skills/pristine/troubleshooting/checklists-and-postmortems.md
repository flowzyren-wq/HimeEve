# Pre-Release Verification Checklists & Root-Cause Debugging Protocol

**Difficulty:** All Levels  
**Modality:** `[MUST]` before final task handoff  
**Related:** [../core/quality-control-and-evaluation.md](../core/quality-control-and-evaluation.md), [../scripts/quality_gate.py](../scripts/quality_gate.py)

---

## 1. Universal 12-Point Pre-Ship Gate (`60 Seconds`)

Run through this exact gate before presenting any UI deliverable:

- [ ] **1. Zero Horizontal Overflow:** Verified `scrollWidth <= innerWidth` at `320px`, `390px`, `768px`, and `1440px` (`overflow-x: clip`, zero `100vw`, `min-width: 0` on flex/grid children).
- [ ] **2. Contrast Verified:** Normal text `>= 4.5:1`, large text & interactive borders/focus rings `>= 3.0:1` across Light and Dark themes (`scripts/contrast_checker.py`).
- [ ] **3. Semantic & Keyboard Complete:** `<header>`, `<nav>`, `<main>`, sequential `h1..h3`, `<label>` on every input, real `<button>` (zero `<div onclick>`), visible `:focus-visible` ring.
- [ ] **4. Touch & UA Control Floor:** Interactive targets `>= 44px` mobile (`>= 24px` WCAG web floor); `<input>`/`<select>` `font-size >= 16px` on mobile and explicit `min-height`.
- [ ] **5. Zero Dead Controls:** Every visible button, tab, search box, filter, sort header, and modal trigger works—zero `href="#"` no-ops.
- [ ] **6. Complete States:** `loading`, `empty` (with recovery CTA), `error` (`What + Why + Next Action`), `disabled`, and `success` accounted for.
- [ ] **7. Token Discipline:** Colors, radii, and elevation routed through semantic CSS custom properties / theme tokens.
- [ ] **8. Typography & Numbers:** Prose `<= 70ch`; headings tightened; `font-variant-numeric: tabular-nums` on all prices, KPIs, and numeric table columns.
- [ ] **9. Motion Hygiene:** `transform`/`opacity` only, zero `transition: all`, zero card `hover:scale-105`, `@media (prefers-reduced-motion: reduce)` present.
- [ ] **10. Anti-Slop Pass:** `scripts/pristine_audit.py` returns **`ASCI >= 85/100`** (`0` `P0`, `<= 1` `HIGH`).
- [ ] **11. Humanizer Pass:** `scripts/humanize_audit.py` returns **`HNI >= 85/100`**; zero fabricated proof, zero `Lorem ipsum`, natural EN/ID microcopy.
- [ ] **12. User Intent Alignment:** Every explicit constraint from the user's prompt verified without unrequested scope bloat.

---

## 2. Five-Step Root-Cause Debugging Protocol (When Fixing Bugs)

1. **Reproduce & Measure First:** Never guess-and-pray by sprinkling `!important` or `setTimeout(..., 500)`. Inspect computed styles, bounding rects, or console logs via `visual_qa.py` / Playwright / static trace.
2. **Identify the Exact Mechanism:** Name *why* the browser or framework behaved that way (e.g., *"Flex child `min-width: auto` prevents `<pre>` from shrinking"*).
3. **Fix at the Structural Source:** Fix the flex container (`min-width: 0`), not via brittle `max-width: calc(100vw - 73px)` magic numbers.
4. **Check Adjacent States:** Verify your fix didn't break Dark Mode, `320px` mobile, RTL, or keyboard focus.
5. **Add Regression Guard:** Record or test the edge case so future edits never reintroduce it.
