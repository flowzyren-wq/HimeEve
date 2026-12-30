#!/usr/bin/env python3
"""PRISTINE Rendered Visual QA & Cryptographic SHA-256 Evidence Engine (v1.1.0).

Renders local HTML files, directories, or live URLs across canonical viewports
using headless Chromium (Playwright), inspecting real rendered geometry,
computed foreground/background contrast, horizontal overflow, inner clipped
tables/containers, mobile <16px input auto-zoom traps, interactive hit targets,
broken images, console errors, reduced-motion behavior, and emitting
tamper-evident SHA-256 screenshot receipts.
"""

from __future__ import annotations

import argparse
import contextlib
import hashlib
import http.server
import json
import os
import pathlib
import socketserver
import sys
import threading
import time
from typing import List, Optional, Tuple


def ensure_playwright_browsers_env() -> None:
    if "PLAYWRIGHT_BROWSERS_PATH" not in os.environ:
        default_cache = pathlib.Path.home() / ".cache" / "ms-playwright"
        opt_cache = pathlib.Path("/opt/playwright/browsers")
        if not default_cache.exists() and opt_cache.exists():
            os.environ["PLAYWRIGHT_BROWSERS_PATH"] = str(opt_cache)


@contextlib.contextmanager
def serve_local_path(path: pathlib.Path):
    """Serve a local file or directory over an ephemeral localhost HTTP port."""
    path = path.resolve()
    if path.is_file():
        serve_dir = path.parent
        entry_path = "/" + path.name
    else:
        serve_dir = path
        entry_path = "/index.html"

    class QuietHandler(http.server.SimpleHTTPRequestHandler):
        def __init__(self, *a, **kw):
            super().__init__(*a, directory=str(serve_dir), **kw)

        def log_message(self, fmt, *args):
            pass

    class ReusableTCPServer(socketserver.TCPServer):
        allow_reuse_address = True

    with ReusableTCPServer(("127.0.0.1", 0), QuietHandler) as httpd:
        port = httpd.server_address[1]
        thread = threading.Thread(target=httpd.serve_forever, daemon=True)
        thread.start()
        try:
            yield f"http://127.0.0.1:{port}{entry_path}"
        finally:
            httpd.shutdown()


