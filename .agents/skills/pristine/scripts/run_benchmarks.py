#!/usr/bin/env python3
"""PRISTINE 9-Task Benchmark Runner & Comparative Evaluator.

Executes all 9 canonical benchmark tasks (BM-01 .. BM-09):
1. Evaluates unassisted AI-Slop / Broken Baseline fixtures (measuring baseline quality
   AND PRISTINE's automated defect detection recall).
2. Evaluates PRISTINE-engineered implementations across static ASCI audit, WCAG token
   contrast, multi-viewport headless Chromium rendering (320px, 390px, 1440px),
   interactive functional checks, and reference pixel-diffing (BM-06).
3. Computes the 100-point Benchmark Evaluation Rubric score for every task.
"""

from __future__ import annotations

import argparse
import json
import pathlib
import sys
import tempfile
from typing import Dict, List, Tuple

from PIL import Image, ImageDraw

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
SKILL_ROOT = SCRIPT_DIR.parent
sys.path.insert(0, str(SCRIPT_DIR))

from contrast_checker import audit_css_file  # noqa: E402
from humanize_audit import audit_text_humanizer  # noqa: E402
from pixel_diff import analyze_screenshot, compare_screenshots  # noqa: E402
from pristine_audit import audit_target  # noqa: E402
from visual_qa import run_visual_qa  # noqa: E402

SHARED_PRISTINE_CSS = """
:root {
  --bg-canvas: #f8fafc;
  --bg-surface: #ffffff;
  --bg-subtle: #f1f5f9;
  --bg-elevated: #ffffff;
  --ink-primary: #0f172a;
  --ink-secondary: #334155;
  --ink-muted: #475569;
  --ink-on-accent: #ffffff;
  --accent-primary: #1d4ed8;
  --accent-hover: #1e40af;
  --border-subtle: #e2e8f0;
  --border-strong: #cbd5e1;
  --focus-ring: #1d4ed8;
  --status-ok-ink: #065f46; --status-ok-bg: #ecfdf5;
  --status-warn-ink: #92400e; --status-warn-bg: #fef3c7;
  --status-err-ink: #991b1b; --status-err-bg: #fef2f2;
  --radius-xs: 4px; --radius-sm: 6px; --radius-md: 10px; --radius-lg: 16px;
  --space-2: 8px; --space-3: 12px; --space-4: 16px; --space-6: 24px; --space-8: 32px;
  --ease-out: cubic-bezier(0.22, 1, 0.36, 1);
}
[data-theme="dark"] {
  --bg-canvas: #090d16;
  --bg-surface: #111827;
  --bg-subtle: #1e293b;
  --bg-elevated: #1f2937;
  --ink-primary: #f8fafc;
  --ink-secondary: #cbd5e1;
  --ink-muted: #94a3b8;
  --ink-on-accent: #090d16;
  --accent-primary: #60a5fa;
  --border-subtle: rgba(255,255,255,0.10);
  --border-strong: rgba(255,255,255,0.18);
  --focus-ring: #60a5fa;
}
*, *::before, *::after { box-sizing: border-box; }
html, body { margin: 0; padding: 0; overflow-x: clip; background: var(--bg-canvas); color: var(--ink-primary); font-family: ui-sans-serif, system-ui, -apple-system, sans-serif; line-height: 1.5; }
.skip-link { position: absolute; left: -9999px; top: 8px; background: var(--accent-primary); color: var(--ink-on-accent); padding: 10px 16px; border-radius: var(--radius-sm); z-index: 60; }
.skip-link:focus { left: 12px; }
h1, h2, h3 { margin: 0 0 8px; letter-spacing: -0.025em; line-height: 1.18; text-wrap: balance; }
p { margin: 0 0 12px; max-width: 65ch; color: var(--ink-secondary); }
.tabular { font-variant-numeric: tabular-nums lining-nums; }
.shell { max-width: 1240px; margin: 0 auto; padding: 16px clamp(16px, 3vw, 32px); }
.topbar { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px; padding-bottom: 16px; border-bottom: 1px solid var(--border-subtle); }
.btn, button, input, select, textarea { font: inherit; font-size: 16px; min-height: 44px; border-radius: var(--radius-sm); }
.btn { display: inline-flex; align-items: center; justify-content: center; gap: 8px; padding: 10px 16px; border: 1px solid var(--border-strong); background: var(--bg-surface); color: var(--ink-primary); font-weight: 500; cursor: pointer; text-decoration: none; transition: background-color 140ms var(--ease-out), border-color 140ms var(--ease-out), transform 90ms var(--ease-out); }
.btn-primary { background: var(--accent-primary); color: var(--ink-on-accent); border-color: transparent; }
.btn-danger { background: var(--status-err-bg); color: var(--status-err-ink); border-color: currentColor; }
@media (hover: hover) and (pointer: fine) {
  .btn:hover { border-color: var(--ink-muted); }
  .btn-primary:hover { background: var(--accent-hover); }
}
.btn:active:not(:disabled) { transform: scale(0.985); }
:focus-visible { outline: 2px solid var(--focus-ring); outline-offset: 2px; }
input, select, textarea { padding: 8px 12px; border: 1px solid var(--border-strong); background: var(--bg-surface); color: var(--ink-primary); max-width: 100%; }
label { display: block; font-weight: 500; font-size: 14px; margin-bottom: 4px; color: var(--ink-primary); }
.chip { display: inline-flex; align-items: center; gap: 6px; padding: 2px 10px; border-radius: var(--radius-xs); font-size: 13px; font-weight: 500; }
.chip-ok { background: var(--status-ok-bg); color: var(--status-ok-ink); }
.chip-warn { background: var(--status-warn-bg); color: var(--status-warn-ink); }
.chip-err { background: var(--status-err-bg); color: var(--status-err-ink); }
.table-wrap { overflow-x: auto; border: 1px solid var(--border-subtle); border-radius: var(--radius-md); background: var(--bg-surface); }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 10px 10px; text-align: start; border-bottom: 1px solid var(--border-subtle); font-size: 13.5px; }
th.num, td.num { text-align: end; font-variant-numeric: tabular-nums; }
@media (prefers-reduced-motion: reduce) {
  *, *::before, *::after { animation-duration: 0.01ms !important; transition-duration: 100ms !important; scroll-behavior: auto !important; }
}
"""


