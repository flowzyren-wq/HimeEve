# Pixel Comparison & Layout Delta Analysis

When implementing a user-supplied UI mockup or verifying visual regression stability, `scripts/pixel_diff.py` provides deterministic image comparison without false claims of precision.

---

## 1. Running Masked Pixel & Region Diffs

```bash
# 1. Analyze a single reference screenshot (palette, luminance, horizontal bands)
python3 scripts/pixel_diff.py --analyze reference.png --json analysis.json

# 2. Compare reference vs rendered implementation with optional dynamic-content masks
python3 scripts/pixel_diff.py --compare reference.png rendered.png \
  --tol 16 --grid 6x4 --diff-out diff-heatmap.png --json diff-report.json
```

### Understanding Metrics
1. **Global Masked Pixel Mismatch (`%`):** Percentage of unmasked pixels where `|ΔR| + |ΔG| + |ΔB| > tol` (default `tol = 16` absorbs cross-OS subpixel font anti-aliasing).
2. **Grid Cell Heatmap (`6x4` zones):** Pinpoints *where* divergence occurs (e.g., Row 1 Header `1.2%` mismatch vs Row 3 Card Grid `28.4%` mismatch) so fixes target the exact region rather than guessing.
3. **Luminance & Structural Band Correlation:** Measures vertical rhythm alignment even when exact proprietary photography or paid webfonts differ.

---

## 2. Dynamic Region Masking

Exclude regions that legitimately vary across runs via `--masks masks.json` (`[{"name": "live-clock", "x": 1200, "y": 16, "w": 180, "h": 32}]`):
- Live timestamps, random avatars, video frames, and third-party map tiles.
- Never mask core typography, buttons, navigation, or layout chrome to game a pass threshold!

---

## 3. Honest Interpretation Thresholds

- **Visual Regression (Same Codebase, Same Environment):** Expect **`<= 0.5%`** mismatch outside masked dynamic timestamps. Any higher diff indicates unintended layout shift or style leak.
- **Mockup-to-Code Implementation (Same Viewport & Fonts):** Target **`<= 5.0%`** mismatch.
- **Cross-Font / Stand-In Photography Implementation:** Raw pixel mismatch will naturally read `10–25%` due to glyph outlines and photo pixels—evaluate **structural band alignment, container proportions, contrast ratios, and grid cell parity**, and explicitly state which assets were substituted.
