# Trust Mechanics, Privacy Clarity & Zero Dark Patterns

**Difficulty:** Intermediate -> Advanced  
**Modality:** `[MUST]`  
**Related:** [../patterns/auth-billing-and-trust-flows.md](../patterns/auth-billing-and-trust-flows.md), [../humanizer/ux-writing-and-microcopy.md](../humanizer/ux-writing-and-microcopy.md)

---

## 1. Strictly Banned Dark Patterns (`P0` Ethical & Legal Defects)

PRISTINE unconditionally refuses to generate deceptive UI manipulation:
1. **Confirmshaming (`HM-05`):** Insulting decline links (*"No thanks, I prefer losing money"*). Always use neutral labels (`Not now`, `Continue with Free plan`).
2. **Visual Asymmetric Trickery on Consent:** Making *Accept All Cookies/Tracking* a high-contrast solid button while hiding *Reject Non-Essential* as low-contrast `11px` unbordered grey text 3 clicks deep. Give *Accept* and *Manage / Reject Optional* honest, equal keyboard and visual legibility.
3. **Hidden Pre-Checked Add-Ons (Sneak-into-Basket):** Never pre-check paid insurance, priority fees, or marketing newsletter opt-ins by default.
4. **Fabricated Scarcity / Fake Activity Tickers (`TC-04`):** Never generate `Math.random()` *"19 people viewing right now!"* or fake purchase toast popups.

---

## 2. Designing Authentic Product Trust

Real trust comes from **predictability and reversibility**:
- Preview exact consequences **before** mutation (`"Importing will update 14 existing contacts and add 82 new contacts — 0 contacts will be deleted"`).
- Mask sensitive secrets (`sk_live_••••••••94aF`) by default with explicit `Copy` and `Reveal for 10s` controls.
- Display clear data-provenance footers (`Last synced Dec 11, 2026 at 14:20 WIB · Source: Bank BCA statement CSV`).
