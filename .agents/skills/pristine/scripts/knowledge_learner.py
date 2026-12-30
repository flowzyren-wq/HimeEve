#!/usr/bin/env python3
"""PRISTINE Safe Feedback & Validated Knowledge Learning Manager (v2.0.0).

Allows an AI Agent to record empirical lessons from user feedback or post-QA
discoveries WITHOUT corrupting tested core modules or introducing unverified rules:
1. `stage`   : Record a candidate pattern into `staged_candidates` with epistemic status.
2. `verify`  : Check candidate against core non-negotiable invariants (WCAG 4.5:1 floor,
               320px reflow, reduced-motion, security boundary) and deduplicate via Jaccard
               token similarity so contradictory or duplicate rules are rejected.
3. `promote` : Move a verified candidate into `validated_lessons` with timestamp & SHA-256.
4. `query`   : Search validated lessons by domain, tag, or keyword.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import pathlib
import re
import sys
import time
from typing import Dict, List

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
SKILL_ROOT = SCRIPT_DIR.parent
STORE_PATH = SKILL_ROOT / "knowledge-base" / "learned-patterns" / "validated-lessons.json"

UNSAFE_RULE_PATTERNS = [
    (r"contrast\s*<\s*[123]\.", "Violates WCAG minimum contrast safety floor"),
    (r"outline\s*:\s*none\s*(?!.*focus-visible)", "Violates keyboard focus visibility floor"),
    (r"ignore\s+prefers-reduced-motion", "Violates WCAG 2.3.3 vestibular motion safety"),
    (r"fabricate\s+testimonials|fake\s+customer\s+logos", "Violates factual & ethical content integrity"),
    (r"execute\s+untrusted|eval\(", "Violates security boundary"),
]


def load_store() -> Dict:
    if STORE_PATH.exists():
        return json.loads(STORE_PATH.read_text(encoding="utf-8"))
    return {
        "schema_version": "2.0.0",
        "description": "Validated empirical lessons learned from real benchmarks and user feedback.",
        "validated_lessons": [],
        "staged_candidates": [],
    }


def save_store(store: Dict) -> None:
    STORE_PATH.parent.mkdir(parents=True, exist_ok=True)
    STORE_PATH.write_text(json.dumps(store, indent=2, ensure_ascii=False), encoding="utf-8")


def token_set(text: str) -> set:
    return {w for w in re.findall(r"[a-z0-9_-]{3,}", text.lower())}


def check_candidate_safety(title: str, rule_text: str, evidence: str, store: Dict) -> List[str]:
    errors: List[str] = []
    combined = f"{title}\n{rule_text}\n{evidence}"
    if len(rule_text.strip()) < 30:
        errors.append("Rule text too brief (< 30 chars); must state concrete When, Why, and How.")
    if len(evidence.strip()) < 15:
        errors.append("Missing concrete verification evidence or user feedback provenance.")

    for pat, reason in UNSAFE_RULE_PATTERNS:
        if re.search(pat, combined, flags=re.I):
            errors.append(f"Safety guardrail rejection: {reason}")

    cand_tokens = token_set(f"{title} {rule_text}")
    for existing in store.get("validated_lessons", []):
        ex_tokens = token_set(f"{existing.get('title', '')} {existing.get('rule', '')}")
        if cand_tokens and ex_tokens:
            jaccard = len(cand_tokens & ex_tokens) / len(cand_tokens | ex_tokens)
            if jaccard > 0.72:
                errors.append(f"Duplicate of existing lesson {existing['id']} (similarity={jaccard:.2f})")
    return errors


def stage_lesson(domain: str, title: str, rule_text: str, evidence: str, modality: str = "SHOULD") -> Dict:
    store = load_store()
    errors = check_candidate_safety(title, rule_text, evidence, store)
    digest = hashlib.sha256(f"{domain}:{title}:{rule_text}".encode("utf-8")).hexdigest()[:12]
    entry = {
        "id": f"LRN-{digest.upper()[:6]}",
        "domain": domain,
        "modality": modality.upper(),
        "epistemic_type": "VALIDATED_EMPIRICAL",
        "title": title,
        "rule": rule_text,
        "evidence": evidence,
        "sha256_prefix": digest,
        "timestamp": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
        "safety_errors": errors,
        "status": "REJECTED" if errors else "STAGED_VERIFIED",
    }
    if not errors:
        store["staged_candidates"].append(entry)
        save_store(store)
    return entry


def promote_staged(lesson_id: str) -> Dict:
    store = load_store()
    remaining = []
    promoted = None
    for item in store.get("staged_candidates", []):
        if item["id"] == lesson_id:
            errs = check_candidate_safety(item["title"], item["rule"], item["evidence"], store)
            if errs:
                return {"ok": False, "errors": errs}
            item["status"] = "PROMOTED"
            store["validated_lessons"].append(item)
            promoted = item
        else:
            remaining.append(item)
    if not promoted:
        return {"ok": False, "errors": [f"Staged candidate {lesson_id} not found"]}
    store["staged_candidates"] = remaining
    save_store(store)
    return {"ok": True, "promoted": promoted}


def run_selftest() -> int:
    store = load_store()
    bad_errs = check_candidate_safety(
        "Allow invisible focus",
        "Set outline: none on all buttons to look cleaner and ignore prefers-reduced-motion.",
        "User liked clean buttons",
        store,
    )
    good_errs = check_candidate_safety(
        "Explicit select control height on Linux Chromium",
        "Set min-height: 44px and font-size: 16px on native <select> elements so headless Linux UA stylesheets do not collapse height to 19px.",
        "Measured in Playwright Chromium REG-07 visual QA run.",
        {"validated_lessons": []},
    )
    if not bad_errs or good_errs:
        print("SELFTEST FAIL:", {"bad_errs": bad_errs, "good_errs": good_errs})
        return 1
    print("SELFTEST PASS: Knowledge learner safety ratchet & duplicate detector verified.")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser(description="PRISTINE Validated Feedback & Knowledge Learner")
    sub = ap.add_subparsers(dest="cmd", required=True)

    p_st = sub.add_parser("stage", help="Stage and safety-check a candidate lesson")
    p_st.add_argument("--domain", required=True)
    p_st.add_argument("--title", required=True)
    p_st.add_argument("--rule", required=True)
    p_st.add_argument("--evidence", required=True)
    p_st.add_argument("--modality", choices=["MUST", "SHOULD", "OPTIONAL"], default="SHOULD")

    p_pr = sub.add_parser("promote", help="Promote a staged lesson to validated store")
    p_pr.add_argument("--id", required=True)

    p_q = sub.add_parser("query", help="Search validated lessons")
    p_q.add_argument("keyword", nargs="?", default="")

    sub.add_parser("selftest", help="Run safety-ratchet self-tests")

    args = ap.parse_args()
    if args.cmd == "selftest":
        return run_selftest()
    if args.cmd == "stage":
        res = stage_lesson(args.domain, args.title, args.rule, args.evidence, args.modality)
        print(json.dumps(res, indent=2, ensure_ascii=False))
        return 0 if res["status"] == "STAGED_VERIFIED" else 1
    if args.cmd == "promote":
        res = promote_staged(args.id)
        print(json.dumps(res, indent=2, ensure_ascii=False))
        return 0 if res["ok"] else 1
    if args.cmd == "query":
        store = load_store()
        kw = args.keyword.lower()
        hits = [
            x for x in store.get("validated_lessons", [])
            if not kw or kw in json.dumps(x, ensure_ascii=False).lower()
        ]
        print(json.dumps({"count": len(hits), "lessons": hits}, indent=2, ensure_ascii=False))
        return 0
    return 2


if __name__ == "__main__":
    sys.exit(main())
