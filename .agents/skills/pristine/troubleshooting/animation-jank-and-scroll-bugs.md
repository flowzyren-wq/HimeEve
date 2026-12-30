# Troubleshooting Animation Jank, Blurry Text & Scroll Glitches

**Difficulty:** Intermediate -> Expert  
**Modality:** `[SHOULD]`  
**Related:** [../motion/animation-principles.md](../motion/animation-principles.md), [../motion/easing-and-timing.md](../motion/easing-and-timing.md)

---

## 1. Diagnosing Sub-60fps Frame Drops

| Symptom | Underlying Browser Pipeline Cause | Surgical Fix |
|---|---|---|
| **Hovering cards lags pointer on 4K display** | Animating `box-shadow` spread (`0 20px 50px`) or `backdrop-filter: blur(24px)` repaints huge pixel areas every frame. | Keep costly shadow on a `::after` pseudo-element at `opacity: 0`, and transition **only `opacity: 0 -> 1`** (`150ms var(--ease-out)`). |
| **Theme toggle animates sluggishly across 500 nodes** | `transition: all 300ms` transitions borders, padding, backgrounds, and shadows simultaneously across every DOM element. | Remove `transition: all`; disable transitions for `1` frame during theme toggle if needed, or scope color transitions strictly to interactive controls. |
| **Mobile crash / tab reload on gallery page** | Applying `will-change: transform, opacity` permanently to 80 cards exhausts GPU texture memory (`> 400 MB` VRAM). | Delete static `will-change`; modern browsers promote active CSS transitions automatically. |
| **Page jumps upward when opening modal** | Setting `body { overflow: hidden }` removes scrollbar, shifting centered layout `7.5px` right, or `window.scrollTo(0,0)` fires via `href="#"`. | Add `scrollbar-gutter: stable` on `html` and never use `<a href="#">` for buttons! |
