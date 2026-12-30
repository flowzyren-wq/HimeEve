# Multilingual UX, Bahasa Indonesia Naturalness & Global i18n Engineering

**Difficulty:** Intermediate -> Expert  
**Default Modality:** `[MUST]` when building Bahasa Indonesia, bilingual, or globalized interfaces  
**Related:** [ux-writing-and-microcopy.md](ux-writing-and-microcopy.md), [../frontend/responsive-design.md](../frontend/responsive-design.md), [../knowledge-base/humanizer-lexicon.json](../knowledge-base/humanizer-lexicon.json)

---

## 1. Deep Guide: Natural Bahasa Indonesia for UI/UX & AI Agents

Most AI-generated Indonesian interfaces sound awkward because models translate English SaaS strings literally (*"Your workspace has been successfully upgraded by our system"* -> *"Ruang kerja Anda telah berhasil ditingkatkan oleh sistem kami"*). Natural Indonesian product design uses **active, concise, idiomatic phrasing** aligned with PUEBI/EYD V and real Indonesian digital habits.

### A. Pronoun & Formality Calibration (`Anda` vs `Kamu` vs Zero-Pronoun Imperative)
1. **Zero-Pronoun Imperative (Best Default for Buttons, Menus & Tooltips):** Indonesian naturally omits pronouns on controls!
   - Prefer `Simpan perubahan`, `Unduh bukti bayar`, `Cari transaksi`, `Salin tautan` instead of `Simpan perubahan Anda` everywhere.
2. **`Anda` (Professional B2B, FinTech, Banking, Healthcare, GovTech, Enterprise SaaS):**
   - Always capitalize **`Anda`** (and **`Bapak/Ibu`** when applicable).
   - Keep sentences sleek, not bureaucratic: *"Kami mengirim kode 6 digit ke **nama@perusahaan.id**"* (NOT *"Kode verifikasi telah dikirimkan oleh sistem kepada alamat surat elektronik Anda"*).
3. **`Kamu` (Consumer Lifestyle, EdTech Pelajar/Mahasiswa, Gaming, Creator Tools):**
   - Lowercase `kamu`/`mu`. Keep helpful without forced slang (*gaul* berlebihan cepat terasa basi dan membingungkan pengguna lintas daerah).

### B. Natural Indonesian UI Terminology Table (`[SHOULD]`)
Avoid stiff literal translations when established, clear Indonesian or universally understood loanwords exist:

| Concept | Stiff / Awkward AI Translation | Natural Indonesian Product Term | Context Note |
|---|---|---|---|
| **Dashboard** | *Papan Instrumen Kendali* | **Ringkasan** / **Beranda** / **Dashboard** | *Dashboard* is standard in B2B SaaS; *Beranda* or *Ringkasan* works great in consumer apps. |
| **Upload / Download** | *Muat Naik / Muat Turun* (Malay, not ID!) | **Unggah / Unduh** | `[MUST]` Never confuse Malaysian (*Muat turun*, *Tetapan*, *Carian*) with Bahasa Indonesia (*Unduh*, *Pengaturan*, *Cari*)! |
| **Settings** | *Konfigurasi Sistem* | **Pengaturan** / **Setelan** | Consistent across web & Android ID. |
| **Offline / Online** | *Di Luar Jaringan / Dalam Jaringan* | **Luring (Offline)** / **Terhubung** | In UI banners: *"Koneksi terputus — bekerja luring"*. |
| **Reset Password** | *Atur Ulang Kata Laluan* (*Laluan* = MY!) | **Atur ulang kata sandi** / **Ubah password** | *Kata sandi* is standard ID (*kata laluan* is Malay). |
| **Invoice / Receipt** | * Nota Penagihan Piutang* | **Tagihan** / **Faktur** (B2B) / **Bukti bayar** (Consumer) | Match B2B accounting (*Faktur*) vs consumer wallet (*Bukti transaksi*). |
| **Draft** | *Konsep Kasar* | **Draf** | KBBI standard: *draf*. |
| **Preview** | *Pra-penampilan* | **Pratinjau** | Clean, concise KBBI standard. |
| **Undo** | *Batalkan Aksi Sebelumnya* | **Urungkan** | Fits compact toast buttons (`44px`). |

