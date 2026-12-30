# Changelog

All notable changes to **PRISTINE** are documented in this file and backed by reproducible regression and benchmark artifacts where applicable.

## [3.0.0] - 2026-12-11

### Product-to-Production Deepening Release (`v2.1.0` -> `v3.0.0`)
Expanded PRISTINE's implementation/design guidance into an evidence-bounded product-to-interface process and explicit production release contracts. Existing v2.1.0 audit engines and regression assets are retained; this release adds three focused Tier-3 manuals, linked from their hubs and the skill entrypoint.

### Added
- **Product-to-Interface Synthesis (`core/product-to-interface-synthesis.md`):** Evidence ledger (Known/Observed/Assumed/Proposed/Unknown), brief framing, task modeling, state-space mapping, art-direction decisions, concise decision records, risk prioritization, and user-intent closeout.
- **Design-System Governance (`design/design-system-governance.md`):** Token taxonomy/alias discipline, component contracts, API/deprecation policy, contribution criteria, and meaningful system-health signals.
- **Production-Readiness Contract (`frontend/production-readiness-contract.md`):** Data integrity, privacy/security, accessible input modes, resilience/performance, risk-scaled release verification, severity triage, and strict evidence/claim boundaries.
- **Focus Continuity After Dynamic UI Updates:** Accessibility checklist now explicitly requires preserving or relocating focus when list actions replace/filter controls; the top-level workflow calls out detached/disabled-focus regressions. Added after a live Playwright task surfaced the same focus-loss defect in both tested implementations.
- **Progressive-disclosure routing:** New manuals are indexed in `core/INDEX.md`, `design/INDEX.md`, and `frontend/INDEX.md`, and linked at the top-level skill entrypoint.
- **Version metadata:** `SKILL.md` and `VERSION` now identify `3.0.0`.

### Scope & Verification Notes
- No new runtime dependencies or external tools are required by the new manuals.
- Existing v2.1.0 executables and benchmark results are preserved; their previously reported measurements are not represented as new v3.0.0 benchmark results. The bundled suite is now explicitly labeled internal-only, not a cross-skill ranking; see `benchmarks/cross-skill-benchmark-protocol.md`.
- Validate links, metadata, and repository invariants with `python3 -I scripts/validate_skill.py . --repo-root`; run relevant existing regression tests before relying on tool outputs.

---

