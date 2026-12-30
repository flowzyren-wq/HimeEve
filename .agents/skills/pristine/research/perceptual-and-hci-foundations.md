# Perceptual Vision Science & HCI Mathematical Foundations

**Epistemic Class:** `[FACT]` — Grounded in published CIE/W3C colorimetry and empirical HCI literature.

---

## 1. Perceptual Color Uniformity (`OKLab` / `OKLCH` vs `HSL`)

Standard CSS `hsl(H, 100%, 50%)` is **perceptually broken**: pure yellow `hsl(60, 100%, 50%)` has WCAG relative luminance `Y = 0.928` (almost white!), whereas pure blue `hsl(240, 100%, 50%)` has `Y = 0.072` (almost black!)—a `12.8x` luminance swing at the exact same `"50% lightness"` parameter!
- **Björn Ottosson's `OKLCH` (2020, CSS Color Module Level 4):** Models human cone response via cube-root non-linearity (`L` in `0..1`, `C` chroma, `H` hue angle). Holding `L = 0.65, C = 0.14` while rotating `H` across `0°..360°` maintains near-constant perceived lightness, making algorithmic palette generation and semantic status badges predictable across hues.

---

## 2. Quantitative HCI Laws Applied in PRISTINE

1. **Fitts's Law (Shannon Formulation):**
   $$MT = a + b \log_2\!\left(\frac{D}{W} + 1\right)$$
   Movement time $MT$ increases logarithmically with distance $D$ and decreases with target width $W$.
   - *UI Consequence:* Enlarging mobile touch targets from `20px` to `44–48px` and placing primary actions near current focus/thumb rest cuts acquisition errors dramatically; screen edges (`top: 0`, `bottom: 0` on touch) have effectively infinite depth along the boundary axis.
2. **Hick–Hyman Law:** Decision time scales with information entropy $H = \sum_i p_i \log_2(1/p_i + 1)$.
   - *UI Consequence:* Grouping 24 flat menu items into `4–5` high-scent categories with `3–6` items each accelerates navigation scanning, provided category labels are unambiguous (never hide core tools behind mystery meat icons!).
3. **Doherty Threshold (`< 400ms`) & RAIL (`< 100ms` Input Response):**
   - `< 100ms`: Perceived as instantaneous physical manipulation (`0ms` state toggle or immediate `:active` feedback).
   - `100–300ms`: Smooth state transition window (`--ease-out` popover/drawer).
   - `300ms–1,000ms`: Show subtle non-jarring skeleton/spinner (delay spinner appearance by `150ms` so `60ms` cached hits don't flash a 1-frame spinner!).
   - `> 2,000ms`: Determinate progress indicator or stage description + ability to cancel or continue working in background.
