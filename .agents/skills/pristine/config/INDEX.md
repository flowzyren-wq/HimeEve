# PRISTINE Configuration, Thresholds & Rule Modality — Module Index

**Purpose:** Define capability routing, rule modality levels (`[MUST]` / `[SHOULD]` / `[OPTIONAL]`), and quantitative pass/fail release gates so AI Agents apply the right rigor without overengineering.

---

## Module Map

| Module | Difficulty | Modality | When to Load |
|---|---|---|---|
| [capability-map.md](capability-map.md) | Fundamental | `[MUST]` (Orchestration) | Mapping specialist responsibilities and routing tasks to domain folders. |
| [quality-thresholds.md](quality-thresholds.md) | Fundamental -> Advanced | `[MUST]` (Verification) | Checking quantitative release floors (`ASCI >= 85`, `HNI >= 85`, WCAG AA, `0px` overflow). |
| [modality-and-override-rules.md](modality-and-override-rules.md) | Fundamental -> Intermediate | `[MUST]` | Distinguishing mandatory invariants from optional enhancements and recording user `OVERRIDE:` directives. |

## Related Navigation
- Core Workflows & Decision Trees: [../core/INDEX.md](../core/INDEX.md)
- Automated Gate Script: [../scripts/quality_gate.py](../scripts/quality_gate.py)
