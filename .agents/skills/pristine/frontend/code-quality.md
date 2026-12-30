# Frontend Code Quality & Maintainability

PRISTINE code must read as if authored by a staff frontend engineer on the repository's core team—clean, concise, typed, and free of AI code smells.

---

## 1. Anti-Slop Code Hygiene

1. **No Redundant Restating Comments:** Delete comments like `{/* Header Section */}`, `// Handle click`, or `// State for modal`. Write comments *only* to explain non-obvious optical math, browser quirks, accessibility invariants, or business constraints.
2. **Single Source of Data Truth:** Never duplicate the same list of nav items, pricing tiers, or table rows across Desktop and Mobile JSX trees—define one typed array/schema and render responsively.
3. **CSS Specificity Discipline:**
   - Never use `!important` to fight your own selectors (allowed only inside a tiny `@media (prefers-reduced-motion: reduce)` reset if overriding third-party inline transitions).
   - Keep custom CSS flat (single class, `[data-state="open"]`, or `@layer` ordering: `@layer reset, tokens, base, components, utilities;`).
4. **Token Compliance (`>= 95%`):** Route colors, radii, shadows, font families, and z-indices through CSS custom properties or the project's theme config. Raw hex literals belong *only* inside Tier-1 primitive token definitions or multi-stop SVG artwork.

---

## 2. Type Safety & Accessible Prop Contracts

- **Extend Native HTML Attributes:** Reusable TypeScript components (`ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement>`) must forward native `aria-*`, `data-*`, `id`, `disabled`, `className`, and `ref` props cleanly rather than swallowing them.
- **Discriminated Unions for Async States:** Prefer `{ status: 'idle' | 'loading' | 'success' | 'error', data, error }` over four independent booleans that allow impossible states (`isLoading && isError`).
- **Stable Keys:** Never use array index (`key={i}`) on reorderable, filterable, or deletable UI rows—use stable domain IDs (`key={item.id}`).

---

## 3. Surgical Diffs & Clean Handoff

- Preserve existing formatting, import ordering, quote style, and naming conventions (`camelCase`, `PascalCase`, `kebab-case`) in brownfield repositories.
- Remove unused imports, dead state variables, `console.log` debugging statements, and temporary mock scaffolding before Phase 10 Final Verification.
