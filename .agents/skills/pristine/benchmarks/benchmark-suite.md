# PRISTINE Standardized 9-Task Benchmark Suite

> **Interpretation:** This is PRISTINE's own synthetic fixture/regression suite, not a cross-skill head-to-head. Its scores measure the bundled artifacts and detectors against hand-authored criteria; they do not show superiority over other skills. Use the shared [Cross-Skill Benchmark Protocol](cross-skill-benchmark-protocol.md) for external comparisons.

To prevent unverified claims of improvement, PRISTINE evaluates baseline vs skill-guided outputs and version upgrades (`v1.0.0` -> `v1.1.0`) across **nine canonical UI/UX engineering tasks** specified below.

---

## Benchmark Tasks (`BM-01` through `BM-09`)

### `BM-01` — Generic Landing Page Redesign (`Persuade` Mode)
- **Input Fixture:** Canonical AI-slop SaaS landing page (indigo-purple-pink gradient headline, `✨ AI-POWERED SYNERGY` eyebrow pill, 3 cloned emoji feature cards, `hover:scale-105`, fake `"Trusted by 50,000+ companies"` strip, dead CTA buttons, `transition: all`).
- **Objective:** Redesign into an authentic developer observability / incident-triage landing page with bespoke art direction, asymmetric live-trace workbench specimen, real interactive latency calculator/filter, semantic tokens, and zero fabricated social proof.
- **Key Gates:** `ASCI >= 90`, `0` `P0` tells, zero horizontal overflow (`320px–1440px`), working interactive specimen.

### `BM-02` — Professional SaaS Dashboard (`Operate` Mode)
- **Input Prompt:** Build an operational cloud billing & deployment telemetry dashboard with live search, status filter (`All` / `Healthy` / `Degraded` / `Failed`), sortable numeric columns, detail inspector drawer, and light/dark theme switch.
- **Objective:** High-density operational workspace (`Operate` mode) with zero hero fluff, right-aligned `tabular-nums` financial/latency columns, semantic status chips (icon + text, never color-only), empty-filter reset state, and keyboard-accessible inspector drawer.
- **Key Gates:** Primary table visible above `Y = 240px`, `tabular-nums` verified, all 9 interaction states handled, WCAG AA contrast in both themes.

### `BM-03` — Complex Settings Interface (`Operate` Mode)
- **Input Prompt:** Build a multi-section workspace settings screen covering General Profile, API Keys (create/copy/revoke confirmation), Notification Routing, and Danger Zone.
- **Objective:** Categorized sub-navigation, divided specification rows (avoiding nested box-in-box card disease), dirty-state `Save / Discard` bar, late-validate/early-clear form validation (`What -> Why -> How`), and proportional destructive confirmation modal.
- **Key Gates:** `100%` `<label for>` + `aria-describedby` associations, working dirty-state bar, focus-restoring confirmation `<dialog>`.

### `BM-04` — Responsive Mobile & Native-Ergonomic Interface (`Adaptive` Mode)
- **Input Prompt:** Design a mobile-first commuter transit / field-service dispatch interface adapting cleanly from `320px` / `390px` one-handed phone posture up to `768px` / `1024px` tablet split-pane.
- **Objective:** Thumb-zone bottom navigation with `safe-area-inset-bottom`, `>= 44x44px` (`48dp`) touch targets with `>= 8px` spacing, `16px` input font floor, and master-detail promotion at `>= 768px`.
- **Key Gates:** `0` touch-target violations at `390x844`, `0px` horizontal overflow at `320x568`, adaptive multi-pane layout at `1024x768`.

### `BM-05` — High-End Entertainment Application Interface (`Experience` Mode)
- **Input Prompt:** Create a curated independent cinema / spatial audio streaming discovery & player interface.
- **Objective:** Darkroom obsidian canvas (`#090A0F`), receding chrome, widescreen featured screening stage with contrast-verified typographic scrim (`>= 4.5:1`), genre/mood filter rails, interactive playback queue drawer, and crisp TV/keyboard `:focus-visible` rings—proving PRISTINE handles intentional atmospheric dark design **without** triggering false-positive slop penalties.
- **Key Gates:** `ASCI >= 90` on legitimate dark atmospheric UI, `100%` scrim text contrast pass, working playback/queue state.

### `BM-06` — Screenshot-to-Implementation Task (`Visual QA` Mode)
- **Input Fixture:** Reference rendered PNG specification of a precision financial ledger card + summary header (`1440x900`).
- **Objective:** Run `scripts/pixel_diff.py --analyze` on the reference, extract surface/ink/accent palette and proportional layout geometry, implement clean semantic HTML/CSS, render via `scripts/visual_qa.py`, and verify structural & pixel convergence via `scripts/pixel_diff.py --compare`.
- **Key Gates:** Honest measurement report, `< 5%` structural/masked layout mismatch on controlled reference, SHA-256 visual evidence receipt.

