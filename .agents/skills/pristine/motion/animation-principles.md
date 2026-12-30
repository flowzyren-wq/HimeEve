# Motion Design Principles & Frequency Calibration

Motion in PRISTINE communicates **spatial origin, causal feedback, and state continuity**. Unmotivated movement degrades speed and signals generic AI generation.

---

## 1. The Frequency x Surface Gate (Decide *Whether* to Animate First)

Before adding any animation, evaluate how frequently a user triggers the interaction:

| Usage Frequency | Examples | Motion Decision |
|---|---|---|
| **Ultra-High (`100+ / day`) or Keyboard-Triggered** | Command palette (`⌘K`), table row selection, tab switching in an IDE/dashboard, keyboard navigation | **`0ms` spatial movement** (instant state snap, or `<= 80ms` subtle background/opacity shift). Never delay power users. |
| **Moderate (`5–30 / day`)** | Dropdown menu, slide-over inspector drawer, filter popover, modal dialog, toast notification | **Crisp, interruptible `140–220ms` transition** anchored to the trigger's physical origin. |
| **Low / Milestone (`<= 1 / session`)** | Hero first-load reveal, onboarding completion, empty-to-populated workspace transition, `Experience` showcase | **Purposeful choreographed moment (`240–420ms`)** with subtle `35–60ms` non-uniform stagger (max `4–5` staggered items, capped at `<= 500ms` total). |

---

## 2. Surface-Mode Motion Calibration

- **`Operate` (SaaS, Dashboards, Productivity):** Prioritize speed, interruptibility, and restraint. Zero scroll-jacking, zero continuous ambient floating loops, zero decorative bounces.
- **`Read` (Docs, Editorial):** Near-zero UI motion; smooth anchor scrolling (`scroll-behavior: smooth` gated by `no-preference`) and instant search/TOC feedback.
- **`Persuade` / `Experience` (Marketing, Cinema, Hardware):** Allow **1 hero entrance** + **1–2 signature interactive/scroll moments** (using native CSS View/Scroll Timelines, Motion/Framer Motion, or GSAP `useGSAP` + `gsap.matchMedia()` when already in stack or warranted by brief).

---

## 3. The 9-Step Motion Remedial Hierarchy

When auditing or fixing imperfect motion, prefer earlier interventions over complex rewrites:
1. **Delete** animations on keyboard shortcuts and `100+/day` actions.
2. **Eliminate `transition: all`** — explicitly list animated properties (`transform`, `opacity`, `background-color`, `border-color`).
3. **Swap `ease-in` -> `ease-out`** on any user-triggered UI entrance.
4. **Replace `scale(0)` -> `scale(0.96)` + `opacity: 0`** — physical objects never materialize from a `0px` singularity.
5. **Anchor `transform-origin`** to the trigger button/edge (`top left`, `bottom center`, or dynamic CSS variable), never default `center` on anchored popovers.
6. **Make interruptible** — prefer CSS `transition` or physics springs over rigid `@keyframes` on rapidly toggled states so mid-flight reversals stay smooth.
7. **Move off main-thread layout** — replace animated `width`/`height`/`top`/`left`/`margin` with `transform`/`opacity` (or `grid-template-rows: 0fr -> 1fr` solely for accordions).
8. **Use asymmetric enter/exit timing** — exits (`120–150ms`) run `~25–35%` faster than entrances (`180–220ms`) so closing UI gets out of the user's way immediately.
9. **Honor `prefers-reduced-motion: reduce`** — strip spatial translation, zoom, parallax, and auto-loops while **preserving** crisp `opacity` / `color` state feedback so hierarchy is not lost.
