# Structured UI/UX, Accessibility & Anti-Slop Audit Report (Template)

Use this structure when the user asks to **review, critique, or audit** an existing interface or PR:

## 1. Executive Verdict
- **Target Audited:** `<URL / file paths>`
- **Measured Scores:** `ASCI: __/100` · `HNI: __/100` · `Contrast Failures: __` · `Max Overflow (320px): __px`
- **Release Gate:** `PASS | CONDITIONAL | BLOCKED (P0 defects present)`

## 2. Prioritized Findings (`P0 -> HIGH -> MEDIUM`)

| ID | Severity | File / Selector | What Fails | Root Cause / User Harm | Concrete Code Fix |
|---|---|---|---|---|---|
| `<e.g. A11Y-LABEL>` | **P0** | `Checkout.tsx:42` | Placeholder-only card input | Screen readers announce unlabeled textbox; label disappears on typing | Add `<label htmlFor="card-num">Card number</label>` |
| `<e.g. VS-01>` | **P0** | `Hero.css:18` | `background-clip: text` purple gradient `<h1>` | Low glyph contrast + canonical generic AI tell | Use `color: var(--ink-primary)` (`16.8:1`) with `-0.03em` tracking |
| `<e.g. HM-04>` | **HIGH** | `AuthForm.tsx:89` | Error banner says `"Invalid input"` | Leaves user with zero recovery instruction | Replace with `"Enter a 6-digit verification code from your authenticator app."` |

## 3. Verified Strengths Preserved
- `<List existing working handlers, tokens, or layout patterns intentionally kept intact>`

## 4. Verification Commands Run
- `python3 scripts/pristine_audit.py <target>`
- `python3 scripts/contrast_checker.py --audit-css <target>`
- `python3 scripts/humanize_audit.py <target>`
- `python3 scripts/visual_qa.py <target> --out-dir /tmp/qa`
