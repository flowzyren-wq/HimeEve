# Anti-Slop Scoring & Diagnostic System (ASCI)

PRISTINE quantifies interface quality and AI-slop risk using the **Anti-Slop & Craft Index (ASCI)** on a `0–100` scale, alongside deterministic `P0` / `HIGH` / `MEDIUM` / `LOW` gate rules.

---

## 1. Closed Severity & Verdict Vocabulary

### Verdicts (Per Check)
- **`PASS`**: Verified by code inspection and/or rendered measurement to meet threshold.
- **`FAIL`**: Violates threshold or exhibits an unexcused slop tell.
- **`N-A`**: Capability/element does not exist on this surface (e.g., form validation on a purely static article).
- **`UNVERIFIED`**: Could not be measured yet (e.g., browser not yet rendered). **An `UNVERIFIED` `P0` item blocks completion identically to `FAIL`.**

### Severity Levels & Deductions
- **`P0` (Critical Blocker — `-20 pts` each):** Accessibility contrast failure (`<4.5:1` body), keyboard/focus blocker, horizontal mobile overflow, dead/fake interactive controls (`MF-01`), fabricated social proof/`Lorem ipsum` (`TC-04`), `transition: all` / layout-thrashing loops (`MF-02`), missing `prefers-reduced-motion` when motion is present (`MF-04`), or gradient headline text (`VS-01` text).
- **`HIGH` (Major Slop / UX Defect — `-10 pts` each):** Unjustified default purple/cyan hero wash, glassmorphism soup (`VS-02`), cloned 3-card icon-box grids (`LS-01`), box-in-box padding tax (`LS-03`), emoji functional icons (`TC-01`), card `hover:scale-*` (`MF-03`), or missing async/empty/error states (`MF-05`).
- **`MEDIUM` (Craft Weakness — `-4 pts` each):** 2nd-gen cliché palette mismatch (`VS-04`), uniform border-radius flattening (`LS-04`), eyebrow pill spam (`TC-02`), buzzword copy (`TC-05`), missing `tabular-nums` on metrics (`TC-06`), or left-border stripe spam (`MF-06`).
- **`LOW` (Polish Opportunity — `-2 pts` each):** Minor optical spacing inconsistency, suboptimal measure (`76–82ch`), or single-off raw hex color.

### Deduplication & Counting Rules
1. **Per-Element Cap:** If a single DOM element triggers multiple tells (e.g., a 3-col card with an emoji icon and a left-border stripe), count only the **single highest-severity tell** on that element to prevent cascade double-counting.
2. **Page-Level Tells Count Once:** Structural page tells (`VS-04`, `VS-06`, `LS-02`, `MF-04`) deduct at most once per screen.
3. **Documented Overrides (`0 pt` deduction):** If an exception is explicitly justified by user brief or brand assets (`OVERRIDE: VS-01 -> brand-violet [user brand spec]`), log it transparently without score penalty.

---

## 2. Composite ASCI Calculation (`0–100`)

Start from a base score of **`100`** across five weighted sub-pillars, subtract verified deductions (floored at `0` per pillar), and verify positive craft signals:

| Pillar | Max Points | Evaluated Signals |
|---|---:|---|
| **1. Visual Originality & Token Discipline** | `25` | Surface hierarchy, token usage (`>=95%`), zero unmotivated default gradients/glows, domain-matched art direction. |
| **2. Layout, Hierarchy & Typography** | `20` | Clear 3-second focal entry, asymmetric/content-driven rhythm, concentric radii, modular type scale, `45–75ch` measure, `tabular-nums`. |
| **3. Functional & State Completeness** | `20` | Zero dead controls, working interactive flows, explicit empty/loading/error/validation states, authentic domain copy. |
| **4. Accessibility & Responsive Integrity** | `20` | WCAG AA contrast (`>=4.5:1`), semantic HTML landmarks/labels, `:focus-visible`, `>=24px/44px` touch targets, `0px` horizontal overflow (`320px–1440px`). |
| **5. Motion & Performance Craft** | `15` | GPU-only `transform`/`opacity`, `120–240ms ease-out`, trigger `transform-origin`, frequency gate, `@media (prefers-reduced-motion: reduce)`. |

### Interpretation Bands & Release Policy
- **`90–100` (Pristine / Production-Grade):** Distinctive, accessible, responsive, token-governed. **Ship.**
- **`85–89` (Solid Craft):** Passes release gate *if and only if* `P0 == 0` and `HIGH <= 1`. **Ship after noting minor polish.**
- **`70–84` (Template / Slop Risk):** Noticeable generic patterns or UX gaps. **Blocked — run Phase 9 Refinement.**
- **`< 70` (Severe Slop / Broken UI):** Systemic AI defaults, contrast failures, or broken layout. **Blocked — redesign architecture before patching.**

---

## 3. Required Diagnostic Finding Format

Every finding emitted by PRISTINE (or `scripts/pristine_audit.py`) must answer all five diagnostic questions:

```markdown
| ID | Element / Location | Severity | 1. What Is Wrong | 2. Why It Fails | 3. Proposed Fix | 4. Verification Status |
|---|---|---|---|---|---|---|
| LS-01 | `section.features > .grid` (L84) | HIGH | 3 identical icon-square cards | Treats primary differentiator and minor utility with equal visual weight | Promote core workflow to 2/3 interactive preview + 1/3 spec rail | PASS (re-scored +10 ASCI) |
```
