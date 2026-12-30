# Easing Curves, Spring Physics & Duration Mathematics

**Difficulty:** Fundamental -> Expert  
**Default Modality:** `[MUST]` whenever CSS or JS transitions/animations are used  
**Related:** [animation-principles.md](animation-principles.md), [micro-interactions.md](micro-interactions.md)

---

## 1. Fundamental: Velocity Physics by Transition Direction

Objects in the physical world do not move at constant `linear` speed, nor do responsive UI elements sluggishly accelerate from rest (`ease-in`):

| Transition Direction | Required Curve | Canonical CSS Value | Duration Budget | Why |
|---|---|---|---|---|
| **Entering Screen / Opening** (Popover, Drawer, Modal, Toast) | **Decelerate (`--ease-out`)** | `cubic-bezier(0.22, 1, 0.36, 1)` or `cubic-bezier(0.16, 1, 0.3, 1)` | `140ms – 220ms` | Starts at peak velocity on the exact frame of user click (feeling instant!), then settles gently into place. |
| **Exiting Screen / Closing** (Dismissing menu, closing modal) | **Accelerate (`--ease-in`)** | `cubic-bezier(0.4, 0, 1, 1)` | `100ms – 150ms` (`~30%` faster than enter!) | Gets out of the user's way briskly without lingering. |
| **On-Screen Repositioning / Morph** (Tab indicator, drawer resize, layout FLIP) | **Asymmetric Ease-In-Out** | `cubic-bezier(0.65, 0, 0.35, 1)` or critically damped spring | `180ms – 280ms` | Smooth departure and arrival between two persistent positions. |
| **Color / Opacity / Continuous Spinner** | **Linear / Subtle Out** | `linear` (spinners only) / `120ms ease` (hover color) | `100ms – 150ms` | Opacity has no spatial momentum; avoid bouncy overshoot on opacity! |

---

## 2. Advanced: Distance-Scaled Duration Formula & Stagger Caps

1. **Distance Scaling:** A `24px` switch thumb and a `420px` side drawer should **not** share `300ms`:
   $$T(\text{ms}) = \text{clamp}\!\left(120,\; 100 + 6.5 \sqrt{d_{\text{px}}},\; 280\right)$$
   - `16px` popover nudge -> `~126ms`
   - `80px` toast slide -> `~158ms`
   - `400px` mobile drawer -> `~230ms`
2. **Stagger Total Ceiling (`[MUST]`):** When staggering list/grid entrances on `Persuade`/`Experience` views, cap individual step delay to `25–40ms` AND **cap total stagger window across the entire group to `<= 240ms`** (`delay = min(index * 30, 210)`). Waiting `1.5 seconds` for item #15 to fade in punishes fast readers!

---

## 3. Expert: Native CSS `linear()` Critically-Damped Spring Token

Modern CSS (`Chrome 113+, Safari 17.2+, Firefox 112+`) supports sampled spring physics natively via `linear()` without any JS spring library:

```css
:root {
  /* Critically-damped snappy UI spring (zero distracting bounce, natural velocity settle) */
  --spring-snappy: linear(
    0, 0.068, 0.227 5.8%, 0.587 14.8%, 0.816 23.2%,
    0.935 31.6%, 0.985 40.5%, 1.002 51%, 1
  );
  --dur-spring: 240ms;
}
```
Always provide `--ease-out` fallback via `@supports` if targeting legacy embedded WebViews.
