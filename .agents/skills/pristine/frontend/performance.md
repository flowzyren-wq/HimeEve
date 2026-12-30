# Frontend Performance Engineering: LCP, Zero-CLS, INP & Paint Hygiene

**Difficulty:** Intermediate -> Expert  
**Default Modality:** `[SHOULD]` (`[MUST]` for `CLS = 0` and responsive interaction)  
**Related:** [implementation.md](implementation.md), [../data-viz/realtime-telemetry-and-dashboards.md](../data-viz/realtime-telemetry-and-dashboards.md)

---

## 1. Core Web Vitals Engineering Checklist

### A. Cumulative Layout Shift (`CLS = 0.00` — `[MUST]`)
- **Images & Video:** Always set `width` + `height` attributes or CSS `aspect-ratio`.
- **Fonts:** Pair `font-display: swap` (or `optional` on operational dashboards) with metric-matched fallback `@font-face` (`size-adjust`, `ascent-override`).
- **Async Banners & Skeletons:** Reserve exact height for cookie/announcement bars or render them as non-reflowing bottom overlays; match skeleton row height to resolved row height (`44px === 44px`).
- **Scrollbar Stability:** Set `scrollbar-gutter: stable` on `html` when modals or filter results toggle vertical page overflow.

### B. Interaction to Next Paint (`INP < 200ms`, Target `< 100ms`)
- **Paint Immediate Visual Feedback Before Heavy Work:** On complex filter/tab clicks, update active tab highlight immediately (`useTransition` in React 18/19, or `await scheduler.yield?.()` / `requestAnimationFrame` boundary) before sorting 15,000 rows!
- **Content-Visibility for Long Below-the-Fold Pages:** Apply `content-visibility: auto; contain-intrinsic-size: auto 480px;` on offscreen documentation sections or heavy report cards to cut initial style/layout cost by `50–70%` without breaking native browser find-in-page (`Ctrl+F`)!

### C. Largest Contentful Paint (`LCP < 2.5s`)
- **Never lazy-load the hero LCP image!** Put `fetchpriority="high" decoding="async"` (and **omit** `loading="lazy"`) on the single above-the-fold hero visual; apply `loading="lazy"` strictly to below-the-fold media.
- **Eliminate Sequential Fetch Waterfalls:** Fire independent route data queries in parallel (`const [summary, batches] = await Promise.all([getSummary(), getBatches()])`), never sequential `await a(); await b();`.
