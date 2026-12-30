# PRISTINE UX Architecture, Flows & Enterprise Patterns — Index

**Purpose:** Ground visual design in task-first information architecture, friction-calibrated user flows, cognitive psychology, ethical UX, and enterprise role safety.

---

## Module Selection Matrix

| Module | Difficulty | Load When Task Involves... | Key Invariants |
|---|---|---|---|
| [research.md](research.md) | `Fundamental -> Advanced` | Framing user jobs-to-be-done (JTBD), mental models, and persona constraints | Evidence-first assumptions; distinguish verified user facts from design hypotheses |
| [information-architecture.md](information-architecture.md) | `Fundamental -> Advanced` | Navigation hierarchy, object-oriented UX (OOUX), sitemap structure | `5–7` top-level nav items max, URL-persisted state, zero orphan screens |
| [user-flows.md](user-flows.md) | `Intermediate -> Advanced` | Onboarding, checkout, multi-step wizards, async state diagrams | Complete 6-state matrix (`Loading`, `Empty`, `Populated`, `Partial`, `Error`, `Offline`) |
| [interaction-design.md](interaction-design.md) | `Intermediate -> Expert` | Fitts's Law, Hick's Law, inline editing, keyboard-first workflows | One primary CTA per viewport; preserve user input across every failure |
| [cognitive-load-and-progressive-disclosure.md](cognitive-load-and-progressive-disclosure.md) | `Intermediate -> Expert` | Simplifying dense settings, filter builders, and complex configuration UIs | Primary controls visible immediately; advanced knobs progressively disclosed |
| [enterprise-role-and-permission-ux.md](enterprise-role-and-permission-ux.md) | `Advanced -> Expert` | RBAC matrices, read-only seats, tenant switching, audit logs | Explain *why* a control is locked and *who* can grant access (`aria-disabled="true"`) |
| [trust-privacy-and-ethical-ux.md](trust-privacy-and-ethical-ux.md) | `Fundamental -> Expert` | Consent banners, subscription cancellation, fee transparency, destructive actions | Symmetric `Accept`/`Reject` buttons, zero confirmshaming, tiered `Undo` vs typed confirmation |
