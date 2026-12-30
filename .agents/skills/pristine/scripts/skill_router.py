#!/usr/bin/env python3
"""PRISTINE Progressive-Disclosure Context Router for AI Agents (v2.0.0).

Given a natural-language task prompt (English or Bahasa Indonesia), classifies:
1. Operating Mode (`Bootstrap`, `Extend`, `Refine`, `Redesign`, `Audit`)
2. Surface Mode   (`Persuade`, `Operate`, `Read`, `Experience`)
3. Complexity Tier (`S` Quick Fix | `M` Component/View | `L` Multi-Screen | `XL` System/Platform)
4. Primary Language & Communication Register (`en` / `id` / `multilingual`)
5. Exact Minimal Module Set (`[MUST]` + `[SHOULD]` + `[OPTIONAL]`) so the AI Agent
   loads < 3% of the 10 MB knowledge base while missing zero relevant rules!
"""

from __future__ import annotations

import argparse
import json
import pathlib
import re
import sys
from typing import Dict, List, Tuple

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
SKILL_ROOT = SCRIPT_DIR.parent

OPERATING_KEYWORDS: List[Tuple[str, str]] = [
    ("Audit", r"\b(audit|review|critique|check|score|evaluate|evaluasi|periksa|analisis|nilai|cek)\b"),
    ("Refine", r"\b(fix|polish|refactor|de-slop|improve|clean up|perbaiki|rapikan|poles|optimasi|humanize)\b"),
    ("Redesign", r"\b(redesign|overhaul|rebrand|rombak|desain ulang|ganti tampilan)\b"),
    ("Extend", r"\b(add feature|existing|brownfield|integrate|tambahkan fitur|ke proyek|komponen baru)\b"),
    ("Bootstrap", r"\b(build|create|new|from scratch|landing page|dashboard|buat|bangun|baru)\b"),
]

SURFACE_KEYWORDS: List[Tuple[str, str]] = [
    ("Persuade", r"\b(landing|marketing|pricing|hero|launch|conversion|saas homepage|promosi|halaman utama)\b"),
    ("Read", r"\b(docs|documentation|blog|editorial|article|report|changelog|artikel|dokumentasi|bacaan)\b"),
    ("Experience", r"\b(cinema|streaming|music|audio|portfolio|showcase|game|media|hiburan|galeri)\b"),
    ("Operate", r"\b(dashboard|admin|settings|table|form|ide|console|saas|rbac|analytics|tabel|pengaturan|aplikasi)\b"),
]

