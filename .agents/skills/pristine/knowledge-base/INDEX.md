# PRISTINE Structured Machine-Readable Knowledge Base — Index

**Purpose:** Deterministic JSON datasets queried by PRISTINE CLI scripts and AI Agents on demand so agents never guess contrast math, font fallback metrics, ARIA keyboard maps, or bilingual microcopy patterns.

---

## Knowledge Base Inventory

| File | Schema & Contents | Used By |
|---|---|---|
| [color-palettes-wcag.json](color-palettes-wcag.json) | 30 Light + Dark dual-polarity semantic color palettes verified via WCAG 2.x + APCA `Lc` + `OKLCH`. | `design/`, `contrast_checker.py` |
| [oklch-perceptual-ramps.json](oklch-perceptual-ramps.json) | Complete perceptual color ramp atlas (36 hues × 12 stops `50..950`) with pre-computed Hex, RGB, OKLCH, WCAG & APCA contrast against light/dark canvases. | `design/color-systems.md`, token builders |
| [fluid-scales-matrix.json](fluid-scales-matrix.json) | Pre-computed CSS `clamp()` fluid typography & spacing scales across viewport pairs and modular ratios (`1.125`..`1.414`). | `design/typography.md`, `responsive-design.md` |
| [typography-pairings.json](typography-pairings.json) | 25 open-source Display/Body/Mono pairings with zero-CLS `@font-face` metric overrides and optical tracking. | `design/typography.md` |
| [industry-archetypes.json](industry-archetypes.json) | 20 industry verticals mapped to Surface Mode, palette, typography, density, trust signals & microcopy voice. | `design/art-direction.md`, `skill_router.py` |
| [anti-slop-catalog.json](anti-slop-catalog.json) | 40 cataloged visual, structural, copy, motion, a11y, data-viz, and humanizer slop signatures + surgical repairs. | `anti-slop/`, `pristine_audit.py` |
| [humanizer-lexicon.json](humanizer-lexicon.json) | Bilingual (**English + Bahasa Indonesia**) robotic-AI -> natural-human phrase & UX microcopy dictionary. | `humanizer/`, `humanize_audit.py` |
| [aria-widget-contracts.json](aria-widget-contracts.json) | 20 W3C ARIA APG widget contracts (DOM structure, ARIA attributes, keyboard bindings, common bugs). | `accessibility/` |
| [html-aria-conformance-matrix.json](html-aria-conformance-matrix.json) | 44 HTML5 element implicit/permitted ARIA role contracts + 22 ARIA 1.3 attribute legality rules. | `accessibility/`, `frontend/implementation.md` |
| [css-diagnostic-rules.json](css-diagnostic-rules.json) | 20 high-frequency CSS layout, sticky, overflow, Safari/iOS, SSR FOUC & forced-colors bug rules. | `troubleshooting/` |
| [ux-microcopy-patterns.json](ux-microcopy-patterns.json) | Bilingual EN/ID production microcopy blueprints across empty, error, destructive, auth, billing & AI states. | `humanizer/ux-writing-and-microcopy.md` |
| [learned-patterns/validated-lessons.json](learned-patterns/validated-lessons.json) | Validated empirical engineering lessons managed safely by `scripts/knowledge_learner.py`. | `core/continuous-learning-protocol.md` |
