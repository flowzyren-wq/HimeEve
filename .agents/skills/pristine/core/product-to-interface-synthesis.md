# Product-to-Interface Synthesis — PRISTINE v3.0

Turn an underspecified product request into a coherent, testable interface without inventing research, metrics, or user intent. This module bridges product framing, UX decisions, visual direction, implementation, and validation.

## 1. Establish the Evidence Boundary

Before designing, build a compact evidence ledger:

| Label | Meaning | Allowed use |
|---|---|---|
| **Known** | Explicitly stated by the user or visible in the repository | Treat as a constraint or fact; cite its source when consequential. |
| **Observed** | Directly inspected UI, code, data, or behavior | Describe exactly what was observed, including environment and limits. |
| **Assumed** | Necessary working hypothesis not yet confirmed | Minimize; state it when it materially affects scope or architecture. |
| **Proposed** | A design or implementation choice | Explain as a recommendation, not as user research or established fact. |
| **Unknown** | Missing evidence that could change the result | Ask when high-impact; otherwise choose a reversible, low-risk default. |

Never fabricate user interviews, conversion lifts, business KPIs, customer quotes, analytics, or accessibility certification. Synthetic personas are scenario aids, not evidence about actual customers.

## 2. Frame the Work Before Styling

Capture the brief in one screenful:

- **Outcome:** What user task should become possible or easier?
- **Primary user/context:** Who is acting, with what device, environment, permissions, and constraints? Mark unknowns.
- **Entry point → action → completion:** The shortest meaningful task path.
- **Failure/recovery:** What can fail, how is it communicated, and how can the user recover?
- **Trust boundary:** What data is collected, displayed, persisted, shared, or irreversible?
- **Scope:** Existing product refinement, new feature, greenfield concept, or screenshot recreation.
- **Acceptance checks:** Observable behaviors and supported viewports, not aesthetic adjectives alone.

If a missing answer could cause destructive behavior, privacy exposure, significant rework, or a misleading artifact, ask a focused question before implementation. For low-risk ambiguity, proceed with a clearly identified reversible assumption.

## 3. Map Jobs to Information Architecture

For each task, write a compact task model:

`trigger → user intent → decision(s) → action → system response → success signal → recovery path`

Then assign each piece of information to one of: recognition, decision support, action, status, or recovery. Remove elements that do not support the active task, orientation, trust, or a required product constraint. Keep navigation labels in users' vocabulary; expose current location and preserve meaningful URL state for shareable/searchable views.

Use progressive disclosure to defer detail, not to conceal fees, data use, eligibility, destructive consequences, or critical limitations. For irreversible actions, identify the object and consequence, provide a safe cancel path, and use undo when feasible.

## 4. Define the State Space Before the Happy Path

For each important screen or component, enumerate applicable states:

1. Initial / not yet requested
2. Loading / pending
3. Success / populated
4. Empty / no data
5. Error / retryable
6. Error / non-retryable or permission denied
7. Partial / stale / offline data
8. Submitting / disabled against duplicate submission
9. Completed / confirmation or next step
10. Conflict / concurrent update, if applicable

For each state specify: visible message, available action, focus behavior, announcement behavior, data freshness, and whether the state survives navigation/reload. Do not use a spinner as the only signal for a long operation. Preserve entered data on recoverable failure and prevent duplicate or stale writes.

## 5. Choose Visual Direction From Product Meaning

Select one coherent art direction based on product context, content density, emotional register, platform conventions, and user request. Record:

- visual premise in one sentence;
- type roles (display, interface, data/mono where justified);
- surface hierarchy and spacing rhythm;
- color roles and contrast pairs;
- shape, border, shadow, and icon grammar;
- image/illustration source and licensing/provenance;
- deliberate exclusions (e.g., no decorative gradients in a clinical workflow).

Treat references as inspiration, not permission to copy protected brand assets. Avoid applying a generic “premium” look independent of product needs. Use tokens for repeated decisions and preserve existing project tokens in brownfield work unless the user explicitly asks for a redesign.

## 6. Make a Traceable Decision Record

For consequential decisions, use a small record:

```text
Decision: Keep filters in the URL query string.
Context: Users need to share and revisit filtered results.
Evidence: Existing route already parses query parameters (Observed: src/routes/items.ts).
Alternatives: Local-only state; server-saved view.
Trade-off: URL is shareable but must be normalized and validated.
Revisit if: Filter state becomes user-specific or sensitive.
```

Do not create paperwork for trivial styling. The aim is to expose high-cost assumptions and make reversals cheap.

## 7. Prioritize Risks, Not Polish

Triage findings in this order:

- **P0:** Data loss/exposure, inaccessible critical path, broken primary action, severe security issue.
- **P1:** Major task blocked, misleading price/status/permission, keyboard or screen-reader failure on core task, broad viewport breakage.
- **P2:** Significant friction, inconsistent behavior, poor empty/error recovery, performance issue with affected users.
- **P3:** Cosmetic inconsistency or optional enhancement.

Fix P0/P1 before decorative refinement. Report unresolved issues with reproduction steps, impact, and what was not verified.

## 8. Close the Loop

Before presenting: test the main path and at least one realistic failure path; check small/large viewport behavior, keyboard operation, focus visibility, labels/names, contrast, reduced motion, and content wrapping. Compare the rendered result to the stated intent, not merely to a score. State precisely which checks ran and which did not.
