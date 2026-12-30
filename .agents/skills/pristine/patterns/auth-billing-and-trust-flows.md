# Authentication, Billing, Pricing & Security Trust Flows

**Difficulty:** Intermediate -> Advanced  
**Default Modality:** `[MUST]` for auth, onboarding, pricing, and checkout surfaces  
**Related:** [../ux/trust-privacy-and-ethical-ux.md](../ux/trust-privacy-and-ethical-ux.md), [../humanizer/domain-tone-calibration.md](../humanizer/domain-tone-calibration.md)

---

## 1. Frictionless, Accessible Authentication (WCAG 2.2 SC 3.3.8)

1. **`[MUST]` Never Block Paste or Password Managers:** Allowing paste in password/2FA fields is mandatory under WCAG 2.2 AA. Wire `autocomplete="username"`, `autocomplete="current-password"`, and `autocomplete="one-time-code"`.
2. **Password Visibility Toggle Done Right:**
   - Render a `<button type="button" aria-label="Show password" aria-pressed="false">` inside the input wrapper (`padding-inline-end: 44px` so long passwords never type underneath the eye icon!).
   - Preserve selection/cursor position when toggling `input.type` between `'password'` and `'text'`.
3. **Email-First / Passkey Clarity:** Place SSO / Passkey primary options cleanly at top, separated by a quiet `or continue with email` hairline—avoid 9 rainbow social login buttons unless consumer audience genuinely uses them.
4. **Account Enumeration Safety:** On login failure, state *"Email or password didn't match"* rather than *"That email exists, wrong password"*; on password reset, state *"If an account exists for `name@co.com`, we sent a reset link (valid for 15 minutes)."*

---

## 2. Transparent Pricing & Upgrade Flows (Zero Dark Patterns)

- **Billing Cadence Toggle (`Monthly` vs `Annual`):** State exact billed amount (`$24 / user / mo, billed $288 annually`) right below the headline figure—never hide annual lump-sum commitment in `10px` footnote grey!
- **Plan Comparison Tables:** Highlight genuine functional boundaries (`SSO/SAML`, `Audit log retention: 90d vs 1yr`, `Row limit`) rather than 25 rows of identical green checkmarks. Keep plan header sticky (`position: sticky; top: 0`) when comparison rows scroll past viewport height.
- **Prorated Upgrade / Cancellation Honesty:**
  - Before charging a saved card on plan upgrade, display exact **Due today (prorated)** + **Next renewal date & amount**.
  - Cancellation must take **no more clicks than subscribing** (*Click-to-Cancel parity*): allow optional 1-click feedback reason + offers (`Pause for 1 month` vs `Confirm cancellation — access continues until Dec 31`), never phone-call-only cancellation traps.
