# Design-System Governance & Component Contracts — PRISTINE v3.0

A design system is a maintained interface contract, not a pile of reusable components. Apply this guide when introducing tokens/components, migrating a brownfield product, or preventing a design system from becoming an API surface with ambiguous behavior.

## 1. Classify the Change

- **Local implementation:** One-off, low-risk, unlikely to repeat. Keep local; do not promote prematurely.
- **Pattern:** Repeated interaction/layout with stable semantics but product-specific presentation. Document the pattern and examples.
- **Primitive:** Reusable low-level behavior (e.g., focus ring, icon button). Keep API narrow and accessibility built in.
- **Product component:** Repeated domain component with meaningful behavior (e.g., account selector). Own its data, states, and integration contract.
- **Token:** A named design decision shared across multiple consumers. Store intent (`surface-raised`) rather than raw appearance (`gray-100`) where practical.

Promote only after repeated use or a clear cross-product need. Reuse is not automatically a quality improvement if it creates conditional complexity or leaks domain assumptions.

## 2. Token Taxonomy and Alias Discipline

Organize tokens by intent and layer:

1. **Primitive/reference:** Raw scale values, palette steps, unit scale.
2. **Semantic:** `color.text.primary`, `color.surface.canvas`, `space.control.inline`, `radius.dialog`.
3. **Component-specific (only when needed):** `button.primary.background`, aliased to semantic tokens.

Rules:
- Components should consume semantic tokens, not scattered hex values.
- Avoid alias chains that are hard to trace; document themes and fallback behavior.
- Keep light/dark/high-contrast modes semantically aligned; do not blindly invert colors.
- Include state tokens for hover, active, focus, disabled, selected, and invalid where those states exist.
- Do not encode contrast compliance only in token names. Validate rendered combinations, including opacity, images, gradients, and overlays.
- Define units and platform mapping for DTCG/CSS/native outputs; never silently reinterpret `px`, `rem`, and density-independent units.

## 3. Component Contract Template

For every shared interactive component, document:

- **Purpose / non-goals** and when not to use it.
- **Semantic element and accessible name** strategy.
- **Inputs:** typed props, defaults, controlled/uncontrolled model, events, slots/children.
- **States:** idle, hover, focus-visible, pressed, selected, disabled, invalid, loading, empty, error, and async cancellation as applicable.
- **Keyboard contract:** keys, focus order, escape/close behavior, roving focus vs tab stops.
- **Responsive behavior:** wrapping, truncation, scrolling, touch target, zoom/reflow.
- **Theming:** semantic tokens, forced colors, dark mode, density.
- **Data contract:** stable keys, empty/null handling, stale values, localization.
- **Testing:** unit/interaction, accessibility tree, keyboard, visual states, viewport.
- **Breaking-change policy:** API stability, deprecation path, migration notes.

A component is not accessible because it contains ARIA. Prefer native HTML semantics; ARIA must express the actual interaction model, not patch an incorrect one.

## 4. Change and Deprecation Policy

1. Search consumers before changing public behavior.
2. Distinguish visual change from semantic, keyboard, and API change.
3. Prefer additive migration where consumers are independently deployed.
4. Deprecate with a replacement, migration example, and removal condition; do not leave dead aliases indefinitely.
5. Version token changes that alter meaning or layout behavior when downstream consumers need coordination.
6. Capture before/after reference screenshots for high-impact components and include all key states, not only the default.
7. Avoid “design-system” abstractions used by only one feature unless they materially simplify maintenance.

## 5. Contribution Checklist

- [ ] No duplicate token/component already serves this role.
- [ ] Names describe semantic intent and match repository conventions.
- [ ] Component contract includes keyboard, naming, states, and responsive rules.
- [ ] Contrast and forced-colors behavior are checked in actual composition.
- [ ] Localization/long strings and RTL (if supported) do not break layout.
- [ ] Tests cover behavior and regression-prone states; snapshots are not the only test.
- [ ] Docs show correct and incorrect use, plus a migration path if breaking.
- [ ] New dependency/asset has a license, maintenance, and bundle-cost rationale.

## 6. System Health Signals

Track actionable evidence rather than vanity counts: token duplication, unused/deprecated token consumers, component API branching, accessibility regressions, visual drift, migration burden, and adoption friction. A high component count is not a maturity metric. Review the system with product teams and remove abstractions that do not earn their maintenance cost.
