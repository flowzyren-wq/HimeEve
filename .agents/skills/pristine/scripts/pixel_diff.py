#!/usr/bin/env python3
"""PRISTINE Pixel-Level Screenshot Analyzer & Masked Diff Comparator.

Modes:
1. --analyze <image.png>
   Extracts dimensions, dominant surface/ink/accent hex palette, neutral vs
   chromatic pixel allocation (%), luminance range, and horizontal structural
   rhythm bands (section transitions).
2. --compare <reference.png> <candidate.png>
   Computes masked pixel mismatch (%), RxC grid-cell mismatch heatmap,
   structural luminance correlation, and optional diff-overlay PNG.
"""

from __future__ import annotations

import argparse
import json
import pathlib
import sys
from typing import Dict, List, Optional, Tuple

import numpy as np
from PIL import Image


def rgb_to_hex(rgb: Tuple[int, int, int]) -> str:
    return f"#{rgb[0]:02x}{rgb[1]:02x}{rgb[2]:02x}"


def analyze_screenshot(path: pathlib.Path) -> dict:
    im = Image.open(path).convert("RGB")
    w, h = im.size
    arr = np.asarray(im, dtype=np.float32)

    # Quantize to 16-level buckets per channel (4096 bins) for fast deterministic palette extraction
    q = (arr // 16).astype(np.int32)
    keys = (q[:, :, 0] << 8) | (q[:, :, 1] << 4) | q[:, :, 2]
    uniq, counts = np.unique(keys, return_counts=True)
    order = np.argsort(-counts)
    total_px = w * h

    dominant_palette = []
    for idx in order[:8]:
        code = int(uniq[idx])
        mask = keys == code
        mean_rgb = arr[mask].mean(axis=0)
        r, g, b = (int(round(x)) for x in mean_rgb)
        pct = round(float(counts[idx]) * 100.0 / total_px, 2)
        dominant_palette.append({"hex": rgb_to_hex((r, g, b)), "rgb": [r, g, b], "area_pct": pct})

    # Chroma / saturation estimation (max(R,G,B) - min(R,G,B)) / 255
    cmax = arr.max(axis=2)
    cmin = arr.min(axis=2)
    chroma = (cmax - cmin) / 255.0
    neutral_pct = round(float((chroma < 0.12).sum()) * 100.0 / total_px, 2)
    moderate_chroma_pct = round(float(((chroma >= 0.12) & (chroma < 0.35)).sum()) * 100.0 / total_px, 2)
    high_chroma_pct = round(float((chroma >= 0.35).sum()) * 100.0 / total_px, 2)

    # Luminance profile & horizontal section boundary estimation
    lum = 0.2126 * arr[:, :, 0] + 0.7152 * arr[:, :, 1] + 0.0722 * arr[:, :, 2]
    row_lum = lum.mean(axis=1)
    row_delta = np.abs(np.diff(row_lum))
    band_boundaries = [0]
    for y in np.where(row_delta > 14.0)[0]:
        y_int = int(y)
        if y_int - band_boundaries[-1] >= max(32, h // 25):
            band_boundaries.append(y_int)
    band_boundaries.append(h)

    bands = []
    for i in range(len(band_boundaries) - 1):
        y0, y1 = band_boundaries[i], band_boundaries[i + 1]
        band_rgb = arr[y0:y1, :, :].mean(axis=(0, 1))
        bands.append({
            "y_start": y0,
            "y_end": y1,
            "height_px": y1 - y0,
            "height_pct": round((y1 - y0) * 100.0 / h, 1),
            "avg_hex": rgb_to_hex(tuple(int(round(x)) for x in band_rgb)),
        })

    polarity = "dark" if float(lum.mean()) < 110.0 else "light"
    return {
        "mode": "analyze",
        "file": str(path),
        "dimensions": {"width": w, "height": h, "aspect_ratio": round(w / max(1, h), 3)},
        "polarity_estimate": polarity,
        "mean_luminance_255": round(float(lum.mean()), 1),
        "color_allocation": {
            "neutral_pct": neutral_pct,
            "moderate_chroma_pct": moderate_chroma_pct,
            "high_chroma_accent_pct": high_chroma_pct,
        },
        "dominant_palette": dominant_palette,
        "structural_vertical_bands": bands[:12],
        "measurement_note": "Palette, chroma ratios, and band heights are exact pixel measurements; font family names and CSS box-shadow radii require DOM inspection or visual estimation.",
    }


def compare_screenshots(
    ref_path: pathlib.Path,
    cand_path: pathlib.Path,
    tol: int = 16,
    grid_spec: str = "6x4",
    masks_path: Optional[pathlib.Path] = None,
    diff_out: Optional[pathlib.Path] = None,
    target_pct: float = 5.0,
) -> dict:
    ref_im = Image.open(ref_path).convert("RGB")
    cand_im = Image.open(cand_path).convert("RGB")

    size_normalized = False
    orig_cand_size = cand_im.size
    if ref_im.size != cand_im.size:
        # Compare overlapping common viewport or resize width-matched crop honestly
        w = min(ref_im.size[0], cand_im.size[0])
        h = min(ref_im.size[1], cand_im.size[1])
        ref_im = ref_im.crop((0, 0, w, h))
        cand_im = cand_im.crop((0, 0, w, h))
        size_normalized = True

    w, h = ref_im.size
    ref_arr = np.asarray(ref_im, dtype=np.int16)
    cand_arr = np.asarray(cand_im, dtype=np.int16)

    keep = np.ones((h, w), dtype=bool)
    masks = json.loads(masks_path.read_text(encoding="utf-8")) if masks_path else []
    for m in masks:
        x0, y0 = max(0, int(m["x"])), max(0, int(m["y"]))
        x1, y1 = min(w, int(m["x"] + m["w"])), min(h, int(m["y"] + m["h"]))
        keep[y0:y1, x0:x1] = False

    l1_diff = np.abs(ref_arr - cand_arr).sum(axis=2)
    mismatch = (l1_diff > tol) & keep
    kept_count = max(1, int(keep.sum()))
    mismatch_pct = round(float(mismatch.sum()) * 100.0 / kept_count, 3)

    # Structural luminance correlation (downsample 32x32 grid to measure layout fidelity independent of glyph AA)
    ref_small = np.asarray(ref_im.resize((64, 64), Image.Resampling.BOX), dtype=np.float32).mean(axis=2).ravel()
    cand_small = np.asarray(cand_im.resize((64, 64), Image.Resampling.BOX), dtype=np.float32).mean(axis=2).ravel()
    if ref_small.std() > 1e-5 and cand_small.std() > 1e-5:
        corr = float(np.corrcoef(ref_small, cand_small)[0, 1])
    else:
        corr = 1.0 if mismatch_pct < 1.0 else 0.0

    rows_s, cols_s = grid_spec.lower().split("x", 1)
    g_rows, g_cols = int(rows_s), int(cols_s)
    grid_cells = []
    for r in range(g_rows):
        y0, y1 = (r * h) // g_rows, ((r + 1) * h) // g_rows
        for c in range(g_cols):
            x0, x1 = (c * w) // g_cols, ((c + 1) * w) // g_cols
            cell_keep = keep[y0:y1, x0:x1]
            denom = max(1, int(cell_keep.sum()))
            cell_mis = round(float(mismatch[y0:y1, x0:x1].sum()) * 100.0 / denom, 2)
            grid_cells.append({"row": r, "col": c, "mismatch_pct": cell_mis})

    if diff_out:
        diff_out.parent.mkdir(parents=True, exist_ok=True)
        vis = (np.asarray(ref_im, dtype=np.uint8) // 3).copy()
        vis[mismatch] = np.array([239, 68, 68], dtype=np.uint8)  # Crisp crimson highlight on mismatched pixels
        Image.fromarray(vis).save(diff_out)

    passed = mismatch_pct <= target_pct
    return {
        "mode": "compare",
        "reference": str(ref_path),
        "candidate": str(cand_path),
        "compared_dimensions": {"width": w, "height": h},
        "candidate_original_dimensions": {"width": orig_cand_size[0], "height": orig_cand_size[1]},
        "cropped_to_overlap": size_normalized,
        "tolerance_l1_rgb": tol,
        "target_max_mismatch_pct": target_pct,
        "masked_mismatch_pct": mismatch_pct,
        "structural_luminance_correlation": round(corr, 4),
        "status": "PASS" if passed else "FAIL",
        "diff_image": str(diff_out) if diff_out else None,
        "worst_grid_cells": sorted(grid_cells, key=lambda x: -x["mismatch_pct"])[:6],
    }


def main() -> int:
    ap = argparse.ArgumentParser(description="PRISTINE Screenshot Analyzer & Masked Pixel Comparator")
    ap.add_argument("--analyze", type=pathlib.Path, help="Analyze a single screenshot image")
    ap.add_argument("--compare", nargs=2, metavar=("REF", "CAND"), help="Compare reference vs candidate PNG/JPG")
    ap.add_argument("--tol", type=int, default=16, help="Per-pixel L1 RGB tolerance (default 16)")
    ap.add_argument("--target", type=float, default=5.0, help="Pass threshold for mismatch %% (default 5.0)")
    ap.add_argument("--grid", default="6x4", help="Grid heatmap subdivisions ROWSxCOLS")
    ap.add_argument("--masks", type=pathlib.Path, help="Optional JSON mask array [{name,x,y,w,h}]")
    ap.add_argument("--diff-out", type=pathlib.Path, help="Save visual diff heatmap PNG")
    ap.add_argument("--json", type=pathlib.Path, help="Save JSON output to path")
    args = ap.parse_args()

    if args.analyze:
        res = analyze_screenshot(args.analyze)
        code = 0
    elif args.compare:
        res = compare_screenshots(
            pathlib.Path(args.compare[0]),
            pathlib.Path(args.compare[1]),
            tol=args.tol,
            grid_spec=args.grid,
            masks_path=args.masks,
            diff_out=args.diff_out,
            target_pct=args.target,
        )
        code = 0 if res["status"] == "PASS" else 1
    else:
        ap.print_help()
        return 2

    if args.json:
        args.json.parent.mkdir(parents=True, exist_ok=True)
        args.json.write_text(json.dumps(res, indent=2), encoding="utf-8")

    print(json.dumps(res, indent=2))
    return code


if __name__ == "__main__":
    sys.exit(main())
