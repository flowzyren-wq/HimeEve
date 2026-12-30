# Troubleshooting Mobile Safari, Android Chrome & WebView Quirks

**Difficulty:** Intermediate -> Expert  
**Modality:** `[MUST]` for responsive web & hybrid mobile views  
**Related:** [../mobile/pwa-offline-and-mobile-web.md](../mobile/pwa-offline-and-mobile-web.md), [../frontend/responsive-design.md](../frontend/responsive-design.md)

---

## Top 6 Real-Device Mobile Bugs & Definitive Fixes

1. **iPhone Safari Zooms In on Form Focus (And Doesn't Zoom Back Out):**
   - *Cause:* Computed `font-size` on `<input>`, `<select>`, or `<textarea>` is `< 16px` (e.g., Tailwind `text-sm` = `14px`). Never disable pinch-zoom (`maximum-scale=1, user-scalable=no` violates WCAG 1.4.4!).
   - *Fix:* Use `text-base sm:text-sm` (`16px` on `<640px`, `14px` on desktop pointer screens).
2. **Sticky Bottom Checkout Bar Covered by iPhone Home Indicator or Dynamic Toolbar:**
   - *Fix:* `min-height: 100dvh` on shell + `padding-bottom: max(16px, env(safe-area-inset-bottom))` on sticky bottom bars + `viewport-fit=cover` in `<meta name="viewport">`.
3. **Blue Tap Highlight Flash & Double-Tap Zoom Delay on Custom Controls:**
   - *Fix:* Set `touch-action: manipulation; -webkit-tap-highlight-color: transparent;` on `<button>` and interactive controls (while keeping explicit `:active` visual feedback!).
4. **Sticky `:hover` Ghost State After Tapping a Filter Button:**
   - *Fix:* Scope hover styles inside `@media (hover: hover) and (pointer: fine)`.
5. **Virtual Keyboard Hides Focused Bottom Input Inside Fixed Sheet:**
   - *Fix:* Listen to `window.visualViewport?.addEventListener('resize', ...)` or call `input.scrollIntoView({ block: 'center', behavior: 'smooth' })` on focus after `100ms` keyboard animation.
6. **Horizontal Swipe Carousel Blocks Vertical Page Scrolling:**
   - *Fix:* Set `touch-action: pan-y pinch-zoom` or native CSS `overflow-x: auto; scroll-snap-type: x mandatory` rather than intercepting `touchmove` with `e.preventDefault()` unconditionally!
