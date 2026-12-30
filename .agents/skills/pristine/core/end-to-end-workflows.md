# End-to-End Practical Execution Workflows (8-Stage Protocol)

**Difficulty:** Fundamental -> Expert  
**Default Modality:** `[MUST]` for `Tier M`, `Tier L`, and `Tier XL` tasks  
**Related:** [decision-framework.md](decision-framework.md), [quality-control-and-evaluation.md](quality-control-and-evaluation.md), [reasoning-workflow.md](reasoning-workflow.md)

---

## 1. The 8-Stage Master Execution Loop

Every practical task—from fixing a broken mobile form to architecting a full SaaS product—executes through these 8 disciplined stages, scaling depth proportionally to Complexity Tier (`S` -> `XL`):

```text
[1. Understand Request & Context] -> [2. Identify Goals & Constraints]
              |                                     |
              v                                     v
[4. Plan Concrete Steps]       <- [3. Select Relevant Methods & Modules]
              |
              v
[5. Execute at High Craft]     -> [6. Evaluate Results (8 Dimensions)]
                                                    |
[8. Final Alignment Check]     <- [7. Remediate Weaknesses Found]
```

### Stage-by-Stage Specification

1. **Understand Request & Context (`Memahami Permintaan & Konteks`):**
   - Identify the user's actual objective, target end-user, language (`EN`/`ID`/bilingual), Operating Mode (`Bootstrap`/`Extend`/`Refine`/`Redesign`/`Audit`), and Surface Mode (`Persuade`/`Operate`/`Read`/`Experience`).
   - In existing workspaces, inspect `package.json`, directory tree, existing CSS/Tailwind tokens, router, and component primitives **before** forming assumptions.
2. **Identify Goals & Constraints (`Mengidentifikasi Tujuan & Batasan`):**
   - Separate **Explicit User Constraints** (tech stack, brand colors, target file paths, performance/size limits, offline iframe rules) from **Implicit Craft Floors** (WCAG AA contrast, `320px` reflow, keyboard focus, zero fake buttons).
   - If high-impact ambiguity blocks safe execution, ask 1–3 concise questions via `ask_user`; otherwise proceed.
3. **Select Relevant Techniques & Approaches (`Memilih Teknik & Pendekatan`):**
   - Run `scripts/skill_router.py --task "..."` or consult [decision-framework.md](decision-framework.md) to pick Complexity Tier (`S/M/L/XL`) and load **only** the `2–6` relevant domain modules.
   - Explicitly discard `[OPTIONAL]` techniques that would overcomplicate the solution.
4. **Determine Execution Steps (`Menentukan Langkah Pengerjaan`):**
   - Sequence dependencies cleanly: `Tokens / Foundations -> Data & State Contract -> Semantic Structure -> Responsive Layout & States -> Microcopy Humanization -> Verification`.
   - When modifying stable systems, snapshot or preserve baseline behavior before editing.
5. **Execute with High Quality Standards (`Melaksanakan Tugas`):**
   - Write complete, modular, zero-placeholder code and humanized copy (`[MUST]` zero `TODO` stubs, zero `href="#"` dead links, zero raw hex sprawl).
   - Wire all applicable states (`default`, `hover`, `focus-visible`, `active`, `disabled`, `loading`, `empty`, `error`, `success`).
6. **Evaluate Results (`Melakukan Evaluasi terhadap Hasil`):**
   - Run deterministic checks (`pristine_audit.py`, `humanize_audit.py`, `contrast_checker.py`, `visual_qa.py`, `quality_gate.py`) and inspect rendered screenshots across desktop and mobile viewports when renderable.
   - Score all 8 Quality Control dimensions ([quality-control-and-evaluation.md](quality-control-and-evaluation.md)).
7. **Remediate Discovered Weaknesses (`Memperbaiki Kekurangan`):**
   - Fix every `P0` and `HIGH` defect uncovered in Stage 6 (e.g., mobile column clipping, `< 4.5:1` muted badge contrast, robotic error text, missing `prefers-reduced-motion`). Re-run verification to confirm zero regressions.
8. **Verify Final User Alignment (`Memastikan Hasil Akhir Sesuai Permintaan`):**
   - Re-read the user's original prompt line-by-line against the finished artifact.
   - Deliver a concise, natural, humanized summary citing exact files, verified metrics, and honest boundaries (`UNVERIFIED` items if any).

---

## 2. Five Concrete End-to-End Scenario Playbooks

