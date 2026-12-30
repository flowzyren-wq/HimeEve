# Navigation Topologies & Responsive Workspace Shells

**Difficulty:** Fundamental -> Advanced  
**Default Modality:** `[MUST]` for multi-screen applications  
**Related:** [../ux/information-architecture.md](../ux/information-architecture.md), [../mobile/adaptive-layouts.md](../mobile/adaptive-layouts.md)

---

## 1. Choosing the Right Shell Topology

| Destination Count & Depth | Recommended Desktop Shell | Mobile (`< 768px`) Adaptation |
|---|---|---|
| **`3–6` flat top-level views** (Marketing, Docs, Lightweight SaaS) | **Horizontal Top Header (`56–64px`)** | Top bar with primary CTA + clean slide-over menu sheet (`<dialog>`). |
| **`6–18` grouped workspace views** (B2B SaaS, Admin, Cloud Console) | **Left Vertical Sidebar (`240px`)**, collapsible to `60px` icon rail | Off-canvas drawer triggered from top-start menu button, OR `4–5` item Bottom Tab Bar + `More` sheet. |
| **Deep hierarchical docs / IDE (`50+` nodes)** | **3-Pane Layout:** Left Tree (`260px`) + Fluid Main (`min-width: 0`) + Right TOC/Inspector (`240px`) | Single-pane content + sticky sub-header `On this page` / `Files` sheet triggers. |

---

## 2. Shell Engineering Invariants (`[MUST]`)

1. **Skip Link First in DOM:** First focusable element inside `<body>` is `<a href="#main-content" class="skip-link">Skip to main content</a>`—invisible until `:focus-visible`, jumping past 20 sidebar links in 1 `Tab`.
2. **Unambiguous Active Route Indicator:** Mark active links with **`aria-current="page"`** AND at least two visual cues (font-weight `600` + subtle background pill or `3px` inline-start bar)—never color hue alone.
3. **Independent Scroll Containers Without Double Scrollbars:**
   - Either let `window` scroll naturally while `.sidebar { position: sticky; top: 0; height: 100dvh; overflow-y: auto }` sticks alongside it (best for docs & standard SaaS),
   - OR lock `height: 100dvh; overflow: hidden` on IDE/canvas shells with explicit `overflow-y: auto; min-height: 0` on `.main-pane`. Never leave two nested vertical scrollbars side-by-side (`16px + 16px` gutter waste)!
