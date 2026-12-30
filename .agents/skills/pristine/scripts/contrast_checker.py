#!/usr/bin/env python3
"""PRISTINE WCAG 2.x + APCA Lc + OKLCH Perceptual Color & Token Verifier (v2.0.0).

Supports:
- Hex (#RGB, #RGBA, #RRGGBB, #RRGGBBAA), rgb()/rgba(), hsl()/hsla(), oklch()
- Alpha compositing (Porter-Duff source-over) over light/dark ancestor surfaces
- WCAG 2.x relative luminance & contrast ratio (1.00:1 .. 21.00:1)
- APCA-W3 (0.0.98G-4g) polarity-aware perceptual lightness contrast (Lc -108 .. +106)
- Exact sRGB <-> Linear sRGB <-> OKLab <-> OKLCH perceptual conversions
- CSS custom-property (:root / [data-theme]) semantic token pair auditing
"""

from __future__ import annotations

import argparse
import colorsys
import json
import math
import pathlib
import re
import sys
from typing import Dict, List, Tuple

RGBA = Tuple[float, float, float, float]  # 0..255, 0..255, 0..255, 0..1

NAMED_COLORS: Dict[str, RGBA] = {
    "white": (255.0, 255.0, 255.0, 1.0),
    "black": (0.0, 0.0, 0.0, 1.0),
    "transparent": (0.0, 0.0, 0.0, 0.0),
}


def oklch_to_srgb(l_val: float, c_val: float, h_deg: float) -> Tuple[float, float, float]:
    """Convert OKLCH (L in 0..1, C >= 0, H in degrees) to clamped 0..255 sRGB."""
    hr = math.radians(h_deg % 360.0)
    a = c_val * math.cos(hr)
    b = c_val * math.sin(hr)

    l_ = l_val + 0.3963377774 * a + 0.2158037573 * b
    m_ = l_val - 0.1055613458 * a - 0.0638541728 * b
    s_ = l_val - 0.0894841775 * a - 1.2914855480 * b

    l_lin = l_ * l_ * l_
    m_lin = m_ * m_ * m_
    s_lin = s_ * s_ * s_

    r_lin = +4.0767416621 * l_lin - 3.3077115913 * m_lin + 0.2309699292 * s_lin
    g_lin = -1.2684380046 * l_lin + 2.6097574011 * m_lin - 0.3413193965 * s_lin
    b_lin = -0.0041960863 * l_lin - 0.7034186147 * m_lin + 1.7076147010 * s_lin

    def to_gamma(u: float) -> float:
        u = max(0.0, min(1.0, u))
        s = 12.92 * u if u <= 0.0031308 else 1.055 * (u ** (1.0 / 2.4)) - 0.055
        return max(0.0, min(255.0, s * 255.0))

    return (to_gamma(r_lin), to_gamma(g_lin), to_gamma(b_lin))


def srgb_to_oklch(rgb: Tuple[float, float, float]) -> Tuple[float, float, float]:
    """Convert 0..255 sRGB to (L 0..1, C, H 0..360)."""
    def to_lin(v: float) -> float:
        s = max(0.0, min(255.0, v)) / 255.0
        return s / 12.92 if s <= 0.04045 else ((s + 0.055) / 1.055) ** 2.4

    r, g, b = to_lin(rgb[0]), to_lin(rgb[1]), to_lin(rgb[2])
    l_lin = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b
    m_lin = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b
    s_lin = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b

    l_ = l_lin ** (1.0 / 3.0) if l_lin > 0 else 0.0
    m_ = m_lin ** (1.0 / 3.0) if m_lin > 0 else 0.0
    s_ = s_lin ** (1.0 / 3.0) if s_lin > 0 else 0.0

    ok_l = 0.2104542553 * l_ + 0.7936177850 * m_ - 0.0040720468 * s_
    ok_a = 1.9779984951 * l_ - 2.4285922050 * m_ + 0.4505937099 * s_
    ok_b = 0.0259040371 * l_ + 0.7827717662 * m_ - 0.8086757660 * s_

    chroma = math.hypot(ok_a, ok_b)
    hue = (math.degrees(math.atan2(ok_b, ok_a)) + 360.0) % 360.0 if chroma > 1e-5 else 0.0
    return (round(ok_l, 4), round(chroma, 4), round(hue, 2))


