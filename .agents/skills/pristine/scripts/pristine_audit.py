#!/usr/bin/env python3
"""PRISTINE Anti-Slop & Craft Index (ASCI 0-100) Static & Structural Auditor (v1.1.0).

Scans HTML, CSS, JSX, TSX, Vue, and Svelte files for:
- Visual & Surface Slop (VS-01..VS-06, including 2nd-gen reactionary clichés)
- Layout & Structural Slop (LS-01 cloned 3-card grids, LS-03 box-in-box nesting, LS-05 100vw)
- Typography & Copywriting Slop (TC-01 emoji icons, TC-02 eyebrow pill spam, TC-04..TC-06)
- Motion, Interaction & Functional Slop (MF-01 dead links, MF-02 transition:all, MF-03 hover scale,
  MF-04 reduced-motion, MF-06 CSS-to-DOM left-border stripes, MF-07 scale(0)/ease-in/layout keyframes)
- Token discipline, semantic landmarks, accessible labels, and OVERRIDE annotations.
"""

from __future__ import annotations

import argparse
import json
import pathlib
import re
import sys
from typing import Dict, List, Set

from bs4 import BeautifulSoup, Tag

SUPPORTED_EXTS = {".html", ".htm", ".css", ".scss", ".jsx", ".tsx", ".vue", ".svelte"}

SEVERITY_DEDUCTION = {
    "P0": 20,
    "HIGH": 10,
    "MEDIUM": 4,
    "LOW": 2,
}

EMOJI_UI_RE = re.compile(r"[\U0001F300-\U0001FAFF\u2728\u26A1\u2B50\u2764\uFE0F]")
BUZZWORDS_RE = re.compile(
    r"\b(supercharge|unleash|revolutionize|seamlessly|synergy|synergistically|next-gen|game-changer|elevate your digital)\b",
    re.I,
)
FAKE_PROOF_RE = re.compile(
    r"(trusted by \d[\d,+]*\+?\s+(?:teams|companies|users|enterprises)|acmecorp|globex|lorem ipsum|\[todo\]|\[placeholder\])",
    re.I,
)
DEFAULT_PURPLE_GRADIENT_RE = re.compile(
    r"(from-(?:indigo|purple|violet)-[456789]00[^>\"']*to-(?:purple|pink|cyan|fuchsia)-[456789]00|"
    r"linear-gradient\([^)]*(?:#6366f1|#8b5cf6|#a855f7|#312e81|#581c87)[^)]*(?:#ec4899|#06b6d4|#a855f7|#8b5cf6|#0f172a))",
    re.I,
)
SECOND_GEN_CLICHE_RE = re.compile(
    r"(#f4f1ea|#f5f2eb)[\s\S]{0,240}(#d97757|#c86b4b)|(#d97757|#c86b4b)[\s\S]{0,240}(#f4f1ea|#f5f2eb)",
    re.I,
)
GRADIENT_TEXT_RE = re.compile(
    r"(bg-clip-text\s+text-transparent|text-transparent\s+bg-clip-text|background-clip\s*:\s*text)",
    re.I,
)
LAYOUT_KEYFRAMES_RE = re.compile(
    r"@keyframes\s+[a-zA-Z0-9_-]+\s*\{[\s\S]*?\b(?:top|left|right|bottom|width|height|margin)\s*:",
    re.I,
)
OVERRIDE_RE = re.compile(r"OVERRIDE:\s*([A-Z]{2,4}-\d{2})\s*->\s*([^\n*<>]+)")


def collect_files(target: pathlib.Path) -> List[pathlib.Path]:
    if target.is_file():
        return [target]
    files = []
    for p in sorted(target.rglob("*")):
        if any(part in {"node_modules", ".git", "dist", "build", ".next"} for part in p.parts):
            continue
        if p.is_file() and p.suffix.lower() in SUPPORTED_EXTS:
            files.append(p)
    return files


