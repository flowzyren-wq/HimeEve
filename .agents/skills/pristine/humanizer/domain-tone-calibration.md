# Domain Voice & Tone Calibration Matrix

**Difficulty:** Intermediate -> Advanced  
**Default Modality:** `[SHOULD]`  
**Related:** [ux-writing-and-microcopy.md](ux-writing-and-microcopy.md), [../design/art-direction.md](../design/art-direction.md), [../knowledge-base/industry-archetypes.json](../knowledge-base/industry-archetypes.json)

---

## 1. Voice Is Constant; Tone Adapts to Emotional Context

- **Product Voice** reflects domain authority (e.g., a FinTech treasury platform always sounds exact, calm, and fiduciary—never whimsical).
- **Situational Tone** shifts with the user's emotional state **within** that voice:
  - *Routine configuration:* Invisible, ultra-brief (`Saved`, `Disimpan`).
  - *First-time setup:* Encouraging, step-oriented (`1 of 3: Connect bank feed`).
  - *Critical incident / payment failure:* Calm, zero-humor, high-specificity (`Payout #8812 paused — beneficiary IBAN checksum failed`).

Playfulness during an outage or billing error (*"Oopsie! Gremlins ate your wire transfer! 🙈"*) is a severe UX trust failure (`HM-04`).

---

## 2. 10-Vertical Tone & Microcopy Calibration Reference

| Vertical | Target Emotional Posture | Punctuation & Lexical Rules | Good Specimen (EN / ID) | Anti-Pattern to Block |
|---|---|---|---|---|
| **1. FinTech & Banking** | Fiduciary, calm, auditable | Zero `!` on money moves; distinguish *Pending*, *Posted*, *Settled*, *Reversed*. | *"Transfer of Rp 25.000.000 scheduled for Dec 12, 08:00 WIB (BI-FAST fee Rp 2.500)."* | *"Woohoo! Money is flying its way! 💸"* |
| **2. Clinical Healthcare** | Empathetic, unambiguous, calm | Always include units (`mg`, `bpm`, `mmol/L`); pair clinical term with plain explanation for patients. | *"Fasting glucose: 108 mg/dL (Reference: 70–99 mg/dL). Discuss routine follow-up at your Tuesday visit."* | Alarmist red skulls or raw ICD-10 codes with zero context. |
| **3. Developer Tools / Cloud** | Technical peer, terse, deterministic | Cite exact CLI commands, exit codes, HTTP status, p95 latency, regions. | *"`us-east-1` replica lag: `42ms`. Run `pristine migrate --dry-run` to preview 3 pending DDL statements."* | *"Magically deploy your dreams to the cloud!"* |
| **4. Cybersecurity / SOC** | High-signal triage, zero drama | Lead with Severity, Asset, Indicator, Confidence, Containment. | *"`[SEV-2]` Unusual OAuth token grant on `prod-ci-bot` from ASN 14061. [Revoke token] [Inspect 14 events]"* | Cinematic *"BREACH DETECTED!!"* flashing banners on low-confidence anomalies. |
| **5. E-Commerce & Retail** | Transparent, reassuring, brisk | Upfront stock count, delivery date range, free-return window right above CTA. | *"In stock (4 left) · Arrives Thu, Dec 14 in Cikarang · Free 30-day returns"* | Fake *"37 people have this in their cart right now!!"* urgency lies. |
| **6. Luxury & Architecture** | Curatorial, unhurried, tactile | Restraint; material provenance, dimensions, edition numbers; zero discount shouting. | *"Hand-brushed anodized aluminum, 4.2 mm bezel. Edition of 250."* | *"BESTSELLER!!🔥 GRAB 20% OFF TODAY!"* |
| **7. Civic & Government** | Respectful, plain, inclusive | Reading level accessible to all citizens; list required documents before form starts. | *"Siapkan KTP dan NPWP sebelum mulai (estimasi 5 menit). Anda dapat menyimpan draf kapan saja."* | Passive legalistic walls (*"Barangsiapa pemohon tidak melampirkan berkas sebagaimana dimaksud..."*). |
| **8. EdTech & Assessment** | Constructive, clear, focused | Frame mistakes as diagnostic hints, never personal failure. | *"Not quite—`Array.prototype.sort()` mutates the array in place. Try `toSorted()` to keep `items` unchanged."* | *"WRONG! -10 Points!"* |
| **9. AI / Agent Workbenches** | Epistemically transparent, grounded | Cite sources, show tool steps, state confidence limits, never anthropomorphize excessively. | *"Synthesized from `auth.ts` and `session.sql`. Rate-limit Redis config wasn't in this repo—verify `REDIS_TTL`."* | *"I feel super confident that your code is totally awesome!"* |
| **10. Indonesian SME / Kasir POS** | Praktis, lugas, membantu | Short words that scan fast during busy cashier queues; clear nominal & payment method. | *"Lunas · Rp 84.000 via QRIS · [Cetak struk] [Transaksi baru]"* | Long multi-line confirmation paragraphs blocking the next customer. |