DOM_AUDIT_JS = r"""
(viewportInfo) => {
  function parseRgba(str) {
    if (!str) return [0, 0, 0, 0];
    const m = str.match(/rgba?\(([^)]+)\)/);
    if (!m) return [0, 0, 0, 0];
    const p = m[1].split(/[\s,/]+/).filter(Boolean).map(Number);
    return [p[0] || 0, p[1] || 0, p[2] || 0, p.length >= 4 ? p[3] : 1];
  }
  function composite(fg, bg) {
    const fa = fg[3], ba = bg[3];
    const oa = fa + ba * (1 - fa);
    if (oa <= 1e-6) return [0, 0, 0, 0];
    return [
      (fg[0] * fa + bg[0] * ba * (1 - fa)) / oa,
      (fg[1] * fa + bg[1] * ba * (1 - fa)) / oa,
      (fg[2] * fa + bg[2] * ba * (1 - fa)) / oa,
      oa
    ];
  }
  function lum(rgb) {
    const ch = rgb.slice(0, 3).map(v => {
      const s = Math.max(0, Math.min(255, v)) / 255;
      return s <= 0.04045 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    });
    return 0.2126 * ch[0] + 0.7152 * ch[1] + 0.0722 * ch[2];
  }
  function ratio(fg, bg) {
    const l1 = lum(fg), l2 = lum(bg);
    return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
  }
  function parseFirstGradientStop(bgImg) {
    if (!bgImg || bgImg === 'none') return null;
    const rgbaM = bgImg.match(/rgba?\([^)]+\)/);
    if (rgbaM) return parseRgba(rgbaM[0]);
    const hexM = bgImg.match(/#([0-9a-fA-F]{6})/);
    if (hexM) {
      const h = hexM[1];
      return [parseInt(h.slice(0,2),16), parseInt(h.slice(2,4),16), parseInt(h.slice(4,6),16), 1];
    }
    return null;
  }
  function effectiveBg(el) {
    const layers = [];
    let cur = el;
    while (cur && cur.nodeType === 1) {
      const cs = getComputedStyle(cur);
      const gradStop = parseFirstGradientStop(cs.backgroundImage);
      if (gradStop && gradStop[3] > 0) layers.push(gradStop);
      const c = parseRgba(cs.backgroundColor);
      if (c[3] > 0) layers.push(c);
      if (c[3] >= 0.999) break;
      cur = cur.parentElement;
    }
    let acc = [255, 255, 255, 1];
    for (let i = layers.length - 1; i >= 0; i--) {
      acc = composite(layers[i], acc);
    }
    return acc;
  }
  function isVisible(el) {
    const cs = getComputedStyle(el);
    if (cs.display === 'none' || cs.visibility === 'hidden' || parseFloat(cs.opacity) < 0.05) return false;
    if ((cs.clip && cs.clip !== 'auto') || cs.clipPath === 'inset(50%)') return false;
    const r = el.getBoundingClientRect();
    // Skip off-screen visually-hidden labels/skip-links (left < -1000)
    if (r.right < 0 || r.bottom < 0) return false;
    if (r.width <= 1 && r.height <= 1) return false;
    return r.width > 0 && r.height > 0;
  }

  const docEl = document.documentElement;
  const scrollWidth = docEl.scrollWidth;
  const innerWidth = window.innerWidth;
  const overflowPx = Math.max(0, scrollWidth - innerWidth);

  const overflowCulprits = [];
  if (overflowPx > 1) {
    for (const el of document.querySelectorAll('body *')) {
      const r = el.getBoundingClientRect();
      if (r.right > innerWidth + 2) {
        overflowCulprits.push(`${el.tagName.toLowerCase()}${el.id ? '#'+el.id : ''}${el.className && typeof el.className === 'string' ? '.'+el.className.trim().split(/\s+/)[0] : ''} (right=${Math.round(r.right)}px)`);
        if (overflowCulprits.length >= 5) break;
      }
    }
  }

  // Detect inner horizontally clipped scroll containers on standard mobile (>=375px)
  const clippedScrollRegions = [];
  if (viewportInfo.width >= 375) {
    for (const el of document.querySelectorAll('div, section, main')) {
      if (!isVisible(el)) continue;
      const cs = getComputedStyle(el);
      if ((cs.overflowX === 'auto' || cs.overflowX === 'scroll' || cs.overflowX === 'hidden') && el.scrollWidth > el.clientWidth + 8) {
        clippedScrollRegions.push(`${el.tagName.toLowerCase()}${el.className ? '.'+String(el.className).trim().split(/\s+/)[0] : ''} (${el.clientWidth}px < ${el.scrollWidth}px)`);
      }
    }
  }

  const brokenImages = [];
  for (const img of document.querySelectorAll('img')) {
    if (!img.complete || img.naturalWidth === 0) {
      brokenImages.push(img.getAttribute('src') || '<empty-src>');
    }
  }

  const smallTargetsP0 = [];
  const smallTargetsMobileWarn = [];
  const mobileInputZoomWarn = [];
  const unlabeledControls = [];
  const interactiveSel = 'button, a[href], input:not([type="hidden"]), select, textarea, [role="button"], [role="tab"]';
  for (const el of document.querySelectorAll(interactiveSel)) {
    if (!isVisible(el)) continue;
    if (el.disabled || el.getAttribute('aria-disabled') === 'true') continue;
    const r = el.getBoundingClientRect();
    const cs = getComputedStyle(el);
    const isInlineLink = el.tagName === 'A' && cs.display === 'inline';
    if (!isInlineLink) {
      if (r.width < 24 || r.height < 24) {
        smallTargetsP0.push(`${el.tagName.toLowerCase()} "${(el.innerText || el.getAttribute('aria-label') || '').trim().slice(0,24)}" (${Math.round(r.width)}x${Math.round(r.height)}px)`);
      } else if (viewportInfo.width <= 430 && (r.height < 40 || r.width < 40)) {
        smallTargetsMobileWarn.push(`${el.tagName.toLowerCase()} "${(el.innerText || el.getAttribute('aria-label') || '').trim().slice(0,24)}" (${Math.round(r.width)}x${Math.round(r.height)}px)`);
      }
    }
    if (viewportInfo.width <= 430 && ['INPUT', 'SELECT', 'TEXTAREA'].includes(el.tagName)) {
      const itype = (el.getAttribute('type') || 'text').toLowerCase();
      if (!['range', 'checkbox', 'radio', 'color'].includes(itype)) {
        const fsz = parseFloat(cs.fontSize) || 16;
        if (fsz < 16) {
          mobileInputZoomWarn.push(`${el.tagName.toLowerCase()}${el.id ? '#'+el.id : ''} (${fsz}px < 16px iOS zoom floor)`);
        }
      }
    }
    if (el.tagName === 'BUTTON') {
      const name = (el.innerText || el.getAttribute('aria-label') || el.getAttribute('title') || '').trim();
      if (!name && !el.getAttribute('aria-labelledby')) {
        unlabeledControls.push('button(icon-only unlabeled)');
      }
    }
  }

  const contrastFailures = [];
  const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  const checkedEls = new Set();
  let node;
  while ((node = walker.nextNode())) {
    if (!node.nodeValue || !node.nodeValue.trim()) continue;
    const el = node.parentElement;
    if (!el || checkedEls.has(el) || !isVisible(el)) continue;
    checkedEls.add(el);
    const cs = getComputedStyle(el);
    const fg = parseRgba(cs.color);
    const bg = effectiveBg(el);
    const effFg = composite(fg, bg);
    const cr = ratio(effFg, bg);
    const fontSize = parseFloat(cs.fontSize) || 16;
    const fontWeight = parseInt(cs.fontWeight, 10) || 400;
    const isLarge = fontSize >= 24 || (fontSize >= 18.66 && fontWeight >= 700);
    const minReq = isLarge ? 3.0 : 4.5;
    if (cr + 0.05 < minReq) {
      contrastFailures.push({
        tag: el.tagName.toLowerCase(),
        sample: node.nodeValue.trim().slice(0, 36),
        ratio: Number(cr.toFixed(2)),
        required: minReq,
        fg: cs.color,
        bg: `rgb(${Math.round(bg[0])},${Math.round(bg[1])},${Math.round(bg[2])})`
      });
      if (contrastFailures.length >= 10) break;
    }
  }

  return {
    scrollWidth,
    innerWidth,
    overflowPx,
    overflowCulprits,
    clippedScrollRegions: clippedScrollRegions.slice(0, 6),
    brokenImages,
    smallTargetsP0: smallTargetsP0.slice(0, 8),
    smallTargetsMobileWarn: smallTargetsMobileWarn.slice(0, 8),
    mobileInputZoomWarn: mobileInputZoomWarn.slice(0, 8),
    unlabeledControls: unlabeledControls.slice(0, 8),
    contrastFailures,
    hasMain: Boolean(document.querySelector('main, [role="main"]')),
    h1Count: document.querySelectorAll('h1').length,
    interactiveCount: document.querySelectorAll(interactiveSel).length
  };
}
"""