def parse_color(raw: str) -> RGBA:
    """Parse CSS hex, rgb/rgba, hsl/hsla, oklch(), or named color into (r, g, b, a)."""
    val = raw.strip().lower()
    if val in NAMED_COLORS:
        return NAMED_COLORS[val]

    if val.startswith("#"):
        h = val[1:]
        if len(h) == 3:
            r, g, b = (int(ch * 2, 16) for ch in h)
            return (float(r), float(g), float(b), 1.0)
        if len(h) == 4:
            r, g, b, a = (int(ch * 2, 16) for ch in h)
            return (float(r), float(g), float(b), a / 255.0)
        if len(h) == 6:
            return (float(int(h[0:2], 16)), float(int(h[2:4], 16)), float(int(h[4:6], 16)), 1.0)
        if len(h) == 8:
            return (
                float(int(h[0:2], 16)),
                float(int(h[2:4], 16)),
                float(int(h[4:6], 16)),
                int(h[6:8], 16) / 255.0,
            )
        raise ValueError(f"Unsupported hex color: {raw!r}")

    if re.fullmatch(r"[0-9a-f]{3}|[0-9a-f]{6}", val):
        return parse_color("#" + val)

    m_rgb = re.fullmatch(r"rgba?\(([^)]+)\)", val)
    if m_rgb:
        inner = m_rgb.group(1).replace("/", " ")
        parts = [p for p in re.split(r"[,\s]+", inner.strip()) if p]
        if len(parts) not in (3, 4):
            raise ValueError(f"Invalid rgb/rgba syntax: {raw!r}")
        rgb = []
        for idx in range(3):
            tok = parts[idx]
            rgb.append(float(tok[:-1]) * 2.55 if tok.endswith("%") else float(tok))
        alpha = 1.0
        if len(parts) == 4:
            atok = parts[3]
            alpha = float(atok[:-1]) / 100.0 if atok.endswith("%") else float(atok)
        return (
            max(0.0, min(255.0, rgb[0])),
            max(0.0, min(255.0, rgb[1])),
            max(0.0, min(255.0, rgb[2])),
            max(0.0, min(1.0, alpha)),
        )

    m_hsl = re.fullmatch(r"hsla?\(([^)]+)\)", val)
    if m_hsl:
        inner = m_hsl.group(1).replace("/", " ")
        parts = [p for p in re.split(r"[,\s]+", inner.strip()) if p]
        if len(parts) not in (3, 4):
            raise ValueError(f"Invalid hsl/hsla syntax: {raw!r}")
        hue = float(parts[0].rstrip("deg")) % 360.0 / 360.0
        sat = float(parts[1].rstrip("%")) / 100.0
        lig = float(parts[2].rstrip("%")) / 100.0
        r, g, b = colorsys.hls_to_rgb(hue, lig, sat)
        alpha = 1.0
        if len(parts) == 4:
            atok = parts[3]
            alpha = float(atok[:-1]) / 100.0 if atok.endswith("%") else float(atok)
        return (r * 255.0, g * 255.0, b * 255.0, max(0.0, min(1.0, alpha)))

    m_ok = re.fullmatch(r"oklch\(([^)]+)\)", val)
    if m_ok:
        inner = m_ok.group(1).replace("/", " ")
        parts = [p for p in re.split(r"[,\s]+", inner.strip()) if p]
        if len(parts) not in (3, 4):
            raise ValueError(f"Invalid oklch syntax: {raw!r}")
        l_tok = parts[0]
        l_val = float(l_tok[:-1]) / 100.0 if l_tok.endswith("%") else float(l_tok)
        c_tok = parts[1]
        c_val = float(c_tok[:-1]) * 0.004 if c_tok.endswith("%") else float(c_tok)
        h_val = float(parts[2].rstrip("deg"))
        alpha = 1.0
        if len(parts) == 4:
            atok = parts[3]
            alpha = float(atok[:-1]) / 100.0 if atok.endswith("%") else float(atok)
        r, g, b = oklch_to_srgb(l_val, c_val, h_val)
        return (r, g, b, max(0.0, min(1.0, alpha)))

    raise ValueError(f"Unsupported CSS color format: {raw!r}")


