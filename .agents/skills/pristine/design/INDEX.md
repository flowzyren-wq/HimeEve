# PRISTINE Visual Design, Color Science, Typography & Systems — Module Index

**Purpose:** Contextual art direction, perceptual color engineering (`OKLCH` + WCAG 2.x + APCA `Lc`), optical typography, grid composition, and W3C 3-tier token systems.

| Module | Difficulty | Modality | Load When... |
|---|---|---|---|
| [art-direction.md](art-direction.md) | Fundamental -> Expert | `[MUST]` (`Bootstrap`/`Redesign`) | Selecting domain-grounded aesthetic direction and passing the Logo-Swap Test. |
| [color-systems.md](color-systems.md) | Fundamental -> Expert | `[MUST]` | Defining Light/Dark palettes, 85/12/3 chromatic budgets, and semantic status colors. |
| [typography.md](typography.md) | Fundamental -> Expert | `[MUST]` | Pairing fonts, fluid `clamp()` scales, tracking, `tabular-nums`, and `60–68ch` measure. |
| [layout-composition.md](layout-composition.md) | Fundamental -> Advanced | `[MUST]` | Constructing grids, spacing rhythm (`4px`), proximity hierarchy, and concentric radii. |
| [design-tokens.md](design-tokens.md) | Intermediate -> Expert | `[MUST]` | Building 3-tier `primitive -> semantic -> component` CSS/Tailwind/DTCG tokens. |
| [design-systems.md](design-systems.md) | Intermediate -> Expert | `[SHOULD]` | Aligning control heights (`32/36/40/44px`), z-index layers, and authoring `DESIGN.md`. |
| [design-system-governance.md](design-system-governance.md) | Advanced -> Expert | `[SHOULD]` | Governing token taxonomy, component contracts, contribution/release policy, and system health. |
| [iconography-and-imagery.md](iconography-and-imagery.md) | Fundamental -> Advanced | `[SHOULD]` | Crafting inline SVG icons, responsive `<picture>` media, aspect ratios, and photo scrims. |
| [dark-mode-and-theming-science.md](dark-mode-and-theming-science.md) | Intermediate -> Expert | `[MUST]` (Dark UI) | Engineering OLED-safe dark surfaces, lightness elevation, and zero-FOUC theme switches. |
| [spatial-and-optical-refinement.md](spatial-and-optical-refinement.md) | Advanced -> Expert | `[OPTIONAL]` | Polishing subpixel alignment, optical icon offsets, pill padding, and Retina hairlines. |

## Related Data & Templates
- Pre-Verified Palettes & Pairings: [../knowledge-base/color-palettes-wcag.json](../knowledge-base/color-palettes-wcag.json), [../knowledge-base/typography-pairings.json](../knowledge-base/typography-pairings.json)
- Token Starter Files: [../templates/tokens/pristine-tokens.css](../templates/tokens/pristine-tokens.css)
