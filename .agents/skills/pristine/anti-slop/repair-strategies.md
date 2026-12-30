# Anti-Slop Repair Strategies

Detection without disciplined repair often produces sterile, lifeless interfaces. Use these surgical transformations to replace generic AI patterns with intentional product craft **without breaking existing behavior**.

---

## 1. Visual & Surface Repairs

| Detected Tell | Surgical Repair Strategy |
|---|---|
| **`VS-01` Generic Purple/Cyan Gradient** | Replace gradient text with solid high-contrast display ink (`--ink-primary`) and achieve emphasis via **scale, weight, tight optical tracking (`-0.025em` to `-0.04em`), and layout asymmetry**. Replace gradient hero washes with a purposeful 3-tier neutral surface system (`--bg-canvas`, `--bg-surface`, `--bg-elevated`) plus one domain-grounded accent hue. |
| **`VS-02` Glassmorphism Soup** | Replace stacked translucent cards with opaque surface tokens separated by `1px` subtle borders (`--border-subtle`) or `2–4%` lightness steps. Keep translucency *only* on a sticky top bar or modal overlay if needed, with solid fallback under `@supports not (backdrop-filter: blur(1px))`. |
| **`VS-03` Neon Glows** | Replace colored `box-shadow` blurs with crisp `1px` inner/outer hairline borders and a physically grounded dual-layer shadow (`0 1px 2px rgba(0,0,0,0.06), 0 4px 12px rgba(0,0,0,0.04)`). |
| **`VS-04` 2nd-Gen Cream/Brutalist Cliché** | Re-anchor palette to the product's real industry and usage environment (e.g., cool slate/ink for developer observability, crisp clinical daylight neutral for healthcare, warm archival paper for long-form literary publishing). |
| **`VS-06` Monotonous Accent Overuse** | Enforce the **85 / 12 / 3 Allocation Rule**: `~85%` neutral surfaces & ink, `~12%` secondary structural borders/muted fills, `<= 3%` high-chroma primary accent reserved strictly for the primary CTA and active selection indicator. |

---

## 2. Layout & Component Repairs

| Detected Tell | Surgical Repair Strategy |
|---|---|
| **`LS-01` Cloned 3-Card Feature Grid** | Differentiate by **importance and data shape**: turn the #1 capability into a `2/3`-width interactive workflow preview or annotated UI specimen, and present secondary capabilities as a scannable specification list, comparison matrix, or `1/3` stacked rail. |
| **`LS-02` Assembly-Line Landing Page** | Lead with the **characteristic artifact** of the product (live query builder, interactive diff viewer, real menu/schedule, interactive pricing calculator) above or alongside a concise, concrete value proposition. |
| **`LS-03` Box-in-Box Card Disease** | Strip inner card borders and backgrounds. Group related fields with **whitespace (`24–32px` between groups, `8–12px` within groups), `1px` horizontal dividers, and section headings** rather than nested rounded boxes. |
| **`LS-04` Uniform Border Radius** | Establish a 4-step token scale (e.g., `--radius-xs: 4px` for badges/kbd, `--radius-sm: 6px` for inputs/buttons, `--radius-md: 10px` for cards/popovers, `--radius-lg: 16px` for modals) obeying concentric nesting (`R_inner = max(4px, R_outer - padding)`). |
| **`LS-05` Broken Mobile Reflow** | Replace rigid multi-column widths with `grid-template-columns: repeat(auto-fit, minmax(min(100%, 280px), 1fr))`; convert wide action toolbars into a primary action + overflow drawer on `< 640px`; ensure `overflow-x: clip` on `html, body` (never `100vw` which overflows when scrollbars appear). |
| **`LS-06` Marketing Hero in Dashboard** | Delete the decorative welcome banner. Promote actionable status summary, quick filter bar, and primary workspace table/canvas into the top `600px` of the viewport. |

---

## 3. Typography, Copy & Functional Repairs

| Detected Tell | Surgical Repair Strategy |
|---|---|
| **`TC-01` Emoji UI Icons** | Replace all functional emojis with a single cohesive stroke-aligned SVG icon set (`1.5px` or `1.75px` uniform stroke, `aria-hidden="true"` when paired with text, `aria-label` on icon-only buttons). |
| **`TC-02` Eyebrow Pill Spam** | Delete `80%+` of uppercase eyebrow pills. Let strong, specific `<h2>` headings carry the section; keep eyebrows only where hierarchical disambiguation is genuinely needed (e.g., `Step 2 of 4`). |
| **`TC-04` Fabricated Proof / Lorem Ipsum** | Remove unverified customer logos, invented percentages, and fake quotes immediately. Replace with verifiable product capabilities, transparent methodology, or clearly labelled sample datasets (`data-sample="true"`). |
| **`TC-05` Buzzword Copy** | Rewrite every headline using the **Concrete Mechanism Test**: replace *"Supercharge team synergy with AI"* with *"Triage incoming support tickets by urgency and route them in under 30 seconds."* |
| **`MF-01` Dead Buttons & Fake Inputs** | Wire real client-side state (filterable search, working tab/view switcher, interactive modal/drawer, validated form state with reset) or remove controls that have no real backing behavior. |
| **`MF-02` / `MF-03` / `MF-04` Slop Motion** | Follow the **Motion Remedial Hierarchy**: (1) Delete animation on high-frequency controls; (2) Replace `transition: all` with explicit `transition: background-color 150ms ease, border-color 150ms ease, transform 160ms cubic-bezier(0.22, 1, 0.36, 1)`; (3) Remove card `hover:scale-*`; (4) Add `@media (prefers-reduced-motion: reduce)` guard. |