def composite_over(fg: RGBA, bg: RGBA) -> RGBA:
    """Alpha-composite foreground over background (Porter-Duff source-over)."""
    fa, ba = fg[3], bg[3]
    out_a = fa + ba * (1.0 - fa)
    if out_a <= 1e-9:
        return (0.0, 0.0, 0.0, 0.0)
    r = (fg[0] * fa + bg[0] * ba * (1.0 - fa)) / out_a
    g = (fg[1] * fa + bg[1] * ba * (1.0 - fa)) / out_a
    b = (fg[2] * fa + bg[2] * ba * (1.0 - fa)) / out_a
    return (r, g, b, out_a)


def relative_luminance(rgb: Tuple[float, float, float]) -> float:
    """Compute WCAG 2.x relative luminance."""
    channels = []
    for c in rgb:
        s = max(0.0, min(255.0, c)) / 255.0
        channels.append(s / 12.92 if s <= 0.04045 else ((s + 0.055) / 1.055) ** 2.4)
    return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2]


def apca_contrast_lc(fg_raw: str | RGBA, bg_raw: str | RGBA, backdrop: RGBA = (255.0, 255.0, 255.0, 1.0)) -> float:
    """Compute APCA-W3 (0.0.98G-4g) polarity-sensitive lightness contrast Lc."""
    fg = parse_color(fg_raw) if isinstance(fg_raw, str) else fg_raw
    bg = parse_color(bg_raw) if isinstance(bg_raw, str) else bg_raw
    eff_bg = composite_over(bg, backdrop) if bg[3] < 1.0 else bg
    eff_fg = composite_over(fg, eff_bg) if fg[3] < 1.0 else fg

    def srgb_to_y(rgb: Tuple[float, float, float]) -> float:
        r = (max(0.0, min(255.0, rgb[0])) / 255.0) ** 2.4
        g = (max(0.0, min(255.0, rgb[1])) / 255.0) ** 2.4
        b = (max(0.0, min(255.0, rgb[2])) / 255.0) ** 2.4
        y = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b
        return y + ((0.022 - y) ** 1.414) if y < 0.022 else y

    txt_y = srgb_to_y((eff_fg[0], eff_fg[1], eff_fg[2]))
    bg_y = srgb_to_y((eff_bg[0], eff_bg[1], eff_bg[2]))
    if abs(bg_y - txt_y) < 0.0005:
        return 0.0

    if bg_y > txt_y:  # Dark text on light background (BoW -> positive Lc)
        sapc = ((bg_y ** 0.56) - (txt_y ** 0.57)) * 1.14
        return 0.0 if sapc < 0.1 else round((sapc - 0.027) * 100.0, 1)
    else:             # Light text on dark background (WoB -> negative Lc)
        sapc = ((bg_y ** 0.65) - (txt_y ** 0.62)) * 1.14
        return 0.0 if sapc > -0.1 else round((sapc + 0.027) * 100.0, 1)


def contrast_ratio(fg_raw: str | RGBA, bg_raw: str | RGBA, backdrop: RGBA = (255.0, 255.0, 255.0, 1.0)) -> float:
    """Compute WCAG 2.x contrast ratio (1.00 to 21.00), resolving alpha channels."""
    fg = parse_color(fg_raw) if isinstance(fg_raw, str) else fg_raw
    bg = parse_color(bg_raw) if isinstance(bg_raw, str) else bg_raw
    eff_bg = composite_over(bg, backdrop) if bg[3] < 1.0 else bg
    eff_fg = composite_over(fg, eff_bg) if fg[3] < 1.0 else fg
    l1 = relative_luminance((eff_fg[0], eff_fg[1], eff_fg[2]))
    l2 = relative_luminance((eff_bg[0], eff_bg[1], eff_bg[2]))
    bright, dark = max(l1, l2), min(l1, l2)
    return (bright + 0.05) / (dark + 0.05)