### C. Indonesian Currency, Numbers & Timezones (`[MUST]`)
- **Rupiah Formatting:** `Intl.NumberFormat('id-ID', { style: 'currency', currency: 'IDR', maximumFractionDigits: 0 })` -> **`Rp 1.250.000`** (dot thousands separator, comma decimal when needed, omit `,00` noise unless accounting ledger requires sen). Always apply `font-variant-numeric: tabular-nums` and `white-space: nowrap` so `Rp` never orphans on line 1 while `1.250.000` wraps to line 2 (`Rp 1.250.000`).
- **Timezones:** Explicitly append **`WIB`** (`UTC+7`), **`WITA`** (`UTC+8`), or **`WIT`** (`UTC+9`) on scheduled events, payment deadlines (*"Bayar sebelum 23:59 WIB"*), and server maintenance notices—Indonesia spans three timezones!

---

## 2. Global Text Expansion & Layout Resilience (`[MUST]`)

English is unusually compact. Translating compact English UI labels into Indonesian, German, French, or Finnish expands string width by **`+25%` to `+45%`**:
- `Save` (4 chars) -> `Simpan` (6 chars, `+50%`) / `Speichern` (9 chars, `+125%`)
- `Views` (5 chars) -> `Tayangan` (8 chars, `+60%`) / `Aufrufe` (7 chars)
- `Edit` (4 chars) -> `Ubah` (4 chars) / `Bearbeiten` (10 chars, `+150%`)

### Layout Survival Rules for i18n
1. **Never hardcode fixed `width` on buttons, tabs, or badges** (`width: 80px` clips `Simpan perubahan`). Use `min-width` + `padding-inline: 16px` + `width: fit-content`.
2. **Allow flex wrapping on header toolbars** (`flex-wrap: wrap; gap: 8px`) below `640px`.
3. **Never concatenate translated substrings in code:**
   - **Broken:** `` `${t('delete')} ${count} ${t('files')}` `` (breaks word order in Arabic/Japanese/Indonesian and plural rules in Polish/Russian!).
   - **Correct (ICU MessageFormat):** `"{count, plural, =0 {No files} one {Delete # file} other {Delete # files}}"` / ID: `"Hapus {count} berkas"`.

---

## 3. RTL (Arabic / Hebrew) & CJK (Japanese / Chinese / Korean) Engineering

### Right-to-Left (`dir="rtl"`) Checklist
- **`[MUST]` CSS Logical Properties Only:**
  - `margin-left` -> `margin-inline-start`
  - `padding-right` -> `padding-inline-end`
  - `left: 0` -> `inset-inline-start: 0`
  - `border-left` -> `border-inline-start`
  - `text-align: left` -> `text-align: start`
- **Icon Mirroring Rules:**
  - **Mirror (`transform: scaleX(-1)` in `[dir="rtl"]`):** Directional back/forward arrows, chevrons indicating progression, sidebar collapse icons, undo/redo arrows.
  - **Do NOT Mirror:** Checkmarks (`✓`), clocks, magnifying glasses, media play/volume controls (or check locale media conventions), brand logos, plus/minus signs.
- **Bidirectional Numbers/Code (`dir="auto"` / `<bdi>`):** Wrap phone numbers (`+971 50 123 4567`), email addresses, code snippets, and SKU IDs in `<bdi>` or `dir="ltr"` so punctuation does not scramble inside RTL sentences!

### CJK Typography Adjustments
- CJK characters carry far higher stroke density than Latin:
  - Minimum readable UI body size: **`14px`–`15px`** (never `11px`–`12px` grey text, which collapses strokes into an illegible smudge).
  - Disable `italic` synthesis (`font-style: normal` for CJK locales—faux-oblique CJK glyphs look distorted and amateurish).
  - Disable tight negative tracking (`letter-spacing: 0` or `+0.02em` on CJK headings; `-0.04em` causes glyph collision).
  - Set `line-height: 1.7–1.8` for CJK long-form prose.