def parse_viewports(raw: str) -> List[Tuple[str, int, int]]:
    out = []
    for item in raw.split(","):
        item = item.strip()
        if ":" in item:
            label, dims = item.split(":", 1)
        else:
            dims = item
            label = f"vp-{dims}"
        w_s, h_s = dims.lower().split("x", 1)
        out.append((label.strip(), int(w_s), int(h_s)))
    return out


def sha256_file(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    h.update(path.read_bytes())
    return h.hexdigest()


def run_visual_qa(
    target: str,
    out_dir: pathlib.Path,
    viewports: List[Tuple[str, int, int]],
    theme: Optional[str] = None,
) -> dict:
    ensure_playwright_browsers_env()
    from playwright.sync_api import sync_playwright

    out_dir.mkdir(parents=True, exist_ok=True)
    is_url = target.startswith(("http://", "https://"))

    ctx_mgr = contextlib.nullcontext(target) if is_url else serve_local_path(pathlib.Path(target))
    viewport_reports = []

    with ctx_mgr as url, sync_playwright() as p:
        browser = p.chromium.launch(headless=True)
        for label, width, height in viewports:
            context = browser.new_context(
                viewport={"width": width, "height": height},
                device_scale_factor=1,
                color_scheme="dark" if theme == "dark" else "light",
            )
            page = context.new_page()
            vp_console_errs: List[str] = []
            vp_page_errs: List[str] = []
            page.on(
                "console",
                lambda msg, ce=vp_console_errs: ce.append(msg.text) if msg.type == "error" else None,
            )
            page.on("pageerror", lambda exc, pe=vp_page_errs: pe.append(str(exc)))

            page.goto(url, wait_until="networkidle", timeout=30000)
            if theme:
                page.evaluate(f"document.documentElement.setAttribute('data-theme', {theme!r});")
                page.wait_for_timeout(80)

            dom_metrics = page.evaluate(DOM_AUDIT_JS, {"width": width, "height": height})

            shot_name = f"{label}-{width}x{height}{'-' + theme if theme else ''}.png"
            shot_path = out_dir / shot_name
            page.screenshot(path=str(shot_path), full_page=True)

            reduced_motion_checked = False
            if width >= 1024:
                page.emulate_media(reduced_motion="reduce")
                reduced_motion_checked = page.evaluate(
                    "window.matchMedia('(prefers-reduced-motion: reduce)').matches"
                )

            vp_pass = (
                dom_metrics["overflowPx"] <= 1
                and len(dom_metrics["brokenImages"]) == 0
                and len(dom_metrics["smallTargetsP0"]) == 0
                and len(dom_metrics["mobileInputZoomWarn"]) == 0
                and len(dom_metrics["unlabeledControls"]) == 0
                and len(dom_metrics["contrastFailures"]) == 0
                and len(vp_console_errs) == 0
                and len(vp_page_errs) == 0
            )

            viewport_reports.append({
                "label": label,
                "width": width,
                "height": height,
                "status": "PASS" if vp_pass else "FAIL",
                "screenshot": {
                    "filename": shot_name,
                    "path": str(shot_path.resolve()),
                    "bytes": shot_path.stat().st_size,
                    "sha256": sha256_file(shot_path),
                },
                "console_errors": vp_console_errs,
                "page_errors": vp_page_errs,
                "reduced_motion_media_active": reduced_motion_checked,
                "metrics": dom_metrics,
            })
            context.close()
        browser.close()

    overall_pass = all(v["status"] == "PASS" for v in viewport_reports)
    receipt = {
        "schema": "pristine.visual-qa-receipt.v1.1",
        "timestamp": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
        "target": target,
        "theme": theme or "default",
        "overall_status": "PASS" if overall_pass else "FAIL",
        "viewports": viewport_reports,
    }
    receipt_path = out_dir / f"visual-qa-receipt{'-' + theme if theme else ''}.json"
    receipt_path.write_text(json.dumps(receipt, indent=2), encoding="utf-8")
    receipt["receipt_path"] = str(receipt_path.resolve())
    return receipt


def main() -> int:
    ap = argparse.ArgumentParser(description="PRISTINE Headless Multi-Viewport Visual QA & SHA-256 Receipt Generator")
    ap.add_argument("target", help="Local HTML file, directory, or http(s) URL")
    ap.add_argument("--out-dir", type=pathlib.Path, default=pathlib.Path("./visual-qa-out"), help="Output directory")
    ap.add_argument(
        "--viewports",
        default="mobile-compact:320x568,mobile:390x844,tablet:768x1024,desktop:1440x900",
        help="Comma-separated label:WxH viewport list",
    )
    ap.add_argument("--theme", choices=["light", "dark"], help="Optional data-theme / color-scheme override")
    ap.add_argument("--json", action="store_true", help="Print full JSON receipt to stdout")
    args = ap.parse_args()

    receipt = run_visual_qa(args.target, args.out_dir, parse_viewports(args.viewports), theme=args.theme)
    if args.json:
        print(json.dumps(receipt, indent=2))
    else:
        print(f"[{receipt['overall_status']}] Visual QA for {receipt['target']} -> {receipt['receipt_path']}")
        for vp in receipt["viewports"]:
            m = vp["metrics"]
            print(
                f"  [{vp['status']}] {vp['label']} ({vp['width']}x{vp['height']}) | "
                f"overflow={m['overflowPx']}px | contrast_fails={len(m['contrastFailures'])} | "
                f"small_P0={len(m['smallTargetsP0'])} | zoom_warn={len(m['mobileInputZoomWarn'])} | "
                f"clipped={len(m['clippedScrollRegions'])} | sha256={vp['screenshot']['sha256'][:12]}..."
            )
            for cf in m["contrastFailures"][:3]:
                print(f"    CONTRAST FAIL: <{cf['tag']}> '{cf['sample']}' {cf['ratio']}:1 < {cf['required']}:1 ({cf['fg']} on {cf['bg']})")
            if m["overflowCulprits"]:
                print(f"    OVERFLOW: {m['overflowCulprits']}")
            if m["smallTargetsP0"]:
                print(f"    SMALL TARGETS (P0 <24px): {m['smallTargetsP0']}")
            if m["mobileInputZoomWarn"]:
                print(f"    MOBILE INPUT ZOOM (<16px): {m['mobileInputZoomWarn']}")
            if m["clippedScrollRegions"]:
                print(f"    CLIPPED SCROLL REGION: {m['clippedScrollRegions']}")
    return 0 if receipt["overall_status"] == "PASS" else 1


if __name__ == "__main__":
    sys.exit(main())
