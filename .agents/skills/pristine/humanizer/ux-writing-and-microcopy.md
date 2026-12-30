# UX Writing & Product Microcopy Engineering

**Difficulty:** Fundamental -> Expert  
**Default Modality:** `[MUST]` for clarity & accessibility; `[SHOULD]` for voice optimization  
**Related:** [error-recovery-and-system-feedback.md](error-recovery-and-system-feedback.md), [multilingual-and-indonesian-ux.md](multilingual-and-indonesian-ux.md), [../knowledge-base/ux-microcopy-patterns.json](../knowledge-base/ux-microcopy-patterns.json)

---

## 1. Fundamental: Microcopy Is Interface Architecture

Users do not read interfaces word-by-word; they **scan for action verbs, nouns that match their mental model, and risk signals**. Poor microcopy creates hesitation, support tickets, and accidental data loss even when visual styling is spotless.

### Core Laws of UI Copy
1. **`[MUST]` Verb + Specific Object on Actions:** Buttons must complete the sentence *"I want to..."* (`Create API key`, `Export 42 rows`, `Buat faktur`, `Simpan perubahan`—never `Submit`, `OK`, `Yes`, `Click here`, or `Klik di sini`).
2. **`[MUST]` Front-Load Key Information:** Put the distinguishing words in the first 2–3 words of headings, list items, and links so F-pattern scanning and screen-reader link lists work effortlessly.
3. **`[MUST]` Vocabulary Consistency:** Pick **one** noun per concept across the entire product. Never call the same entity a *Workspace* in the sidebar, *Organization* in settings, *Team* in billing, and *Account* in error modals.
4. **`[SHOULD]` Sentence Case by Default:** Use **Sentence case** (`Export monthly report`, `Pengaturan notifikasi`) for buttons, labels, headings, and menus—preserving uppercase strictly for real proper nouns and acronyms (`API`, `CSV`, `SSO`, `QRIS`, `NPWP`). Title Case slows reading speed and hides proper nouns.

---

## 2. Intermediate: Component-by-Component Microcopy Specifications

### A. Buttons & Call-to-Action Pairs
| Situation | Weak / Ambiguous | PRISTINE Standard (EN) | PRISTINE Standard (ID) |
|---|---|---|---|
| **Form Save** | `Submit` / `Save` | `Save profile` / `Save firewall rule` | `Simpan profil` / `Simpan aturan firewall` |
| **Modal Cancel vs Confirm** | `Cancel` / `OK` | `Keep editing` / `Discard draft` | `Lanjut mengedit` / `Buang draf` |
| **Destructive Delete** | `No` / `Yes` | `Cancel` / `Delete project` | `Batal` / `Hapus proyek` |
| **Pricing / Trial** | `Get Started Now!` | `Start 14-day free trial` (+ `No card required` subnote) | `Mulai uji coba gratis 14 hari` (+ `Tanpa kartu kredit`) |
| **Marketing Secondary CTA** | `Learn More` | `Read architecture docs` / `Explore live demo` | `Baca dokumentasi arsitektur` / `Coba demo langsung` |

### B. Form Labels, Placeholders & Helper Text
- **`[MUST]` Visible Persistent `<label>`:** Never use `placeholder` as the only label. Once a user types into a placeholder-only field, they lose context when double-checking values before submission.
- **`[MUST]` Separate Label vs Helper vs Placeholder Roles:**
  - **Label (`<label>`):** Exact noun (`Webhook URL`, `Nomor WhatsApp aktif`). `1–3` words, no colon.
  - **Helper Text (`aria-describedby`):** Constraints or why you ask (`HTTPS required; receives POST events within 2s`, `Digunakan untuk mengirim kode OTP`). Keep visible **before** the user makes an error!
  - **Placeholder:** Optional concrete format example (`https://api.acme.dev/hooks`, `0812-3456-7890`)—never repeat the label (*"Enter Webhook URL"*).

### C. Empty States (4 Distinct Types!)
Never treat all empty screens identically with *"No data found"*:
1. **First-Run Blank Slate:** User has never created an item -> Explain value in 1 sentence + **Primary Creation CTA** + optional **Import / Sample Data CTA**.
2. **User-Cleared Inbox Zero:** User finished triaging all alerts/tasks -> Calm confirmation (`All 18 deployment alerts resolved · Checked 2m ago`)—no nagging CTA needed.
3. **Filtered / Search Zero-Match:** Data exists, but current query/filters exclude it -> Echo query (`No logs match "timeout" in Last 15m`) + **`[Expand to 24h]`** + **`[Clear 2 filters]`**.
4. **Permission-Restricted Empty View:** User lacks role to see items -> State clearly (`Payroll records are visible only to Finance Admins`) rather than pretending `0` employees exist!

---

## 3. Advanced: Destructive Actions, Numbers, Dates & Truncation

### Proportional Friction on Destructive Copy
- **Low Risk / Reversible (Archive, Mute, Remove tag):** Act immediately + quiet polite toast (`Moved to Trash · [Undo]`). Zero confirmation modal!
- **Medium Risk (Remove team member, Revoke webhook):** Compact confirmation dialog stating **exact impact** (`Revoke 'CI-Deploy-Key'? GitHub Actions using this token will fail immediately.`).
- **High / Irreversible Risk (Delete production DB, Close organization):** State exact count of affected resources + backup status + explicit identifier match (`Type prod-ledger to confirm`).

### Numeric, Currency & Relative Time Clarity
- **Relative vs Absolute Timestamps (`[SHOULD]`):**
  - `< 24 hours`: Relative is scannable (`4m ago`, `4 mnt lalu`), **paired with `<time datetime="2026-12-11T14:32:00Z" title="Dec 11, 2026, 14:32 UTC">`** so hovering/inspecting reveals exact time!
  - `> 7 days` or financial/audit tables: Always show unambiguous formatted dates (`11 Dec 2026, 14:32 WIB`—never ambiguous `11/12/26` which means Nov 12 in US and Dec 11 in ID/UK!).
- **Large Numbers:** Use locale-grouped digits (`12,480` EN / `12.480` ID) in tables where precision matters; reserve compact abbreviations (`12.5K`) strictly for constrained KPI overview badges with exact values in `title`/`aria-label`.

---

## 4. Expert: Async State & Toast Hygiene

- **Loading Button Copy:** Change `Create invoice` -> `Creating invoice…` (`aria-busy="true"`, `disabled`) while preserving button width (`min-width`) so neighboring buttons don't jump horizontally.
- **Toast Restraint:** Never show a toast when the UI itself already visibly changed right under the user's cursor (e.g., toggling a star icon or switching tabs). Reserve toasts for **background/non-visible confirmations** (`Copied SHA-256`, `CSV download started`, `Changes saved`).
- **Actionable Toasts:** Never auto-dismiss error toasts or toasts containing an `[Undo]` button in less than `6–8 seconds` (WCAG 2.2.1 Timing Adjustable).