def extract_css_bordered_classes(css_text: str) -> Tuple[Set[str], Set[str], Set[str], Set[str]]:
    """Return class names with: (1) full borders, (2) heavy/oversized-radius boxes, (3) left-accent stripes, (4) eyebrow styles."""
    bordered_classes: Set[str] = set()
    heavy_box_classes: Set[str] = set()
    left_stripe_classes: Set[str] = set()
    eyebrow_classes: Set[str] = set()
    clean = re.sub(r"/\*.*?\*/", "", css_text, flags=re.S)
    for m in re.finditer(r"([^{}]+)\{([^{}]*)\}", clean):
        sel, body = m.group(1), m.group(2)
        cls_names = re.findall(r"\.([a-zA-Z0-9_-]+)", sel)
        if not cls_names:
            continue
        if re.search(r"(?<![a-z-])border\s*:\s*[1-9]\d*px\s+solid", body, re.I) and re.search(
            r"padding\s*:\s*(?:1[6-9]|[2-9]\d)px", body, re.I
        ):
            bordered_classes.update(cls_names)
            if re.search(r"(?<![a-z-])border\s*:\s*[2-9]\d*px\s+solid", body, re.I) or re.search(
                r"border-radius\s*:\s*(?:2\d|[3-9]\d)px", body, re.I
            ):
                heavy_box_classes.update(cls_names)
        if re.search(r"border-left\s*:\s*[3456]px\s+solid", body, re.I):
            left_stripe_classes.update(cls_names)
        if re.search(r"text-transform\s*:\s*uppercase", body, re.I) and re.search(
            r"letter-spacing\s*:\s*0\.[123]\d*em", body, re.I
        ):
            eyebrow_classes.update(cls_names)
    return bordered_classes, heavy_box_classes, left_stripe_classes, eyebrow_classes


def element_has_box_border(el: Tag, bordered_classes: Set[str]) -> bool:
    classes = set(el.get("class") or [])
    if classes & bordered_classes:
        return True
    # Tailwind bordered padded card detection
    if "border" in classes and any(c.startswith(("p-4", "p-5", "p-6", "p-8", "rounded-2xl", "rounded-3xl")) for c in classes):
        return True
    style = el.get("style") or ""
    return bool(re.search(r"(?<![a-z-])border\s*:\s*[1-9]", style) and re.search(r"padding\s*:", style))


