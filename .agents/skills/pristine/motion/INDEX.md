# PRISTINE Motion, Physics & Choreography — Index

**Purpose:** Engineer purposeful, GPU-composited (`60–120fps`), vestibular-safe interface motion grounded in physical spatial origin and interaction frequency.

---

## Module Selection Matrix

| Module | Difficulty | Load When Task Involves... | Key Invariants |
|---|---|---|---|
| [animation-principles.md](animation-principles.md) | `Fundamental -> Advanced` | Deciding *whether* and *how* an element should animate | Frequency rule (`100+/day` = `0–100ms`), GPU-only `transform`/`opacity`, mandatory `prefers-reduced-motion` |
| [easing-and-timing.md](easing-and-timing.md) | `Fundamental -> Expert` | Cubic-bezier tokens, critically damped springs (`zeta=1.0`), FLIP layout transitions | `ease-out` entrances (`150–240ms`), faster exits (`100–160ms`), zero `transition: all` |
| [micro-interactions.md](micro-interactions.md) | `Intermediate -> Advanced` | Tactile buttons (`scale(0.98)`), copy-check morphs, skeletons, optimistic rows | Trigger-anchored `transform-origin`, `scale(0.96)` popover entry (never `scale(0)`) |
| [view-transitions-and-scroll-choreography.md](view-transitions-and-scroll-choreography.md) | `Advanced -> Expert` | W3C View Transitions API, CSS scroll-driven progress bars | Progressive `@supports` fallback, max `<=150ms` total stagger cap, zero scroll-jacking |

## Related Diagnostics & Tokens
- Animation Jank & Scroll Troubleshooting: [../troubleshooting/animation-jank-and-scroll-bugs.md](../troubleshooting/animation-jank-and-scroll-bugs.md)
- Motion Token Definitions (`--ease-out-expo`, `--dur-*`): [../templates/tokens/pristine-tokens.css](../templates/tokens/pristine-tokens.css)
