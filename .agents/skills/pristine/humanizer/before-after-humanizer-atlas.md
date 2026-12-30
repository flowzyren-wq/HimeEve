# Annotated Before / After Humanizer Atlas (English & Bahasa Indonesia)

**Difficulty:** All Levels  
**Default Modality:** `[OPTIONAL]` Reference Study  
**Note:** All specimens below are `[ILLUSTRATIVE SPECIMENS]` crafted to demonstrate measurable linguistic & UX transformations.

---

## Case 1 — Technical Bug Diagnosis & Fix Report (Bahasa Indonesia)

### Before (Generic AI — `HNI: 48/100`)
> Tentu saja! Pertanyaan yang sangat bagus! Saya akan dengan senang hati membantu Anda menyelesaikan permasalahan tampilan tabel responsif pada aplikasi dashboard Anda. Di era perangkat mobile yang serba cepat saat ini, sangat penting untuk memastikan bahwa antarmuka pengguna tidak hanya terlihat modern, melainkan juga memberikan pengalaman yang mulus di segala ukuran layar.
>
> Berikut adalah beberapa hal komprehensif yang telah saya lakukan:
> - **Optimalisasi Kontainer Secara Holistik:** Saya telah mengubah properti overflow agar lebih responsif.
> - **Peningkatan Tipografi Modern:** Saya menyesuaikan ukuran huruf agar lebih nyaman dilihat.
> - **Penyempurnaan Tombol Interaktif:** Tombol kini memiliki ukuran yang jauh lebih optimal.
>
> Sebagai kesimpulan, perubahan ini akan membuka potensi penuh dashboard Anda. Semoga membantu! Jangan ragu bertanya kembali ya!

**Why It Fails:** 65% of tokens carry zero technical information. Uses translationese (*"Optimalisasi Kontainer Secara Holistik"*), correlative cliché (*"tidak hanya... melainkan juga"*), and hides which files/properties actually changed.

### After (PRISTINE Humanized — `HNI: 100/100`)
> Kolom terakhir (`Status`) pada `InvoiceTable.tsx` sebelumnya terpotong di layar `390px` karena `.table-wrap` dipaksa `min-width: 680px` sementara `.app-shell` memakai `overflow-x: hidden`.
>
> Perubahan yang diterapkan:
> 1. **`src/styles/layout.css:14`** — Mengganti `overflow-x: hidden` menjadi `overflow-x: clip` agar header tabel `position: sticky` kembali berfungsi saat digulir.
> 2. **`src/components/InvoiceTable.tsx:42`** — Menyembunyikan kolom sekunder `ID Referensi` ke dalam baris detail pada lebar `< 640px`, sehingga 4 kolom utama (`Tanggal`, `Pelanggan`, `Nominal`, `Status`) muat utuh di `390px` tanpa geser samping.
> 3. **`src/components/InvoiceTable.css:29`** — Menambahkan `font-variant-numeric: tabular-nums` pada nominal Rupiah dan menaikkan tinggi tombol filter dari `28px` ke `44px` untuk target sentuh ponsel.
>
> Diverifikasi pada Chromium `390x844` dan `1440x900`: `scrollWidth === innerWidth` (`0px` overflow) dan rasio kontras badge status `6.12:1`.

**Why It Works:** Sentence 1 diagnoses the exact bug. Every numbered item names file, line, CSS property, and user-facing reason. Ends with concrete verification data instead of chatbot sign-offs.

---

## Case 2 — SaaS Landing Page Hero & Feature Copy (English)

### Before (Generic AI Slop — `ASCI: 38`, `HNI: 42`)
```html
<section class="hero">
  <span class="pill">✨ NEXT-GEN AI DATA PLATFORM</span>
  <h1>Supercharge Your Data Workflow Seamlessly</h1>
  <p>In today's fast-paced landscape, teams need a holistic ecosystem that unlocks the full potential of analytics effortlessly.</p>
  <a href="#">Get Started</a>
  <a href="#">Learn More</a>
</section>
```

### After (PRISTINE Humanized + Product-Specific — `ASCI: 98`, `HNI: 100`)
```html
<section class="hero" aria-labelledby="hero-heading">
  <p class="eyebrow-index">SQL + DuckDB + S3 · Zero-ETL Query Engine</p>
  <h1 id="hero-heading">Query 50M Parquet rows in your browser in under 200ms</h1>
  <p class="hero-lead">
    Connect an S3 bucket or drop a CSV file to inspect schemas, join tables with standard Postgres SQL, and share reproducible charts via URL—without provisioning a warehouse.
  </p>
  <div class="hero-actions">
    <a href="/playground" class="btn btn-primary">Open live SQL playground</a>
    <a href="/docs/benchmarks" class="btn btn-secondary">Read TPC-H benchmark notes</a>
  </div>
</section>
```

**Why It Works:** Replaces meaningless adjectives (*next-gen, holistic, seamlessly*) with concrete mechanisms (`Parquet`, `S3`, `Postgres SQL`, `< 200ms`). Both CTAs name exact destinations instead of `Get Started` / `Learn More`.

---

## Case 3 — Billing Card Decline Modal (Bilingual EN & ID)

| Element | Generic AI | PRISTINE Humanized (EN) | PRISTINE Humanized (ID) |
|---|---|---|---|
| **Heading** | `Payment Error Occurred!` | `Couldn't charge Visa •••• 4242` | `Pembayaran dengan Visa •••• 4242 belum berhasil` |
| **Body** | `Your transaction was rejected due to an invalid payment method. Please rectify your billing settings immediately to avoid account termination.` | `Your bank declined the $49.00 renewal ("Insufficient funds"). Your workspace stays active through Dec 18 while we retry, or you can switch cards now.` | `Bank menolak tagihan perpanjangan Rp 450.000 ("Saldo tidak mencukupi"). Workspace Anda tetap aktif hingga 18 Des—Anda dapat mengganti kartu atau mencoba lagi sekarang.` |
| **Actions** | `[Close]` `[Submit]` | `[Remind me tomorrow]` `[Update payment card]` | `[Ingatkan besok]` `[Ganti kartu pembayaran]` |