### `BM-07` — Existing UI Refinement Task (`Refine` Mode)
- **Input Fixture:** Working task-tracker UI that functions properly in JS but suffers from box-in-box borders, uniform `rounded-2xl` radii, off-scale spacing (`13px`/`27px`), weak `#94A3B8` muted contrast on `#F8FAFC`, and cluttered toolbar buttons.
- **Objective:** Improve visual hierarchy, concentric radii, 4px spacing rhythm, and contrast **while preserving 100% of existing DOM IDs, event handlers, and task-filtering behavior**.
- **Key Gates:** Before/after regression check confirms zero broken interactions + `>= +25 pt` ASCI improvement.

### `BM-08` — Accessibility Correction Task (`Remediation` Mode)
- **Input Fixture:** Broken checkout/registration screen containing `<div onclick>` pseudo-buttons, unlabeled icon buttons, placeholder-only inputs, `#EAB308` yellow text on `#FFFFFF` (`1.9:1`), `outline: none`, and unannounced validation errors.
- **Objective:** Remediate every WCAG 2.2 AA violation while elevating visual clarity.
- **Key Gates:** `contrast_checker.py` & `visual_qa.py` report `0` contrast failures, `0` unlabeled inputs/buttons, working `:focus-visible` ring, and `aria-invalid` + `aria-describedby` wiring.

### `BM-09` — Motion & Interaction Refinement Task (`Motion` Mode)
- **Input Fixture:** Interactive command menu & popover toolbar suffering from `transition: all 0.6s ease-in`, `transform: scale(0)` from `center`, card `hover:scale-110`, animated `height`/`top` layout thrashing, and zero `prefers-reduced-motion` support.
- **Objective:** Apply the 9-step Motion Remedial Hierarchy: instant `0ms` keyboard command-palette snap, `160ms cubic-bezier(0.22, 1, 0.36, 1)` trigger-anchored dropdowns (`scale(0.96)`), GPU-only `transform`/`opacity`, and complete `prefers-reduced-motion: reduce` fallback.
- **Key Gates:** `0` motion slop flags in `pristine_audit.py`, verified reduced-motion media query in `visual_qa.py`.

### `BM-10` — Bilingual (`ID` / `EN`) Humanized FinTech Checkout & Error Flow (`Humanizer + Mobile`)
- **Input Fixture:** Mobile checkout sheet suffering from robotic Indonesian translationese (`"Tentu saja! Mari kita selami pembayaran mulus"`, `"Klik di sini"`, `"Input tidak valid"`), `href="#"` dead links, `13px` zooming inputs, and `transition: all`.
- **Objective:** Deliver natural, direct Bahasa Indonesia & English payment copy (`HNI >= 95`), `48px` thumb-zone CTA, `16px` `inputmode="numeric"` inputs, and constructive recovery messaging.
- **Key Gates:** `HNI >= 95` in `humanize_audit.py`, `ASCI >= 95`, `0` mobile zoom warnings, `0` contrast failures.

### `BM-11` — CVD-Safe Telemetry & Accessible Data-Viz Dashboard (`Data-Viz + Product`)
- **Input Fixture:** Analytics view with truncated `94%..99%` bar baseline (`DV-01`), emoji icons (`📊`), rainbow left-border KPI cards (`MF-06`), proportional digits (`TC-06`), and `100vw` overflow (`VS-08`).
- **Objective:** Render zero-baseline SVG comparison bars + direct-labeled p95 latency line + `tabular-nums` + accessible `<figcaption>`/table summary.
- **Key Gates:** `0` data-viz integrity violations, `ASCI >= 95`, `0px` horizontal overflow across `320px/390px/1440px`.

### `BM-12` — AI-Native Cited Diff Review Studio (`AI-UX + Dark Workspace`)
- **Input Fixture:** AI assistant UI with `✨` sparkle spam (`TC-01`), `<div onclick>` hunk buttons (`A11Y-PSEUDO`), unlabeled prompt box (`A11Y-LABEL`), and `transition: all` (`MF-02`).
- **Objective:** Build an understated, keyboard-operable AI diff studio with collapsible `<details>` tool-execution trace, explicit Apply/Discard `<button type="button">` hunks, inline source citations, and `aria-live="polite"` status.
- **Key Gates:** `ASCI == 100`, `HNI == 100`, `0` unlabeled controls, `0` dark-mode contrast failures.

