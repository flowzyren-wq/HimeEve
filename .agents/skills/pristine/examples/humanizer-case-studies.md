# Bilingual Humanizer Case Studies: UI Flows & Agent Engineering Responses

**Epistemic Note:** All examples below are `[ILLUSTRATIVE SPECIMENS]` demonstrating measurable improvements verified by `scripts/humanize_audit.py`.

---

## Study 1 — Empty State + Error Handling in an Indonesian Accounting SaaS

### Anti-Pattern (Robotic Translationese + Dead-End Copy)
```html
<div class="empty-box">
  <h3>Data Faktur Tidak Tersedia Di Dalam Sistem</h3>
  <p>Saat ini belum terdapat entitas penagihan yang terekam secara mulus pada ruang kerja Anda. Silakan klik tombol di bawah ini untuk melakukan eksekusi pembuatan data.</p>
  <a href="#">Klik di sini</a>
</div>
```
- **Defects:** Passive bureaucratic translationese (*"belum terdapat entitas penagihan yang terekam secara mulus"*, *"melakukan eksekusi pembuatan"*), dead `href="#"` (`MF-01`), vague `"Klik di sini"` (`HM-04`).

### PRISTINE Humanized & Functional Specimen (`ASCI: 100`, `HNI: 100`)
```html
<section class="empty-state" aria-labelledby="empty-inv-title">
  <h2 id="empty-inv-title">Belum ada faktur keluar bulan ini</h2>
  <p class="empty-state__desc">
    Buat faktur baru dengan perhitungan PPN 11% otomatis, atau impor daftar tagihan dari berkas CSV/Excel.
  </p>
  <div class="empty-state__actions">
    <button type="button" class="btn-primary" onclick="openInvoiceDialog()">Buat faktur pertama</button>
    <button type="button" class="btn-secondary" onclick="openCsvImport()">Impor CSV</button>
  </div>
</section>
```

---

## Study 2 — Agent Architectural Trade-Off Explanation (English)

### Generic AI Response (`HNI: 52/100` — Verbose, Hedged, Non-Committal)
> Great question! When considering whether to use a modal dialog or a slide-over drawer for editing table rows, there are many exciting factors to delve into. Both approaches have their own unique strengths and weaknesses in today's modern SaaS landscape:
> - **Modals:** Modals are great for focusing attention seamlessly.
> - **Drawers:** Drawers are fantastic for keeping context holistically.
> Ultimately, it depends on your specific needs! Let me know which one you prefer!

### PRISTINE Humanized Judgment (`HNI: 100/100` — Decisive, Context-Anchored)
> Use a **right-side drawer (`440px` wide)** here rather than a centered modal. Analysts editing an invoice line item in `LedgerTable.tsx` need to keep columns `Customer` and `PO Balance` visible in the main table for reference; a centered modal backdrop covers that context and forces them to close and reopen repeatedly. Reserve centered `<dialog>` strictly for the 2-button *Void Invoice* confirmation.
