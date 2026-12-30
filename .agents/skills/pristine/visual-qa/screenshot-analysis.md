# Screenshot & Reference Visual Analysis Protocol

When a user supplies a screenshot, Figma export, photograph, or live reference URL, PRISTINE decomposes it systematically into a **measured design specification** before writing code—using `scripts/pixel_diff.py --analyze <image>` when image files exist.

---

## 1. The 10-Step Reference Decomposition Workflow

1. **Overall Art Direction & Surface Mode:** State the visual archetype (e.g., *High-Density Dark Observability*, *Warm Editorial Split*), polarity (Light vs Dark), and primary emotional/functional intent in 1–2 sentences.
2. **Visual Hierarchy & Scan Path:** Rank focal layers (`#1` entry anchor -> `#2` primary control/metric -> `#3` supporting navigation/context -> `#4` quiet chrome).
3. **Proportional Layout Geometry:** Measure container ratios (`sidebar : canvas`, `hero copy : specimen`, outer margin `%` of viewport width, column count, and gutter ratio).
4. **Typography Inspection:** Identify font classification (geometric grotesque, humanist sans, high-contrast serif, monospace), approximate scale ratio (`H1 : H2 : Body : Meta`), weight distribution, capitalization rules, and tracking character.
5. **Spatial Rhythm & Density:** Estimate base unit (`4px` vs `8px`), internal card padding, vertical section cadence, and row height (`compact 32px` vs `relaxed 52px`).
6. **Color Distribution & Polarity:** Run `python3 scripts/pixel_diff.py --analyze <ref.png>` to extract dominant surface hexes, ink contrast steps, and accent coverage percentage (`e.g., 88% dark slate neutrals, 9% cool borders/text, 3% emerald accent`).
7. **Borders, Radii & Elevation:** Inspect whether separation comes from `1px` hairlines, tonal container shifts, or ambient drop shadows, and estimate corner radius family (`0px`, `4–6px`, `10–12px`, `pill`).
8. **Component Relationships & Affordances:** Catalog interactive primitives (segmented controls, filter chips, sticky headers, command bar, inline sparklines) and how active vs inactive states differ visually.
9. **Content & Imagery Role:** Note whether visuals are product UI specimens, technical diagrams, editorial photography, or data visualizations.
10. **Design Token & Spec Translation:** Emit a clean CSS custom-property / token specification + ASCII structural map ready for Phase 6 Implementation.

---

## 2. Ethical & Intellectual Property Boundary

- **Design Understanding vs Proprietary Cloning:** Distinguish between (a) *reproducing a user's own Figma mock / screenshot of their app* (aim for high structural and visual fidelity) and (b) *taking inspiration from a third-party reference site* ("make my analytics app feel as crisp as Linear").
- When referencing a third-party product for taste inspiration, **extract structural principles, density, contrast ratios, and token discipline**—never copy proprietary logos, trademarked wordmarks, copyrighted illustrations, or verbatim marketing copy.
- **Measurement Honesty:** Explicitly label values extracted via `pixel_diff.py` / DevTools DOM inspection as **Measured**, and values inferred visually from a compressed screenshot (such as exact webfont name or CSS box-shadow spread) as **Estimated**.
