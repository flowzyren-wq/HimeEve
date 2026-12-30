# Frontend Architecture & Codebase Discovery

Before modifying any existing repository, execute this **8-Step Non-Destructive Inspection Protocol**. Never overwrite working architecture, install duplicate libraries, or invent parallel conventions.

---

## 1. The 8-Step Pre-Edit Inspection Protocol

1. **Framework & Runtime:** Inspect `package.json` (or `Cargo.toml`, `build.gradle.kts`, `Podfile`) to identify React (`18`/`19`), Next.js (`App Router` vs `Pages Router`), Vite, Vue (`3` Composition API), Nuxt, Svelte (`5` runes vs `4`), Astro, React Native / Expo, or plain HTML/CSS.
2. **Language & Strictness:** Check `tsconfig.json`, ESLint/Biome config, and module resolution path aliases (`@/*`). Match strict TypeScript types—zero `any` escapes.
3. **Routing & State Ownership:** Map how routes, URL query params, server/client boundaries (`"use client"` only at interactive leaves in Next.js App Router), and data stores (`TanStack Query`, `Zustand`, `Pinia`, `Svelte stores`, React context) work.
4. **Component Primitives:** Check `components/ui/` or design-system imports (`Radix`, `Base UI`, `React Aria`, `Headless UI`, `shadcn/ui`, `Ark UI`, custom primitives). **Reuse existing primitives before creating new ones.**
5. **Styling Engine:** Identify Tailwind CSS (`v4` CSS-first `@theme` vs `v3` `tailwind.config.*`), CSS Modules (`*.module.css`), Vanilla Extract, Styled-Components, or native CSS custom properties.
6. **Existing Design Tokens:** Locate `:root` / `.dark` variables, theme objects, spacing scales, and icon sets (`lucide-react`, `phosphor-icons`, `@heroicons/react`, local SVG sprites).
7. **Build & Test Scripts:** Check `scripts` (`dev`, `build`, `lint`, `typecheck`, `test`) so verification uses the repo's real toolchain.
8. **Scope Boundary Lock:** List the exact files required for the user's request. Never reformat or refactor unrelated files.

---

## 2. Dependency Minimalism Rule

- **Zero Unnecessary Installs:** Do **not** install `framer-motion`, `gsap`, `lodash`, `axios`, or a second icon pack if native CSS transitions, `fetch`, standard JS methods, or the project's existing icon library already solve the problem.
- Install a new package *only* when the user asks for it or when complex accessible behavior (e.g., virtualized 10k-row grid, accessible combobox in a bare repo) genuinely cannot be built cleanly without it.

---

## 3. Component Boundary & State Placement

- **Colocate State Near Usage:** Keep transient UI state (dropdown open, hover preview, input draft) inside the leaf component; lift state only when sibling views share it; move filter/tab/pagination state to URL search params when deep-linking benefits the user.
- **Derive During Render (No Redundant `useEffect`):** In React/Vue/Svelte, compute filtered/sorted lists and totals directly during render (`useMemo` / `computed` / `$derived`) rather than syncing state A -> state B inside `useEffect` / `watch` (which causes extra render passes and stale UI flickers).
- **Separate Data Shape from Presentation:** Pass clean domain props (`status: 'healthy' | 'degraded' | 'down'`) into UI components rather than passing raw Tailwind class strings across module boundaries.