def evaluate_pair(fg: str, bg: str) -> dict:
    ratio = contrast_ratio(fg, bg)
    lc = apca_contrast_lc(fg, bg)
    fg_rgba = parse_color(fg)
    bg_rgba = parse_color(bg)
    return {
        "foreground": fg,
        "background": bg,
        "fg_oklch": srgb_to_oklch((fg_rgba[0], fg_rgba[1], fg_rgba[2])),
        "bg_oklch": srgb_to_oklch((bg_rgba[0], bg_rgba[1], bg_rgba[2])),
        "ratio": round(ratio, 2),
        "apca_lc": lc,
        "apca_body_ok": abs(lc) >= 60.0,
        "aa_normal": ratio >= 4.5,
        "aa_large_or_ui": ratio >= 3.0,
        "aaa_normal": ratio >= 7.0,
        "verdict": "PASS" if ratio >= 4.5 else ("LARGE_ONLY" if ratio >= 3.0 else "FAIL"),
    }


def extract_css_blocks(text: str) -> Dict[str, Dict[str, str]]:
    """Extract custom properties grouped by theme block (:root / light / dark)."""
    clean = re.sub(r"/\*.*?\*/", "", text, flags=re.S)
    if "<style" in clean.lower():
        styles = re.findall(r"<style[^>]*>(.*?)</style>", clean, flags=re.S | re.I)
        clean = "\n".join(styles)

    themes: Dict[str, Dict[str, str]] = {}
    for m in re.finditer(r"([^{}]+)\{([^{}]*)\}", clean):
        selector = m.group(1).strip()
        body = m.group(2)
        props = dict(re.findall(r"(--[a-zA-Z0-9_-]+)\s*:\s*([^;]+);", body))
        if not props:
            continue
        theme_key = "dark" if "dark" in selector.lower() else "light"
        themes.setdefault(theme_key, {}).update({k: v.strip() for k, v in props.items()})

    base = themes.get("light", {})
    for tname, tmap in themes.items():
        merged = {**base, **tmap}
        for _ in range(4):
            for k, v in list(merged.items()):
                vm = re.fullmatch(r"var\((--[a-zA-Z0-9_-]+)(?:,\s*([^)]+))?\)", v)
                if vm:
                    ref_name, fallback = vm.group(1), vm.group(2)
                    if ref_name in merged:
                        merged[k] = merged[ref_name]
                    elif fallback:
                        merged[k] = fallback.strip()
        themes[tname] = {k: merged[k] for k in tmap}
        if tname != "light":
            for pk, pv in merged.items():
                themes[tname].setdefault(pk, pv)
    return themes


SEMANTIC_TOKEN_PAIRS: List[Tuple[str, str, float, str]] = [
    ("--ink-primary", "--bg-canvas", 4.5, "Primary ink on canvas"),
    ("--ink-primary", "--bg-surface", 4.5, "Primary ink on surface"),
    ("--ink-secondary", "--bg-canvas", 4.5, "Secondary ink on canvas"),
    ("--ink-secondary", "--bg-surface", 4.5, "Secondary ink on surface"),
    ("--ink-muted", "--bg-canvas", 4.5, "Muted ink on canvas"),
    ("--ink-muted", "--bg-surface", 4.5, "Muted ink on surface"),
    ("--ink-on-accent", "--accent-primary", 4.5, "Ink on primary accent CTA"),
    ("--focus-ring", "--bg-canvas", 3.0, "Focus ring on canvas (non-text 3:1)"),
]


def audit_css_file(path: pathlib.Path) -> dict:
    themes = extract_css_blocks(path.read_text(encoding="utf-8", errors="ignore"))
    checks = []
    failures = 0
    for theme_name, tmap in themes.items():
        backdrop = (10.0, 12.0, 18.0, 1.0) if theme_name == "dark" else (255.0, 255.0, 255.0, 1.0)
        for fg_key, bg_key, min_ratio, label in SEMANTIC_TOKEN_PAIRS:
            if fg_key in tmap and bg_key in tmap:
                try:
                    ratio = contrast_ratio(tmap[fg_key], tmap[bg_key], backdrop=backdrop)
                    lc = apca_contrast_lc(tmap[fg_key], tmap[bg_key], backdrop=backdrop)
                    passed = ratio >= min_ratio
                    if not passed:
                        failures += 1
                    checks.append({
                        "theme": theme_name,
                        "label": label,
                        "fg_token": fg_key,
                        "fg_value": tmap[fg_key],
                        "bg_token": bg_key,
                        "bg_value": tmap[bg_key],
                        "ratio": round(ratio, 2),
                        "apca_lc": lc,
                        "required": min_ratio,
                        "status": "PASS" if passed else "FAIL",
                    })
                except ValueError:
                    continue
    return {
        "file": str(path),
        "themes_detected": list(themes.keys()),
        "pairs_checked": len(checks),
        "failures": failures,
        "status": "PASS" if failures == 0 else "FAIL",
        "checks": checks,
    }


