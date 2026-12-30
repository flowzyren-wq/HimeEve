# Component 9-State Interaction Specification Template

| State | Visual & Token Behavior | Microcopy / ARIA | Keyboard / Motion |
|---|---|---|---|
| **1. Default** | `--bg-surface`, `--border-subtle`, `--ink-primary` | Persistent `<label>` + helper | Reachable in natural DOM order |
| **2. Hover** | `@media (hover: hover)` subtle border/surface shift | — | `120ms var(--ease-out)` |
| **3. Focus-Visible** | `2px solid var(--focus-ring)` + `2px` offset | — | Instant `0ms` outline visibility |
| **4. Active / Pressed** | `transform: scale(0.985)` on buttons | — | `80ms` tactile press |
| **5. Disabled / Locked** | `opacity: 0.55`, `cursor: not-allowed` | Inline reason if RBAC-locked | `aria-disabled="true"` when tooltip needed |
| **6. Loading** | Geometry-matched skeleton or `aria-busy="true"` | `Saving rule…` | Preserve button `min-width` |
| **7. Empty** | Calm container, zero alarm colors | Specific explanation + Primary CTA | Focusable recovery button |
| **8. Error** | `--status-danger` border + icon | `What + Why + Safe State + Next Action` | `role="alert"` / focus 1st invalid field |
| **9. Success** | Polite confirmation or updated inline state | `Rule saved` (`2–4` words) | `aria-live="polite"` |
