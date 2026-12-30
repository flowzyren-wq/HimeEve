# End-to-End 8-Stage Execution Walkthroughs (`Tier S -> Tier XL`)

**Domain:** `examples` · **Difficulty:** `Fundamental -> Expert` · **Purpose:** Illustrate how PRISTINE scales proportional effort from surgical 1-file fixes to complex bilingual multi-screen systems without over-engineering or cutting corners.

---

## Walkthrough 1 (`Tier S` — Surgical Bugfix): Fixing iOS Safari Auto-Zoom & Failing Muted Contrast

- **User Request:** *"Di iPhone setiap kali klik input nomor telepon halaman langsung nge-zoom berantakan, terus teks keterangan di bawah input susah dibaca."*
- **Stage 1–2 (Context & Constraints):** Existing React checkout component (`CheckoutPhoneField.tsx`), Bahasa Indonesia UI, `Tier S` surgical scope. Must **not** rewrite layout or touch sibling payment logic.
- **Stage 3 (Routed Modules — Only 2 Loaded!):** `troubleshooting/mobile-touch-and-webview-quirks.md` + `design/color-systems.md`.
- **Stage 4–5 (Plan & Execution):**
  - Root cause #1: `text-sm` (`14px`) on `<input>` triggers WebKit auto-zoom (`< 16px`). Fix: `text-base` (`16px`) on mobile (`text-base sm:text-sm`), plus `type="tel" inputMode="tel" autoComplete="tel"`.
  - Root cause #2: Helper text `#94A3B8` on `#F8FAFC` = `2.41:1` (`FAIL` WCAG AA). Fix: `var(--ink-muted)` `#475569` = `7.05:1` (`PASS` AAA) paired with `aria-describedby="phone-hint"`.
- **Stage 6–8 (Evaluate, Remediate & Align):** Verified `7.05:1` via `contrast_checker.py`, zero changes to parent form handler, concise Bahasa Indonesia explanation distinguishing root cause (*Fact*) from optional OTP autocomplete enhancement (*Recommendation*).

---

## Walkthrough 2 (`Tier M` — Single Interactive Feature): Destructive API Key Revocation Flow

- **User Request:** *"Build an API key table row with a Revoke button for our developer console."*
- **Stage 1–2 (Context & Constraints):** Developer console (`Technical Slate`), irreversible high-blast-radius action (revoking a live key breaks production traffic immediately!).
- **Stage 3 (Routed Modules — 4 Loaded):** `ux/trust-privacy-and-ethical-ux.md`, `patterns/data-tables-and-grids.md`, `accessibility/keyboard-focus-and-roving-tabindex.md`, `humanizer/ux-writing-and-microcopy.md`.
- **Stage 4–5 (Plan & Execution):**
  - Masked key prefix (`pk_live_••••84a1`) in `font-mono tabular-nums`, `Last used: 2m ago` (`tabular-nums`).
  - Because key revocation **cannot** be undone, `Undo` toast is unsafe—use a native `<dialog>` confirmation naming the exact key (`Revoke "prod-checkout-worker"?`), showing active 24h request count (`14,820 requests in last 24h`), requiring `Revoke API key` verb CTA (never vague `"Yes"`/`"OK"`), and returning focus to the table when dismissed.
- **Stage 6–8 (Evaluate & Verify):** `quality_gate.py` -> `100/100` (`ASCI=100`, `HNI=100`), keyboard `Escape` + `:focus-visible` verified.

---

## Walkthrough 3 (`Tier L` — Multi-Viewport Analytics Workspace): CVD-Safe Telemetry Dashboard

- **User Request:** *"Create a responsive SaaS revenue and p95 latency dashboard with light/dark mode and CSV export."*
- **Stage 1–3 (Context & Routing):** Load `data-viz/chart-selection-and-perception.md`, `data-viz/accessible-palettes-and-direct-labeling.md`, `design/dark-mode-and-theming-science.md`, `mobile/adaptive-layouts.md`.
- **Stage 4–5 (Execution):**
  - Asymmetric `8fr / 4fr` primary revenue + latency SVG chart stage (`0`-baseline bars + direct-labeled p95 line so Deuteranopia users never rely on red/green alone) + filterable customer ledger table (`tabular-nums`, right-aligned currency, real client-side search + status filter + real Blob CSV download).
  - Reference implementation: [../templates/starters/saas-analytics-workspace.html](../templates/starters/saas-analytics-workspace.html).
- **Stage 6–8 (Verification):** Rendered at `320x568`, `390x844`, `768x1024`, and `1440x900` via `visual_qa.py` (`0px` overflow, `0` contrast failures, `100.0/100` rubric score).

---

## Walkthrough 4 (`Tier XL` — Bilingual Enterprise System): Multi-Tenant RBAC & Audit Console

- **User Request:** *"Design and implement an enterprise Role-Based Access Control (RBAC) settings workspace supporting locked read-only seats, permission matrix diffs, and audit trail filtering."*
- **Stage 1–3 (Context & Routing):** Load `ux/enterprise-role-and-permission-ux.md`, `patterns/navigation-and-workspace-shells.md`, `frontend/security-and-privacy-frontend.md`, `humanizer/error-recovery-and-system-feedback.md`.
- **Stage 4–5 (Execution):**
  - Role selector (`Owner`, `Admin`, `Billing`, `Read-Only Auditor`), grouped permission matrix with `<input type="checkbox">` + `aria-disabled="true"` lock explanations (`"Managed by SAML SSO policy — contact Workspace Owner"`), unsaved-changes sticky bar (`Discard` + `Save N permission changes`), and live audit log recording timestamped diffs.
  - Reference implementation: [../templates/starters/enterprise-rbac-settings.html](../templates/starters/enterprise-rbac-settings.html).
- **Stage 6–8 (Verification):** `quality_gate.py` `100.0/100` (`ASCI=100`, `HNI=100`).
