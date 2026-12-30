# Frontend Verification, Accessibility Testing & Visual Gate Playbook

**Domain:** `frontend` · **Difficulty:** `Fundamental -> Expert` · **Modality:** `[MUST]` in Stages 6–8 before completion

---

## 1. Fundamental: User-Centric Semantic Queries Over Fragile Selectors

- **`[MUST]`** Query UI elements in Playwright and Testing Library by **accessible role and visible name** (`getByRole('button', { name: 'Save webhook' })`, `getByLabel('Payload URL')`) rather than fragile CSS class chains (`.div-wrapper > .btn-2`)!
  - Why: If `getByRole` cannot find your control cleanly, **a blind screen-reader user or voice-control user cannot use your control either**.

```ts
// WRONG — Passes even when button is a broken <div class="save-btn"> with zero keyboard access
await page.locator('.save-btn').click();

// RIGHT — Simultaneously verifies role="button", accessible name, visibility, and clickability
await page.getByRole('button', { name: 'Save webhook' }).click();
await expect(page.getByRole('status')).toHaveText(/Webhook saved/i);
```

---

## 2. Intermediate: The PRISTINE 4-Viewport Geometry & Contrast Matrix

- **`[MUST]`** Verify every responsive screen across the 4 canonical breakpoints via `scripts/visual_qa.py`:
  1. **`320 × 568` (`Mobile Compact / WCAG 1.4.10 Reflow`):** Catches nowrap badge rows, long unbreakable URLs, and fixed `min-width: 360px` cards causing horizontal scrollbars.
  2. **`390 × 844` (`Standard iOS / Android Portrait`):** Verifies `>=44px` touch targets, `>=16px` input font-size (zero iOS Safari auto-zoom), and sticky bottom CTA clearance.
  3. **`768 × 1024` (`Tablet / Split-View`):** Catches awkward 3-column squeezes between mobile stack and desktop sidebar.
  4. **`1440 × 900` (`Desktop Workspace`):** Verifies max reading measure (`60–75ch`), whitespace balance, and table density.

---

## 3. Advanced: Keyboard-Only Traversal & Focus-Trap Audit

- **`[MUST]`** Test interactive dialogs, menus, tabs, and forms without touching the mouse:
  - Press `Tab` from `document.body`: Skip link appears on first stop (`Skip to main content`) and jumps focus cleanly to `<main id="main-content">`.
  - Open modal `<dialog>`: Focus moves inside dialog; `Tab` / `Shift+Tab` stay inside; `Escape` closes dialog and **returns focus to the exact trigger `<button>`**.
  - Submit invalid form: `aria-invalid="true"` is applied, inline error links via `aria-describedby`, and focus moves to the first invalid input or error summary.

---

## 4. Expert: Deterministic Visual Regression & Reduced-Motion Verification

- **`[SHOULD]`** Freeze non-deterministic entropy before capturing baseline screenshots:
  - Pin clock/timestamps (`2026-12-11 14:30 UTC`), seed random sparkline generators deterministically, wait for `document.fonts.ready`, and verify **both** light (`data-theme="light"`) and dark (`data-theme="dark"`) polarity plus `emulateMedia({ reducedMotion: 'reduce' })`.
