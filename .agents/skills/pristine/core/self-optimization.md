# PRISTINE Controlled Self-Optimization & Evolution Architecture

PRISTINE is engineered as an evolving system, not a frozen document. However, autonomous self-modification without strict evidence gates causes instruction drift, false-positive inflation, and silent regressions. Every modification to PRISTINE must obey the controlled 8-stage evolution loop below.

---

## 1. The Continuous Improvement Cycle

```text
OBSERVE ──► EVALUATE ──► IDENTIFY WEAKNESSES ──► DESIGN IMPROVEMENT
   ▲                                                     │
   └──── ACCEPT OR REJECT ◄── COMPARE ◄── TEST ◄── IMPLEMENT
```

### Stage 1: OBSERVE
Collect concrete execution traces from benchmark runs or real tasks:
- `pristine_audit.py` JSON scorecards (false positives on legitimate designs, or missed slop tells on weak designs).
- `visual_qa.py` rendered metrics (missed overflow, computed contrast edge cases, mobile touch-target leaks).
- Token budget telemetry (`validate_skill.py` line/token counts for `SKILL.md` and loaded modules).

### Stage 2: EVALUATE
Score the current stable version against `benchmarks/evaluation-rubric.md` across all 9 canonical benchmark tasks (`benchmarks/benchmark-suite.md`). Record baseline scores in `benchmarks/results/`.

### Stage 3: IDENTIFY WEAKNESSES
Classify every observed shortcoming into one of five root causes:
1. **Detection Blind Spot:** A real AI-slop, UX, or accessibility defect passed without warning.
2. **False-Positive Overreach:** An intentional, high-craft pattern (e.g., dark cinema surface, SVG chart gradient, dense data table) was unfairly penalized.
3. **Instruction Conflict / Ambiguity:** Two modules gave competing advice without a clear precedence rule.
4. **Redundancy / Token Bloat:** Duplicate guidance inflated module size without improving output quality.
5. **Compatibility Regression:** Frontmatter, relative links, or script dependencies broke portability across target agents.

### Stage 4: DESIGN IMPROVEMENT
Draft a minimal, surgical specification change:
- Prefer tightening a decision rule or heuristic formula over adding verbose paragraphs.
- Ensure `SKILL.md` stays strictly `< 500` lines and `< 5,000` tokens.

### Stage 5: IMPLEMENT (With Mandatory Snapshot Backup)
Before editing any core module or script, run:
```bash
python3 scripts/self_optimize.py snapshot --label "pre-change"
```
This archives the current `VERSION`, `SKILL.md`, modules, and scripts with SHA-256 manifest hashes under `versions/v<X.Y.Z>/` so the stable version is never silently lost.

### Stage 6: TEST (Format + Regression Suite)
Run the automated verification suite:
```bash
python3 scripts/validate_skill.py .
python3 scripts/contrast_checker.py --selftest
python3 scripts/self_optimize.py regression
```
Every format check, relative link check, frontmatter check (`agentskills.io` 6-field strict schema), and regression fixture (`benchmarks/regression-tests.md`) must pass `100%`.

### Stage 7: COMPARE
Run `scripts/self_optimize.py compare --baseline <before.json> --candidate <after.json>`:
- Measure delta across Anti-Slop accuracy, false-positive rate, rendered Visual QA pass rate, accessibility compliance, and token footprint.

### Stage 8: ACCEPT OR REJECT
- **ACCEPT** *only* if:
  1. Format & portability validation passes with `0` errors.
  2. Regression suite passes `100%` (zero degraded safety, security, or accessibility rules).
  3. Measurable improvement (`> 0` net gain on target weakness with `0` regressions on other benchmark tasks) is demonstrated in saved JSON artifacts.
  4. `VERSION` is incremented (SemVer: `PATCH` for rule clarifications/bugfixes, `MINOR` for new capabilities/diagnostics, `MAJOR` for structural changes) and `CHANGELOG.md` is updated with empirical before/after metrics.
- **REJECT & ROLLBACK** immediately via `python3 scripts/self_optimize.py rollback --version <X.Y.Z>` if reliability, accuracy, safety, or cross-agent compatibility drops.

---

## 2. Non-Negotiable Evolution Safeguards

1. **Zero Upstream Mutation:** Never modify external reference repositories or user project files outside the target scope.
2. **No Silent Overwrites:** Every version bump requires an archived manifest snapshot in `versions/` and an entry in `CHANGELOG.md`.
3. **Evidence Before Claims:** Never state in `README.md` or `CHANGELOG.md` that a version is "more accurate" or "superior" without citing reproducible benchmark outputs in `benchmarks/results/`.
4. **Safety Ratchet:** Contrast floors (`4.5:1` AA), keyboard accessibility, anti-fabrication rules, and prompt-injection/untrusted-content boundaries can only be strengthened—never relaxed to inflate pass rates.
