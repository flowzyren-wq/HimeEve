# Iconography, Inline SVGs, Aspect Ratios & Photographic Scrims

**Difficulty:** Fundamental -> Advanced  
**Modality:** `[SHOULD]` (`[MUST]` for `TC-01` zero-emoji chrome & `VS-08` photo contrast)  
**Related:** [../templates/icons/pristine-sprite.svg](../templates/icons/pristine-sprite.svg), [color-systems.md](color-systems.md)

---

## 1. Crisp Inline SVG Icon Discipline (`Zero Emoji Slop`)

Never use OS emoji (`🚀`, `✨`, `⚙️`, `📊`) as functional navigation, button, or KPI icons (`TC-01`). Every icon set on a screen must share **one consistent optical grammar**:
- **Canvas & Grid:** Standardize on `viewBox="0 0 24 24"` with a `2px` live-area safe margin (`20x20` live box), rendered at `16x16px` (compact badges/tables), `18x18px` (standard `36–40px` buttons), or `20x20px` (navigation rails).
- **Consistent Stroke Weight:** Pick `stroke-width="1.75"` (or `1.5` for `20–24px` icons, `2.0` for small `14–16px` icons so strokes don't look anemic!). Never mix thick solid-fill glyphs next to hairline `1px` outline icons in the same toolbar!
- **CSS Color Inheritance (`[MUST]`):** Set `fill="none" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"` and `flex-shrink: 0` so icons inherit button hover/disabled/dark-mode states automatically without separate CSS rules.

---

## 2. Responsive Imagery, Zero-CLS Aspect Ratios & Scrim Physics (`VS-08`)

1. **`[MUST]` Explicit Intrinsic Dimensions or `aspect-ratio`:** Every `<img>`, `<video>`, or poster container declares `width` + `height` attributes OR CSS `aspect-ratio: 16 / 9` (`2 / 3` cinema posters, `1 / 1` avatars) with `object-fit: cover` so layout never jumps during loading (`CLS = 0`).
2. **`[MUST]` Multi-Stop Eased Gradient Scrims Under Overlaid Text:** White text placed directly over bright regions of user photography drops to `1.2:1` contrast (`VS-08`). Never use a harsh flat `rgba(0,0,0,0.5)` box across the whole photo; apply a smooth bottom scrim over the text zone:
   ```css
   .media-card__scrim {
     background: linear-gradient(
       to top,
       rgba(9, 13, 22, 0.88) 0%,
       rgba(9, 13, 22, 0.58) 45%,
       rgba(9, 13, 22, 0.00) 100%
     );
   }
   ```
3. **Subtle Inner Border on Light Thumbnails:** Screenshots or white-background product photos vanish into white card surfaces unless given an inset hairline: `box-shadow: inset 0 0 0 1px var(--border-subtle)` (or `outline: 1px solid var(--border-subtle); outline-offset: -1px`).
