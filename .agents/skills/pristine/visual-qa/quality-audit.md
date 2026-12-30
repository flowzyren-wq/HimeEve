# Rendered Frontend Quality Audit

Before declaring any frontend task complete, verify both **automated DOM measurements** (`scripts/visual_qa.py`) and **interactive runtime behavior**.

---

## 1. Ten-Point Rendered Quality Gate

| # | Check | Failure Condition (`FAIL`) |
|---|---|---|
| 1 | **Console & Runtime Cleanliness** | Any uncaught `Error`, `ReferenceError`, React hydration mismatch, failed local asset `404`, or CSS parse failure. |
| 2 | **Zero Horizontal Overflow** | `document.documentElement.scrollWidth > window.innerWidth` at `320px`, `390px`, `768px`, `1024px`, or `1440px`. |
| 3 | **Zero Text Collision / Clipping** | Overlapping sibling bounding boxes, clipped descenders (`line-height < 1.0` without padding), or overflowing badges. |
| 4 | **Broken Media / Empty Boxes** | `<img>` with `complete && naturalWidth === 0`, `<svg>` with `0x0` bounding box, or blank white image frames. |
| 5 | **Interactive Affordance & Wiring** | `<button>` with no click listener/form action, `<a href="#">` with no navigation/handler, or non-functional search/tabs. |
| 6 | **Computed Text Contrast** | Any visible text element failing `4.5:1` (`< 24px` normal) or `3.0:1` (`>= 24px` or `>= 18.66px` bold) against its effective rendered background. |
| 7 | **Touch & Click Target Floor** | Visible interactive controls `< 24x24px` on desktop (`P0`) or primary mobile controls `< 44x44px` (`HIGH`). |
| 8 | **Accessible Names & Landmarks** | Missing `<main>`, missing `<h1>`, unlabeled `<input>`/`<select>`/`<textarea>`, or icon-only `<button>` with empty accessible name. |
| 9 | **Keyboard & Focus Ring Check** | Pressing `Tab` skips interactive controls, gets trapped outside an open modal, or shows zero visible focus ring (`outlineWidth === 0` and no focus `boxShadow`). |
| 10 | **Theme & Reduced-Motion Parity** | Toggling dark/light mode leaves unreadable hardcoded text, or enabling `prefers-reduced-motion: reduce` still runs spatial keyframe loops. |

---

## 2. When Headless Browser Execution Is Unavailable

In constrained environments where no browser binary can run:
1. Run static verification (`scripts/pristine_audit.py` + `scripts/contrast_checker.py`).
2. Explicitly mark browser-only checks as **`UNVERIFIED (no browser runtime in environment)`**—never fabricate a `PASS` screenshot receipt!
3. Double-check responsive math statically (`min(100%, ...)` grids, `overflow-x: clip`, explicit flex `min-width: 0`, explicit token pair contrast).
