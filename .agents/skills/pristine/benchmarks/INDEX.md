# PRISTINE Benchmarks, Evaluation Rubrics & Regression Suites — Index

**Purpose:** Empirically validate PRISTINE across 12 UI/UX, Frontend, Accessibility, Data-Viz, AI-Native, and Bilingual Humanizer benchmark tasks (`BM-01..BM-12`) and 12 automated regression gates (`REG-01..REG-12`).

---

## Module Map

| Module | Contents |
|---|---|
| [benchmark-suite.md](benchmark-suite.md) | Specification of all 12 comparative benchmark tasks (`BM-01..BM-12`). |
| [evaluation-rubric.md](evaluation-rubric.md) | Deterministic 100-point multi-pillar scoring rubric. |
| [regression-tests.md](regression-tests.md) | Specification of all 12 automated regression suites (`REG-01..REG-12`). |

## Executable Runners & Stored Artifacts
- Benchmark Harness (`BM-01..BM-12`): [../scripts/run_benchmarks.py](../scripts/run_benchmarks.py)
- Regression & Snapshot Controller (`REG-01..REG-12`): [../scripts/self_optimize.py](../scripts/self_optimize.py)
- Visual Specimen Atlas: [../examples/visual-specimen-atlas.md](../examples/visual-specimen-atlas.md)
