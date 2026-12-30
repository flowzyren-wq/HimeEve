# PRISTINE Production Frontend Engineering — Module Index

**Purpose:** Ship clean, resilient, accessible, fast, brownfield-respectful frontend code across any web stack.

| Module | Difficulty | Modality | Load When... |
|---|---|---|---|
| [architecture.md](architecture.md) | Fundamental -> Expert | `[MUST]` (`Extend`/`Refine`) | Inspecting existing repo conventions, directory layout, routing, and dependencies. |
| [implementation.md](implementation.md) | Fundamental -> Expert | `[MUST]` | Writing semantic HTML5, UA form-control resets, long-text truncation, and real state wiring. |
| [responsive-design.md](responsive-design.md) | Fundamental -> Expert | `[MUST]` | Guaranteeing `320px–2560px` fluid layout, `overflow-x: clip`, RTL logical CSS, and responsive tables. |
| [performance.md](performance.md) | Intermediate -> Expert | `[SHOULD]` | Optimizing LCP `<2.5s`, CLS `= 0`, INP `<200ms`, virtualization, and GPU paint budgets. |
| [code-quality.md](code-quality.md) | Intermediate -> Expert | `[MUST]` | Writing strict TypeScript discriminated unions, flat CSS specificity, and clean surgical diffs. |
| [state-async-and-resilience.md](state-async-and-resilience.md) | Advanced -> Expert | `[SHOULD]` | Handling `AbortController` race cancellation, optimistic rollback, idempotency, and offline sync. |
| [security-and-privacy-frontend.md](security-and-privacy-frontend.md) | Intermediate -> Expert | `[MUST]` | Preventing XSS, unsafe URLs, secret leaks, and CSRF/CSP pitfalls in UI code. |
| [testing-and-verification-frontend.md](testing-and-verification-frontend.md) | Intermediate -> Expert | `[SHOULD]` | Writing accessible role-based tests (`getByRole`) and Playwright visual/a11y assertions. |
| [production-readiness-contract.md](production-readiness-contract.md) | Advanced -> Expert | `[MUST]` (high-risk release) | Reviewing correctness, privacy, accessibility, resilience, and release evidence without overclaiming. |

## Stack-Specific Companions
- React/Next.js, Vue/Nuxt, Svelte, Tailwind, RN, Vanilla: [../frameworks/INDEX.md](../frameworks/INDEX.md)
