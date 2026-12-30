# High-Conversion Forms, Multi-Step Wizards & Input Ergonomics

**Difficulty:** Fundamental -> Expert  
**Default Modality:** `[MUST]` for form flows  
**Related:** [../humanizer/error-recovery-and-system-feedback.md](../humanizer/error-recovery-and-system-feedback.md), [../templates/components/form-field-system.tsx](../templates/components/form-field-system.tsx)

---

## 1. Fundamental: Single-Column Layout & Mobile Keyboard Precision

Eye-tracking studies consistently show multi-column forms cause skipped fields and ambiguous Z-vs-N tabbing order.
- **`[MUST]` Single-Column Vertical Flow (`max-width: 520px`)** for standard forms. Only pair tightly coupled sub-fields horizontally on `>= 480px` (`City + Postal Code`, `Expiry MM/YY + CVC`, `First + Last Name`—though single `Full name` field is even better globally!).
- **`[MUST]` Native `type`, `inputmode` & `autocomplete` Wiring:** Giving mobile users the right virtual keyboard cuts completion time by 30–40%:

| Field Purpose | `type` | `inputmode` | `autocomplete` | Why Crucial |
|---|---|---|---|---|
| **Email** | `email` | `email` | `email` | Shows `@` and `.` keys on iOS/Android; disables auto-capitalize. |
| **Phone / WhatsApp** | `tel` | `tel` | `tel` | Opens numeric dialpad while permitting `+`, `-`, spaces. |
| **6-Digit OTP / PIN** | `text` | `numeric` | `one-time-code` | **Never use `type="number"` for OTP/ZIP/Card** (strips leading `0`s and adds scroll-wheel increment spinners!). Use `type="text" inputmode="numeric" pattern="[0-9]*"`. |
| **Currency / Price** | `text` | `decimal` | `off` | Avoids accidental `ArrowDown` or mouse-wheel mutating `$1,000` -> `$999` silently! |
| **Password (Login)** | `password` | — | `current-password` | Triggers OS Passkey / Keychain autofill cleanly. |
| **Password (Create)** | `password` | — | `new-password` | Triggers strong password generator without overwriting username. |

---

## 2. Intermediate: Liberal Input Parsing, Strict Storage Formatting

Never punish users for typing spaces or dashes!
- **Bad (`[HIGH]` UX Friction):** Rejecting credit card `4242 4242` with *"Numbers only, no spaces allowed!"* or blocking `Ctrl+V` paste on password/OTP/IBAN fields (**blocking paste is a WCAG 2.2 SC 3.3.8 Accessible Authentication `P0` failure!**).
- **Good:** Accept `0812-3456-7890`, `+62 812 3456 7890`, or `081234567890`, strip formatting characters in your normalizer (`raw.replace(/[\s()-]/g, '')`), and format visually with clean grouping.
- **OTP Multi-Box Paste Contract:** If rendering 6 visual character boxes for a 6-digit OTP, intercept `onPaste` on any box, distribute all 6 digits across slots `0..5`, and move focus to slot `5` (or auto-verify without losing focus on error).

---

## 3. Advanced: Multi-Step Wizards & Dirty-State Protection

Split a form into a multi-step wizard **only** when total fields exceed `~10–12` or branch conditionally based on step 1:
1. **Persist Draft State (`sessionStorage` / `localStorage` / server draft):** Accidental refresh at Step 3 of 4 must **never** wipe Steps 1–2!
2. **Allow Backward Review Without Validation Lock:** Clicking *Back* from Step 3 to Step 2 must work immediately even if Step 3 is currently incomplete/invalid.
3. **Dirty-State Navigation Guard:** Track `isDirty = currentSerialized !== savedSerialized`. Warn via `beforeunload` / router guard **only** when `isDirty === true` and submission has not completed.
