#!/usr/bin/env python3
"""PRISTINE Bilingual Humanizer & UX Microcopy Linter (v2.0.0).

Evaluates prose, agent responses, documentation, HTML/JSX/Vue/Svelte UI strings,
and UX microcopy across English (EN) and Bahasa Indonesia (ID) for:
1. Robotic AI openers, sycophantic filler & sign-offs (HM-01)
2. AI buzzword clusters & hollow corporate inflation in EN & ID (HM-02)
3. Structural AI prose tells: "Not only X, but also Y" overuse, mechanical triad
   cadence, participial tail bloat, and hedge-word soup (HM-03)
4. Vague, blameful, or dark-pattern UI microcopy: "Click here"/"Klik di sini",
   "Invalid input"/"Input salah", raw system errors, confirmshaming (HM-04)
5. Epistemic dishonesty markers: unverified absolutes ("100% guaranteed",
   "pasti tanpa bug") or invented personal anecdotes (HM-05)

Loads structured replacement rules from `knowledge-base/humanizer-lexicon.json`
when present (with built-in core fallback rules so standalone execution always works).
"""

from __future__ import annotations

import argparse
import json
import pathlib
import re
import sys
from typing import Dict, List

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
SKILL_ROOT = SCRIPT_DIR.parent
LEXICON_PATH = SKILL_ROOT / "knowledge-base" / "humanizer-lexicon.json"

CORE_PATTERNS: List[Dict[str, str]] = [
    {
        "id": "HM-01",
        "category": "Robotic AI Opener / Sycophancy",
        "lang": "en",
        "severity": "HIGH",
        "pattern": r"\b(certainly!|absolutely!|great question!|i'd be happy to help|let's delve into|let's dive deep into|in today's fast-paced digital landscape|in conclusion, it is important to note)\b",
        "replacement": "Start directly with the answer, finding, or concrete engineering decision.",
    },
    {
        "id": "HM-01",
        "category": "Pembuka AI Kaku / Basa-basi Berlebihan",
        "lang": "id",
        "severity": "HIGH",
        "pattern": r"\b(tentu saja! saya akan dengan senang hati|pertanyaan yang sangat bagus!|mari kita selami lebih dalam|di era digital yang serba cepat saat ini|sebagai kesimpulan, perlu dicatat bahwa|berikut adalah penjelasan komprehensif mengenai)\b",
        "replacement": "Langsung masuk ke inti jawaban, diagnosis teknis, atau solusi konkret tanpa basa-basi pembuka.",
    },
    {
        "id": "HM-02",
        "category": "Hollow AI Buzzword Soup (EN)",
        "lang": "en",
        "severity": "MEDIUM",
        "pattern": r"\b(delve|tapestry|testament to|underscore the importance|game-changing|unlock the full potential|seamless integration|cutting-edge paradigm|foster a culture of|holistic ecosystem)\b",
        "replacement": "Use concrete nouns and measurable verbs (e.g., 'reduces latency by 40ms', 'syncs via webhook').",
    },
    {
        "id": "HM-02",
        "category": "Jargon AI Mengawang / Hiperbola (ID)",
        "lang": "id",
        "severity": "MEDIUM",
        "pattern": r"\b(mengoptimalkan sinergi secara holistik|solusi revolusioner masa depan|membuka potensi penuh tanpa batas|ekosistem yang terintegrasi secara mulus|menjadi bukti nyata akan pentingnya)\b",
        "replacement": "Gunakan kata kerja spesifik dan terukur (mis. 'memangkas waktu muat ke 180ms', 'menyimpan draf otomatis').",
    },
    {
        "id": "HM-03",
        "category": "Formulaic Correlative / Transitions Overuse",
        "lang": "both",
        "severity": "LOW",
        "pattern": r"\b(not only does this .{3,50} but it also|bukan hanya sekadar .{3,50} melainkan juga|furthermore, it is crucial to understand that|lebih lanjut lagi, sangat penting untuk dipahami bahwa)\b",
        "replacement": "State both facts plainly or subordinate the secondary point without rhetorical scaffolding.",
    },
    {
        "id": "HM-04",
        "category": "Vague or Blameful UI Microcopy",
        "lang": "both",
        "severity": "HIGH",
        "pattern": r"(>\s*(?:click here|klik di sini|submit|learn more|pelajari selengkapnya)\s*<|\b(?:invalid input\.?|input tidak valid\.?|something went wrong\.?|terjadi kesalahan\.?|error occurred\.?)(?!\s+[A-Z0-9a-z]))",
        "replacement": "Name the exact action on buttons ('Save API key' / 'Simpan kunci API') and state What + Why + Next Action on errors.",
    },
    {
        "id": "HM-05",
        "category": "Dark-Pattern / Confirmshaming Microcopy",
        "lang": "both",
        "severity": "P0",
        "pattern": r"\b(no thanks, i hate saving money|no, i prefer staying unproductive|tidak, saya tidak ingin sukses|100% bug-free guaranteed|dijamin 100% bebas masalah selamanya)\b",
        "replacement": "Use neutral, respectful decline labels ('Not now' / 'Nanti saja') and honest, verifiable claims.",
    },
]

