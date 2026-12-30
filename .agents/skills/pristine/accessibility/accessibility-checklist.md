# Accessibility Engineering Checklist (WCAG 2.2 AA+)

Accessibility is a core structural pillar of PRISTINE, not a post-launch patch. Every generated or refined UI must satisfy **WCAG 2.2 Level AA** as a hard floor.

---

## 1. Color & Perceptual Contrast (WCAG 1.4.3, 1.4.6, 1.4.11)

- [ ] **Body & UI Text (`< 24px` regular / `< 18.66px` bold):** Contrast ratio **`>= 4.5 : 1`** against effective background (`>= 7.0 : 1` recommended for long-form `Read` surfaces).
- [ ] **Large Display Text (`>= 24px` regular / `>= 18.66px` bold):** Contrast ratio **`>= 3.0 : 1`**.
- [ ] **Non-Text UI Boundaries & Icons:** Input borders, checkbox outlines, active tab indicators, focus rings, and meaningful standalone icons achieve **`>= 3.0 : 1`** against adjacent surfaces (unless paired with `>= 4.5:1` visible text inside the same hit target).
- [ ] **No Color-Only Meaning (WCAG 1.4.1):** Statuses (`Healthy` / `Failed`), form errors, chart series, and inline links are distinguishable via **text label, icon shape, underline, or pattern**—never hue alone.
- [ ] **Text Over Photography / Gradients:** Guarantee contrast via an explicit dark/light scrim layer (`linear-gradient(to top, rgba(9,13,22,0.88), rgba(9,13,22,0.35))`) plus solid fallback `background-color` if the image fails to load.

---

## 2. Keyboard Navigation & Focus Management (WCAG 2.1.1, 2.1.2, 2.4.3, 2.4.7, 2.4.11)

- [ ] **100% Keyboard Reachable:** Every mouse/touch action works with `Tab`, `Shift+Tab`, `Enter`, `Space`, `Escape`, and arrow keys. Zero `<div onClick>` or `<span onClick>` pseudo-buttons!
- [ ] **Skip Link:** Include `<a class="skip-link" href="#main-content">Skip to main content</a>` as the first focusable element on full-page layouts (positioned off-screen until `:focus`).
- [ ] **Crisp `:focus-visible` Indicator:** Never apply `outline: none` without a high-contrast `:focus-visible` ring (`>= 2px` solid, `>= 3:1` contrast, `2px` offset) that is **not** obscured by sticky headers/footers (`scroll-padding-top` / `scroll-padding-bottom`, WCAG 2.4.11).
- [ ] **Modal & Drawer Focus Lifecycle:** Opening a modal moves focus inside; `Tab` cycles within modal (`<dialog>.showModal()` or focus trap); `Escape` closes it and returns focus to the triggering element.
- [ ] **No Hover-Only Disclosures:** Actions revealed on `:hover` must also appear on `:focus-within` and have a clear touch equivalent on mobile.

---

## 3. Semantics, Screen Readers & Forms (WCAG 1.3.1, 3.3.1, 3.3.2, 4.1.2)

- [ ] **Document Structure:** Valid `<html lang="en">` (or content language), descriptive `<title>`, single `<h1>`, sequential `<h2>`->`<h3>` hierarchy, and semantic landmarks (`<header>`, `<nav>`, `<main>`, `<footer>`).
- [ ] **Accessible Names:**
  - Icon-only buttons (`<button aria-label="Copy token">`) have concise verb-noun labels.
  - Decorative SVGs inside labeled buttons carry `aria-hidden="true" focusable="false"`.
  - Informative images carry concise `alt` descriptions; purely atmospheric images carry `alt=""`.
- [ ] **Form Associations:** Every input has `<label for="id">`; helper hints and validation errors bind via `aria-describedby="hint-id error-id"`; invalid fields set `aria-invalid="true"`; grouped radios/checkboxes sit inside `<fieldset>` + `<legend>`.
- [ ] **Live Status Announcements:** Dynamic filter counts, copy confirmations, toast alerts, and async errors announce via `role="status"` (`aria-live="polite"`) or `role="alert"` without stealing keyboard focus unnecessarily.
- [ ] **Focus After List/State Replacement:** When an action re-renders or filters away its initiating control, never try to focus a removed or disabled node. Preserve focus on the still-mounted control when possible; otherwise move it to the next logical enabled action or a programmatically focusable status/heading (`tabindex="-1"`) and announce the result. Test `document.activeElement` after the transition.

---

## 4. Target Size, Reflow & Motion Sensitivity (WCAG 1.4.4, 1.4.10, 2.3.3, 2.5.8)

- [ ] **Target Size:** Minimum **`24x24 CSS px`** (WCAG 2.5.8 AA floor) on all web controls; **`>= 44x44 CSS px`** (`44pt` iOS / `48dp` Android) on mobile touch controls.
- [ ] **Reflow & Text Zoom:** Layout survives `320px` CSS width (`400%` zoom on `1280px`) and `200%` font scaling (`rem` units instead of locked `px` container heights) without horizontal scrolling or clipped text.
- [ ] **Reduced Motion:** `@media (prefers-reduced-motion: reduce)` disables vestibular motion (parallax, slide/zoom entrances, continuous marquee/spinners) while retaining clear state indication.
