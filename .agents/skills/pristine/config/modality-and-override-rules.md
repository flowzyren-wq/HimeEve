# Rule Modality (`[MUST]` / `[SHOULD]` / `[OPTIONAL]`) & Override Protocol

**Difficulty:** Fundamental -> Intermediate  
**Purpose:** Prevent AI Agents from applying every technique in a 10 MB skill blindly. Every rule in PRISTINE belongs to one of three binding tiers.

---

## 1. Three-Tier Modality Taxonomy

| Tag | Indonesian Equivalent | Binding Force | Examples | When Agent May Skip |
|---|---|---|---|---|
| **`[MUST]`** | **Instruksi Wajib** | Non-negotiable floor on every applicable output. Failure blocks delivery (`P0` / `HIGH`). | Semantic `<button>`/`<label>`, WCAG `>=4.5:1` text contrast, `0px` horizontal overflow (`320px–2560px`), zero dead controls, `prefers-reduced-motion`, preserving user intent, epistemic honesty. | **Never** on safety/a11y/security; visual style `[MUST]` bans yield **only** to explicit user brand directives (`OVERRIDE`). |
| **`[SHOULD]`** | **Rekomendasi Utama** | Strong default best practice for `Tier M/L/XL` work. Apply unless existing repo conventions or task constraints justify another choice. | 3-tier CSS token naming, Sentence case labels, `@container` component queries, URL search-param filter persistence, APCA `|Lc| >= 60` cross-check. | In brownfield `Extend` / `Refine` repos that already enforce an established alternative convention. |
| **`[OPTIONAL]`** | **Teknik Opsional / Lanjutan** | Specialized technique used **only** when scale, latency, or product domain genuinely demands it. | Virtualized `50,000`-row DOM windowing, WebGL/Canvas high-frequency charts, View Transitions API morphing, multi-brand DTCG token compilers, ICU plural compilers. | **Skip by default** on simple or medium tasks (`Tier S` / `Tier M`)! |

---

## 2. Anti-Overengineering Guardrails (`[MUST]`)

Applying `[OPTIONAL]` enterprise patterns to a 40-line component wastes tokens, bloats diffs, and frustrates developers:
1. **Do NOT virtualize lists `< 200` items:** Native browser DOM renders 150 rows effortlessly without breaking `Ctrl+F` page find or screen-reader row counts.
2. **Do NOT introduce a global state library (`Redux`/`Zustand`/`Pinia`) for local modal/tab state:** Use local component state (`useState` / `ref` / `$state`) or native `<dialog>`.
3. **Do NOT create a 300-line token theme file when asked to fix alignment on 1 button (`Tier S`):** Match the existing stylesheet variables in place.
4. **Do NOT add decorative scroll animations to operational (`Operate`) forms, tables, or settings views.**
5. **Do NOT rewrite untouched sibling components** during a targeted `Refine` or bugfix task.

---

## 3. Explicit User Override Syntax (`OVERRIDE:`)

When a user explicitly asks for a visual aesthetic that PRISTINE bans as an *unprompted* AI default (for example, *"Our brand primary is `#7C3AED` electric violet"* or *"Build a retro 1998 brutalist zine with marquee borders"*):
1. **Honor the user's brief with high craft** ("The Brief Wins" on aesthetics; accessibility & security floors remain active).
2. Document the intentional exception inline so `scripts/pristine_audit.py` suppresses false-positive deductions:
   ```css
   /* OVERRIDE: VS-01 -> Client brand manual specifies #7C3AED violet primary */
   ```
   or in HTML:
   ```html
   <!-- OVERRIDE: TC-01 -> Notion-style user-selected document emoji header -->
   ```