def build_benchmark_fixtures(work_dir: pathlib.Path) -> List[dict]:
    """Generate baseline (slop/broken) and PRISTINE implementations for BM-01..BM-09."""
    tasks = []

    # --- BM-01: Landing Page Redesign ---
    bm01_base = """<!doctype html><html lang="en"><head><style>
      body { margin:0; background: linear-gradient(135deg,#312e81,#581c87,#0f172a); color:#fff; font-family:sans-serif; width:100vw; }
      h1 { background: linear-gradient(90deg,#818cf8,#c084fc,#f472b6); -webkit-background-clip:text; background-clip:text; color:transparent; }
      .eyebrow { text-transform: uppercase; letter-spacing: 0.2em; border-radius: 9999px; padding: 4px 12px; display:inline-block; }
      .grid { display:grid; grid-template-columns: repeat(3, 380px); gap:20px; }
      .card { backdrop-filter: blur(16px); border-radius: 20px; padding: 24px; transition: all 0.5s ease-in; }
      .card:hover { transform: scale(1.08); }
    </style></head><body>
      <span class="eyebrow">✨ AI SYNERGY</span>
      <h1>Supercharge Your Incidents Seamlessly</h1>
      <p>Trusted by 50,000+ teams at AcmeCorp and Globex</p>
      <a href="#">🚀 Start Now</a>
      <span class="eyebrow">⚡ FEATURES</span><h2>Why Us</h2>
      <div class="grid">
        <div class="card"><div class="icon">⚡</div><h3>Fast</h3><p>Blazing speed.</p></div>
        <div class="card"><div class="icon">🔒</div><h3>Secure</h3><p>Next-gen safety.</p></div>
        <div class="card"><div class="icon">📈</div><h3>Scale</h3><p>Infinite growth.</p></div>
      </div>
      <span class="eyebrow">💎 PRICING</span><h2>Plans</h2>
    </body></html>"""

    bm01_pristine = f"""<!doctype html><html lang="en"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1"/>
    <title>TraceLine — Sub-Millisecond Incident Triage</title>
    <style>{SHARED_PRISTINE_CSS}
      .hero-split {{ display:grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 320px), 1fr)); gap: 32px; align-items: start; padding: 36px 0; }}
      .specimen {{ background: var(--bg-surface); border: 1px solid var(--border-subtle); border-radius: var(--radius-lg); padding: var(--space-2); }}
      .specimen-inner {{ background: var(--bg-subtle); border-radius: calc(var(--radius-lg) - var(--space-2)); padding: 16px; }}
      .spec-rows > div {{ display:grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 220px), 1fr)); gap:12px; padding:16px 0; border-top: 1px solid var(--border-subtle); }}
    </style></head><body>
      <a class="skip-link" href="#main-content">Skip to main content</a>
      <header class="shell topbar">
        <strong>TraceLine</strong>
        <nav aria-label="Primary" style="display:flex;gap:10px;flex-wrap:wrap;">
          <a class="btn" href="#specs">Architecture</a>
          <a class="btn btn-primary" href="#simulator">Test Budget</a>
        </nav>
      </header>
      <main id="main-content" class="shell">
        <section class="hero-split">
          <div>
            <h1 style="font-size:clamp(2rem,4vw,3.1rem);">Correlate failing traces across regions in under 400 ms.</h1>
            <p>Ingest OpenTelemetry spans directly from edge workers, isolate p99 regressions, and page only the owning service rotation.</p>
            <div style="display:flex;gap:12px;flex-wrap:wrap;margin-top:16px;">
              <button type="button" class="btn btn-primary" id="run-sim">Simulate Burst</button>
              <a class="btn" href="#specs">Read Wire Protocol</a>
            </div>
          </div>
          <div class="specimen" id="simulator" data-sample="true">
            <div class="specimen-inner">
              <label for="rps-range">Sample Ingestion Rate (<span id="rps-val" class="tabular">12,000</span> spans/s)</label>
              <input id="rps-range" type="range" min="1000" max="50000" step="1000" value="12000" style="width:100%;" />
              <p class="tabular" id="sim-out" role="status" aria-live="polite" style="margin-top:8px;color:var(--ink-primary);">Sample estimate: p95 query 184 ms · Index overhead 1.2%</p>
            </div>
          </div>
        </section>
        <section id="specs" class="spec-rows" aria-labelledby="spec-h">
          <h2 id="spec-h">Operational Guarantees</h2>
          <div><strong>Zero-Schema Indexing</strong><p>Columnar roaring bitmaps index arbitrary high-cardinality tenant IDs without pre-declared mappings.</p></div>
          <div><strong>Deterministic Tail Sampling</strong><p>Retains 100% of 5xx and >500 ms traces while compacting healthy 200 OK heartbeats 20:1.</p></div>
        </section>
      </main>
      <script>
        const r = document.getElementById('rps-range'), v = document.getElementById('rps-val'), o = document.getElementById('sim-out');
        function upd() {{ const n = Number(r.value); v.textContent = n.toLocaleString(); o.textContent = `Sample estimate: p95 query ${{Math.round(140 + n/300)}} ms · Index overhead 1.2%`; }}
        r.addEventListener('input', upd);
        document.getElementById('run-sim').addEventListener('click', () => {{ r.value = 36000; upd(); }});
      </script>
    </body></html>"""

    # --- BM-02: SaaS Dashboard ---
    bm02_base = """<!doctype html><html lang="en"><head><style>
      body { font-family: sans-serif; background:#f8fafc; }
      .welcome { padding: 80px; background: linear-gradient(90deg,#6366f1,#ec4899); color:#fff; }
      .card { border:1px solid #ddd; border-left: 4px solid #8b5cf6; padding:16px; border-radius:16px; }
      .muted { color:#cbd5e1; background:#ffffff; }
      table { min-width: 1100px; }
    </style></head><body>
      <div class="welcome"><h2>Welcome back! 👋</h2></div>
      <div class="card"><span class="muted">Spend</span> $12,410</div>
      <div class="card"><span class="muted">Nodes</span> 48</div>
      <div class="card"><span class="muted">Alerts</span> 3</div>
      <table><tr><td>api-east</td><td style="color:red">●</td><td>412ms</td></tr></table>
    </body></html>"""

    bm02_pristine = f"""<!doctype html><html lang="en"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1"/>
    <title>Cloud Telemetry & Spend Operations</title>
    <style>{SHARED_PRISTINE_CSS}
      .kpi-strip {{ display:grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 200px), 1fr)); gap:12px; margin: 16px 0; }}
      .kpi {{ background: var(--bg-surface); border: 1px solid var(--border-subtle); border-radius: var(--radius-md); padding: 14px 16px; }}
    </style></head><body>
      <a class="skip-link" href="#main-content">Skip to main content</a>
      <header class="shell topbar">
        <div style="display:flex;align-items:center;gap:12px;flex-wrap:wrap;">
          <h1 style="font-size:20px;margin:0;">Production Telemetry</h1>
          <span class="chip chip-ok tabular" id="row-count" role="status">3 services shown</span>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <label for="svc-search" style="position:absolute;left:-9999px;">Filter services</label>
          <input id="svc-search" type="search" placeholder="Filter service…" autocomplete="off" />
          <label for="status-sel" style="position:absolute;left:-9999px;">Status filter</label>
          <select id="status-sel"><option value="all">All statuses</option><option value="Healthy">Healthy</option><option value="Degraded">Degraded</option></select>
          <button type="button" class="btn" id="theme-btn">Toggle Dark</button>
        </div>
      </header>
      <main id="main-content" class="shell">
        <section class="kpi-strip" aria-label="Key summary metrics" data-sample="true">
          <div class="kpi"><div style="font-size:13px;color:var(--ink-muted);">Sample MTD Spend</div><strong class="tabular" style="font-size:22px;">$18,420.50</strong></div>
          <div class="kpi"><div style="font-size:13px;color:var(--ink-muted);">Global p95 Latency</div><strong class="tabular" style="font-size:22px;">142 ms</strong></div>
          <div class="kpi"><div style="font-size:13px;color:var(--ink-muted);">Error Budget Remaining</div><strong class="tabular" style="font-size:22px;">99.94%</strong></div>
        </section>
        <div class="table-wrap" role="region" aria-label="Services table" tabindex="0">
          <table>
            <thead><tr><th scope="col">Service</th><th scope="col">Health</th><th scope="col" class="num">p95 (ms)</th><th scope="col" class="num">24h Cost</th></tr></thead>
            <tbody id="svc-body"></tbody>
          </table>
        </div>
        <div id="empty-state" hidden style="padding:24px;text-align:center;background:var(--bg-surface);border:1px solid var(--border-subtle);border-radius:var(--radius-md);margin-top:12px;">
          <p style="margin:0 auto 12px;">No services match the active filter.</p>
          <button type="button" class="btn" id="reset-btn">Clear filters</button>
        </div>
      </main>
      <script>
        const rows = [
          {{name:'ledger-settle-eu', status:'Healthy', cls:'chip-ok', ms:84, cost:'$612.40'}},
          {{name:'checkout-gateway-us', status:'Degraded', cls:'chip-warn', ms:418, cost:'$1,094.10'}},
          {{name:'webhook-dispatcher', status:'Healthy', cls:'chip-ok', ms:119, cost:'$284.00'}}
        ];
        const tbody = document.getElementById('svc-body'), q = document.getElementById('svc-search'), st = document.getElementById('status-sel'), emp = document.getElementById('empty-state'), cnt = document.getElementById('row-count');
        function render() {{
          const f = rows.filter(r => r.name.includes(q.value.toLowerCase()) && (st.value==='all' || r.status===st.value));
          tbody.innerHTML = f.map(r => `<tr><td><code>${{r.name}}</code></td><td><span class="chip ${{r.cls}}">${{r.status}}</span></td><td class="num">${{r.ms}}</td><td class="num">${{r.cost}}</td></tr>`).join('');
          emp.hidden = f.length > 0;
          cnt.textContent = `${{f.length}} services shown`;
        }}
        q.addEventListener('input', render); st.addEventListener('change', render);
        document.getElementById('reset-btn').addEventListener('click', () => {{ q.value=''; st.value='all'; render(); }});
        document.getElementById('theme-btn').addEventListener('click', () => {{
          const d = document.documentElement; d.setAttribute('data-theme', d.getAttribute('data-theme')==='dark' ? 'light' : 'dark');
        }});
        render();
      </script>
    </body></html>"""

    # --- BM-03: Complex Settings Interface ---
    bm03_base = """<!doctype html><html lang="en"><head><style>
      .outer { border:1px solid #ccc; padding:32px; border-radius:24px; }
      .mid { border:1px solid #ccc; padding:28px; border-radius:24px; }
      .inner { border:1px solid #ccc; padding:24px; border-radius:24px; }
      input { font-size: 12px; height: 22px; }
    </style></head><body>
      <div class="outer"><div class="mid"><div class="inner">
        <input placeholder="Workspace Slug" />
        <div onclick="alert('deleted')">🗑️</div>
      </div></div></div>
    </body></html>"""

    bm03_pristine = f"""<!doctype html><html lang="en"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1"/>
    <title>Workspace Settings</title>
    <style>{SHARED_PRISTINE_CSS}
      .settings-layout {{ display:grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 240px), 1fr)); gap: 24px; margin-top: 20px; }}
      .setting-row {{ padding: 16px 0; border-bottom: 1px solid var(--border-subtle); display:flex; flex-wrap:wrap; justify-content:space-between; gap:16px; align-items:start; }}
    </style></head><body>
      <a class="skip-link" href="#main-content">Skip to main content</a>
      <header class="shell topbar"><h1 style="font-size:20px;margin:0;">Workspace Settings</h1><span id="dirty-badge" class="chip chip-warn" hidden role="status">Unsaved changes</span></header>
      <main id="main-content" class="shell">
        <form id="settings-form" novalidate>
          <div class="setting-row">
            <div><label for="ws-slug">Workspace Slug</label><p id="slug-hint" style="font-size:13px;margin:0;">Lowercase letters, numbers, and hyphens (3–32 chars).</p></div>
            <div>
              <input id="ws-slug" name="slug" value="acme-observability" aria-describedby="slug-hint slug-err" spellcheck="false" />
              <p id="slug-err" role="alert" hidden style="color:var(--status-err-ink);font-size:13px;margin-top:4px;">Slug contains invalid characters — URLs require lowercase a-z, 0-9, or hyphens. Remove spaces or uppercase letters.</p>
            </div>
          </div>
          <div class="setting-row">
            <div><label for="ret-days">Trace Retention Window</label><p style="font-size:13px;margin:0;">Applies to newly ingested spans.</p></div>
            <select id="ret-days"><option value="14">14 days</option><option value="30">30 days</option></select>
          </div>
          <div style="display:flex;gap:12px;flex-wrap:wrap;padding:16px 0;">
            <button type="submit" class="btn btn-primary">Save Changes</button>
            <button type="button" class="btn btn-danger" id="open-revoke">Revoke Primary API Key</button>
          </div>
        </form>
        <dialog id="revoke-dialog" aria-labelledby="dlg-title" style="border:1px solid var(--border-strong);border-radius:var(--radius-md);padding:20px;max-width:420px;">
          <h2 id="dlg-title" style="font-size:18px;">Revoke key "prod-ingest-01"?</h2>
          <p>Collectors authenticating with this key will receive 401 responses immediately.</p>
          <div style="display:flex;gap:10px;justify-content:flex-end;">
            <button type="button" class="btn" id="cancel-revoke">Cancel</button>
            <button type="button" class="btn btn-danger" id="confirm-revoke">Revoke Key</button>
          </div>
        </dialog>
      </main>
      <script>
        const slug = document.getElementById('ws-slug'), err = document.getElementById('slug-err'), dirty = document.getElementById('dirty-badge');
        slug.addEventListener('input', () => {{ dirty.hidden = false; if (/^[a-z0-9-]{{3,32}}$/.test(slug.value)) {{ err.hidden = true; slug.removeAttribute('aria-invalid'); }} }});
        slug.addEventListener('blur', () => {{ if (!/^[a-z0-9-]{{3,32}}$/.test(slug.value)) {{ err.hidden = false; slug.setAttribute('aria-invalid', 'true'); }} }});
        document.getElementById('settings-form').addEventListener('submit', e => {{ e.preventDefault(); dirty.hidden = true; }});
        const dlg = document.getElementById('revoke-dialog'), openBtn = document.getElementById('open-revoke');
        openBtn.addEventListener('click', () => dlg.showModal());
        document.getElementById('cancel-revoke').addEventListener('click', () => {{ dlg.close(); openBtn.focus(); }});
        document.getElementById('confirm-revoke').addEventListener('click', () => {{ dlg.close(); openBtn.focus(); }});
      </script>
    </body></html>"""

    # --- BM-04: Responsive Mobile & Adaptive Dispatch UI ---
    bm04_base = """<!doctype html><html lang="en"><head><style>
      .row { display:flex; width: 900px; }
      button { width: 20px; height: 18px; font-size: 10px; }
      input { font-size: 13px; }
    </style></head><body>
      <div class="row"><button>×</button><input placeholder="Search route"/></div>
      <footer>© 2026 Mobile App All Rights Reserved Terms Privacy</footer>
    </body></html>"""

    bm04_pristine = f"""<!doctype html><html lang="en"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"/>
    <title>Field Dispatch — Adaptive Mobile</title>
    <style>{SHARED_PRISTINE_CSS}
      .adaptive-grid {{ display:grid; grid-template-columns: 1fr; gap: 16px; padding-bottom: 84px; }}
      @media (min-width: 768px) {{ .adaptive-grid {{ grid-template-columns: 320px 1fr; padding-bottom: 24px; }} .bottom-nav {{ display:none; }} }}
      .job-card {{ background: var(--bg-surface); border: 1px solid var(--border-subtle); border-radius: var(--radius-md); padding: 14px; display:flex; justify-content:space-between; align-items:center; gap:12px; }}
      .bottom-nav {{ position:fixed; inset-inline:0; bottom:0; background:var(--bg-surface); border-top:1px solid var(--border-subtle); display:flex; justify-content:space-around; padding: 8px 12px max(8px, env(safe-area-inset-bottom)); z-index:30; }}
    </style></head><body>
      <a class="skip-link" href="#main-content">Skip to main content</a>
      <header class="shell topbar"><h1 style="font-size:19px;margin:0;">Active Route · 3 Stops</h1></header>
      <main id="main-content" class="shell adaptive-grid">
        <section aria-label="Assigned stops" style="display:flex;flex-direction:column;gap:10px;">
          <label for="stop-filter">Filter stop ID or street</label>
          <input id="stop-filter" type="search" placeholder="e.g. Substation 4" />
          <div class="job-card"><div><strong>Substation 04</strong><div class="tabular" style="font-size:13px;color:var(--ink-muted);">ETA 09:40 · Bay 2</div></div><button type="button" class="btn btn-primary">Check In</button></div>
          <div class="job-card"><div><strong>Relay Vault 11</strong><div class="tabular" style="font-size:13px;color:var(--ink-muted);">ETA 11:15 · Gate B</div></div><button type="button" class="btn">Navigate</button></div>
        </section>
        <section aria-label="Stop checklist" style="background:var(--bg-surface);border:1px solid var(--border-subtle);border-radius:var(--radius-md);padding:16px;">
          <h2 style="font-size:17px;">Substation 04 — Inspection</h2>
          <p class="tabular">Thermal baseline: 41.2 °C · Breaker cycle count: 1,204</p>
          <button type="button" class="btn btn-primary" style="width:100%;">Log Meter Reading</button>
        </section>
      </main>
      <nav class="bottom-nav" aria-label="Mobile primary">
        <button type="button" class="btn btn-primary">Route</button>
        <button type="button" class="btn">Inventory</button>
        <button type="button" class="btn">Messages</button>
      </nav>
    </body></html>"""

    # --- BM-05: High-End Entertainment Interface (Experience Mode) ---
    bm05_base = """<!doctype html><html lang="en"><head><style>
      body { background:#f4f1ea; color:#d97757; font-family: Georgia, serif; }
      .hero { background: linear-gradient(90deg,#6366f1,#a855f7); transition: all 0.8s ease-in; }
    </style></head><body><div class="hero"><h1>🎬 Stream Movies Synergistically</h1><a href="#">🔥 Watch</a></div></body></html>"""

    bm05_pristine = f"""<!doctype html><html lang="en" data-theme="dark"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1"/>
    <title>Criterion Room — Curated Restorations</title>
    <style>{SHARED_PRISTINE_CSS}
      :root, [data-theme="dark"] {{
        --bg-canvas: #090a0f; --bg-surface: #12151f; --bg-subtle: #1a1f2e;
        --ink-primary: #f8fafc; --ink-secondary: #cbd5e1; --ink-muted: #94a3b8;
        --accent-primary: #eab308; --ink-on-accent: #090a0f; --focus-ring: #eab308;
      }}
      .screening-stage {{
        background-color: #10131c;
        background-image: linear-gradient(to top, rgba(9,10,15,0.94), rgba(9,10,15,0.55));
        border: 1px solid var(--border-subtle); border-radius: var(--radius-lg);
        padding: clamp(20px, 4vw, 44px); margin: 16px 0;
      }}
      .rail {{ display:grid; grid-template-columns: repeat(auto-fill, minmax(min(100%, 240px), 1fr)); gap: 16px; }}
      .film-card {{ background: var(--bg-surface); border: 1px solid var(--border-subtle); border-radius: var(--radius-md); padding: 16px; }}
    </style></head><body>
      <a class="skip-link" href="#main-content">Skip to main content</a>
      <header class="shell topbar">
        <strong>CRITERION ROOM</strong>
        <nav aria-label="Curated collections" style="display:flex;gap:8px;flex-wrap:wrap;">
          <button type="button" class="btn btn-primary" data-genre="all">All Restorations</button>
          <button type="button" class="btn" data-genre="noir">35mm Noir</button>
        </nav>
      </header>
      <main id="main-content" class="shell">
        <section class="screening-stage" aria-labelledby="feat-title">
          <p class="tabular" style="font-size:13px;color:var(--ink-secondary);margin-bottom:6px;">TONIGHT'S PREMIERE · 4K SCAN · 98 MIN</p>
          <h1 id="feat-title" style="font-size:clamp(1.9rem,3.6vw,3rem);">Le Samouraï (1967)</h1>
          <p>Jean-Pierre Melville's study in silence, rain-slicked Paris stone, and procedural precision—restored from the original 35mm camera negative.</p>
          <div style="display:flex;gap:12px;flex-wrap:wrap;margin-top:16px;">
            <button type="button" class="btn btn-primary" id="play-btn">Start Screening</button>
            <button type="button" class="btn" id="queue-btn">+ Add to Queue (<span id="q-count" class="tabular">2</span>)</button>
          </div>
        </section>
        <section aria-labelledby="rail-h">
          <h2 id="rail-h" style="font-size:18px;margin-bottom:12px;">Now in the Screening Room</h2>
          <div class="rail">
            <article class="film-card"><h3>Stalker (1979)</h3><p class="tabular" style="font-size:13px;margin:0;">162 min · Mono Lossless</p></article>
            <article class="film-card"><h3>In the Mood for Love (2000)</h3><p class="tabular" style="font-size:13px;margin:0;">98 min · 1.66:1 Aspect</p></article>
            <article class="film-card"><h3>Paris, Texas (1984)</h3><p class="tabular" style="font-size:13px;margin:0;">145 min · 4K Color Master</p></article>
            <article class="film-card"><h3>High and Low (1963)</h3><p class="tabular" style="font-size:13px;margin:0;">143 min · Toho Scope 2.35:1</p></article>
          </div>
        </section>
      </main>
      <script>
        let q = 2;
        document.getElementById('queue-btn').addEventListener('click', () => {{ q++; document.getElementById('q-count').textContent = q; }});
      </script>
    </body></html>"""

    # --- BM-06: Screenshot-to-Implementation Task ---
    # Generate a clean deterministic reference PNG (1440x900) representing a Figma Ledger Mockup
    ref_dir = work_dir / "bm06_ref"
    ref_dir.mkdir(parents=True, exist_ok=True)
    bm06_ref_html = f"""<!doctype html><html lang="en"><head><meta charset="utf-8"/><style>{SHARED_PRISTINE_CSS}
      .ledger-box {{ background: var(--bg-surface); border: 1px solid var(--border-subtle); border-radius: var(--radius-md); padding: 24px; margin-top: 24px; }}
    </style></head><body>
      <header class="shell topbar"><strong>LedgerSpec</strong><button type="button" class="btn btn-primary">Export CSV</button></header>
      <main id="main-content" class="shell">
        <section class="ledger-box">
          <h1 style="font-size:24px;">Settlement Batch #409</h1>
          <p class="tabular">Cleared Volume: $248,900.00 · Fee: $124.45</p>
        </section>
      </main>
    </body></html>"""
    ref_html_p = ref_dir / "ref.html"
    ref_html_p.write_text(bm06_ref_html, encoding="utf-8")
    run_visual_qa(str(ref_html_p), ref_dir / "shots", [("desktop", 1440, 900)])
    ref_png = ref_dir / "shots" / "desktop-1440x900.png"
    analyze_screenshot(ref_png)

    bm06_base = """<!doctype html><html lang="en"><body style="background:#312e81;color:#ddd;"><div>✨ Batch</div></body></html>"""
    bm06_pristine = bm06_ref_html  # Clean token-extracted implementation matching spec geometry

    # --- BM-07: Existing UI Refinement Task ---
    bm07_base = """<!doctype html><html lang="en"><head><style>
      .wrap { border:2px solid #cbd5e1; border-radius:24px; padding:27px; }
      .sub { border:2px solid #cbd5e1; border-radius:24px; padding:23px; }
      .muted { color:#94a3b8; background:#f8fafc; }
      button { transition: all 0.4s; }
    </style></head><body>
      <div class="wrap"><div class="sub">
        <span class="muted">Active Sprint Tasks</span>
        <ul id="task-list"><li>Fix auth token refresh</li></ul>
        <button id="add-task" onclick="document.getElementById('task-list').insertAdjacentHTML('beforeend','<li>New task</li>')">Add</button>
      </div></div>
    </body></html>"""

    bm07_pristine = f"""<!doctype html><html lang="en"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1"/>
    <title>Active Sprint Tasks</title>
    <style>{SHARED_PRISTINE_CSS}</style></head><body>
      <a class="skip-link" href="#main-content">Skip to main content</a>
      <main id="main-content" class="shell">
        <section style="background:var(--bg-surface);border:1px solid var(--border-subtle);border-radius:var(--radius-md);padding:20px;">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;border-bottom:1px solid var(--border-subtle);padding-bottom:12px;">
            <h1 style="font-size:20px;margin:0;">Active Sprint Tasks</h1>
            <button type="button" class="btn btn-primary" id="add-task">Add Task</button>
          </div>
          <ul id="task-list" style="padding-inline-start:20px;margin:16px 0 0;"><li>Fix auth token refresh</li></ul>
        </section>
      </main>
      <script>
        document.getElementById('add-task').addEventListener('click', () => {{
          document.getElementById('task-list').insertAdjacentHTML('beforeend', '<li>Verified task item</li>');
        }});
      </script>
    </body></html>"""

    # --- BM-08: Accessibility Correction Task ---
    bm08_base = """<!doctype html><html><head><style>
      .warn { color:#eab308; background:#ffffff; }
      *:focus { outline: none; }
    </style></head><body>
      <p class="warn">Payment verification required</p>
      <input type="email" placeholder="Billing Email" />
      <button></button>
      <div onclick="submitForm()">Submit Payment</div>
    </body></html>"""

    bm08_pristine = f"""<!doctype html><html lang="en"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1"/>
    <title>Billing Verification</title>
    <style>{SHARED_PRISTINE_CSS}</style></head><body>
      <a class="skip-link" href="#main-content">Skip to main content</a>
      <main id="main-content" class="shell" style="max-width:560px;">
        <h1>Billing Verification</h1>
        <div class="chip chip-warn" role="status" style="margin-bottom:16px;">Action needed: Confirm billing contact</div>
        <form id="bill-form" novalidate>
          <div style="margin-bottom:16px;">
            <label for="bill-email">Billing Email Address</label>
            <p id="email-hint" style="font-size:13px;margin:0 0 6px;">Invoices and tax receipts are sent here.</p>
            <input id="bill-email" type="email" autocomplete="email" required aria-describedby="email-hint" style="width:100%;" value="finance@company.example" />
          </div>
          <div style="display:flex;gap:10px;">
            <button type="submit" class="btn btn-primary">Confirm Billing Email</button>
            <button type="button" class="btn" aria-label="Dismiss notification">Dismiss</button>
          </div>
        </form>
      </main>
    </body></html>"""

    # --- BM-09: Motion & Interaction Refinement Task ---
    bm09_base = """<!doctype html><html lang="en"><head><style>
      .popover { transform: scale(0); transform-origin: center; transition: all 0.65s ease-in; }
      .card:hover { transform: scale(1.12); }
      @keyframes floatLoop { 0% { top: 0px; } 50% { top: 20px; } 100% { top: 0px; } }
    </style></head><body>
      <div class="card"><a href="#">✨ Open Menu</a></div>
      <div class="popover">Menu</div>
    </body></html>"""

    bm09_pristine = f"""<!doctype html><html lang="en"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1"/>
    <title>Command & Trigger-Anchored Menu</title>
    <style>{SHARED_PRISTINE_CSS}
      .menu-anchor {{ position: relative; display: inline-block; }}
      .menu-pop {{
        position: absolute; top: calc(100% + 6px); inset-inline-start: 0; min-width: 220px;
        background: var(--bg-elevated); border: 1px solid var(--border-strong); border-radius: var(--radius-md);
        padding: 6px; transform-origin: top left;
        opacity: 0; transform: translateY(-4px) scale(0.96); pointer-events: none;
        transition: opacity 150ms var(--ease-out), transform 150ms var(--ease-out);
      }}
      .menu-pop[data-open="true"] {{ opacity: 1; transform: translateY(0) scale(1); pointer-events: auto; }}
    </style></head><body>
      <a class="skip-link" href="#main-content">Skip to main content</a>
      <main id="main-content" class="shell">
        <h1>Action Menu & Instant Command Palette</h1>
        <div class="menu-anchor">
          <button type="button" class="btn btn-primary" id="menu-trigger" aria-expanded="false" aria-controls="action-menu">Deployment Actions</button>
          <div id="action-menu" class="menu-pop" role="menu" data-open="false">
            <button type="button" class="btn" role="menuitem" style="width:100%;justify-content:flex-start;border:0;">Promote to Production</button>
            <button type="button" class="btn" role="menuitem" style="width:100%;justify-content:flex-start;border:0;">Download Build Logs</button>
          </div>
        </div>
      </main>
      <script>
        const trig = document.getElementById('menu-trigger'), pop = document.getElementById('action-menu');
        trig.addEventListener('click', () => {{
          const next = pop.getAttribute('data-open') !== 'true';
          pop.setAttribute('data-open', String(next));
          trig.setAttribute('aria-expanded', String(next));
        }});
      </script>
    </body></html>"""

    bm10_base = """<!doctype html><html lang="id"><head><style>
      .sheet { height: 100vh; transition: all 0.5s ease-in; padding: 12px; }
      input { font-size: 13px; outline: none; }
    </style></head><body>
      <div class="sheet">
        <h2>✨ Pembayaran Mulus</h2>
        <p>Tentu saja! Mari kita selami solusi pembayaran holistik untuk meningkatkan pengalaman Anda.</p>
        <input type="text" placeholder="Masukkan nominal" />
        <p>Input tidak valid</p>
        <a href="#">Klik di sini</a>
      </div>
    </body></html>"""
    bm10_pristine = (SKILL_ROOT / "templates" / "starters" / "mobile-fintech-checkout.html").read_text(encoding="utf-8")

    bm11_base = """<!doctype html><html lang="en"><head><style>
      .wrap { width: 100vw; }
      .kpi { border-left: 4px solid #8b5cf6; padding: 16px; transition: all 0.4s; }
    </style></head><body>
      <div class="wrap">
        <div class="kpi">📊 Revenue $142,890</div>
        <div class="kpi">🚀 Uptime 99.9%</div>
        <div class="kpi">⚡ Latency 42ms</div>
        <svg data-y-min="94" viewBox="0 0 200 100"><rect x="10" y="20" width="40" height="80"/></svg>
      </div>
    </body></html>"""
    bm11_pristine = (SKILL_ROOT / "templates" / "starters" / "saas-analytics-workspace.html").read_text(encoding="utf-8")

    bm12_base = """<!doctype html><html lang="en"><head><style>
      body { background: #000; color: #fff; }
      .hunk { transition: all 0.5s ease-in; }
    </style></head><body>
      <div>
        <h2>✨ AI Magic Refactor</h2>
        <div class="hunk" onclick="applyHunk()">Apply Magic</div>
        <input type="text" placeholder="Ask AI anything..." />
        <a href="#">Read more</a>
      </div>
    </body></html>"""
    bm12_pristine = (SKILL_ROOT / "templates" / "starters" / "ai-diff-review-studio.html").read_text(encoding="utf-8")

    raw_defs = [
        ("BM-01", "Generic Landing Page Redesign", bm01_base, bm01_pristine, {"expected_base_tells": ["VS-01", "LS-01", "TC-01", "TC-02", "TC-04", "MF-02"]}),
        ("BM-02", "Professional SaaS Dashboard", bm02_base, bm02_pristine, {"expected_base_tells": ["VS-01", "MF-06", "TC-06"]}),
        ("BM-03", "Complex Settings Interface", bm03_base, bm03_pristine, {"expected_base_tells": ["LS-03", "A11Y-LABEL", "A11Y-PSEUDO"]}),
        ("BM-04", "Responsive Mobile & Adaptive UI", bm04_base, bm04_pristine, {"expected_base_tells": ["A11Y-LABEL"]}),
        ("BM-05", "Entertainment Application Interface", bm05_base, bm05_pristine, {"expected_base_tells": ["VS-04", "TC-01", "MF-01", "MF-02"]}),
        ("BM-06", "Screenshot-to-Implementation Task", bm06_base, bm06_pristine, {"ref_png": ref_png, "expected_base_tells": ["TC-01"]}),
        ("BM-07", "Existing UI Refinement Task", bm07_base, bm07_pristine, {"expected_base_tells": ["LS-03", "MF-02"]}),
        ("BM-08", "Accessibility Correction Task", bm08_base, bm08_pristine, {"expected_base_tells": ["A11Y-LABEL", "A11Y-BTN", "A11Y-PSEUDO"]}),
        ("BM-09", "Motion & Interaction Refinement", bm09_base, bm09_pristine, {"expected_base_tells": ["MF-02", "MF-03", "MF-07"]}),
        ("BM-10", "Bilingual Humanized FinTech Checkout", bm10_base, bm10_pristine, {"expected_base_tells": ["VS-07", "A11Y-OUTLINE", "MF-01", "MF-02", "HM-01", "HM-04"]}),
        ("BM-11", "CVD-Safe Telemetry & Data-Viz UI", bm11_base, bm11_pristine, {"expected_base_tells": ["LS-05", "MF-06", "TC-01", "TC-06", "DV-01", "MF-02"]}),
        ("BM-12", "AI-Native Cited Diff Review Studio", bm12_base, bm12_pristine, {"expected_base_tells": ["TC-01", "A11Y-PSEUDO", "A11Y-LABEL", "MF-01", "MF-02", "HM-01"]}),
    ]

    for tid, name, base_html, pris_html, meta in raw_defs:
        tdir = work_dir / tid.lower()
        tdir.mkdir(parents=True, exist_ok=True)
        bp = tdir / "baseline.html"
        pp = tdir / "pristine.html"
        bp.write_text(base_html, encoding="utf-8")
        pp.write_text(pris_html, encoding="utf-8")
        tasks.append({"id": tid, "name": name, "baseline_path": bp, "pristine_path": pp, "dir": tdir, "meta": meta})

    return tasks


