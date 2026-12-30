# Micro-Interactions, Choreography & Reduced Motion

High-craft micro-interactions confirm user actions without calling attention to themselves.

---

## 1. High-Value Micro-Interaction Recipes

### 1. Tactile Button Press & Pending State
- **Hover (`@media (hover: hover)`):** Subtle luminance shift on fill/border in `120ms`.
- **Active (`:active:not(:disabled)`):** `transform: scale(0.985)` in `75ms`—never scale *up* on hover.
- **Async Submit:** Lock button dimensions (`min-width`), swap icon or crossfade label to spinner + `"Saving…"`, set `aria-busy="true"`, and transition smoothly to `"Saved"` before returning to rest.

### 2. Copy-to-Clipboard Feedback
- Crossfade clipboard SVG (`scale(0.85)`, `opacity: 0`) into checkmark SVG (`scale(1)`, `opacity: 1`) over `150ms var(--ease-out-Quint)`, paired with an accessible `aria-live="polite"` announcement (`"Copied API key"`), reverting cleanly after `1800ms`.

### 3. Trigger-Anchored Popovers & Menus
- Offset initial entrance by only `4px–6px` (`translateY(-4px) scale(0.97)` -> `translateY(0) scale(1)`), with `transform-origin` matching the anchor edge (`top left` for bottom-start dropdowns). Large `24px` fly-ins feel disconnected from their trigger.

### 4. Toast & Notification Stacking
- Slide in from viewport edge (`transform: translateY(12px)`, `opacity: 0` -> `0, 1` in `200ms`), pause auto-dismiss timers on `:hover` and `:focus-within`, and allow instant keyboard/button dismissal.

---

## 2.Mandatory `prefers-reduced-motion` Pattern

Never simply delete all visual feedback for reduced-motion users; **replace movement with calm state clarity**:

```css
@media (prefers-reduced-motion: reduce) {
  *, *::before, *::after {
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
    scroll-behavior: auto !important;
  }

  /* Preserve non-vestibular color/opacity feedback at fast duration */
  button, a, input, [role="tab"], dialog {
    transition-property: background-color, border-color, color, opacity, box-shadow !important;
    transition-duration: 120ms !important;
  }
}
```

---

## 3. Library Selection Guardrail

- **CSS Transitions / `@starting-style` / View Transitions API:** Default first choice for `90%` of web UI states—zero JS bundle cost, hardware composited, natively interruptible.
- **Motion (`motion/react`):** Use when exit animations on unmounting React nodes (`AnimatePresence`), shared-layout indicator morphs (`layoutId`), or drag gestures are needed and `motion`/`framer-motion` fits the repo.
- **GSAP (`gsap` + `@gsap/react`):** Use *only* when multi-step timeline sequencing, SVG path morphing, or `ScrollTrigger` scrubbing is required—always wrap in `useGSAP(() => { ... }, { scope })` and `gsap.matchMedia()` for automatic cleanup and reduced-motion compliance.
