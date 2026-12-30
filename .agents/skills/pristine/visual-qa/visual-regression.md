# Visual Regression & Cryptographic Evidence Receipts

Source-code review alone misses CSS cascade collisions, flexbox blowouts, invisible dark-mode text, and z-index overlaps. PRISTINE enforces **rendered multi-viewport verification** backed by tamper-evident SHA-256 receipts.

---

## 1. Multi-Viewport Capture Protocol

Whenever a browser runtime (Playwright / headless Chromium) is available, capture and inspect rendered screenshots across standard viewports using `scripts/visual_qa.py`:

| Viewport Profile | Dimensions (`CSS px`) | What It Catches |
|---|---|---|
| **Mobile Compact** | `320 x 568` | Flex toolbar overflow, unwrapped button pairs, clipped badges, horizontal scrollbars. |
| **Mobile Standard** | `390 x 844` | Mobile navigation usability, touch-target sizing (`>= 44px` preferred, `>= 24px` WCAG floor), mobile hero pacing. |
| **Tablet** | `768 x 1024` | Awkward `1-to-3` column transition gaps, sidebar drawer transition. |
| **Desktop Standard** | `1440 x 900` | Above-the-fold hierarchy, prose line-length blowouts (`> 75ch`), alignment, whitespace balance. |

If dark mode is supported, capture both `light` and `dark` states at `1440x900` and `390x844`.

---

## 2. Before / After Regression Gate (`Refine` & `Redesign` Modes)

Before modifying an existing working UI:
1. **Capture Baseline:** Run `python3 scripts/visual_qa.py <url-or-html> --out-dir <dir>/before` to record baseline screenshots, landmark counts, interactive control counts, and console error baseline.
2. **Implement Changes & Capture Candidate:** Run `python3 scripts/visual_qa.py <url-or-html> --out-dir <dir>/after`.
3. **Verify Regression Invariants:**
   - Zero newly introduced console errors or uncaught page exceptions.
   - Zero lost interactive controls or navigation links (unless explicitly removed per user brief).
   - Contrast, overflow, and target-size metrics strictly improve or remain `PASS`.

---

## 3. SHA-256 Visual Evidence Receipt

`scripts/visual_qa.py` emits a `visual-qa-receipt.json` containing:
- Timestamp, target URL/file, viewport dimensions, and exact `sha256` digest + byte size + PNG dimensions of every captured screenshot.
- Automated DOM audit metrics (horizontal overflow, contrast failures, unlabeled controls, dead buttons, small touch targets, console errors).
- **Important:** Generating a screenshot file is only half the check—the agent **must open/view the captured screenshot** (`read_file` on `.png` when vision tools are available) to inspect visual balance, overlapping glyphs, and aesthetic polish!
