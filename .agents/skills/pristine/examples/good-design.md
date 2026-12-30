# Annotated Examples of Good UI/UX & Frontend Craft

Study *why* these production patterns succeed across structure, tokens, accessibility, and motion.

---

## Example 1 — Operational SaaS Header & Telemetry Table (`Operate` Mode)

### Why It Works
- **Zero Hero Waste:** Opens immediately with breadcrumb context, live filter bar, and actionable telemetry rows above `Y = 180px`.
- **Numeric Precision:** Right-aligned latency & cost columns with `font-variant-numeric: tabular-nums`.
- **Accessible Status Chips:** Combines distinct icon shape + high-contrast label (`Healthy`, `Degraded`), never a color-only dot.

```html
<header class="workspace-bar">
  <div class="workspace-title-group">
    <h1>Production Endpoints</h1>
    <span class="meta-count" role="status" aria-live="polite">12 active · 1 degraded</span>
  </div>
  <div class="workspace-controls">
    <label class="visually-hidden" for="endpoint-filter">Filter endpoints</label>
    <input id="endpoint-filter" type="search" placeholder="Filter by route or region…" autocomplete="off" spellcheck="false" />
    <button type="button" class="btn btn-primary">Deploy Revision</button>
  </div>
</header>

<div class="table-scroll" role="region" aria-label="Endpoints telemetry" tabindex="0">
  <table class="data-table">
    <thead>
      <tr>
        <th scope="col">Service</th>
        <th scope="col">Status</th>
        <th scope="col" class="num">p95 Latency</th>
        <th scope="col" class="num">24h Requests</th>
      </tr>
    </thead>
    <tbody>
      <tr>
        <td class="mono">/v2/ledger/settle</td>
        <td>
          <span class="status-chip status-warn">
            <svg width="12" height="12" viewBox="0 0 12 12" aria-hidden="true"><path d="M6 1L11 10H1L6 1Z" fill="currentColor"/></svg>
            Degraded
          </span>
        </td>
        <td class="num tabular">412 ms</td>
        <td class="num tabular">1,842,090</td>
      </tr>
    </tbody>
  </table>
</div>
```

---

## Example 2 — Concentric Radius & Token-Governed Card (`Design Systems`)

### Why It Works
- Outer container uses `--radius-lg` (`16px`) with `8px` (`--space-2`) internal padding -> inner media frame uses `--radius-sm` (`8px` = `16px - 8px`), producing concentric optical corners.
- Hover feedback uses subtle border contrast (`140ms`), gated by `@media (hover: hover)`, with zero `scale(1.05)` text blur.

```css
.specimen-shell {
  background: var(--bg-surface);
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-lg); /* 16px */
  padding: var(--space-2);         /* 8px  */
  transition: border-color 140ms var(--ease-out-quart), box-shadow 140ms var(--ease-out-quart);
}

.specimen-viewport {
  border-radius: calc(var(--radius-lg) - var(--space-2)); /* 8px concentric */
  background: var(--bg-subtle);
  overflow: hidden;
}

@media (hover: hover) and (pointer: fine) {
  .specimen-shell:hover {
    border-color: var(--border-strong);
    box-shadow: var(--shadow-sm);
  }
}
```

---

## Example 3 — Accessible Form Field with `What -> Why -> How` Error Recovery

### Why It Works
- Persistent `<label>`, visible format hint *outside* placeholder, `aria-invalid` + `aria-describedby` binding both hint and error, `16px` mobile input floor.

```html
<div class="field-group">
  <label for="webhook-timeout" class="field-label">Webhook timeout (ms)</label>
  <p id="timeout-hint" class="field-hint">Between 500 ms and 30,000 ms. Defaults to 5,000 ms.</p>
  <input
    id="webhook-timeout"
    name="timeout"
    type="text"
    inputmode="numeric"
    value="45000"
    aria-invalid="true"
    aria-describedby="timeout-hint timeout-error"
    class="field-input is-invalid"
  />
  <p id="timeout-error" class="field-error" role="alert">
    45,000 ms exceeds the 30,000 ms gateway limit — requests held longer block worker queues. Enter a value between 500 and 30,000.
  </p>
</div>
```
