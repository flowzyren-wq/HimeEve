# PRISTINE Framework Engineering Blueprints — Module Index

**Purpose:** Translate framework-agnostic UI/UX craft into idiomatic, type-safe, zero-anti-pattern production code across the target repository's actual stack.

**`[MUST]` Brownfield Stack Rule:** Always inspect `package.json` and lockfiles first ([../frontend/architecture.md](../frontend/architecture.md)). Load **only** the blueprint matching the active project's stack—never mix React idioms into Vue/Svelte or install Tailwind inside a CSS-Modules repo.

---

## Framework Router

| Module | Stack Covered | Difficulty | Modality | Load When... |
|---|---|---|---|---|
| [react-and-nextjs.md](react-and-nextjs.md) | React 18/19, Next.js App/Pages Router, TypeScript | Fundamental -> Expert | `[MUST]` (React) | Building or refactoring `.tsx`/`.jsx` components, RSC trees, hooks, or Next.js routes. |
| [vue-and-nuxt.md](vue-and-nuxt.md) | Vue 3.4/3.5+, Nuxt 3/4, Pinia, TypeScript | Fundamental -> Expert | `[MUST]` (Vue) | Working on `.vue` Single-File Components, composables, Teleport modals, or Nuxt SSR. |
| [svelte-and-sveltekit.md](svelte-and-sveltekit.md) | Svelte 5 (Runes) & Svelte 4, SvelteKit | Fundamental -> Expert | `[MUST]` (Svelte) | Working on `.svelte` components, `$state`/`$derived` runes, or SvelteKit form actions. |
| [tailwind-and-modern-css.md](tailwind-and-modern-css.md) | Tailwind CSS v3/v4, CSS Cascade Layers, Container Queries, Popover, Subgrid | Fundamental -> Expert | `[MUST]` (CSS/TW) | Authoring tokens, utility classes, responsive layouts, or modern native CSS widgets. |
| [react-native-and-expo.md](react-native-and-expo.md) | React Native, Expo Router, Reanimated 3, FlashList | Intermediate -> Expert | `[MUST]` (RN) | Building cross-platform native iOS/Android screens in React Native / Expo. |
| [vanilla-html-css-webcomponents.md](vanilla-html-css-webcomponents.md) | Semantic HTML5, ES Modules, Custom Elements, Shadow DOM | Fundamental -> Expert | `[SHOULD]` (Zero-Build) | Creating standalone prototypes, embeddable widgets, or zero-dependency web apps. |

## Related Navigation
- Copy-Ready Component Templates: [../templates/INDEX.md](../templates/INDEX.md)
- Hydration & CSS Troubleshooting: [../troubleshooting/INDEX.md](../troubleshooting/INDEX.md)
