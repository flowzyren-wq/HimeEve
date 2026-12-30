# PRISTINE Accessibility & Assistive Engineering — Index

**Purpose:** Enforce WCAG 2.2 Level AA, APCA perceptual contrast, keyboard focus choreography, screen-reader live regions, forced-colors resilience, and W3C ARIA 1.3 widget conformance across every generated interface.

---

## Module Selection Matrix

| Module | Difficulty | Load When Task Involves... | Key Invariants |
|---|---|---|---|
| [accessibility-checklist.md](accessibility-checklist.md) | `Fundamental -> Advanced` | Auditing or shipping any web/mobile screen | `>=4.5:1` text, `>=3.0:1` UI controls, `24x24px` min target (`44px` default), `:focus-visible`, `320px` reflow |
| [keyboard-focus-and-roving-tabindex.md](keyboard-focus-and-roving-tabindex.md) | `Intermediate -> Expert` | Modals, drawers, tabs, menus, toolbars, data grids | Single `tabindex="0"` roving stop, `inert` background locking, focus restoration to trigger |
| [aria-apg-widget-patterns.md](aria-apg-widget-patterns.md) | `Advanced -> Expert` | Custom comboboxes, accordions, switches, treeviews, live toasts | Native HTML first; strict `role` + `aria-expanded` + `aria-controls` + `aria-live="polite"` contracts |
| [screen-readers-and-forced-colors.md](screen-readers-and-forced-colors.md) | `Intermediate -> Expert` | Dynamic async announcements, icon-only controls, Windows High Contrast | Pre-mounted `aria-live` containers, `.sr-only` clip-path, `outline: 2px solid transparent` fallback |

## Machine-Readable Companions & CLI Verifiers
- 20 W3C ARIA APG Widget Contracts: [../knowledge-base/aria-widget-contracts.json](../knowledge-base/aria-widget-contracts.json)
- HTML5-to-ARIA 1.3 Role & Attribute Conformance Matrix: [../knowledge-base/html-aria-conformance-matrix.json](../knowledge-base/html-aria-conformance-matrix.json)
- Automated Contrast & OKLCH/APCA Verifier: [../scripts/contrast_checker.py](../scripts/contrast_checker.py)
- Headless Accessibility & Target Auditor: [../scripts/visual_qa.py](../scripts/visual_qa.py)