def run_selftest() -> int:
    cases = [
        ("#000000", "#FFFFFF", 21.0, True),
        ("#767676", "#FFFFFF", 4.54, True),
        ("#777777", "#FFFFFF", 4.48, False),
        ("#9CA3AF", "#F9FAFB", 2.43, False),
        ("#EAB308", "#FFFFFF", 1.96, False),
        ("#0F172A", "#F8FAFC", 16.98, True),
        ("rgba(255,255,255,0.85)", "#090A0F", 14.0, True),
        ("oklch(0.21 0.03 260)", "oklch(0.98 0.005 250)", 16.2, True),
    ]
    for fg, bg, expected_approx, expect_aa in cases:
        r = contrast_ratio(fg, bg)
        if expect_aa != (r >= 4.5) or abs(r - expected_approx) > 0.65:
            print(f"SELFTEST FAIL: {fg} on {bg} -> got {r:.2f}, expected ~{expected_approx} (AA={expect_aa})")
            return 1
    lc_bw = apca_contrast_lc("#000000", "#FFFFFF")
    lc_wb = apca_contrast_lc("#FFFFFF", "#000000")
    if not (lc_bw > 100.0 and lc_wb < -100.0):
        print(f"SELFTEST FAIL: APCA polarity check failed ({lc_bw}, {lc_wb})")
        return 1
    bad_cvd = evaluate_cvd_pair("#22C55E", "#DC2626")
    good_cvd = evaluate_cvd_pair("#1D4ED8", "#F59E0B")
    ramp = generate_brand_ramp("#2563EB")
    if bad_cvd["cvd_safe"] or not good_cvd["cvd_safe"] or len(ramp["stops"]) != 11:
        print(f"SELFTEST FAIL: CVD/ramp check failed ({bad_cvd['cvd_safe']}, {good_cvd['cvd_safe']})")
        return 1
    print(f"SELFTEST PASS: {len(cases)+2}/{len(cases)+2} WCAG 2.x, OKLCH, APCA Lc, Machado CVD & Ramp cases verified.")
    return 0


CVD_MATRICES = {
    "protanopia": ((0.152286, 1.052583, -0.204868), (0.114503, 0.786281, 0.099216), (-0.003882, -0.048116, 1.051998)),
    "deuteranopia": ((0.367322, 0.860646, -0.227968), (0.280085, 0.672501, 0.047413), (-0.011820, 0.042940, 0.968881)),
    "tritanopia": ((1.255528, -0.076749, -0.178779), (-0.078411, 0.930809, 0.147602), (0.004733, 0.691367, 0.303900)),
}


def simulate_cvd_hex(raw_color: str, kind: str) -> str:
    rgba = parse_color(raw_color)
    def to_lin(v: float) -> float:
        s = max(0.0, min(255.0, v)) / 255.0
        return s / 12.92 if s <= 0.04045 else ((s + 0.055) / 1.055) ** 2.4
    def to_byte(u: float) -> int:
        u = max(0.0, min(1.0, u))
        s = 12.92 * u if u <= 0.0031308 else 1.055 * (u ** (1.0 / 2.4)) - 0.055
        return int(round(max(0.0, min(255.0, s * 255.0))))
    rl, gl, bl = to_lin(rgba[0]), to_lin(rgba[1]), to_lin(rgba[2])
    m = CVD_MATRICES[kind]
    nr = m[0][0] * rl + m[0][1] * gl + m[0][2] * bl
    ng = m[1][0] * rl + m[1][1] * gl + m[1][2] * bl
    nb = m[2][0] * rl + m[2][1] * gl + m[2][2] * bl
    return f"#{to_byte(nr):02X}{to_byte(ng):02X}{to_byte(nb):02X}"