DEDUCTIONS = {"P0": 22, "HIGH": 10, "MEDIUM": 5, "LOW": 2}


def load_lexicon_entries() -> List[Dict]:
    if LEXICON_PATH.exists():
        try:
            data = json.loads(LEXICON_PATH.read_text(encoding="utf-8"))
            return data.get("entries", [])
        except Exception:
            return []
    return []


def strip_code_fences_for_prose(text: str, is_markdown: bool) -> str:
    """When auditing Markdown documentation, ignore literal banned-phrase examples inside backticks or *\"...\"* specimen quotes."""
    if not is_markdown:
        return text
    no_fences = re.sub(r"```[\s\S]*?```", "", text)
    no_inline = re.sub(r"`[^`\n]+`", "", no_fences)
    no_blockquotes = re.sub(r"^>.*$", "", no_inline, flags=re.M)
    return re.sub(r'\*"[^"\n]+"\*', "", no_blockquotes)


def audit_text_humanizer(text: str, source_name: str = "<input>", is_markdown: bool = False) -> dict:
    clean_text = strip_code_fences_for_prose(text, is_markdown=is_markdown)
    findings: List[Dict] = []

    for rule in CORE_PATTERNS:
        matches = list(re.finditer(rule["pattern"], clean_text, flags=re.I))
        if matches:
            sample = matches[0].group(0).strip()
            findings.append({
                "id": rule["id"],
                "category": rule["category"],
                "severity": rule["severity"],
                "count": len(matches),
                "matched": sample[:90],
                "suggestion": rule["replacement"],
            })

    # Check lexicon exact/phrase hits (excluding illustrative anti-pattern sections)
    lex_entries = load_lexicon_entries()
    lex_hits = 0
    lower_clean = clean_text.lower()
    for item in lex_entries:
        phrase = item.get("robotic_phrase", "").strip().lower()
        if len(phrase) >= 10 and phrase in lower_clean:
            lex_hits += 1
            if lex_hits <= 12:
                findings.append({
                    "id": item.get("id", "HM-LEX"),
                    "category": f"Lexicon ({item.get('lang', 'en').upper()} · {item.get('domain', 'general')})",
                    "severity": item.get("severity", "MEDIUM"),
                    "count": lower_clean.count(phrase),
                    "matched": item["robotic_phrase"],
                    "suggestion": f"Prefer: {item.get('natural_replacement', '')} — {item.get('why', '')}",
                })

    # Sentence rhythm variance check (monotonous sentence length = classic AI cadence)
    sentences = [s.strip() for s in re.split(r"[.!?]+\s+", clean_text) if len(s.strip().split()) >= 4]
    rhythm_std = 10.0
    if len(sentences) >= 6:
        lengths = [len(s.split()) for s in sentences]
        mean_l = sum(lengths) / len(lengths)
        variance = sum((x - mean_l) ** 2 for x in lengths) / len(lengths)
        rhythm_std = variance ** 0.5
        if rhythm_std < 2.6:
            findings.append({
                "id": "HM-03",
                "category": "Monotonous Sentence Rhythm",
                "severity": "LOW",
                "count": 1,
                "matched": f"StdDev={rhythm_std:.2f} words across {len(sentences)} sentences",
                "suggestion": "Vary cadence naturally: mix concise 6-word statements with deeper technical explanations.",
            })

    total_deduction = 0
    sev_counts = {"P0": 0, "HIGH": 0, "MEDIUM": 0, "LOW": 0}
    for f in findings:
        sev = f["severity"]
        sev_counts[sev] = sev_counts.get(sev, 0) + 1
        total_deduction += DEDUCTIONS.get(sev, 3) * min(2, f.get("count", 1))

    hni_score = max(0, min(100, 100 - total_deduction))
    verdict = "PASS" if (hni_score >= 85 and sev_counts["P0"] == 0 and sev_counts["HIGH"] <= 1) else "FAIL"

    return {
        "source": source_name,
        "hni_score": hni_score,
        "verdict": verdict,
        "sentence_count": len(sentences),
        "rhythm_stddev_words": round(rhythm_std, 2),
        "severity_counts": sev_counts,
        "findings": findings,
    }