### Scenario 1 — Simple Task (`Tier S`: Fix Broken Contrast & Mobile Overflow on One Card)
- **When to use:** User points to a specific file/component (`PricingCard.tsx`) with a localized visual or usability bug.
- **Modules loaded:** `troubleshooting/css-layout-and-overflow-bugs.md`, `design/color-systems.md` (`~25 KB` total).
- **Workflow:**
  1. Read `PricingCard.tsx` and its stylesheet; spot fixed `width: 420px` overflowing `320px` mobile and `#9CA3AF` badge ink on `#F3F4F6` (`2.3:1`).
  2. Keep existing Tailwind/CSS conventions; do **not** refactor sibling components.
  3. Change `width: 420px` -> `width: 100%; max-width: 420px` and darken badge ink to `#374151` (`8.4:1`).
  4. Verify with `contrast_checker.py` and `visual_qa.py` at `320x568`. Done in `< 20` lines changed.

### Scenario 2 — Brownfield Feature (`Tier M`: Add Filterable Audit Log Table to Existing Next.js App)
- **When to use:** Adding a new route or complex component inside an established React/Next.js/Vue/Svelte codebase (`Extend` + `Operate`).
- **Modules loaded:** `frontend/architecture.md`, `frameworks/react-and-nextjs.md`, `patterns/data-tables-and-grids.md`, `humanizer/ux-writing-and-microcopy.md`.
- **Workflow:**
  1. Inspect `app/layout.tsx`, `tailwind.config.ts` / `globals.css`, and existing `<Button>` / `<Badge>` components.
  2. Store search, actor filter, and date range in URL search params (`useSearchParams`) so audit links can be pasted into Slack/tickets.
  3. Build semantic `<table>` with `tabular-nums` timestamps, keyboard-focusable row detail drawer, skeleton loading rows matching exact row height (`44px`), and filtered zero-match recovery (`[Clear 2 filters]`).
  4. Audit with `pristine_audit.py` + `humanize_audit.py`; verify keyboard `Tab` + `Escape` drawer focus restoration.

### Scenario 3 — De-Slop & Humanize (`Tier L`: Rescue a Generic AI Landing Page)
- **When to use:** User has a template-looking purple-gradient SaaS page full of *"Supercharge seamlessly"* hype and 3 cloned rocket-emoji cards (`Refine`/`Redesign` + `Persuade`).
- **Modules loaded:** `anti-slop/detection.md`, `anti-slop/repair-strategies.md`, `design/art-direction.md`, `humanizer/anti-ai-prose-patterns.md`.
- **Workflow:**
  1. Run `pristine_audit.py` and `humanize_audit.py` to establish baseline scores (e.g., `ASCI=28`, `HNI=40`).
  2. Extract the **real product facts** from the repo/prompt; delete fabricated `Trusted by 10,000+ teams` logos and buzzwords.
  3. Select a domain-specific palette (`knowledge-base/industry-archetypes.json`), replace the 3 cloned icon cards with an interactive product preview + concrete specification table, and rewrite all headings/CTAs with specific verb+object clarity.
  4. Render at `390x844` and `1440x900`, verify `ASCI >= 90` and `HNI >= 90`, and compare before/after screenshots.

### Scenario 4 — Reference Screenshot to Production Code (`Tier L`)
- **When to use:** User attaches a UI screenshot or Figma export and asks for clean React/HTML implementation.
- **Modules loaded:** `visual-qa/screenshot-analysis.md`, `visual-qa/pixel-comparison.md`, `design/design-tokens.md`, `frontend/responsive-design.md`.
- **Workflow:**
  1. Run `pixel_diff.py --analyze reference.png` to extract exact hex clusters, neutral-to-accent ratios, and vertical structural bands; inspect the image directly with `read_file`.
  2. Translate colors and spacing into clean 3-tier CSS custom properties—never absolute-positioned magic pixel soup!
  3. Upgrade missing mobile reflow, semantic landmarks, and `:focus-visible` states that static screenshots don't show.
  4. Render at matching viewport via `visual_qa.py` and run `pixel_diff.py --compare` to fix structural/spacing drift iteratively.

### Scenario 5 — Multi-Screen Enterprise Workspace (`Tier XL`: RBAC + Analytics + Billing Suite)
- **When to use:** Building a cohesive multi-view application with shared shell, dark/light theming, charts, forms, and permission tiers.
- **Modules loaded progressively:**
  - *Architecture Phase:* `design/design-tokens.md`, `patterns/navigation-and-workspace-shells.md`
  - *View Construction Phase:* `data-viz/chart-selection-and-perception.md`, `patterns/forms-wizards-and-validation.md`, `ux/enterprise-role-and-permission-ux.md`
  - *QA & Polish Phase:* `accessibility/aria-apg-widget-patterns.md`, `visual-qa/quality-audit.md`, `humanizer/error-recovery-and-system-feedback.md`
- **Workflow:** Establish shared `pristine-tokens.css` first -> build persistent keyboard-accessible shell -> implement each view with shared primitives -> run full multi-viewport browser QA + `quality_gate.py` across all views.