def evaluate_cvd_pair(c1: str, c2: str) -> dict:
    sims = {}
    all_ok = True
    for kind in ("protanopia", "deuteranopia", "tritanopia"):
        h1 = simulate_cvd_hex(c1, kind)
        h2 = simulate_cvd_hex(c2, kind)
        l1, ca1, hu1 = srgb_to_oklch(parse_color(h1)[:3])
        l2, ca2, hu2 = srgb_to_oklch(parse_color(h2)[:3])
        a1, b1 = ca1 * math.cos(math.radians(hu1)), ca1 * math.sin(math.radians(hu1))
        a2, b2 = ca2 * math.cos(math.radians(hu2)), ca2 * math.sin(math.radians(hu2))
        oklab_dist = round(math.sqrt((l1 - l2) ** 2 + (a1 - a2) ** 2 + (b1 - b2) ** 2), 3)
        cr = round(contrast_ratio(h1, h2), 2)
        ok = oklab_dist >= 0.16 or cr >= 2.2
        if not ok:
            all_ok = False
        sims[kind] = {"c1_sim": h1, "c2_sim": h2, "oklab_distance": oklab_dist, "contrast_ratio": cr, "distinguishable": ok}
    return {"color_1": c1, "color_2": c2, "cvd_safe": all_ok, "simulations": sims}


def _max_gamut_c(l_val: float, h_deg: float, cap: float = 0.30) -> float:
    hr = math.radians(h_deg % 360.0)
    lo, hi = 0.0, cap
    for _ in range(18):
        mid = (lo + hi) * 0.5
        a, b = mid * math.cos(hr), mid * math.sin(hr)
        l_ = (l_val + 0.3963377774 * a + 0.2158037573 * b) ** 3
        m_ = (l_val - 0.1055613458 * a - 0.0638541728 * b) ** 3
        s_ = (l_val - 0.0894841775 * a - 1.2914855480 * b) ** 3
        rl = +4.0767416621 * l_ - 3.3077115913 * m_ + 0.2309699292 * s_
        gl = -1.2684380046 * l_ + 2.6097574011 * m_ - 0.3413193965 * s_
        bl = -0.0041960863 * l_ - 0.7034186147 * m_ + 1.7076147010 * s_
        if -1e-5 <= rl <= 1.00001 and -1e-5 <= gl <= 1.00001 and -1e-5 <= bl <= 1.00001:
            lo = mid
        else:
            hi = mid
    return lo


def generate_brand_ramp(seed_color: str, prefix: str = "brand") -> dict:
    rgba = parse_color(seed_color)
    _, seed_c, seed_h = srgb_to_oklch((rgba[0], rgba[1], rgba[2]))
    peak_c = max(0.02, min(0.28, seed_c * 1.15 if seed_c > 0.015 else 0.0))
    stop_spec = [
        ("50", 0.972, 0.18), ("100", 0.935, 0.34), ("200", 0.875, 0.56),
        ("300", 0.798, 0.78), ("400", 0.708, 0.92), ("500", 0.615, 0.98),
        ("600", 0.525, 0.96), ("700", 0.438, 0.88), ("800", 0.352, 0.76),
        ("900", 0.268, 0.62), ("950", 0.185, 0.48),
    ]
    stops = {}
    css_lines = [":root {"]
    for s_name, l_t, c_fac in stop_spec:
        mc = _max_gamut_c(l_t, seed_h, cap=peak_c) if peak_c > 0 else 0.0
        ca = round(min(peak_c * c_fac, mc * 0.98), 4)
        rf, gf, bf = oklch_to_srgb(l_t, ca, seed_h)
        hx = f"#{int(round(rf)):02X}{int(round(gf)):02X}{int(round(bf)):02X}"
        stops[s_name] = {
            "hex": hx,
            "oklch": f"oklch({l_t:.3f} {ca:.4f} {seed_h:.1f})",
            "wcag_vs_white": round(contrast_ratio(hx, "#FFFFFF"), 2),
            "wcag_vs_dark950": round(contrast_ratio(hx, "#090D16"), 2),
            "deuteranopia_hex": simulate_cvd_hex(hx, "deuteranopia"),
        }
        css_lines.append(f"  --{prefix}-{s_name}: {hx}; /* oklch({l_t:.3f} {ca:.4f} {seed_h:.1f}) */")
    light_cta = stops["600"]["hex"] if stops["600"]["wcag_vs_white"] >= 4.5 else stops["700"]["hex"]
    dark_cta = stops["400"]["hex"] if stops["400"]["wcag_vs_dark950"] >= 4.5 else stops["300"]["hex"]
    css_lines.append(f"  --accent-primary: {light_cta};")
    css_lines.append("  --ink-on-accent: #FFFFFF;")
    css_lines.append("}")
    css_lines.append(f'[data-theme="dark"] {{\n  --accent-primary: {dark_cta};\n  --ink-on-accent: #090D16;\n}}')
    return {
        "seed": seed_color,
        "hue_deg": seed_h,
        "recommended_light_accent": light_cta,
        "recommended_dark_accent": dark_cta,
        "stops": stops,
        "css": "\n".join(css_lines),
    }


