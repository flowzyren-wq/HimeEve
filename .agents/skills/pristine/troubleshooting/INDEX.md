# PRISTINE Troubleshooting & Edge-Case Encyclopedia — Module Index

**Purpose:** Fast symptom-to-root-cause diagnosis and surgical fixes for the nastiest real-world CSS, SSR hydration, accessibility, animation, and mobile WebView bugs.

---

## Diagnostic Router

| Symptom / Failure Domain | Load This Playbook |
|---|---|
| Horizontal scrollbar (`100vw`), flex/grid blowout, broken `sticky`, clipped popovers, `z-index` wars | [css-layout-and-overflow-bugs.md](css-layout-and-overflow-bugs.md) |
| Dark-mode white flash (FOUC), React/Vue/Svelte SSR hydration error, stale closures, race conditions | [hydration-ssr-and-state-bugs.md](hydration-ssr-and-state-bugs.md) |
| Lost keyboard focus on modal close, `aria-live` silence, broken `tabindex`, `forced-colors` invisibility | [accessibility-and-focus-traps.md](accessibility-and-focus-traps.md) |
| 30fps scroll/hover jank, blurry scaled text, accordion height jump, `will-change` memory spikes | [animation-jank-and-scroll-bugs.md](animation-jank-and-scroll-bugs.md) |
| iOS Safari input auto-zoom, `100vh` bottom bar cutoff, sticky hover on touch, virtual keyboard overlap | [mobile-touch-and-webview-quirks.md](mobile-touch-and-webview-quirks.md) |
| Pre-release verification checklists by task type & systematic root-cause postmortems | [checklists-and-postmortems.md](checklists-and-postmortems.md) |

## Machine-Readable Companion
- 20+ Fast Lookup Rules: [../knowledge-base/css-diagnostic-rules.json](../knowledge-base/css-diagnostic-rules.json)
