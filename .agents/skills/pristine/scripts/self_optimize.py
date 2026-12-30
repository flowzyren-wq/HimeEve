#!/usr/bin/env python3
"""PRISTINE Controlled Self-Optimization & Regression Verification Harness.

Implements the safeguarded evolution cycle:
- snapshot : Archive current version tree + SHA-256 manifest under versions/v<VER>/
- regression: Execute all 8 automated regression suites (REG-01 .. REG-08)
- compare  : Quantitatively compare baseline vs candidate benchmark JSON runs
- rollback : Restore a snapshotted version cleanly if candidate checks fail
"""

from __future__ import annotations

import argparse
import hashlib
import json
import pathlib
import shutil
import subprocess
import sys
import tarfile
import tempfile
import time
from typing import Dict, List

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
SKILL_ROOT = SCRIPT_DIR.parent
VERSIONS_DIR = SKILL_ROOT / "versions"

sys.path.insert(0, str(SCRIPT_DIR))
from contrast_checker import run_selftest as run_contrast_selftest  # noqa: E402
from humanize_audit import run_selftest as run_humanizer_selftest  # noqa: E402
from knowledge_learner import run_selftest as run_learner_selftest  # noqa: E402
from pristine_audit import audit_target  # noqa: E402
from quality_gate import evaluate_deliverable as run_quality_gate  # noqa: E402
from skill_router import run_selftest as run_router_selftest  # noqa: E402
from validate_skill import validate_skill_dir  # noqa: E402

SNAPSHOT_EXCLUDE = {"versions", "__pycache__", ".git", ".pytest_cache"}


def sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def current_version() -> str:
    vf = SKILL_ROOT / "VERSION"
    return vf.read_text(encoding="utf-8").strip() if vf.exists() else "0.0.0"


