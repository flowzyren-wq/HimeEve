# PRISTINE 8-Dimension Pre-Completion Scorecard (Template)

Complete or automate via `python3 scripts/quality_gate.py <target>` in **Stage 6–7** before delivering work:

| # | Dimension | Weight | Automated / Manual Check | Score (`0–100`) | Status |
|---|---|---|---|---|---|
| 1 | **Accuracy** | `15%` | Contrast math (`>=4.5:1`), ARIA roles, factual claims verified | `___` | `PASS / FIX` |
| 2 | **Completeness** | `15%` | `Loading`, `Empty`, `Error`, `Success`, `:focus-visible`, `320px–1440px` states present | `___` | `PASS / FIX` |
| 3 | **Relevance** | `10%` | Scope matches Complexity Tier (`S/M/L/XL`); zero unrequested bloat | `___` | `PASS / FIX` |
| 4 | **Consistency** | `10%` | Semantic `--*` tokens used uniformly; concentric radii (`R_out = R_in + pad`) | `___` | `PASS / FIX` |
| 5 | **Implementation Quality** | `20%` | `ASCI >= 90` (`0` `P0`), zero dead `href="#"`, explicit `<button type>`, zero console errors | `___` | `PASS / FIX` |
| 6 | **Efficiency** | `10%` | GPU-only `transform`/`opacity` motion, `prefers-reduced-motion`, lean DOM depth | `___` | `PASS / FIX` |
| 7 | **Naturalness (`Humanizer`)** | `10%` | `HNI >= 90` (`0` `P0`), zero AI openers/buzzwords, natural `EN`/`ID` phrasing | `___` | `PASS / FIX` |
| 8 | **Instruction Alignment** | `10%` | Every explicit user constraint & existing repo convention honored | `___` | `PASS / FIX` |

- **Weighted Quality Control Score (`QCS`):** `___ / 100` (`>= 90.0` required; every individual dimension `>= 80`)
- **Stage 7 Remediations Applied Before Delivery:** `<List defects caught and fixed prior to handoff>`
