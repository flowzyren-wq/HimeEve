# Svelte 5 (Runes) & SvelteKit Production UI Blueprint

**Difficulty:** Fundamental -> Expert  
**Default Modality:** `[MUST]` when working in Svelte / SvelteKit repositories  
**Related:** [../templates/components/svelte5-data-grid.svelte](../templates/components/svelte5-data-grid.svelte), [../motion/micro-interactions.md](../motion/micro-interactions.md)

---

## 1. Fundamental: Detect Svelte Version (`Svelte 5 Runes` vs `Svelte 4`)

**`[MUST]` Check `package.json` (`"svelte": "^5..."` vs `"^4..."`) before writing syntax:**
- **Svelte 5 (`^5.0.0`):** Use Runes (`let count = $state(0)`, `let total = $derived(...)`, `let { items, onSelect }: Props = $props()`, `{@render children?.()}` snippets, standard `onclick={...}` attributes). Do **not** mix legacy `export let`, `$:`, `<slot>`, or `createEventDispatcher` into Svelte 5 runes files!
- **Svelte 4 (`^4.0.0`):** Preserve repository consistency with `export let`, `$:`, `<slot>`, and `on:click`.

---

## 2. Intermediate: `$derived` Over `$effect` & Progressive Form Actions

- **`[MUST]` Never synchronize state inside `$effect`:** Just like React's `useEffect`, mutating `$state` inside `$effect` to compute filtered/sorted arrays causes redundant ticks. Use `$derived` or `$derived.by(() => ...)` for 100% synchronous, glitch-free derived UI state.
- **SvelteKit Progressive Enhancement (`use:enhance`):** Build mutating forms using native `<form method="POST" action="?/save" use:enhance>` so forms submit cleanly even on flaky mobile connections before JS hydration completes, while upgrading seamlessly to non-reloading inline validation states when hydrated.

---

## 3. Advanced: Reduced-Motion Safe Transitions & Reusable Actions

Svelte's built-in `fly`, `scale`, and `slide` transitions run in JavaScript via style animations and **do not automatically check `prefers-reduced-motion` unless configured**!

```ts
// Safe wrapper for Svelte transitions honoring prefers-reduced-motion
import { fly, fade, type FlyParams } from 'svelte/transition';
import { cubicOut } from 'svelte/easing';

export function safeFly(node: Element, params: FlyParams = {}) {
  const reduced = typeof window !== 'undefined'
    && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  if (reduced) {
    return fade(node, { duration: 100 });
  }
  return fly(node, {
    y: 8,
    duration: 180,
    easing: cubicOut,
    ...params,
  });
}
```
