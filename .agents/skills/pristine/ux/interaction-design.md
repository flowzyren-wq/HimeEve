# Interaction Design & The 9-State Completeness Matrix

Every interactive component and data surface must account for real-world interaction states. **Decorative buttons that do nothing (`MF-01`) and happy-path-only views (`MF-05`) are automatic PRISTINE failures.**

---

## 1. The Mandatory 9-State Matrix

| State | Visual & Behavioral Contract |
|---|---|
| **1. `Default` (Rest)** | Clear affordance—buttons look clickable, inputs look editable (`1px` distinct border `--border-strong`), plain text never mimics button chrome. |
| **2. `Hover` (Pointer Only)** | Gate with `@media (hover: hover) and (pointer: fine)` so touch taps don't leave sticky hover styles. Shift surface luminance or border contrast (`120–160ms`); never `scale(1.05)` cards. |
| **3. `Focus-Visible` (Keyboard)** | Use `:focus-visible` (never remove `:focus` outline without `:focus-visible` replacement!). Render a crisp `2px` ring (`outline: 2px solid var(--focus-ring); outline-offset: 2px`) with `>= 3:1` contrast. |
| **4. `Active` (Pressed)** | Immediate tactile acknowledgment (`transform: translateY(0.5px)` or `scale(0.985)` in `60–90ms` on buttons; darker/lighter active fill). |
| **5. `Disabled`** | `disabled` attribute (or `aria-disabled="true"` when explaining why via tooltip), reduced contrast/opacity (`~0.48`), `cursor: not-allowed`, suppressed hover/active effects. |
| **6. `Loading` / `Pending`** | Disable duplicate submission (`aria-busy="true"`), preserve exact button width while showing inline spinner/progress label (`Saving…`) to prevent layout jump; use subtle shimmer skeletons matching real row geometry for lists. |
| **7. `Empty`** | Distinguish **zero-data first-run** (CTA to create/populate) from **zero-search-match** (one-click `Reset filters` button). |
| **8. `Error` / `Invalid`** | Set `aria-invalid="true"` + `aria-describedby` linking to specific inline recovery message using the **What -> Why -> How** formula (e.g., *"Port 80 is reserved — non-root services cannot bind below 1024. Enter a port between 1024 and 65535."*). |
| **9. `Success` / `Confirmed`** | Non-blocking confirmation: inline `"Saved"` timestamp, checkmark transition, or polite `role="status"` toast—never a blocking alert popup for routine saves. |

---

## 2. Form Usability & Validation Discipline

1. **Visible Persistent Labels:** Every `<input>`, `<select>`, and `<textarea>` must have an explicit `<label for="...">` above it (`font-weight: 500`). Placeholders vanish on keystroke and **never** substitute for labels.
2. **Validate Late, Clear Early ("Reward Early, Punish Late"):**
   - Do **not** scream red errors on the first character typed (`onInput` while user is still typing `"user@"`).
   - Validate on `blur` (or `submit`), then **clear the error immediately on `input`** as soon as the field becomes valid.
3. **HTML Input Hygiene:** Set accurate `type` (`email`, `url`, `tel`, `password`, `search`), `inputmode` (`numeric`, `decimal`), `autocomplete` (`email`, `current-password`, `name`, `one-time-code`), and `spellcheck="false"` on emails, URLs, usernames, and API keys.
4. **Dirty-State Awareness:** On complex settings forms, track unsaved edits (`isDirty`), enable/highlight the `Save changes` + `Discard` bar when modified, and confirm or indicate saved status clearly.

---

## 3. Keyboard Operability Contract

- **Modals / Drawers:** Prefer native `<dialog>` (`showModal()`) or trap Tab focus inside while open, close on `Escape`, and restore focus to the exact trigger button on close.
- **Tabs & Menus:** Support `ArrowLeft`/`ArrowRight` (horizontal tabs) or `ArrowUp`/`ArrowDown` (menus/listboxes), `Home`/`End`, and `aria-selected` / `aria-expanded` synchronization.
- **Icon-Only Buttons:** Every button without visible text (`×`, gear, copy, theme toggle, overflow `⋯`) **must** carry an explicit `aria-label` (e.g., `aria-label="Close panel"`).
