# Advanced Art Direction & Visual Taste

Art direction precedes component selection. Before writing a single CSS rule, anchor the visual language in **what the product actually does, who uses it, and the environment in which it is used**.

---

## 1. Pre-Design Identity Calibration (5 Questions)

1. **Category & Environment:** Is this used in a bright hospital hallway, a dark living-room TV/home theater, a multi-monitor trading desk for 8 hours/day, or a 45-second mobile checkout?
2. **Surface Mode:** `Persuade` (landing/launch), `Operate` (daily tool/dashboard), `Read` (docs/editorial), or `Experience` (media/showcase)?
3. **Brand Voice Axes:**
   - *Temperature:* Cool clinical precision <-> Warm human tactility
   - *Density:* Airy gallery quietude <-> High-bandwidth cockpit density
   - *Geometry:* Sharp architectural hairlines (`0–4px`) <-> Soft organic friendliness (`10–16px`)
4. **Characteristic Artifact:** What is the single most authentic object in this product's world (a SQL trace timeline, an acoustic waveform, a linen swatch, a flight boarding pass)? Put *that* artifact center stage instead of stock illustrations.
5. **Anti-Cliché Check:** What do 90% of AI-generated pages in this niche default to? Explicitly avoid that default unless brand assets mandate it.

---

## 2. Contextual Visual Direction Catalog (13 Archetypes)

Select **one coherent direction** (or a deliberate 80/20 blend of two compatible directions). Never force a style onto an incompatible product.

| Direction | Core Signature | Best-Fit Products | Avoid When |
|---|---|---|---|
| **1. Precision SaaS / Contemporary Product** | Crisp `1px` neutral borders, subtle multi-step surface grays, compact `13–14px` UI grotesque, restrained single semantic accent, keyboard-first affordances. | DevTools, B2B workflows, issue trackers, cloud consoles. | Luxury hospitality, kids' learning, cinema streaming. |
| **2. High-Density Operational Dashboard** | Zero hero fluff, `32–36px` table rows, `tabular-nums` monospaced metrics, subdued chrome so status anomalies (`amber`/`red`) pop instantly. | Observability, fintech/trading, logistics, analytics. | Consumer marketing pages, narrative storytelling. |
| **3. Premium Editorial** | High-contrast display serif paired with clean grotesque body, generous asymmetrical margins, hairline horizontal rules, documentary photography with captions. | Journalism, research institutes, legal/advisory firms, literary platforms. | Dense CRUD admin panels or mobile utility widgets. |
| **4. Modern Minimalism** | Strong figure-ground contrast, disciplined monochrome + 1 quiet earth/mineral accent, zero decorative cards, typography and proportion carry all hierarchy. | Architecture studios, industrial hardware, premium productivity apps. | Multi-faceted marketplaces needing dense category cues. |
| **5. Swiss / International Typographic** | Explicit modular grid lines, flush-left ragged-right discipline, mathematical type scale, objective index numbering (`01`, `02`), bold primary color blocks. | Design conferences, cultural museums, technical specifications, data reports. | Cozy community apps or soft wellness brands. |
| **6. Japanese-Inspired (*Ma* & Tactile Precision)** | Intentional asymmetric negative space (*ma*), muted natural paper/stone/ink tones, vertical/horizontal rhythm contrast, quiet micro-transitions, zero visual shouting. | Tea/craft commerce, mindfulness, stationery, boutique hospitality, reading tools. | Urgent real-time incident response consoles. |
| **7. Neo-Brutalism (Disciplined)** | Unblurred `1.5–2px` ink borders, hard offset shadows (`3px 3px 0 var(--ink)`), honest raw controls, high-contrast tactile surfaces (verified `>=4.5:1`). | Indie creator tools, youth music/zine platforms, bold developer launches. | Enterprise banking, clinical healthcare, elderly-focused services. |
| **8. High-End Entertainment & Media** | Content artwork dominates (`80%+` visual weight), dark obsidian canvas (`#090B10`), ambient edge-sampled lighting, horizontal rail choreography, crisp focus rings for TV/keyboard. | Streaming video/audio, game launchers, photography showcases. | Text-heavy forms, accounting, documentation. |
| **9. Cinematic Interface** | Widescreen `16:9`/`21:9` framing, deep tonal vignette with guaranteed text legibility scrims, restrained typographic overlays, slow deliberate camera-like easing (`320–450ms`). | Film studios, hardware flagship reveals, automotive configurators. | Everyday high-frequency CRUD workflows (`Operate`). |
| **10. Experimental Spatial / Interactive Canvas** | Non-linear pan/zoom canvas, spatial clusters, contextual floating HUD inspector, physics-backed direct manipulation. | Node editors, moodboards, generative audio/design tools. | Standard e-commerce checkout or compliance forms. |
| **11. Native Android (Material 3 Expressive)** | Dynamic tonal surface containers (`surfaceContainerLow..High`), expressive shape morphing on active state, bottom bar / navigation rail, `48dp` targets. | Native Kotlin/Compose Android apps, phone/foldable/tablet tools. | iOS-native apps or editorial web publications. |
| **12. Native iOS (Apple HIG)** | Crisp SF typographic hierarchy, system background groupings, native navigation bar + large title collapse, bottom tab bar + sheets, restrained system materials. | SwiftUI / UIKit iPhone & iPad applications. | Android-first Material apps or dense desktop web tables. |
| **13. Custom Brand-Driven** | Derived directly from existing user brand tokens, logo geometry, custom typefaces, and domain photography. | Any established company with an existing `DESIGN.md`, Figma tokens, or CSS theme. | Never override supplied brand identity with personal AI preferences. |

---

## 3. The Art Direction Brief (Emit Internally in Phase 4)

Before coding, lock these 5 decisions:
1. **Archetype & Surface Mode:** e.g., *Swiss Precision + `Operate` Mode*
2. **Surface & Ink Polarity:** Light-first, Dark-first, or Dual-Theme with exact canvas/surface hex/OKLCH values.
3. **Typography Roles:** Display face, UI/Body face, Data/Mono face + modular scale ratio.
4. **Spatial Signature:** Container grid, border treatment (`1px solid` vs tonal shift), radius family (`sharp 2–4px` vs `balanced 6–10px` vs `organic 12–16px`).
5. **Focal Moment:** The single signature interactive or visual element that anchors memory.
