# Troubleshooting CSS Layout, Overflow, Sticky & Stacking Bugs

**Difficulty:** Intermediate -> Expert  
**Modality:** `[MUST]` when debugging visual/responsive defects  
**Related:** [../frontend/responsive-design.md](../frontend/responsive-design.md), [../knowledge-base/css-diagnostic-rules.json](../knowledge-base/css-diagnostic-rules.json)

---

## Bug 1 — Mysterious Horizontal Page Scrollbar (`scrollWidth > innerWidth`)

### Rapid Isolate Snippet (Run in DevTools / Playwright `page.evaluate`)
```js
(() => {
  const vw = document.documentElement.clientWidth;
  return [...document.querySelectorAll('*')]
    .filter(el => el.getBoundingClientRect().right > vw + 0.5 || el.getBoundingClientRect().left < -0.5)
    .map(el => ({ tag: el.tagName, cls: el.className, right: Math.round(el.getBoundingClientRect().right), vw }));
})();
```
### Four Most Common Culprits & Exact Fixes
1. **`width: 100vw` on Hero/Footer:** `100vw` includes the `15px` vertical scrollbar width! -> Change to `width: 100%`.
2. **Flex/Grid Child Refusing to Shrink:** A `<pre>`, long email, or chart sits inside `.grid-col` without `min-width: 0`. -> Add `min-width: 0` on the grid/flex item! (`1fr` in CSS Grid means `minmax(auto, 1fr)`, NOT `minmax(0, 1fr)`!).
3. **Negative Horizontal Margins or Unclipped Decorative Blurs:** Off-canvas glow blobs (`right: -120px`) push document scroll width. -> Apply `overflow-x: clip` on `html, body` or the section wrapper.
4. **Fixed `min-width: 600px` on Table/Card Without Scroll Wrapper:** Wrap wide `<table>` in `<div class="table-scroll" style="overflow-x: auto; max-width: 100%">` or switch `<= 4`-column tables to native `100%` fit on mobile.

---

## Bug 2 — `position: sticky` Silently Stops Working

Check every ancestor up to `<html>` for these three sticky-killers:
1. **Ancestor `overflow: hidden | auto | scroll`:** Even `overflow-x: hidden` implicitly computes `overflow-y: auto` per CSS spec, turning that wrapper into the scroll container! **Fix:** Replace `overflow-x: hidden` with **`overflow-x: clip`**.
2. **Flex/Grid Alignment Stretch (`align-items: stretch`):** If a sticky sidebar in a flex row stretches to `100%` of the main column's height, it already equals the container height and has zero room to slide! **Fix:** Add **`align-self: flex-start`** on the sticky child.
3. **Missing Threshold Offset:** `position: sticky` does nothing without at least one inset (`top: 0` or `inset-block-start: 16px`).

---

## Bug 3 — `position: fixed` Trapped Inside a Card & `z-index` Inversion

- **Symptom:** A `position: fixed; inset: 0; z-index: 9999` modal only covers a `300x200` card instead of the full browser window!
- **Root Cause:** Per the CSS Transforms & Filter Effects specs, **any ancestor with `transform != none`, `filter != none`, `backdrop-filter != none`, `perspective != none`, or `contain: paint/layout`** becomes the containing block for `position: fixed` descendants!
- **Permanent Fix:** Use browser **Top Layer** (`<dialog>.showModal()` or `popover="auto"`), or portal overlays directly to `document.body` outside transformed containers.
