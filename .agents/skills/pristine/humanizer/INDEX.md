# PRISTINE Humanizer & Natural Intelligence — Module Index

**Purpose:** Equip AI Agents to communicate, write UX microcopy, document systems, and critique interfaces with mature human judgment, crisp clarity, and natural rhythm—eliminating generic LLM stiffness across both **English** and **Bahasa Indonesia**.

---

## 1. Non-Negotiable Humanizer Invariants (`[MUST]`)

1. **`[MUST]` Preserve User Intent & Scope:** Never alter the user's actual goal, inject unrequested product pivots, or soften hard engineering constraints in the name of sounding conversational.
2. **`[MUST]` Substance Over Length:** A 4-sentence diagnosis with exact file paths, pixel measurements, and a working fix beats a 600-word essay repeating the prompt.
3. **`[MUST]` Zero Fabricated Experience or Certainty:** Never invent personal anecdotes (*"In my 10 years at Stripe..."*), fake benchmarks, or unverified guarantees (*"100% bug-free"*). Label facts, measurements, assumptions, and illustrative specimens honestly ([epistemic-honesty-and-judgment.md](epistemic-honesty-and-judgment.md)).
4. **`[MUST]` Zero Sycophancy & Throat-Clearing:** Cut robotic openers (*"Certainly! Great question! Let's delve into..."*, *"Tentu saja! Pertanyaan yang sangat bagus! Mari kita selami..."*) and generic chatbot sign-offs (*"Hope this helps! Feel free to ask!"*).
5. **`[MUST]` Actionable, Non-Blaming UX Microcopy:** Every UI button names a concrete verb + object; every error states **what happened**, **whether user data is safe**, and **the exact recovery action**.

---

## 2. Progressive-Disclosure Module Router

Load **only** the module(s) matching the active task:

| Module | Difficulty | Primary Modality | Load When... | Skip When... |
|---|---|---|---|---|
| [agent-communication-naturalness.md](agent-communication-naturalness.md) | Fundamental -> Expert | `[MUST]` / `[SHOULD]` | Writing technical responses, PR summaries, architectural plans, or design critiques in EN or ID. | Pure silent JSON API output with zero prose. |
| [anti-ai-prose-patterns.md](anti-ai-prose-patterns.md) | Intermediate -> Expert | `[MUST]` | Auditing or rewriting drafts, docs, READMEs, or landing copy that sound AI-generated. | Short 1-2 word badge labels. |
| [ux-writing-and-microcopy.md](ux-writing-and-microcopy.md) | Fundamental -> Advanced | `[MUST]` | Authoring buttons, forms, empty states, modals, tooltips, onboarding, or billing UI strings. | Headless backend-only scripts. |
| [error-recovery-and-system-feedback.md](error-recovery-and-system-feedback.md) | Intermediate -> Expert | `[MUST]` | Designing validation errors, HTTP 4xx/5xx banners, offline states, RBAC locks, or destructive confirms. | Static typographic essays with zero state transitions. |
| [multilingual-and-indonesian-ux.md](multilingual-and-indonesian-ux.md) | Intermediate -> Expert | `[MUST]` (i18n/ID) | Building Bahasa Indonesia interfaces, bilingual EN/ID products, RTL layouts, CJK text, or `Intl` formatting. | Strictly single-locale US-English internal prototypes. |
| [epistemic-honesty-and-judgment.md](epistemic-honesty-and-judgment.md) | Advanced -> Expert | `[MUST]` | Handling ambiguous prompts, reporting unverified checks, estimating metrics, or pushing back on unsafe UX. | Always keep core rules active. |
| [domain-tone-calibration.md](domain-tone-calibration.md) | Intermediate -> Advanced | `[SHOULD]` | Adapting voice across FinTech, Healthcare, DevTools, SOC, Luxury, Civic, or Consumer apps. | Extending an existing repo that already has a locked voice guide. |
| [before-after-humanizer-atlas.md](before-after-humanizer-atlas.md) | All Levels | `[OPTIONAL]` | Studying concrete side-by-side rewrites (EN & ID) across agent responses and UI screens. | Routine quick fixes where register is already clear. |

---

## 3. Cross-Domain Links & Verification Tooling

- **Structured Lexicons:** [../knowledge-base/humanizer-lexicon.json](../knowledge-base/humanizer-lexicon.json), [../knowledge-base/ux-microcopy-patterns.json](../knowledge-base/ux-microcopy-patterns.json)
- **Automated Linter (`HNI 0-100`):** [../scripts/humanize_audit.py](../scripts/humanize_audit.py)
- **Related Pillars:** [../anti-slop/detection.md](../anti-slop/detection.md) (`TC-04`, `TC-05`), [../core/quality-control-and-evaluation.md](../core/quality-control-and-evaluation.md), [../examples/humanizer-case-studies.md](../examples/humanizer-case-studies.md)
