# Responsive SVG, HiDPI Canvas & Interactive Chart Engineering

**Difficulty:** Intermediate -> Expert  
**Default Modality:** `[SHOULD]`  
**Related:** [realtime-telemetry-and-dashboards.md](realtime-telemetry-and-dashboards.md), [../frontend/performance.md](../frontend/performance.md)

---

## 1. Choosing the Rendering Engine by Data Cardinality

| Data Volume | Recommended Renderer | Why |
|---|---|---|
| **`<= 1,500` marks** (95% of product dashboards!) | **Semantic Inline `<svg>`** | Crisp vector scaling at any zoom, CSS token styling (`stroke: var(--accent-primary)`), native DOM focus/hover, SSR-compatible, zero JS bundle bloat! |
| **`1,500 – 50,000` points** (dense scatter, multi-year intraday) | **HTML5 `<canvas>` (2D Context)** | Avoids 20,000 DOM nodes slowing style recalculation while rendering in `< 4ms` per frame. |
| **`50,000 – 2,000,000+` points** (scientific, LiDAR, order-book heatmaps) | **WebGL2 / WebGPU** + GPU instanced buffers | Hardware-accelerated vertex shaders maintain 60fps pan/zoom. |

---

## 2. Preventing Stretched Text in Responsive `<svg>` (`[MUST]`)

Setting `viewBox="0 0 800 240" preserveAspectRatio="none"` on an `<svg>` that also contains `<text>` axis labels **horizontally squashes and distorts the font** on mobile (`320px`)!
- **Correct Pattern:** Either measure container width via `ResizeObserver` to compute exact SVG pixel coordinates while keeping `<text>` at crisp `12px` CSS pixels, OR render axis labels in clean HTML Flexbox/Grid rails around a pure-geometry `<svg preserveAspectRatio="none">` plot area (`vector-effect="non-scaling-stroke"` on `<path>` so stroke width stays a crisp `2px` across all aspect ratios!).

```html
<!-- Crisp Distortion-Free Hybrid HTML Axis + Non-Scaling SVG Plot -->
<figure class="chart-card">
  <figcaption class="chart-header">
    <span class="chart-title">P95 Checkout Latency (ms)</span>
    <span class="chart-summary tabular">Current: 138 ms (-14% vs 7d avg)</span>
  </figcaption>
  <div class="chart-stage">
    <div class="y-axis tabular" aria-hidden="true">
      <span>250</span><span>125</span><span>0</span>
    </div>
    <svg viewBox="0 0 100 100" preserveAspectRatio="none" role="img" aria-label="P95 latency decreased from 182ms to 138ms over 7 days">
      <polyline
        fill="none"
        stroke="var(--accent-primary)"
        stroke-width="2"
        vector-effect="non-scaling-stroke"
        points="0,27 16,31 33,22 50,38 66,42 83,41 100,45"
      />
    </svg>
  </div>
</figure>
```

---

## 3. HiDPI `<canvas>` & Viewport-Clamped Crosshair Tooltips

- **`[MUST]` Multiply Canvas Backing Store by `window.devicePixelRatio`:** Without DPR scaling, `<canvas>` looks blurry on every MacBook Retina, iPhone, and modern Android screen:
  ```ts
  const dpr = window.devicePixelRatio || 1;
  canvas.width = Math.round(rect.width * dpr);
  canvas.height = Math.round(rect.height * dpr);
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  ```
- **Edge-Aware Tooltip Flipping:** When hovering the rightmost 20% of a chart (`x > containerWidth - tooltipWidth - 16`), flip the tooltip anchor to the **left** of the crosshair (`translateX(calc(-100% - 12px))`) so tooltips never trigger horizontal viewport scrollbars or clip off mobile screens!