def cmd_snapshot(label: str) -> int:
    ver = current_version()
    dest = VERSIONS_DIR / f"v{ver}"
    if dest.exists():
        shutil.rmtree(dest)
    dest.mkdir(parents=True, exist_ok=True)

    manifest_files = {}
    tar_path = dest / "snapshot.tar.gz"
    with tarfile.open(tar_path, "w:gz") as tf:
        for p in sorted(SKILL_ROOT.rglob("*")):
            rel_parts = p.relative_to(SKILL_ROOT).parts
            if any(part in SNAPSHOT_EXCLUDE for part in rel_parts):
                continue
            if rel_parts[:3] == ("benchmarks", "results", "artifacts"):
                continue
            if rel_parts[:2] == ("benchmarks", "reference-renders"):
                continue
            if p.is_file():
                rel = p.relative_to(SKILL_ROOT).as_posix()
                raw = p.read_bytes()
                tf.add(str(p), arcname=rel)
                manifest_files[rel] = {"bytes": len(raw), "sha256": sha256_bytes(raw)}

    manifest = {
        "version": ver,
        "label": label,
        "archive_format": "tar.gz",
        "timestamp": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
        "file_count": len(manifest_files),
        "files": manifest_files,
    }
    (dest / "snapshot-manifest.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"[PASS] Snapshot saved: {dest} ({len(manifest_files)} files hashed in snapshot.tar.gz)")
    return 0


def cmd_rollback(version: str) -> int:
    ver_clean = version.lstrip("v")
    src = VERSIONS_DIR / f"v{ver_clean}"
    manifest_p = src / "snapshot-manifest.json"
    if not manifest_p.exists():
        print(f"[FAIL] Snapshot not found: {src}", file=sys.stderr)
        return 1

    manifest = json.loads(manifest_p.read_text(encoding="utf-8"))
    tar_path = src / "snapshot.tar.gz"
    if tar_path.exists():
        with tempfile.TemporaryDirectory() as tmp:
            with tarfile.open(tar_path, "r:gz") as tf:
                tf.extractall(tmp)
            tmp_root = pathlib.Path(tmp)
            for rel, meta in manifest["files"].items():
                sp = tmp_root / rel
                if sha256_bytes(sp.read_bytes()) != meta["sha256"]:
                    print(f"[FAIL] Snapshot integrity mismatch on {rel}; aborting rollback.", file=sys.stderr)
                    return 1
            for rel in manifest["files"]:
                sp = tmp_root / rel
                dp = SKILL_ROOT / rel
                dp.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy2(sp, dp)
    else:
        for rel, meta in manifest["files"].items():
            sp = src / rel
            if sha256_bytes(sp.read_bytes()) != meta["sha256"]:
                print(f"[FAIL] Snapshot integrity mismatch on {rel}; aborting rollback.", file=sys.stderr)
                return 1
        for rel in manifest["files"]:
            sp = src / rel
            dp = SKILL_ROOT / rel
            dp.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(sp, dp)

    print(f"[PASS] Rolled back PRISTINE to v{ver_clean} ({len(manifest['files'])} files verified).")
    return 0


SLOP_SYNTHETIC_HTML = """<!doctype html>
<html lang="en">
<head><style>
  .hero { background: linear-gradient(135deg, #6366f1, #a855f7, #ec4899); width: 100vw; }
  h1 { background-clip: text; color: transparent; transition: all 0.5s ease-in; }
  .card:hover { transform: scale(1.10); }
</style></head>
<body>
  <div class="hero">
    <h1>✨ Supercharge Your Workflow Seamlessly</h1>
    <p>Trusted by 10,000+ teams at AcmeCorp and Lorem ipsum dolor sit amet.</p>
    <a href="#">🚀 Get Started</a>
    <div onclick="doThing()">⚙️</div>
    <input type="email" placeholder="Enter email" />
  </div>
</body></html>
"""

CRAFT_CINEMA_HTML = """<!doctype html>
<html lang="en" data-theme="dark">
<head>
  <meta charset="utf-8" />
  <title>MUBI-Grade Curated Cinema Stage</title>
  <style>
    :root {
      --bg-canvas: #090a0f;
      --bg-surface: #12151f;
      --ink-primary: #f3f4f6;
      --ink-secondary: #cbd5e1;
      --accent-primary: #eab308;
      --ink-on-accent: #090a0f;
      --border-subtle: rgba(255,255,255,0.10);
      --focus-ring: #eab308;
      --ease-out: cubic-bezier(0.22, 1, 0.36, 1);
    }
    html, body { margin: 0; overflow-x: clip; background: var(--bg-canvas); color: var(--ink-primary); font-family: system-ui, sans-serif; }
    .stage { background: var(--bg-surface); border: 1px solid var(--border-subtle); padding: 24px; border-radius: 12px; }
    .metric { font-variant-numeric: tabular-nums; color: var(--ink-secondary); }
    select { min-height: 44px; padding: 8px 12px; background: var(--bg-surface); color: var(--ink-primary); border: 1px solid var(--border-subtle); border-radius: 6px; font-size: 16px; }
    .btn { background: var(--accent-primary); color: var(--ink-on-accent); border: 0; min-height: 44px; padding: 10px 18px; border-radius: 6px; transition: opacity 150ms var(--ease-out), transform 120ms var(--ease-out); }
    .btn:focus-visible { outline: 2px solid var(--focus-ring); outline-offset: 2px; }
    @media (prefers-reduced-motion: reduce) {
      *, *::before, *::after { animation-duration: 0.01ms !important; transition-duration: 100ms !important; }
    }
  </style>
</head>
<body>
  <header><nav aria-label="Primary"><a href="#main-content" style="color:var(--ink-primary)">Watchlist</a></nav></header>
  <main id="main-content">
    <section class="stage">
      <h1>4K Restoration: Autumn Sonata</h1>
      <p class="metric">Runtime 99 min · 24.00 fps · Bitrate 42.5 Mbps</p>
      <label for="audio-track">Audio Mix</label>
      <select id="audio-track"><option>Original Mono PCM</option></select>
      <button type="button" class="btn">Play Screening</button>
    </section>
  </main>
</body></html>
"""


def cmd_regression(json_out: pathlib.Path | None = None) -> int:
    suites = []

    # REG-01 & REG-02 & REG-03: Validate skill format, token budget, and referential links
    val = validate_skill_dir(SKILL_ROOT, allow_repo_root_case=True)
    suites.append({
        "id": "REG-01",
        "name": "Strict agentskills.io Frontmatter & Block-YAML",
        "status": "PASS" if val["valid"] else "FAIL",
        "details": val["errors"],
    })
    budget_ok = val["skill_md_lines"] < 500 and val["skill_md_est_tokens"] < 5000
    suites.append({
        "id": "REG-02",
        "name": "Progressive Disclosure Token Budget (<500L, <5k tok)",
        "status": "PASS" if budget_ok else "FAIL",
        "details": f"{val['skill_md_lines']} lines, ~{val['skill_md_est_tokens']} est tokens",
    })
    links_ok = val["valid"] and len(val["warnings"]) <= 1
    suites.append({
        "id": "REG-03",
        "name": "Referential Integrity & Hermes Index Coverage",
        "status": "PASS" if links_ok else "FAIL",
        "details": f"Indexed {val['indexed_links']}/{val['total_module_files']} files; warnings={val['warnings']}",
    })

    # REG-04: Contrast Engine Self-Test
    c_rc = run_contrast_selftest()
    suites.append({
        "id": "REG-04",
        "name": "WCAG 2.x Luminance & Alpha-Compositing Math",
        "status": "PASS" if c_rc == 0 else "FAIL",
        "details": "Boundary cases (#767676 vs #777777, alpha scrims)",
    })

    with tempfile.TemporaryDirectory() as tmp:
        tmp_p = pathlib.Path(tmp)

        # REG-05: Slop True-Positive Sensitivity
        slop_f = tmp_p / "slop.html"
        slop_f.write_text(SLOP_SYNTHETIC_HTML, encoding="utf-8")
        slop_rep = audit_target(slop_f)
        reg05_ok = slop_rep["asci_score"] <= 45 and slop_rep["severity_counts"]["P0"] >= 3 and slop_rep["gate_verdict"] == "FAIL"
        suites.append({
            "id": "REG-05",
            "name": "Slop True-Positive Sensitivity",
            "status": "PASS" if reg05_ok else "FAIL",
            "details": f"ASCI={slop_rep['asci_score']}, P0={slop_rep['severity_counts']['P0']}",
        })

        # REG-06: Craft False-Positive Immunity
        craft_f = tmp_p / "craft.html"
        craft_f.write_text(CRAFT_CINEMA_HTML, encoding="utf-8")
        craft_rep = audit_target(craft_f)
        reg06_ok = craft_rep["asci_score"] >= 90 and craft_rep["severity_counts"]["P0"] == 0 and craft_rep["gate_verdict"] == "PASS"
        suites.append({
            "id": "REG-06",
            "name": "Craft False-Positive Immunity (Dark Cinema UI)",
            "status": "PASS" if reg06_ok else "FAIL",
            "details": f"ASCI={craft_rep['asci_score']}, findings={[f['id'] for f in craft_rep['findings']]}",
        })

        # REG-07: Headless Browser Visual QA & SHA-256 Receipt
        qa_out = tmp_p / "qa"
        p_qa = subprocess.run(
            [
                sys.executable,
                str(SCRIPT_DIR / "visual_qa.py"),
                str(craft_f),
                "--out-dir",
                str(qa_out),
                "--viewports",
                "mobile-compact:320x568,desktop:1440x900",
                "--json",
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )
        reg07_ok = False
        reg07_detail = p_qa.stderr[:200] if p_qa.returncode != 0 else ""
        if p_qa.returncode == 0:
            qa_data = json.loads(p_qa.stdout)
            receipt_ok = qa_data["overall_status"] == "PASS" and all(
                len(vp["screenshot"]["sha256"]) == 64 and pathlib.Path(vp["screenshot"]["path"]).exists()
                for vp in qa_data["viewports"]
            )
            reg07_ok = receipt_ok
            reg07_detail = f"overall={qa_data['overall_status']}, viewports={len(qa_data['viewports'])}"
        suites.append({
            "id": "REG-07",
            "name": "Headless Multi-Viewport Visual QA & SHA-256 Receipt",
            "status": "PASS" if reg07_ok else "FAIL",
            "details": reg07_detail,
        })

        # REG-08: Cross-Agent Portable Install & Strict Folder-Name Match
        proj_stage = tmp_p / "stage-project"
        proj_stage.mkdir()
        p_inst = subprocess.run(
            [
                sys.executable,
                str(SCRIPT_DIR / "install_skill.py"),
                "--target",
                "all",
                "--scope",
                "project",
                "--project-dir",
                str(proj_stage),
                "--json",
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )
        reg08_ok = p_inst.returncode == 0
        suites.append({
            "id": "REG-08",
            "name": "Cross-Agent Install & Strict Lowercase Folder Match (`pristine`)",
            "status": "PASS" if reg08_ok else "FAIL",
            "details": "Installed & validated .claude/skills/pristine, .agents/skills/pristine (+openai.yaml), .cursor/skills/pristine",
        })

        # REG-09: Bilingual EN/ID Humanizer Linter
        h_rc = run_humanizer_selftest()
        suites.append({
            "id": "REG-09",
            "name": "Bilingual (EN + ID) Humanizer & Anti-AI-Prose Linter",
            "status": "PASS" if h_rc == 0 else "FAIL",
            "details": "Verified EN/ID robotic opener, buzzword, vague-link & confirmshaming detection",
        })

        # REG-10: Progressive-Disclosure Skill Router
        r_rc = run_router_selftest()
        suites.append({
            "id": "REG-10",
            "name": "Progressive-Disclosure Context Router (EN + ID)",
            "status": "PASS" if r_rc == 0 else "FAIL",
            "details": "Verified mode, surface, complexity (S/M/L/XL) & <=6 module load cap",
        })

        # REG-11: 8-Dimension Self-Evaluation Quality Gate
        starter_p = SKILL_ROOT / "templates" / "starters" / "saas-analytics-workspace.html"
        qg_good = run_quality_gate(starter_p)
        qg_bad = run_quality_gate(slop_f)
        reg11_ok = (
            qg_good["verdict"] == "PASS"
            and qg_good["composite_quality_score"] >= 95
            and qg_bad["verdict"] != "PASS"
        )
        suites.append({
            "id": "REG-11",
            "name": "8-Dimension Self-Evaluation Quality Gate",
            "status": "PASS" if reg11_ok else "FAIL",
            "details": f"Starter={qg_good['composite_quality_score']}/100 ({qg_good['verdict']}), Slop={qg_bad['composite_quality_score']}/100 ({qg_bad['verdict']})",
        })

        # REG-12: Safe Feedback & Validated Knowledge Ratchet
        kl_rc = run_learner_selftest()
        suites.append({
            "id": "REG-12",
            "name": "Safe Feedback & Validated Knowledge Ratchet",
            "status": "PASS" if kl_rc == 0 else "FAIL",
            "details": "Blocked unsafe contrast/focus overrides & duplicate Jaccard entries",
        })

    overall = all(s["status"] == "PASS" for s in suites)
    summary = {
        "version": current_version(),
        "overall_status": "PASS" if overall else "FAIL",
        "passed": sum(1 for s in suites if s["status"] == "PASS"),
        "total": len(suites),
        "suites": suites,
    }
    if json_out:
        json_out.parent.mkdir(parents=True, exist_ok=True)
        json_out.write_text(json.dumps(summary, indent=2), encoding="utf-8")

    print(f"[{summary['overall_status']}] PRISTINE v{summary['version']} Regression Suite: {summary['passed']}/{summary['total']} passed")
    for s in suites:
        print(f"  [{s['status']}] {s['id']} — {s['name']}: {s['details']}")
    return 0 if overall else 1


def cmd_compare(baseline_path: pathlib.Path, candidate_path: pathlib.Path, out_path: pathlib.Path | None = None) -> int:
    base = json.loads(baseline_path.read_text(encoding="utf-8"))
    cand = json.loads(candidate_path.read_text(encoding="utf-8"))

    b_tasks = {t["id"]: t for t in base["tasks"]}
    c_tasks = {t["id"]: t for t in cand["tasks"]}

    deltas = []
    regressions = 0
    improvements = 0
    for tid in sorted(c_tasks.keys()):
        bt = b_tasks.get(tid, {})
        ct = c_tasks[tid]
        b_score = bt.get("rubric_score", 0)
        c_score = ct.get("rubric_score", 0)
        diff = round(c_score - b_score, 2)
        if diff < 0:
            regressions += 1
        elif diff > 0:
            improvements += 1
        deltas.append({
            "id": tid,
            "name": ct.get("name"),
            "baseline_score": b_score,
            "candidate_score": c_score,
            "delta": diff,
            "candidate_gate": ct.get("gate_verdict"),
        })

    b_mean = round(sum(t["baseline_score"] for t in deltas) / max(1, len(deltas)), 2)
    c_mean = round(sum(t["candidate_score"] for t in deltas) / max(1, len(deltas)), 2)
    accepted = regressions == 0 and c_mean >= b_mean and all(t["candidate_gate"] == "PASS" for t in deltas)

    rep = {
        "baseline_version": base.get("version"),
        "candidate_version": cand.get("version"),
        "baseline_mean_score": b_mean,
        "candidate_mean_score": c_mean,
        "mean_delta": round(c_mean - b_mean, 2),
        "improved_tasks": improvements,
        "regressed_tasks": regressions,
        "decision": "ACCEPT" if accepted else "REJECT",
        "tasks": deltas,
    }
    if out_path:
        out_path.parent.mkdir(parents=True, exist_ok=True)
        out_path.write_text(json.dumps(rep, indent=2), encoding="utf-8")

    print(
        f"[{rep['decision']}] Benchmark Comparison ({rep['baseline_version']} -> {rep['candidate_version']}): "
        f"Mean {b_mean} -> {c_mean} (delta {rep['mean_delta']:+.2f}, improved={improvements}, regressions={regressions})"
    )
    for d in deltas:
        print(f"  {d['id']} {d['name']:38s}: {d['baseline_score']:5.1f} -> {d['candidate_score']:5.1f} ({d['delta']:+5.1f}) [{d['candidate_gate']}]")
    return 0 if accepted else 1


def main() -> int:
    ap = argparse.ArgumentParser(description="PRISTINE Self-Optimization & Regression Controller")
    sub = ap.add_subparsers(dest="cmd", required=True)

    p_snap = sub.add_parser("snapshot", help="Archive current version to versions/v<VER>/")
    p_snap.add_argument("--label", default="baseline", help="Snapshot label")

    p_reg = sub.add_parser("regression", help="Run all 8 regression test suites")
    p_reg.add_argument("--json", type=pathlib.Path, help="Save JSON summary")

    p_cmp = sub.add_parser("compare", help="Compare baseline vs candidate benchmark JSON results")
    p_cmp.add_argument("--baseline", type=pathlib.Path, required=True)
    p_cmp.add_argument("--candidate", type=pathlib.Path, required=True)
    p_cmp.add_argument("--out", type=pathlib.Path)

    p_rb = sub.add_parser("rollback", help="Restore archived version")
    p_rb.add_argument("--version", required=True)

    args = ap.parse_args()
    if args.cmd == "snapshot":
        return cmd_snapshot(args.label)
    if args.cmd == "regression":
        return cmd_regression(args.json)
    if args.cmd == "compare":
        return cmd_compare(args.baseline, args.candidate, args.out)
    if args.cmd == "rollback":
        return cmd_rollback(args.version)
    return 2


if __name__ == "__main__":
    sys.exit(main())