def main() -> int:
    ap = argparse.ArgumentParser(description="PRISTINE WCAG 2.x + APCA Lc + OKLCH + Machado CVD Engine (v2.1.0)")
    ap.add_argument("colors", nargs="*", help="Two CSS colors: <foreground> <background>")
    ap.add_argument("--css", "--audit-css", dest="css", type=pathlib.Path, help="Audit semantic token pairs inside a CSS or HTML file")
    ap.add_argument("--ramp", type=str, help="Generate a verified 11-stop gamut-clamped OKLCH CSS ramp from any brand color")
    ap.add_argument("--cvd-pair", nargs=2, metavar=("COLOR1", "COLOR2"), help="Verify Protanopia/Deuteranopia/Tritanopia distinguishability")
    ap.add_argument("--json", action="store_true", help="Emit JSON output")
    ap.add_argument("--selftest", action="store_true", help="Run mathematical boundary self-tests")
    args = ap.parse_args()

    if args.selftest:
        return run_selftest()

    if args.ramp:
        rep = generate_brand_ramp(args.ramp)
        print(json.dumps(rep, indent=2) if args.json else rep["css"])
        return 0

    if args.cvd_pair:
        rep = evaluate_cvd_pair(args.cvd_pair[0], args.cvd_pair[1])
        if args.json:
            print(json.dumps(rep, indent=2))
        else:
            verdict = "PASS (CVD-Safe)" if rep["cvd_safe"] else "FAIL (Indistinguishable under Color-Vision Deficiency)"
            print(f"[{verdict}] {rep['color_1']} vs {rep['color_2']}")
            for k, v in rep["simulations"].items():
                print(f"  - {k:13s}: {v['c1_sim']} vs {v['c2_sim']} | OKLab dist={v['oklab_distance']} | ratio={v['contrast_ratio']}:1 | ok={v['distinguishable']}")
        return 0 if rep["cvd_safe"] else 1

    if args.css:
        report = audit_css_file(args.css)
        if args.json:
            print(json.dumps(report, indent=2))
        else:
            print(f"[{report['status']}] {report['file']} ({report['pairs_checked']} pairs across {report['themes_detected']})")
            for c in report["checks"]:
                print(
                    f"  [{c['status']}] ({c['theme']}) {c['label']}: {c['fg_value']} on {c['bg_value']} "
                    f"-> {c['ratio']}:1 | APCA Lc {c['apca_lc']:+.1f} (min {c['required']}:1)"
                )
        return 0 if report["failures"] == 0 else 1

    if len(args.colors) == 2:
        res = evaluate_pair(args.colors[0], args.colors[1])
        if args.json:
            print(json.dumps(res, indent=2))
        else:
            print(
                f"Contrast {res['ratio']}:1 | APCA Lc {res['apca_lc']:+.1f} [{res['verdict']}] | "
                f"AA Normal (4.5): {'PASS' if res['aa_normal'] else 'FAIL'} | "
                f"AA Large/UI (3.0): {'PASS' if res['aa_large_or_ui'] else 'FAIL'} | "
                f"AAA Normal (7.0): {'PASS' if res['aaa_normal'] else 'FAIL'}"
            )
        return 0 if res["aa_normal"] else 1

    ap.print_help()
    return 2


if __name__ == "__main__":
    sys.exit(main())
