# Spatial Geometry & Optical Micro-Refinement

**Difficulty:** Advanced -> Expert  
**Modality:** `[OPTIONAL]` (`[SHOULD]` on `Persuade` & `Experience` hero surfaces)  
**Related:** [layout-composition.md](layout-composition.md), [typography.md](typography.md)

---

## 1. Mathematical Alignment vs Optical Alignment

Bounding boxes are rectangles, while human eyes align by **visual center of mass**:
1. **Concentric Nested Border Radii (`LS-04`):** When a rounded button or image (`R_inner`) sits inside a padded rounded card (`R_outer`) with gap `P`, identical radii (`16px` inside `16px`) pinch awkwardly at the 45° corners. Compute:
   $$R_{\text{inner}} = \max(4\text{px},\; R_{\text{outer}} - P)$$
   *(Example: Outer card `16px` radius with `8px` padding -> inner image/button uses `8px` radius.)*
2. **Play Triangle & Chevron Optical Nudge:** An equilateral right-pointing triangle (`▶`) centered by bounding box has 2/3 of its mass on the left and looks shifted backward inside a circular button. Nudge `padding-inline-start: 2px` (`~8%` of icon width) to center its centroid!
3. **Pill Button Horizontal Padding (`1.35x–1.5x`):** Full-pill buttons (`border-radius: 9999px`) clip optical corners visually; increase horizontal padding by `~25%` compared to `6px`-radius buttons (`padding: 10px 20px` instead of `10px 14px`).
4. **Icon + Text Baseline Pairing:** Align leading icons with the **cap-height / first line** (`align-items: center` on single-line buttons; `margin-top: 3px; align-self: flex-start` next to multi-line alert descriptions so the icon sits beside line 1, not floating mid-paragraph!).