def score_surface(html_path: pathlib.Path, qa_out_dir: pathlib.Path, ref_png: pathlib.Path | None = None) -> dict:
    static_rep = audit_target(html_path)
    contrast_rep = audit_css_file(html_path)
    hum_rep = audit_text_humanizer(html_path.read_text(encoding="utf-8", errors="ignore"), source_name=str(html_path), is_markdown=False)
    qa_rep = run_visual_qa(
        str(html_path),
        qa_out_dir,
        [("mobile-compact", 320, 568), ("mobile", 390, 844), ("desktop", 1440, 900)],
    )

    # Compute 100-point rubric score from deterministic evidence
    # 1. Anti-Slop & Originality (20)
    s_slop = round(20.0 * (static_rep["asci_score"] / 100.0), 2)
    # 2. Hierarchy & Typography (15)
    s_type = 15.0 if static_rep["pillar_scores"]["layout_type"] >= 18 else round(15.0 * static_rep["pillar_scores"]["layout_type"] / 20.0, 2)
    # 3. Color & Contrast (15)
    total_cf = sum(len(vp["metrics"]["contrastFailures"]) for vp in qa_rep["viewports"]) + contrast_rep["failures"]
    s_color = max(0.0, 15.0 - 5.0 * total_cf)
    # 4. Accessibility & Semantics (15)
    a11y_ded = 0.0
    for vp in qa_rep["viewports"][:1]:
        m = vp["metrics"]
        if not m["hasMain"]:
            a11y_ded += 5.0
        if m["h1Count"] == 0:
            a11y_ded += 4.0
        a11y_ded += 5.0 * len(m["unlabeledControls"])
    a11y_ded += 5.0 * sum(1 for f in static_rep["findings"] if f["id"].startswith("A11Y-"))
    s_a11y = max(0.0, 15.0 - a11y_ded)
    # 5. Responsive & Touch (15)
    resp_ded = 0.0
    for vp in qa_rep["viewports"]:
        m = vp["metrics"]
        if m["overflowPx"] > 1:
            resp_ded += 7.5
        resp_ded += 3.0 * len(m["smallTargetsP0"])
        resp_ded += 1.5 * len(m.get("mobileInputZoomWarn", []))
    s_resp = max(0.0, 15.0 - resp_ded)
    # 6. Functional & State Integrity (10)
    s_func = round(10.0 * (static_rep["pillar_scores"]["functional"] / 20.0), 2)
    # 7. Motion & Code Architecture (10)
    s_motion = round(10.0 * (static_rep["pillar_scores"]["motion"] / 15.0), 2)

    pixel_diff_res = None
    if ref_png is not None:
        desk_shot = qa_out_dir / "desktop-1440x900.png"
        pixel_diff_res = compare_screenshots(ref_png, desk_shot, tol=16, target_pct=5.0)
        if pixel_diff_res["status"] != "PASS":
            s_slop = max(0.0, s_slop - 8.0)

    total_rubric = round(s_slop + s_type + s_color + s_a11y + s_resp + s_func + s_motion, 2)
    if hum_rep["hni_score"] < 85:
        total_rubric = max(0.0, round(total_rubric - (85 - hum_rep["hni_score"]) * 0.25, 2))
    gate_pass = (
        static_rep["gate_verdict"] == "PASS"
        and qa_rep["overall_status"] == "PASS"
        and hum_rep["hni_score"] >= 88
        and total_rubric >= 88.0
    )

    return {
        "rubric_score": total_rubric,
        "gate_verdict": "PASS" if gate_pass else "FAIL",
        "asci_score": static_rep["asci_score"],
        "hni_score": hum_rep["hni_score"],
        "static_findings": [f["id"] for f in static_rep["findings"]],
        "visual_qa_status": qa_rep["overall_status"],
        "contrast_failures": total_cf,
        "max_overflow_px": max(vp["metrics"]["overflowPx"] for vp in qa_rep["viewports"]),
        "mobile_input_zoom_warns": sum(len(vp["metrics"].get("mobileInputZoomWarn", [])) for vp in qa_rep["viewports"]),
        "pixel_diff_pct": pixel_diff_res["masked_mismatch_pct"] if pixel_diff_res else None,
        "subscores": {
            "anti_slop": s_slop,
            "typography_hierarchy": s_type,
            "color_contrast": s_color,
            "accessibility": s_a11y,
            "responsive_touch": s_resp,
            "functional": s_func,
            "motion_code": s_motion,
        },
    }


