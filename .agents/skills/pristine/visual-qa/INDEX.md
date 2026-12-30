# PRISTINE Headless Visual QA & Pixel Verification — Index

**Purpose:** Close the render loop with headless Playwright Chromium multi-viewport inspection, computed-DOM geometry checks, reference screenshot analysis, and honest pixel-diff reporting.

---

## Module Selection Matrix

| Module | Difficulty | Load When Task Involves... | Key Invariants |
|---|---|---|---|
| [screenshot-analysis.md](screenshot-analysis.md) | `Fundamental -> Advanced` | Implementing a UI from a reference screenshot, mockup, or Figma export | Extract canvas/surface/ink palette + column ratios via `pixel_diff.py --analyze` before coding |
| [pixel-comparison.md](pixel-comparison.md) | `Intermediate -> Expert` | Comparing candidate render against a reference PNG | Never claim "pixel-perfect" from guesswork; report exact `pixel_diff.py --compare` mismatch `%` |
| [visual-regression.md](visual-regression.md) | `Intermediate -> Expert` | Refactoring CSS/tokens while preventing unintended layout shifts | Freeze deterministic clock/animations and verify `320px`, `390px`, `768px`, and `1440px` renders |
| [quality-audit.md](quality-audit.md) | `Fundamental -> Expert` | Pre-delivery quality gate across contrast, overflow, touch targets, and landmarks | `0px` horizontal overflow, `0` contrast failures, SHA-256 `visual-qa-receipt.json` |

## Executable Visual QA Tools
- Headless Multi-Viewport Renderer: [../scripts/visual_qa.py](../scripts/visual_qa.py)
- Reference Analyzer & Pixel Diff Engine: [../scripts/pixel_diff.py](../scripts/pixel_diff.py)
