#!/usr/bin/env python3
"""PRISTINE 8-Dimension Self-Evaluation & Quality Control Runner (v2.0.0).

Evaluates UI/UX code deliverables and agent prose/documentation across the
8 mandatory PRISTINE Quality Control dimensions:
1. Accuracy & Precision        (WCAG/APCA contrast math, valid landmarks, zero syntax defects)
2. Completeness                (Interactive states, responsive rules, accessible labels)
3. Relevance                   (Surface-mode alignment, absence of unrequested bloat)
4. Consistency                 (Token discipline, unified radius/spacing rhythm)
5. Implementation Quality      (ASCI anti-slop score, zero dead controls, semantic HTML)
6. Efficiency                  (GPU-safe motion, absence of `transition: all` / layout thrash)
7. Naturalness (Humanizer)     (HNI score >= 85, zero robotic AI filler or blameful microcopy)
8. User Instruction Alignment  (Explicit check against required constraints / overrides)
"""

from __future__ import annotations

import argparse
import json
import pathlib
import sys
from typing import Dict, List

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))

from contrast_checker import audit_css_file  # noqa: E402
from humanize_audit import audit_text_humanizer  # noqa: E402
from pristine_audit import audit_target  # noqa: E402


def evaluate_deliverable(target: pathlib.Path, required_keywords: List[str] | None = None) -> Dict:
    ui_rep = audit_target(target)
    has_ui = "error" not in ui_rep

    raw_text = ""
    if target.is_file():
        raw_text = target.read_text(encoding="utf-8", errors="ignore")
    else:
        chunks = []
        for p in sorted(target.rglob("*")):
            if p.is_file() and p.suffix.lower() in {".html", ".md", ".tsx", ".jsx", ".vue", ".svelte", ".txt"}:
                chunks.append(p.read_text(encoding="utf-8", errors="ignore"))
        raw_text = "\n".join(chunks)

    hum_rep = audit_text_humanizer(
        raw_text,
        source_name=str(target),
        is_markdown=(target.is_file() and target.suffix.lower() == ".md"),
    )

    contrast_ok = True
    contrast_checked = 0
    if target.is_file() and target.suffix.lower() in {".css", ".html", ".htm"}:
        c_rep = audit_css_file(target)
        contrast_checked = c_rep["pairs_checked"]
        contrast_ok = c_rep["failures"] == 0

    finding_ids = {f["id"] for f in ui_rep.get("findings", [])} if has_ui else set()
    p0_count = ui_rep.get("severity_counts", {}).get("P0", 0) if has_ui else 0
    asci = ui_rep.get("asci_score", 100) if has_ui else 100
    hni = hum_rep["hni_score"]

    # Score 8 dimensions (0..100 each)
    a11y_accuracy_fails = {"A11Y-01", "A11Y-02", "A11Y-PSEUDO", "A11Y-LABEL", "A11Y-BTN", "DV-01"}
    d1_accuracy = 100 if (contrast_ok and not (finding_ids & a11y_accuracy_fails)) else 60
    d2_completeness = 100 if not (finding_ids & {"MF-01", "MF-05", "A11Y-03", "A11Y-OUTLINE", "A11Y-MAIN"}) else 65
    d3_relevance = 100 if not (finding_ids & {"LS-01", "LS-06", "VS-04"}) else 72
    d4_consistency = 100 if not (finding_ids & {"TOK-01", "VS-TOK", "LS-03", "LS-04"}) else 75
    d5_impl_quality = asci
    d6_efficiency = 100 if ("MF-02" not in finding_ids and "MF-07" not in finding_ids and "LS-05" not in finding_ids) else 60
    d7_naturalness = hni

    req_missing = []
    if required_keywords:
        low_raw = raw_text.lower()
        req_missing = [kw for kw in required_keywords if kw.lower() not in low_raw]
    d8_alignment = 100 if not req_missing else max(40, 100 - 25 * len(req_missing))

    dimensions = {
        "1_accuracy_and_precision": d1_accuracy,
        "2_completeness": d2_completeness,
        "3_relevance": d3_relevance,
        "4_consistency": d4_consistency,
        "5_implementation_quality": d5_impl_quality,
        "6_efficiency": d6_efficiency,
        "7_naturalness_humanizer": d7_naturalness,
        "8_instruction_alignment": d8_alignment,
    }
    composite = round(sum(dimensions.values()) / 8.0, 1)

    remediations: List[str] = []
    if not contrast_ok:
        remediations.append("Fix failing semantic CSS token contrast pairs (< 4.5:1 normal / < 3.0:1 UI).")
    for f in ui_rep.get("findings", []) if has_ui else []:
        remediations.append(f"[{f['severity']}] {f['id']}: {f.get('what', f.get('message', ''))}")
    for hf in hum_rep["findings"]:
        remediations.append(f"[HUMANIZER:{hf['severity']}] {hf['id']}: {hf['matched']} -> {hf['suggestion']}")
    if req_missing:
        remediations.append(f"Missing required instruction elements: {req_missing}")

    passed = composite >= 88.0 and p0_count == 0 and contrast_ok and hni >= 85 and not req_missing

    return {
        "target": str(target),
        "verdict": "PASS" if passed else "NEEDS_REFINEMENT",
        "composite_quality_score": composite,
        "asci_score": asci if has_ui else "N/A",
        "hni_score": hni,
        "contrast_pairs_verified": contrast_checked,
        "dimensions": dimensions,
        "remediation_items": remediations,
    }


def main() -> int:
    ap = argparse.ArgumentParser(description="PRISTINE 8-Dimension Self-Evaluation & Quality Gate")
    ap.add_argument("target", type=pathlib.Path, help="File or directory to evaluate")
    ap.add_argument("--require", nargs="*", default=[], help="Keywords/elements required by user instructions")
    ap.add_argument("--json", action="store_true", help="Emit JSON output")
    args = ap.parse_args()

    rep = evaluate_deliverable(args.target, required_keywords=args.require)
    if args.json:
        print(json.dumps(rep, indent=2))
    else:
        print(
            f"[{rep['verdict']}] Quality Score: {rep['composite_quality_score']}/100 "
            f"(ASCI={rep['asci_score']}, HNI={rep['hni_score']})"
        )
        for k, v in rep["dimensions"].items():
            print(f"  - {k:30s}: {v}/100")
        if rep["remediation_items"]:
            print("  Remediation Required:")
            for item in rep["remediation_items"][:10]:
                print(f"    * {item}")
    return 0 if rep["verdict"] == "PASS" else 1


if __name__ == "__main__":
    sys.exit(main())