def audit_target(target: pathlib.Path) -> dict:
    files = collect_files(target)
    if not files:
        return {"error": f"No supported UI files found in {target}", "asci_score": 0}

    combined = "\n".join(f.read_text(encoding="utf-8", errors="ignore") for f in files)
    html_text = "\n".join(
        f.read_text(encoding="utf-8", errors="ignore")
        for f in files
        if f.suffix.lower() in {".html", ".htm", ".jsx", ".tsx", ".vue", ".svelte"}
    )

    overrides: Dict[str, str] = {m.group(1): m.group(2).strip() for m in OVERRIDE_RE.finditer(combined)}
    findings: List[dict] = []
    seen_page_ids: Set[str] = set()

    def add_finding(
        fid: str,
        pillar: str,
        severity: str,
        location: str,
        what: str,
        why: str,
        fix: str,
        page_level: bool = True,
    ) -> None:
        if fid in overrides:
            return
        if page_level and fid in seen_page_ids:
            return
        if page_level:
            seen_page_ids.add(fid)
        findings.append({
            "id": fid,
            "pillar": pillar,
            "severity": severity,
            "location": location,
            "what": what,
            "why": why,
            "fix": fix,
            "deduction": SEVERITY_DEDUCTION[severity],
        })

    # 1. Visual & Surface Checks
    if GRADIENT_TEXT_RE.search(combined):
        add_finding(
            "VS-01",
            "visual",
            "P0",
            "Headline / CSS",
            "Gradient-clipped text (`background-clip: text` / `bg-clip-text`)",
            "Destroys glyph contrast and is the strongest statistical fingerprint of generic AI output",
            "Use solid high-contrast `--ink-primary` ink with tight optical tracking (`-0.03em`) and clear scale",
        )
    elif DEFAULT_PURPLE_GRADIENT_RE.search(combined):
        add_finding(
            "VS-01",
            "visual",
            "HIGH",
            "Surface / Stylesheet",
            "Unmotivated default indigo/purple/pink/cyan gradient wash",
            "Repeats default LLM SaaS palette without brand provenance",
            "Replace with 3-tier neutral surfaces plus one domain-anchored semantic accent (or document OVERRIDE)",
        )

    if SECOND_GEN_CLICHE_RE.search(combined):
        add_finding(
            "VS-04",
            "visual",
            "MEDIUM",
            "Palette / Stylesheet",
            "2nd-generation warm-cream (`#F4F1EA`) + terracotta (`#D97757`) AI default cluster",
            "Trades 1st-gen purple slop for 2nd-gen reactionary editorial cliché without explicit brand grounding",
            "Select a domain-authentic palette or document `OVERRIDE: VS-04 -> editorial-brand` when intentional",
        )

    blur_hits = len(re.findall(r"backdrop-filter\s*:\s*blur|backdrop-blur", combined, re.I))
    if blur_hits >= 3:
        add_finding(
            "VS-02",
            "visual",
            "HIGH",
            f"Stylesheet ({blur_hits} occurrences)",
            "Stacked glassmorphism (`backdrop-filter: blur` repeated across multiple elements)",
            "Causes mobile GPU overdraw and unpredictable foreground text contrast",
            "Use solid semantic surface tokens (`--bg-surface`, `--bg-elevated`); limit blur to at most 1 sticky header",
        )

    if re.search(r"0\s+0\s+(?:2\d|3\d|4\d|5\d)px\s+rgba?\([^)]*(?:139,\s*92,\s*246|168,\s*85,\s*247|99,\s*102,\s*241)", combined, re.I):
        add_finding(
            "VS-03",
            "visual",
            "HIGH",
            "Box-shadow / Glow",
            "Colored neon glow shadow (`0 0 25px+` purple/indigo)",
            "Substitutes decorative glow for structural hierarchy",
            "Use crisp `1px` `--border-subtle` hairlines and subtle physical ambient elevation",
        )

    style_without_root = re.sub(r":root[^{]*\{[^{}]*\}|\[data-theme[^\]]*\][^{]*\{[^{}]*\}", "", combined, flags=re.S)
    non_svg = re.sub(r"<svg[\s\S]*?</svg>", "", style_without_root, flags=re.I)
    raw_hexes = re.findall(r"#[0-9a-fA-F]{3,8}\b", non_svg)
    token_uses = len(re.findall(r"var\(--[a-zA-Z0-9_-]+", combined))
    if len(raw_hexes) > 6 and token_uses < len(raw_hexes):
        add_finding(
            "VS-TOK",
            "visual",
            "MEDIUM",
            f"Styles ({len(raw_hexes)} raw hex literals vs {token_uses} token refs)",
            "Raw hex color sprawl bypassing semantic design tokens",
            "Prevents reliable light/dark theming and creates inconsistent contrast",
            "Move colors into `:root` / `[data-theme]` semantic tokens and reference via `var(--*)`",
        )

    # 2. Typography & Copywriting Checks
    if html_text and EMOJI_UI_RE.search(html_text):
        add_finding(
            "TC-01",
            "layout_type",
            "HIGH",
            "UI Markup",
            "Emoji characters used as functional UI icons or section badges",
            "Renders inconsistently across OS platforms and lacks stroke/color token alignment",
            "Replace functional emojis with uniform inline `<svg aria-hidden=\"true\">` icons",
        )

    if FAKE_PROOF_RE.search(combined) and 'data-sample="true"' not in combined:
        add_finding(
            "TC-04",
            "functional",
            "P0",
            "Copy / Social Proof",
            "Fabricated social proof, placeholder company names, or `Lorem ipsum` / `[TODO]`",
            "Deceptive in production and immediately recognizable as hallucinated placeholder content",
            "Remove unverified logos/claims or explicitly mark sample datasets with `data-sample=\"true\"`",
        )

    if BUZZWORDS_RE.search(combined):
        add_finding(
            "TC-05",
            "layout_type",
            "MEDIUM",
            "Copywriting",
            "Generic AI marketing buzzwords ('supercharge', 'unleash', 'seamlessly', 'synergy')",
            "Fails to communicate concrete product mechanism or user outcome",
            "Rewrite using plain noun-verb domain statements describing exact inputs and outcomes",
        )

    has_numbers_table = bool(re.search(r"<table|\bkpi\b|\bmetric\b|\$\d|\bms\b", combined, re.I))
    if has_numbers_table and "tabular-nums" not in combined:
        add_finding(
            "TC-06",
            "layout_type",
            "MEDIUM",
            "Numeric Typography",
            "Metrics or data tables missing `font-variant-numeric: tabular-nums`",
            "Proportional digits misalign vertically in columns and jitter during live updates",
            "Add `font-variant-numeric: tabular-nums` to metric values, prices, and numeric table cells",
        )

    # 3. Motion & Physicality Checks
    if re.search(r"transition\s*:\s*all\b|\btransition-all\b", combined):
        add_finding(
            "MF-02",
            "motion",
            "P0",
            "Transitions",
            "Unbounded `transition: all` / `transition-all` detected",
            "Animates unintended layout properties on resize/theme switch and causes style recalc jank",
            "Specify exact compositor/color properties (`transform`, `opacity`, `background-color`, `border-color`)",
        )

    if re.search(r"hover:scale-1(?:05|10|25)|:hover\s*\{[^}]*scale\(1\.(?:0[4-9]|[12]\d)\)", combined):
        add_finding(
            "MF-03",
            "motion",
            "HIGH",
            "Hover States",
            "Card/element scale-up on hover (`hover:scale-105+`)",
            "Blurs subpixel text rendering and crowds neighboring grid items",
            "Use subtle border/surface luminance shift on hover (`@media (hover: hover)`) and `scale(0.985)` only on `:active`",
        )

    if (
        re.search(r"scale\(\s*0(?:\.0+)?\s*\)", combined)
        or re.search(r"transition[^;{}]*\bease-in\b(?!-out)", combined)
        or LAYOUT_KEYFRAMES_RE.search(combined)
        or re.search(r"\banimate-bounce\b", combined)
    ):
        add_finding(
            "MF-07",
            "motion",
            "HIGH",
            "Motion Physicality / Compositor",
            "`scale(0)` singularity entrance, sluggish `ease-in` UI transition, layout-thrashing `@keyframes`, or decorative bounce",
            "Violates physical motion origin rules and triggers main-thread layout recalculation or distraction",
            "Use `scale(0.96)` + `opacity: 0` from trigger `transform-origin`, `ease-out` curves, and GPU-only `transform`/`opacity`",
        )

    if re.search(r"(?:height|min-height)\s*:\s*100vh\b", combined) and "100dvh" not in combined:
        add_finding(
            "VS-07",
            "a11y_responsive",
            "MEDIUM",
            "Mobile Viewport Height",
            "`100vh` used without `100dvh` progressive override",
            "Clips sticky bottom actions under iOS Safari and Android Chrome dynamic URL bars",
            "Add `min-height: 100dvh` immediately after `100vh` fallback",
        )

    if re.search(r"outline\s*:\s*(?:none|0)\b", combined) and ":focus-visible" not in combined:
        add_finding(
            "A11Y-OUTLINE",
            "a11y_responsive",
            "P0",
            "Focus Visibility",
            "`outline: none` / `outline: 0` without a high-contrast `:focus-visible` replacement",
            "Erases keyboard focus indicator (WCAG 2.4.7 / 2.4.11 failure)",
            "Provide `:focus-visible { outline: 2px solid var(--accent-primary); outline-offset: 2px; }`",
        )

    if re.search(r'data-y-min\s*=\s*"[1-9]|yMin\s*:\s*[1-9]\d*', combined):
        add_finding(
            "DV-01",
            "functional",
            "P0",
            "Data Visualization Axis",
            "Truncated non-zero baseline (`yMin > 0`) on categorical bar comparison",
            "Visually exaggerates small percentage differences by 5x–10x",
            "Anchor bar chart baselines strictly at `0` or switch to a dot/line plot for narrow ranges",
        )

    has_motion = bool(re.search(r"@keyframes|\btransition\s*:|\banimation\s*:", combined))
    if has_motion and "prefers-reduced-motion" not in combined:
        add_finding(
            "MF-04",
            "motion",
            "P0",
            "Accessibility / Motion",
            "Animations/transitions present without `@media (prefers-reduced-motion: reduce)`",
            "Violates WCAG 2.3.3 motion sensitivity requirements",
            "Add `@media (prefers-reduced-motion: reduce)` disabling spatial movement while preserving calm state opacity/color",
        )

    if re.search(r"\bwidth\s*:\s*100vw\b", combined):
        add_finding(
            "LS-05",
            "a11y_responsive",
            "HIGH",
            "Viewport Sizing",
            "`width: 100vw` used on page container",
            "Includes scrollbar width on desktop browsers, causing permanent horizontal page overflow",
            "Use `width: 100%` with `overflow-x: clip` on `html, body`",
        )

    # 4. DOM Structural, Layout & Accessibility Checks
    if html_text and "<html" in html_text.lower():
        soup = BeautifulSoup(html_text, "html.parser")
        bordered_classes, heavy_box_classes, left_stripe_classes, eyebrow_classes = extract_css_bordered_classes(combined)

        # LS-01: Cloned 3-Card Icon-Box Feature Grid
        for container in soup.find_all(["div", "section", "ul"]):
            direct_children = [c for c in container.find_all(recursive=False) if isinstance(c, Tag)]
            if len(direct_children) >= 3:
                signatures = []
                for child in direct_children:
                    child_tags = [t.name for t in child.find_all(recursive=False) if isinstance(t, Tag)]
                    txt_len = len(child.get_text(" ", strip=True))
                    # Canonical slop card: 3-tag pattern like [div/span(icon), h3/h4, p] with short blurb
                    if len(child_tags) == 3 and child_tags[1] in {"h2", "h3", "h4"} and child_tags[2] == "p" and txt_len < 160:
                        signatures.append(tuple(child_tags))
                if len(signatures) >= 3 and len(set(signatures)) == 1:
                    add_finding(
                        "LS-01",
                        "layout_type",
                        "HIGH",
                        f"<{container.name}> ({len(signatures)} identical icon+title+blurb cards)",
                        "Cloned 3-column icon-box feature grid",
                        "Treats unequal product capabilities as interchangeable filler cards",
                        "Promote primary workflow to an asymmetric specimen/preview and present secondary specs as divided rows or a table",
                    )
                    break

        # LS-03: Nested Box-in-Box Card Disease (>=3 nested bordered containers OR 2 nested heavy/24px-rounded boxes)
        for el in soup.find_all(["div", "section", "article"]):
            if element_has_box_border(el, bordered_classes):
                bordered_anc_els = [
                    anc
                    for anc in el.parents
                    if isinstance(anc, Tag) and anc.name in {"div", "section", "article"} and element_has_box_border(anc, bordered_classes)
                ]
                el_heavy = bool((set(el.get("class") or []) & heavy_box_classes) or "rounded-3xl" in (el.get("class") or []))
                anc_heavy = any(
                    bool((set(a.get("class") or []) & heavy_box_classes) or "rounded-3xl" in (a.get("class") or []))
                    for a in bordered_anc_els
                )
                if len(bordered_anc_els) >= 2 or (len(bordered_anc_els) >= 1 and el_heavy and anc_heavy):
                    add_finding(
                        "LS-03",
                        "layout_type",
                        "HIGH",
                        f"<{el.name}> ({len(bordered_anc_els) + 1} nested bordered containers)",
                        "Nested box-in-box bordered container nesting (non-concentric or triple-bordered)",
                        "Wastes mobile width on compounded padding and pinches corners with non-concentric borders",
                        "Remove inner card borders; group nested fields using whitespace, concentric radii (`R_out = R_in + pad`), and 1px dividers",
                    )
                    break

        # TC-02: Eyebrow Pill Spam (>=3 uppercase tracked eyebrow labels)
        eyebrow_dom_hits = 0
        for el in soup.find_all(["span", "div", "p"]):
            cls_set = set(el.get("class") or [])
            txt = el.get_text(strip=True)
            is_tw_eyebrow = "uppercase" in cls_set and any(c.startswith("tracking-") for c in cls_set)
            if (cls_set & eyebrow_classes or is_tw_eyebrow) and 2 <= len(txt) <= 36:
                eyebrow_dom_hits += 1
        if eyebrow_dom_hits >= 3:
            add_finding(
                "TC-02",
                "layout_type",
                "MEDIUM",
                f"Headings ({eyebrow_dom_hits} uppercase tracked eyebrow badges)",
                "Repetitive uppercase tracked-out eyebrow pills above every section heading",
                "Mechanical AI filler when section headings lack specificity",
                "Delete decorative eyebrow pills; let specific `<h2>` headings carry section hierarchy",
            )

        # MF-06: Left-Border Accent Stripe Spam (CSS-to-DOM + Tailwind resolved!)
        left_border_dom_hits = 0
        for el in soup.find_all(["div", "article", "section", "li"]):
            cls_set = set(el.get("class") or [])
            st = el.get("style") or ""
            if (
                (cls_set & left_stripe_classes)
                or "border-l-4" in cls_set
                or re.search(r"border-left\s*:\s*[3456]px\s+solid", st)
            ):
                left_border_dom_hits += 1
        if left_border_dom_hits >= 3:
            add_finding(
                "MF-06",
                "visual",
                "MEDIUM",
                f"Cards ({left_border_dom_hits} DOM elements with thick left-border stripes)",
                "Repeated thick left-border accent stripes across non-alert cards",
                "Canonical LLM dashboard tell that mimics warning callouts on ordinary cards",
                "Remove card left-borders; reserve them strictly for semantic alert banners or active nav items",
            )

        # Landmarks & Headings
        if not soup.find("main") and not soup.find(attrs={"role": "main"}):
            add_finding(
                "A11Y-MAIN",
                "a11y_responsive",
                "HIGH",
                "Document Landmarks",
                "Full HTML document missing `<main>` landmark",
                "Screen-reader users cannot jump directly to primary workspace content",
                "Wrap primary screen content in `<main id=\"main-content\">`",
            )
        if len(soup.find_all("h1")) == 0:
            add_finding(
                "A11Y-H1",
                "a11y_responsive",
                "MEDIUM",
                "Heading Hierarchy",
                "Document missing primary `<h1>` heading",
                "Weakens document outline and screen-reader orientation",
                "Provide a single descriptive `<h1>` naming the screen or primary proposition",
            )

        dead_links = [
            a for a in soup.find_all("a")
            if a.get("href", "").strip() in {"#", "", "javascript:void(0)"}
            and not a.get("onclick")
            and not a.get("data-action")
        ]
        if dead_links:
            add_finding(
                "MF-01",
                "functional",
                "P0",
                f"Links ({len(dead_links)} `<a href=\"#\">`)",
                "Dead anchor links (`href=\"#\"` or empty) with no destination or action",
                "Creates fake screenshot-grade UI chrome that fails on click",
                "Use real section/route URLs for navigation or `<button type=\"button\">` wired to real state",
            )

        pseudo_btns = [
            el for el in soup.find_all(["div", "span"])
            if el.get("onclick") and (not el.get("role") or el.get("tabindex") is None)
        ]
        if pseudo_btns:
            add_finding(
                "A11Y-PSEUDO",
                "a11y_responsive",
                "P0",
                f"Interactive DOM ({len(pseudo_btns)} `<div/span onclick>`)",
                "Non-semantic `<div/span onclick>` without keyboard focusability or button semantics",
                "Completely unreachable by keyboard Tab and invisible to assistive tech",
                "Replace with native `<button type=\"button\">`",
            )

        labels_for = {lbl.get("for") for lbl in soup.find_all("label") if lbl.get("for")}
        unlabeled_inputs = []
        for inp in soup.find_all(["input", "select", "textarea"]):
            itype = (inp.get("type") or "text").lower()
            if itype in {"hidden", "submit", "button", "reset"}:
                continue
            has_id_label = inp.get("id") and inp.get("id") in labels_for
            has_parent_label = inp.find_parent("label") is not None
            has_aria = bool(inp.get("aria-label") or inp.get("aria-labelledby"))
            if not (has_id_label or has_parent_label or has_aria):
                unlabeled_inputs.append(inp.get("name") or inp.get("placeholder") or itype)
        if unlabeled_inputs:
            add_finding(
                "A11Y-LABEL",
                "a11y_responsive",
                "P0",
                f"Form Controls ({len(unlabeled_inputs)} unlabeled)",
                f"Form inputs missing `<label>` or `aria-label`: {unlabeled_inputs[:4]}",
                "Placeholders vanish on typing and fail WCAG 3.3.2 / 4.1.2 accessible naming",
                "Associate every input with an explicit `<label for=\"...\">`",
            )

        unlabeled_btns = []
        untyped_form_btns = []
        for btn in soup.find_all("button"):
            visible_txt = btn.get_text(strip=True)
            if not visible_txt and not (btn.get("aria-label") or btn.get("aria-labelledby") or btn.get("title")):
                unlabeled_btns.append(str(btn)[:60])
            if btn.find_parent("form") is not None and not btn.get("type"):
                untyped_form_btns.append(visible_txt or "button")
        if unlabeled_btns:
            add_finding(
                "A11Y-BTN",
                "a11y_responsive",
                "P0",
                f"Buttons ({len(unlabeled_btns)} unlabeled icon buttons)",
                "Icon-only `<button>` with no visible text or `aria-label`",
                "Announced simply as 'button' with zero meaning to screen readers",
                "Add descriptive `aria-label` (e.g., `aria-label=\"Close drawer\"`)",
            )
        if untyped_form_btns:
            add_finding(
                "MF-08",
                "functional",
                "MEDIUM",
                f"Form Buttons ({len(untyped_form_btns)} missing `type`)",
                f"`<button>` inside `<form>` missing explicit `type` attribute: {untyped_form_btns[:3]}",
                "HTML defaults `<button>` inside `<form>` to `type=\"submit\"`, causing accidental form submission",
                "Explicitly set `type=\"button\"` on secondary actions and `type=\"submit\"` on the submit trigger",
            )

        vague_links = [
            a.get_text(" ", strip=True)
            for a in soup.find_all("a")
            if a.get_text(" ", strip=True).lower() in {"click here", "here", "read more", "learn more", "klik di sini", "di sini", "selengkapnya"}
        ]
        if vague_links:
            add_finding(
                "HM-01",
                "layout_type",
                "MEDIUM",
                f"Links ({len(vague_links)} vague anchors)",
                f"Context-free link text (`{vague_links[0]}`)",
                "Screen-reader rotor link lists announce zero destination context (WCAG 2.4.4)",
                "Name the exact destination or document (e.g., `Read webhook retry guide`)",
            )

        if re.search(r">\s*(?:invalid input|something went wrong\.?|input tidak valid|terjadi kesalahan\.?)\s*<", html_text, re.I):
            add_finding(
                "HM-04",
                "functional",
                "HIGH",
                "Error Microcopy",
                "Dead-end generic error copy (`Invalid input` / `Input tidak valid` / `Something went wrong`)",
                "Gives the user zero diagnostic cause or recovery action",
                "State what failed, why, and the concrete next step to fix it",
            )

    pillars = {
        "visual": 25,
        "layout_type": 20,
        "functional": 20,
        "a11y_responsive": 20,
        "motion": 15,
    }
    for f in findings:
        p = f["pillar"]
        pillars[p] = max(0, pillars[p] - f["deduction"])

    asci = sum(pillars.values())
    counts = {sev: sum(1 for f in findings if f["severity"] == sev) for sev in ("P0", "HIGH", "MEDIUM", "LOW")}
    gate_pass = asci >= 85 and counts["P0"] == 0 and counts["HIGH"] < 3

    return {
        "auditor_version": "2.1.0",
        "target": str(target),
        "files_scanned": len(files),
        "asci_score": asci,
        "gate_verdict": "PASS" if gate_pass else "FAIL",
        "severity_counts": counts,
        "pillar_scores": pillars,
        "overrides_applied": overrides,
        "findings": findings,
    }