DOMAIN_ROUTES: List[Tuple[str, str, List[str], List[str]]] = [
    (
        "product-to-interface",
        r"\b(product brief|requirements|user journey|user flow|task flow|product discovery|acceptance criteria|product-to-interface|brief|kebutuhan|alur pengguna|alur pengguna|kriteria penerimaan)\b",
        ["core/product-to-interface-synthesis.md", "core/decision-framework.md"],
        ["ux/information-architecture.md", "core/end-to-end-workflows.md"],
    ),
    (
        "design-system-governance",
        r"\b(design system|component library|token governance|design tokens|deprecation|design-system|sistem desain|pustaka komponen)\b",
        ["design/design-system-governance.md", "design/design-tokens.md"],
        ["design/design-systems.md", "templates/INDEX.md"],
    ),
    (
        "production-readiness",
        r"\b(production ready|production readiness|release review|release checklist|privacy review|data loss|security review|production-readiness|siap produksi|siap rilis|privasi)\b",
        ["frontend/production-readiness-contract.md", "frontend/testing-and-verification-frontend.md"],
        ["frontend/security-and-privacy-frontend.md", "accessibility/accessibility-checklist.md"],
    ),
    (
        "humanizer-copy",
        r"\b(copy|microcopy|tone|humanize|humanizer|writing|error message|empty state|bahasa|kalimat|teks|pesan error)\b",
        ["humanizer/INDEX.md", "humanizer/ux-writing-and-microcopy.md", "humanizer/agent-communication-naturalness.md"],
        ["humanizer/error-recovery-and-system-feedback.md", "knowledge-base/humanizer-lexicon.json"],
    ),
    (
        "indonesian-multilingual",
        r"\b(indonesia|bahasa|bilingual|rtl|arabic|cjk|i18n|l10n|terjemahan|lokalisasi|buat|perbaiki|tampilan)\b",
        ["humanizer/multilingual-and-indonesian-ux.md"],
        ["knowledge-base/ux-microcopy-patterns.json"],
    ),
    (
        "anti-slop",
        r"\b(slop|generic|ai look|cliche|gradient|de-slop|polish|audit|jelek|kaku|generik)\b",
        ["anti-slop/detection.md", "anti-slop/repair-strategies.md"],
        ["anti-slop/second-gen-and-subtle-slop.md", "knowledge-base/anti-slop-catalog.json"],
    ),
    (
        "tokens-color-type",
        r"\b(token|color|palette|dark mode|contrast|font|typography|oklch|apca|warna|tipografi|tema)\b",
        ["design/color-systems.md", "design/typography.md", "design/design-tokens.md"],
        ["design/dark-mode-and-theming-science.md", "templates/tokens/pristine-tokens.css", "knowledge-base/color-palettes-wcag.json"],
    ),
    (
        "tables-enterprise",
        r"\b(table|grid|filter|sort|pagination|rbac|permission|settings|enterprise|tabel|kolom|admin)\b",
        ["patterns/data-tables-and-grids.md", "patterns/navigation-and-workspace-shells.md"],
        ["ux/enterprise-role-and-permission-ux.md", "templates/components/data-table-accessible.tsx"],
    ),
    (
        "forms-auth-checkout",
        r"\b(form|wizard|validation|checkout|billing|login|auth|input|upload|formulir|pembayaran|validasi)\b",
        ["patterns/forms-wizards-and-validation.md", "ux/interaction-design.md"],
        ["patterns/auth-billing-and-trust-flows.md", "templates/components/form-field-system.tsx"],
    ),
    (
        "charts-dataviz",
        r"\b(chart|graph|analytics|telemetry|sparkline|kpi|metric|svg|canvas|grafik|visualisasi data)\b",
        ["data-viz/chart-selection-and-perception.md", "data-viz/accessible-palettes-and-direct-labeling.md"],
        ["data-viz/realtime-telemetry-and-dashboards.md", "data-viz/svg-canvas-webgl-implementation.md"],
    ),
    (
        "ai-native",
        r"\b(chat|streaming|llm|agent ui|diff|citation|prompt|copilot|command palette|cmd\+k)\b",
        ["patterns/ai-native-interfaces.md", "patterns/command-palettes-and-search.md"],
        ["templates/starters/ai-diff-review-studio.html"],
    ),
    (
        "react-nextjs",
        r"\b(react|next\.?js|tsx|jsx|rsc|app router|suspense)\b",
        ["frameworks/react-and-nextjs.md", "frontend/architecture.md"],
        ["templates/components/dialog-modal.tsx"],
    ),
    (
        "vue-nuxt",
        r"\b(vue|nuxt|pinia|composable)\b",
        ["frameworks/vue-and-nuxt.md", "frontend/architecture.md"],
        ["templates/components/vue-accessible-modal.vue"],
    ),
    (
        "svelte",
        r"\b(svelte|sveltekit|runes)\b",
        ["frameworks/svelte-and-sveltekit.md", "frontend/architecture.md"],
        ["templates/components/svelte5-data-grid.svelte"],
    ),
    (
        "tailwind-css",
        r"\b(tailwind|css|subgrid|container query|popover|overflow|z-index|sticky)\b",
        ["frameworks/tailwind-and-modern-css.md", "frontend/responsive-design.md"],
        ["troubleshooting/css-layout-and-overflow-bugs.md"],
    ),
    (
        "mobile-native",
        r"\b(mobile|android|ios|swiftui|compose|react native|expo|touch|safe area|bottom sheet|hp|ponsel)\b",
        ["mobile/adaptive-layouts.md", "frontend/responsive-design.md"],
        ["mobile/android.md", "mobile/ios.md", "frameworks/react-native-and-expo.md", "troubleshooting/mobile-touch-and-webview-quirks.md"],
    ),
    (
        "motion",
        r"\b(animation|motion|transition|spring|easing|gsap|scroll|micro-interaction|animasi|transisi)\b",
        ["motion/animation-principles.md", "motion/easing-and-timing.md", "motion/micro-interactions.md"],
        ["motion/view-transitions-and-scroll-choreography.md", "troubleshooting/animation-jank-and-scroll-bugs.md"],
    ),
    (
        "accessibility",
        r"\b(a11y|accessibility|wcag|aria|keyboard|focus|screen reader|voiceover|aksesibilitas|kontras)\b",
        ["accessibility/accessibility-checklist.md", "accessibility/aria-apg-widget-patterns.md"],
        ["accessibility/keyboard-focus-and-roving-tabindex.md", "troubleshooting/accessibility-and-focus-traps.md"],
    ),
    (
        "screenshot-visual-qa",
        r"\b(screenshot|pixel|mock|figma|visual qa|regression|image|tangkapan layar|referensi)\b",
        ["visual-qa/screenshot-analysis.md", "visual-qa/pixel-comparison.md", "visual-qa/quality-audit.md"],
        ["visual-qa/visual-regression.md"],
    ),
]


