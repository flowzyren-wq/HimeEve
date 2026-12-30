# Real-Time Telemetry, LTTB Downsampling & High-Density Dashboards

**Difficulty:** Advanced -> Expert  
**Default Modality:** `[OPTIONAL]` (Load for live streaming metrics, financial tickers, IoT, SOC/NOC consoles)  
**Related:** [svg-canvas-webgl-implementation.md](svg-canvas-webgl-implementation.md), [../frontend/state-async-and-resilience.md](../frontend/state-async-and-resilience.md)

---

## 1. Coalescing High-Frequency Streams (`[MUST]` for `> 4 Hz` Updates)

If a WebSocket pushes 50 messages/second and your handler calls `setState` on every packet, React/Vue re-renders 50 times/second, starving user clicks (INP `> 500ms`) and making numbers unreadable blurs:
1. **Ingest into a mutable ring buffer** (`Float64Array` or circular queue) outside reactive state.
2. **Flush to UI at human-readable cadence:**
   - **Chart canvas:** Coalesce via `requestAnimationFrame` (`<= 60fps`) or `250ms` (`4 Hz`).
   - **Textual KPI numbers:** Throttle text updates to **`500ms–1000ms`** (`1–2 Hz`) with `tabular-nums` so humans can actually read the digits!
3. **`[MUST]` Pause-on-Hover / Explicit Freeze Toggle:** When an SRE or analyst hovers a live chart to inspect an incident spike at `14:02:11`, **freeze the viewport window** (showing a subtle `Paused on hover · 14 new events buffered` badge) so the spike doesn't scroll out from under their cursor!

---

## 2. Largest-Triangle-Three-Buckets (LTTB) Visual Downsampling

Never downsample 10,000 telemetry points to 200 screen pixels using naive `everyNth` slicing (`data.filter((_, i) => i % 50 === 0)`) or bucket averaging—**both erase narrow 1-second outage spikes**! Use **LTTB**, which preserves visual extrema (peaks and valleys) by maximizing triangle area between adjacent buckets:

```ts
export interface Point { x: number; y: number }

export function downsampleLTTB(data: readonly Point[], threshold: number): Point[] {
  if (threshold >= data.length || threshold <= 2) return [...data];
  const sampled: Point[] = [data[0]];
  const bucketSize = (data.length - 2) / (threshold - 2);
  let a = 0;

  for (let i = 0; i < threshold - 2; i++) {
    const avgStart = Math.floor((i + 1) * bucketSize) + 1;
    const avgEnd = Math.min(Math.floor((i + 2) * bucketSize) + 1, data.length);
    let avgX = 0, avgY = 0;
    const avgLen = Math.max(1, avgEnd - avgStart);
    for (let j = avgStart; j < avgEnd; j++) {
      avgX += data[j].x;
      avgY += data[j].y;
    }
    avgX /= avgLen;
    avgY /= avgLen;

    const rangeStart = Math.floor(i * bucketSize) + 1;
    const rangeEnd = Math.min(Math.floor((i + 1) * bucketSize) + 1, data.length - 1);
    let maxArea = -1;
    let nextA = rangeStart;

    for (let j = rangeStart; j < rangeEnd; j++) {
      const area = Math.abs(
        (data[a].x - avgX) * (data[j].y - data[a].y) -
        (data[a].x - data[j].x) * (avgY - data[a].y)
      );
      if (area > maxArea) {
        maxArea = area;
        nextA = j;
      }
    }
    sampled.push(data[nextA]);
    a = nextA;
  }
  sampled.push(data[data.length - 1]);
  return sampled;
}
```

---

## 3. Freshness & Staleness Honesty

Live dashboards that silently freeze when a WebSocket drops cause catastrophic operational blind spots:
- Track `lastMessageTimestamp`. If `now - lastMessageTimestamp > 2 * expectedInterval`:
  - Dim live pulse dot from green to amber **`Stale (last update 42s ago — reconnecting…)`** so operators never mistake frozen numbers for healthy steady state!