def format_markdown(rep: dict) -> str:
    lines = [
        f"## PRISTINE Anti-Slop & Craft Audit (v{rep['auditor_version']}) — `{rep['gate_verdict']}` (ASCI: `{rep['asci_score']}/100`)",
        "",
        f"- **Target:** `{rep['target']}` ({rep['files_scanned']} file(s))",
        f"- **Severity Counts:** P0={rep['severity_counts']['P0']}, HIGH={rep['severity_counts']['HIGH']}, "
        f"MEDIUM={rep['severity_counts']['MEDIUM']}, LOW={rep['severity_counts']['LOW']}",
        f"- **Pillar Breakdown:** Visual `{rep['pillar_scores']['visual']}/25` · "
        f"Layout/Type `{rep['pillar_scores']['layout_type']}/20` · "
        f"Functional `{rep['pillar_scores']['functional']}/20` · "
        f"A11y/Responsive `{rep['pillar_scores']['a11y_responsive']}/20` · "
        f"Motion `{rep['pillar_scores']['motion']}/15`",
        "",
    ]
    if rep["overrides_applied"]:
        lines.append(f"- **Documented Overrides:** `{rep['overrides_applied']}`\n")
    if not rep["findings"]:
        lines.append("No slop tells or structural defects detected.")
    else:
        lines.append("| ID | Severity | Location | What Is Wrong | Why It Fails | Proposed Fix |")
        lines.append("|---|---|---|---|---|---|")
        for f in rep["findings"]:
            lines.append(
                f"| `{f['id']}` | **{f['severity']}** | {f['location']} | {f['what']} | {f['why']} | {f['fix']} |"
            )
    return "\n".join(lines)


def main() -> int:
    ap = argparse.ArgumentParser(description="PRISTINE Static Anti-Slop & Craft Index Auditor")
    ap.add_argument("target", type=pathlib.Path, help="HTML/CSS/JSX/TSX file or directory to audit")
    ap.add_argument("--json", type=pathlib.Path, help="Write full JSON report to file")
    ap.add_argument("--stdout-json", action="store_true", help="Print JSON to stdout instead of Markdown")
    args = ap.parse_args()

    rep = audit_target(args.target)
    if "error" in rep:
        print(rep["error"], file=sys.stderr)
        return 2

    if args.json:
        args.json.parent.mkdir(parents=True, exist_ok=True)
        args.json.write_text(json.dumps(rep, indent=2), encoding="utf-8")

    if args.stdout_json:
        print(json.dumps(rep, indent=2))
    else:
        print(format_markdown(rep))

    return 0 if rep["gate_verdict"] == "PASS" else 1


if __name__ == "__main__":
    sys.exit(main())
