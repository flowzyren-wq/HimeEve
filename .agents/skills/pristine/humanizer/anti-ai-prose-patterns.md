# Anti-AI-Prose Patterns: 50 Linguistic Tells & Surgical Rewrites

**Difficulty:** Intermediate -> Expert  
**Default Modality:** `[MUST]` for `P0`/`HIGH` tells; `[SHOULD]` for stylistic polish  
**Related:** [agent-communication-naturalness.md](agent-communication-naturalness.md), [../knowledge-base/humanizer-lexicon.json](../knowledge-base/humanizer-lexicon.json), [../scripts/humanize_audit.py](../scripts/humanize_audit.py)

---

## 1. Taxonomy of AI Prose Slop (English & Bahasa Indonesia)

Just as UI has visual slop (`#6366F1 -> #EC4899` gradients and 3-column rocket cards), text has **statistical LLM fingerprints**. Use this diagnostic catalog whenever writing or editing UI copy, documentation, technical reports, or agent responses.

### Category A — Lexical Clichés (Banned Inflation Words)

| Cluster | Overused AI Words (English) | Overused AI Words (Bahasa Indonesia) | Surgical Fix |
|---|---|---|---|
| **Verb Inflation** | *delve, unleash, supercharge, elevate, spearhead, harness, foster, revolutionize, underscore* | *menyelami, membuka potensi penuh, merevolusi, mengakselerasi secara masif, menggarisbawahi pentingnya* | Replace with exact operational verbs: *parse, cache, validate, cut, sync, group, simpan, saring, pangkas, pisahkan*. |
| **Noun Fog** | *tapestry, landscape, paradigm, synergy, ecosystem, testament, realm, beacon, cornerstone* | *lanskap digital, paradigma baru, sinergi holistik, ekosistem terpadu, tonggak sejarah, bukti nyata* | Name the actual artifact: *database, checkout form, token table, antrean kasir, skema warna*. |
| **Adverb Padding** | *seamlessly, effortlessly, meticulously, holistically, exponentially, tirelessly* | *secara mulus, tanpa hambatan berarti, secara menyeluruh dan mendalam, secara eksponensial* | Delete the adverb and provide the number or mechanism (*"in 2 clicks"*, *"tanpa muat ulang halaman"*). |
| **Adjective Hype** | *cutting-edge, next-gen, game-changing, robust, comprehensive, world-class, bespoke* (when unbacked) | *canggih, masa kini, revolusioner, komprehensif, tak tertandingi, berkelas dunia* | State the concrete capability (*"handles 50k virtualized rows at 60fps"*). |

---

## 2. Structural & Syntactic Tells (Where Advanced Models Still Slip)

Even when banned words like *delve* are removed, LLMs betray themselves through **syntactic templates**:

### Tell S-01: Correlative Addiction (*"Not only X, but also Y"* / *"Bukan hanya X, melainkan juga Y"*)
- **Why it happens:** Models use correlative conjunctions to sound persuasive and balanced, often 3–4 times per page.
- **Rule (`[SHOULD]`):** At most **once** per long document (`>2,000` words); **zero** times in UI copy or short responses.
- **Bad:** *"Not only does `overflow-x: clip` prevent horizontal scrolling, but it also preserves `position: sticky` behavior."*
- **Good:** *"`overflow-x: clip` blocks horizontal scrollbars without breaking `position: sticky` on child headers."*

### Tell S-02: Participial Tail Tacking (*"..., ensuring/making/allowing/highlighting..."*)
- **Why it happens:** Models bolt a vague benefit clause onto the end of factual statements.
- **Bad:** *"We added `tabular-nums` to the price column, ensuring a clean and professional user experience."*
- **Good:** *"`tabular-nums` aligns decimal points vertically across the price column so `Rp 9.500` and `Rp 120.000` scan without horizontal jitter."*

### Tell S-03: Contrastive Negation Frame (*"It's not about X—it's about Y"* / *"Ini bukan sekadar X, tetapi tentang Y"*)
- **Why it happens:** LinkedIn-style copywriting tic baked into pretraining data.
- **Bad:** *"Design tokens aren't just variables—they're a shared language of craft."*
- **Good:** *"Design tokens decouple component CSS from raw hex values so Light, Dark, and High-Contrast themes share one stylesheet."*

### Tell S-04: Rule-of-Three Adjective / Noun Triads in Every Sentence
- **Why it happens:** Autoregressive completion strongly favors rhythmic triplets (*"fast, scalable, and secure"*; *"cepat, aman, dan terpercaya"*).
- **Rule (`[SHOULD]`):** Keep only attributes you actually explain or measure; cut generic triads.

### Tell S-05: Stiff Passive Nominalizations in Bahasa Indonesia ("Translationese")
- **Why it happens:** Translating English passive/abstract structures word-for-word into Indonesian (*"akukan eksekusi penyimpanan"*, *"dalam rangka meningkatkan keterbacaan"*).
- **Bad (Translationese):** *"Pengimplementasian pembatasan lebar baris dilakukan oleh sistem guna meminimalisasi kelelahan visual pada diri pembaca."*
- **Good (Natural Indonesian):** *"Batas lebar `65ch` menjaga panjang baris tetap nyaman dibaca agar mata tidak cepat lelah."*

### Tell S-06: Meta-Commentary ("Telling the Reader What You're About to Do")
- **Bad:** *"In this section, we will explore three different approaches to responsive tables and discuss the pros and cons of each approach before making a recommendation."*
- **Good:** *"Choose a responsive table pattern based on column count and comparison need:"* (followed immediately by the decision table).

---

## 3. Five-Pass Surgical Humanizer Algorithm

When refining drafted documentation, UX copy, or agent explanations, apply these 5 deterministic passes:

1. **Cut the Frame (Top & Bottom 10%):** Check the first 2 sentences and final paragraph. Delete throat-clearing openers, prompt restatements, and repetitive summary outros.
2. **Swap Abstractions for Mechanisms:** Circle every claim containing *seamless, intuitive, modern, robust, optimal, mulus, canggih*. Replace each with the concrete mechanism (*how* it works) or metric (*how much*).
3. **De-Passive & De-Nominalize:** Convert *"Perform validation of..."* -> *"Validate..."*; convert *"Melakukan penghapusan terhadap..."* -> *"Hapus..."*.
4. **Collapse Redundant Triads & Correlatives:** Search for `not only`, `bukan hanya`, `—it's`, `, ensuring`, `, allowing`. Rewrite into direct active clauses.
5. **Verify Intent & Fact Preservation (`[MUST]`):** Diff your rewrite against the original facts, numbers, edge cases, and user requirements. Confirm zero technical details were simplified away or distorted.

---

## 4. Automated Verification

Run the Humanizer Linter on any Markdown, HTML, JSX, Vue, or Svelte file:

```bash
python3 scripts/humanize_audit.py path/to/file.md
```

Target **Humanizer Naturalness Index (`HNI`) `>= 85/100`** with `0` `P0` and `<= 1` `HIGH` findings.
