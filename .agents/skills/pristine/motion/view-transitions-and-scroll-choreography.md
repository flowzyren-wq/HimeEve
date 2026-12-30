# View Transitions API, FLIP Continuity & Scroll Choreography

**Difficulty:** Advanced -> Expert  
**Modality:** `[OPTIONAL]` (Use for spatial continuity or `Experience`/`Persuade` storytelling; skip on `100+/day` `Operate` actions)  
**Related:** [animation-principles.md](animation-principles.md), [../troubleshooting/animation-jank-and-scroll-bugs.md](../troubleshooting/animation-jank-and-scroll-bugs.md)

---

## 1. Progressive View Transitions API (`document.startViewTransition`)

When morphing a card thumbnail into a detail header or cross-fading filtered gallery states, wrap DOM updates with graceful fallback and reduced-motion protection:

```ts
export function transitionDOM(mutate: () => void): void {
  const reduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  if (reduced || typeof document.startViewTransition !== "function") {
    mutate();
    return;
  }
  document.startViewTransition(() => {
    mutate();
  });
}
```
Assign unique `view-transition-name: poster-${id}` **only** to the actively clicked element right before calling `startViewTransition` (and clear afterward) rather than statically naming 200 list items!

---

## 2. Scroll-Driven Restraint Rules

- **Never hijack native scroll velocity (`scroll-jacking` via `wheel` `preventDefault()` is strictly banned!).** Native trackpad and touch inertia must remain 100% responsive.
- Prefer compositor-thread CSS `animation-timeline: view()` over main-thread `scroll` event listeners when supported via `@supports (animation-timeline: view())`.
- Never hide critical above-the-fold text at `opacity: 0` waiting for JS scroll observers—if JS fails or delays, the page looks completely blank!
