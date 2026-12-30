# Internal 8-Dimension Self-Evaluation & Quality Control System

**Difficulty:** Intermediate -> Expert  
**Default Modality:** `[MUST]` before completing any task  
**Executable Gate:** [../scripts/quality_gate.py](../scripts/quality_gate.py)

---

## 1. The 8 Mandatory Evaluation Dimensions

Before delivering any UI implementation, refactor, audit, or technical guide, evaluate the work against all 8 dimensions. **Any dimension scoring `< 85/100` or exhibiting a `P0` defect triggers immediate internal repair before completing the turn.**

| # | Dimension | What the Agent Checks | Automated / Measurable Evidence |
|---|---|---|---|
| **1** | **Accuracy & Precision** (`Akurasi & Ketepatan`) | Mathematical correctness of WCAG `4.5:1`/`3.0:1` & APCA contrast, valid HTML5/ARIA syntax, accurate API/framework usage, zero hallucinated props or facts. | `contrast_checker.py`, TypeScript/compiler check, zero console errors in `visual_qa.py`. |
| **2** | **Completeness** (`Kelengkapan`) | All requested features present; all applicable UI states handled (`default`, `hover`, `focus-visible`, `active`, `disabled`, `loading`, `empty`, `error`, `success`); Light/Dark parity if themed. | State matrix inspection + zero dead buttons (`MF-01`). |
| **3** | **Relevance** (`Relevansi`) | Approach fits Operating Mode, Surface Mode, and Complexity Tier; zero unrequested marketing hero banners inside operational dashboards (`LS-06`); zero off-topic bloat. | `skill_router.py` alignment & absence of scope creep. |
| **4** | **Consistency** (`Konsistensi`) | Single unified vocabulary for entities, consistent `4px` spatial rhythm, concentric border radii (`LS-04`), >=95% styling routed via semantic tokens (`TOK-01`). | `pristine_audit.py` token & structural checks. |
| **5** | **Implementation Quality** (`Kualitas Implementasi`) | Clean component boundaries, semantic landmarks (`<header>`, `<nav>`, `<main>`), real `<button>`/`<label>`, responsive `320px–2560px` with `0px` horizontal overflow. | `ASCI >= 85/100`, `visual_qa.py` `scrollWidth <= innerWidth`. |
| **6** | **Efficiency** (`Efisiensi`) | Zero `transition: all` (`MF-02`), GPU-safe `transform`/`opacity` animations, minimal DOM nesting, no redundant package installs, progressive context loading. | Absence of layout-thrashing keyframes (`MF-07`) & clean minimal diff. |
| **7** | **Naturalness / Humanizer** (`Naturalness`) | Natural, crisp UI microcopy and agent communication; zero sycophantic openers, buzzword soup, or blameful error messages in EN or ID. | `humanize_audit.py` **`HNI >= 85/100`**. |
| **8** | **User Instruction Alignment** (`Kesesuaian Instruksi`) | Every explicit user requirement, constraint, language preference, file path, and brand directive satisfied without distortion. | Line-by-line prompt verification (`quality_gate.py --require ...`). |

---

## 2. Internal Repair Loop (When Any Dimension Falls Short)

Never ship a half-verified draft accompanied by *"Note: you may want to fix contrast later."* Fix it **before** delivering:

```bash
# Run unified 8-dimension quality check on your output
python3 scripts/quality_gate.py ./path/to/deliverable --require "filter" "export"
```

If `verdict == "NEEDS_REFINEMENT"`:
1. Read `remediation_items` in priority order (`P0` -> `HIGH` -> `HUMANIZER` -> `MEDIUM`).
2. Apply targeted surgical edits (never rewrite working unrelated code).
3. Re-run `quality_gate.py` (and `visual_qa.py` if layout/colors changed) until `verdict == "PASS"`.