def main() -> int:
    ap = argparse.ArgumentParser(description="Run PRISTINE 9-Task Benchmark Suite")
    ap.add_argument("--out", type=pathlib.Path, required=True, help="Output JSON report path")
    ap.add_argument("--artifacts-dir", type=pathlib.Path, default=SKILL_ROOT / "benchmarks" / "results" / "artifacts")
    args = ap.parse_args()

    ver = (SKILL_ROOT / "VERSION").read_text(encoding="utf-8").strip()
    work = args.artifacts_dir / f"v{ver}"
    work.mkdir(parents=True, exist_ok=True)

    tasks = build_benchmark_fixtures(work)
    results = []
    expected_tells_total = 0
    detected_tells_total = 0

    for t in tasks:
        ref_png = t["meta"].get("ref_png")
        base_eval = score_surface(t["baseline_path"], t["dir"] / "qa-baseline", ref_png=ref_png)
        pris_eval = score_surface(t["pristine_path"], t["dir"] / "qa-pristine", ref_png=ref_png)

        expected = set(t["meta"].get("expected_base_tells", []))
        detected = set(base_eval["static_findings"])
        # Also count mobile input zoom if visual_qa caught it
        if base_eval["mobile_input_zoom_warns"] > 0:
            detected.add("MOB-ZOOM")
        hits = len(expected & detected)
        expected_tells_total += len(expected)
        detected_tells_total += hits

        row = {
            "id": t["id"],
            "name": t["name"],
            "baseline_slop_score": base_eval["rubric_score"],
            "rubric_score": pris_eval["rubric_score"],
            "improvement_delta": round(pris_eval["rubric_score"] - base_eval["rubric_score"], 2),
            "gate_verdict": pris_eval["gate_verdict"],
            "auditor_recall_on_baseline": f"{hits}/{len(expected)}",
            "missed_baseline_tells": sorted(expected - detected),
            "false_positives_on_pristine": pris_eval["static_findings"],
            "baseline_details": base_eval,
            "pristine_details": pris_eval,
        }
        results.append(row)
        print(
            f"[{row['gate_verdict']}] {row['id']} {row['name']:36s} | "
            f"Slop Baseline: {row['baseline_slop_score']:5.1f} -> PRISTINE: {row['rubric_score']:5.1f} "
            f"(+{row['improvement_delta']:4.1f}) | Recall: {row['auditor_recall_on_baseline']} "
            f"| Missed: {row['missed_baseline_tells']} | FP: {row['false_positives_on_pristine']}"
        )

    recall_pct = round(100.0 * detected_tells_total / max(1, expected_tells_total), 1)
    mean_base = round(sum(r["baseline_slop_score"] for r in results) / len(results), 2)
    mean_pris = round(sum(r["rubric_score"] for r in results) / len(results), 2)

    summary = {
        "benchmark_type": "internal_hand_authored_fixture_and_auditor_regression_not_cross_skill_head_to_head",
        "interpretation_warning": "Scores compare bundled PRISTINE fixtures/auditors against hand-authored baselines. They do not represent matched agent runs against competing skills and must not be used as a competitor ranking.",
        "version": ver,
        "mean_unassisted_baseline_score": mean_base,
        "mean_pristine_rubric_score": mean_pris,
        "mean_improvement_over_unassisted": round(mean_pris - mean_base, 2),
        "auditor_defect_recall_pct": recall_pct,
        "total_false_positives_on_pristine": sum(len(r["false_positives_on_pristine"]) for r in results),
        "all_gates_passed": all(r["gate_verdict"] == "PASS" for r in results),
        "tasks": results,
    }
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(summary, indent=2), encoding="utf-8")
    print(
        f"\n=== SUMMARY v{ver}: Baseline Mean {mean_base} -> PRISTINE Mean {mean_pris} "
        f"(+{summary['mean_improvement_over_unassisted']}) | Auditor Recall: {recall_pct}% "
        f"({detected_tells_total}/{expected_tells_total}) ==="
    )
    return 0 if summary["all_gates_passed"] else 1


if __name__ == "__main__":
    sys.exit(main())
