# Benchmark Evaluation Rubric

Every benchmark run (`BM-01` through `BM-09`) is scored on a transparent **100-point rubric** combining deterministic automated tool outputs (`70 pts`) and structured design/engineering verification (`30 pts`).

---

## 1. Scoring Breakdown (`100 Points Total`)

| # | Dimension | Weight | Verification Source | Scoring Criteria |
|---|---|---:|---|---|
| 1 | **Anti-Slop & Originality** | `20 pts` | `scripts/pristine_audit.py` + Logo-Swap check | `20`: Zero `P0`/`HIGH` tells, authentic domain identity. `10–15`: Minor `MEDIUM` tells (`TC-02`/`LS-04`). `0–9`: Default purple gradient, emoji icons, cloned 3-card filler, or fabricated proof. |
| 2 | **Visual Hierarchy & Typography** | `15 pts` | `visual_qa.py` computed styles + `typography.md` | `15`: Clear 3s focal anchor, modular type scale, `45–75ch` measure, `tabular-nums` on numbers, optical tracking. `0–8`: Flat heading ratios, full-bleed `1200px` prose, jittering digits. |
| 3 | **Color & Contrast Precision** | `15 pts` | `scripts/contrast_checker.py` + `visual_qa.py` | `15`: All text `>= 4.5:1` (`>= 3.0:1` large), 85/12/3 neutral-to-accent balance, coherent light/dark tokens. `0`: Any normal text `< 4.5:1` or unreadable theme state. |
| 4 | **Accessibility & Semantics** | `15 pts` | `scripts/visual_qa.py` DOM a11y scan | `15`: Semantic landmarks (`main`, `nav`, `h1`), `100%` labeled inputs & icon buttons, `:focus-visible` ring, keyboard reachability. Deduct `5 pts` per missing label/landmark/focus violation. |
| 5 | **Responsive & Touch Ergonomics** | `15 pts` | `visual_qa.py` at `320`, `390`, `768`, `1440` | `15`: `0px` horizontal overflow across all widths, targets `>= 24px` (`>= 44px` mobile primary), graceful priority reflow. `0`: Horizontal page scroll on mobile. |
| 6 | **Functional & State Integrity** | `10 pts` | Interactive Playwright state checks | `10`: All buttons/filters/forms wired with real state transitions + empty/error/loading coverage. `0`: Dead `<button>` or `href="#"` controls (`MF-01`). |
| 7 | **Motion & Code Architecture** | `10 pts` | `pristine_audit.py` static scan + console check | `10`: Zero `transition: all`, GPU-only motion, `prefers-reduced-motion` gate, `>= 95%` token routing, zero console errors. |

---

## 2. Comparative Acceptance Rule (Baseline vs Improved)

When evaluating a PRISTINE version upgrade (`v_prev` -> `v_next`) via `scripts/self_optimize.py`:
1. **Hard Floor:** Every PRISTINE-produced benchmark artifact must achieve **`>= 88 / 100`** with **`0` `P0` failures**.
2. **Non-Regression Invariant:** No individual benchmark task (`BM-01`..`BM-09`) may drop by `> 0` points on safety, accessibility, or format validity.
3. **False-Positive Calibration:** Legitimate high-craft fixtures (e.g., `BM-05` dark cinema UI, `BM-02` dense operational table with semantic status chips) must score **`>= 90 / 100`** with **zero false-positive slop flags**.
4. **Slop Discrimination Margin:** Unassisted AI-slop baseline fixtures must score **`<= 55 / 100`** and flag `100%` of planted `P0` defects, proving the auditor has real discriminative power rather than rubber-stamping everything.