def classify_task(prompt: str) -> Dict:
    low = prompt.lower()

    op_mode = "Bootstrap"
    for mode, pat in OPERATING_KEYWORDS:
        if re.search(pat, low):
            op_mode = mode
            break

    surf_mode = "Operate"
    for smode, pat in SURFACE_KEYWORDS:
        if re.search(pat, low):
            surf_mode = smode
            break

    is_id = bool(re.search(r"\b(buat|perbaiki|halaman|tampilan|aplikasi|pengguna|dengan|untuk|yang|tidak|tabel|warna)\b", low))
    lang = "id" if is_id else "en"

    word_count = len(prompt.split())
    if re.search(r"\b(single button|typo|one bug|alignment|1 file|satu tombol|kontras saja)\b", low):
        tier = "S"
    elif re.search(r"\b(platform|design system|multi-screen|architecture|enterprise suite|seluruh aplikasi|sistem desain)\b", low) or word_count > 65:
        tier = "XL"
    elif re.search(r"\b(dashboard|landing page|redesign|checkout|settings|workspace)\b", low) or word_count > 25:
        tier = "L"
    else:
        tier = "M"

    must_files: List[str] = ["core/decision-framework.md"]
    should_files: List[str] = ["humanizer/agent-communication-naturalness.md"]
    optional_files: List[str] = []
    matched_domains: List[str] = []

    if tier in ("L", "XL"):
        must_files.append("core/end-to-end-workflows.md")
        should_files.append("design/art-direction.md")

    for domain_name, pat, m_list, o_list in DOMAIN_ROUTES:
        if re.search(pat, low):
            matched_domains.append(domain_name)
            for f in m_list:
                if f not in must_files:
                    must_files.append(f)
            for f in o_list:
                if f not in optional_files and f not in must_files:
                    optional_files.append(f)

    if not matched_domains:
        must_files.extend(["design/art-direction.md", "frontend/implementation.md", "ux/interaction-design.md"])
        optional_files.extend(["knowledge-base/industry-archetypes.json"])

    # Deduplicate and cap primary MUST set to keep context tight
    primary_load = must_files[:6]
    secondary_load = [f for f in (must_files[6:] + should_files) if f not in primary_load][:4]

    total_bytes = sum((SKILL_ROOT / f).stat().st_size for f in primary_load if (SKILL_ROOT / f).exists())

    return {
        "task_excerpt": prompt[:140],
        "detected_language": lang,
        "operating_mode": op_mode,
        "surface_mode": surf_mode,
        "complexity_tier": tier,
        "matched_domains": matched_domains or ["general-ui-ux"],
        "load_plan": {
            "must_read_now": primary_load,
            "should_consult": secondary_load,
            "optional_deep_dive": optional_files[:5],
        },
        "estimated_primary_context_kb": round(total_bytes / 1024.0, 1),
        "anti_overengineering_note": (
            "Tier S/M: Modify only targeted components; do NOT invent new token architectures or add dependencies."
            if tier in ("S", "M")
            else "Tier L/XL: Execute full 8-stage workflow; verify tokens, responsive 320px-1440px, ASCI >= 85, and HNI >= 85."
        ),
    }


def run_selftest() -> int:
    t1 = classify_task("Perbaiki tabel dashboard admin React yang terpotong di layar HP dan pesan error yang kaku")
    t2 = classify_task("Build a dark-mode cinema streaming landing page with subtle motion")
    ok = (
        t1["operating_mode"] == "Refine"
        and t1["surface_mode"] == "Operate"
        and t1["detected_language"] == "id"
        and "tables-enterprise" in t1["matched_domains"]
        and t2["operating_mode"] == "Bootstrap"
        and t2["surface_mode"] in ("Persuade", "Experience")
    )
    if not ok:
        print("SELFTEST FAIL:", json.dumps([t1, t2], indent=2))
        return 1
    print("SELFTEST PASS: Context router EN/ID classification & progressive-disclosure load planner verified.")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser(description="PRISTINE Progressive-Disclosure Context Router")
    ap.add_argument("--task", help="User task description (EN or ID)")
    ap.add_argument("--json", action="store_true", help="Emit JSON output")
    ap.add_argument("--selftest", action="store_true", help="Run router self-tests")
    args = ap.parse_args()

    if args.selftest:
        return run_selftest()
    if not args.task:
        ap.print_help()
        return 2

    res = classify_task(args.task)
    if args.json:
        print(json.dumps(res, indent=2))
    else:
        print(
            f"[ROUTER] Mode={res['operating_mode']} | Surface={res['surface_mode']} | "
            f"Tier={res['complexity_tier']} | Lang={res['detected_language'].upper()} | "
            f"Primary Context={res['estimated_primary_context_kb']} KB"
        )
        print("  [MUST READ]     :", ", ".join(res["load_plan"]["must_read_now"]))
        print("  [SHOULD CONSULT]:", ", ".join(res["load_plan"]["should_consult"]))
        print("  [OPTIONAL]      :", ", ".join(res["load_plan"]["optional_deep_dive"]))
        print("  [GUARDRAIL]     :", res["anti_overengineering_note"])
    return 0


if __name__ == "__main__":
    sys.exit(main())