def run_selftest() -> int:
    robotic_en = (
        "Certainly! Great question! Let's delve into this game-changing holistic ecosystem. "
        "In today's fast-paced digital landscape, not only does this unlock the full potential, "
        "but it also fosters seamless integration. <a href='#'>Click here</a> No thanks, I hate saving money."
    )
    robotic_id = (
        "Tentu saja! Saya akan dengan senang hati membantu! Pertanyaan yang sangat bagus! "
        "Mari kita selami lebih dalam solusi revolusioner masa depan di era digital yang serba cepat saat ini."
    )
    natural_en = (
        "Save the API key before closing this dialog; keys are hashed immediately and cannot be viewed again. "
        "If webhook delivery times out after 10 seconds, PRISTINE retries three times with exponential backoff."
    )
    natural_id = (
        "Simpan kunci API sekarang sebelum menutup jendela ini karena nilai asli tidak dapat ditampilkan ulang. "
        "Jika koneksi terputus, perubahan draf tetap tersimpan di peramban dan dikirim saat jaringan pulih."
    )

    r_bad_en = audit_text_humanizer(robotic_en, "robotic_en")
    r_bad_id = audit_text_humanizer(robotic_id, "robotic_id")
    r_good_en = audit_text_humanizer(natural_en, "natural_en")
    r_good_id = audit_text_humanizer(natural_id, "natural_id")

    ok = (
        r_bad_en["verdict"] == "FAIL"
        and r_bad_en["hni_score"] <= 55
        and r_bad_id["verdict"] == "FAIL"
        and r_good_en["verdict"] == "PASS"
        and r_good_en["hni_score"] >= 95
        and r_good_id["verdict"] == "PASS"
        and r_good_id["hni_score"] >= 95
    )
    if not ok:
        print("SELFTEST FAIL:", json.dumps([r_bad_en, r_bad_id, r_good_en, r_good_id], indent=2))
        return 1
    print(
        f"SELFTEST PASS: Humanizer EN/ID verified "
        f"(Robotic EN={r_bad_en['hni_score']}, Robotic ID={r_bad_id['hni_score']}, "
        f"Natural EN={r_good_en['hni_score']}, Natural ID={r_good_id['hni_score']})."
    )
    return 0


def main() -> int:
    ap = argparse.ArgumentParser(description="PRISTINE Bilingual (EN/ID) Humanizer & UX Microcopy Linter")
    ap.add_argument("target", nargs="?", help="File or directory to audit")
    ap.add_argument("--text", help="Direct text snippet to audit")
    ap.add_argument("--json", action="store_true", help="Emit JSON output")
    ap.add_argument("--selftest", action="store_true", help="Run EN/ID self-tests")
    args = ap.parse_args()

    if args.selftest:
        return run_selftest()

    if args.text:
        rep = audit_text_humanizer(args.text, "<inline>")
        print(json.dumps(rep, indent=2) if args.json else f"[{rep['verdict']}] HNI={rep['hni_score']}/100 ({len(rep['findings'])} findings)")
        return 0 if rep["verdict"] == "PASS" else 1

    if not args.target:
        ap.print_help()
        return 2

    p = pathlib.Path(args.target)
    files = [p] if p.is_file() else [
        f for f in sorted(p.rglob("*"))
        if f.is_file() and f.suffix.lower() in {".md", ".txt", ".html", ".jsx", ".tsx", ".vue", ".svelte"}
    ]
    reports = [audit_text_humanizer(f.read_text(encoding="utf-8", errors="ignore"), str(f), is_markdown=(f.suffix.lower() == ".md")) for f in files]
    mean_hni = round(sum(r["hni_score"] for r in reports) / max(1, len(reports)), 1)
    overall = "PASS" if all(r["verdict"] == "PASS" for r in reports) else "FAIL"

    summary = {"overall_verdict": overall, "mean_hni": mean_hni, "files_checked": len(reports), "reports": reports}
    if args.json:
        print(json.dumps(summary, indent=2))
    else:
        print(f"[{overall}] Humanizer Audit — Mean HNI: {mean_hni}/100 across {len(reports)} file(s)")
        for r in reports:
            for f in r["findings"]:
                print(f"  [{f['severity']}] {r['source']} ({f['id']} {f['category']}): {f['matched']!r} -> {f['suggestion']}")
    return 0 if overall == "PASS" else 1


if __name__ == "__main__":
    sys.exit(main())
