# Vue 3.5+ & Nuxt 3/4 Production UI Engineering Blueprint

**Difficulty:** Fundamental -> Expert  
**Default Modality:** `[MUST]` when working in Vue / Nuxt repositories  
**Related:** [../templates/components/vue-accessible-modal.vue](../templates/components/vue-accessible-modal.vue), [../troubleshooting/hydration-ssr-and-state-bugs.md](../troubleshooting/hydration-ssr-and-state-bugs.md)

---

## 1. Fundamental: Idiomatic `<script setup lang="ts">` Architecture

- **`[MUST]` Typed Props & Emits:** Use TypeScript interface generics (`defineProps<{ items: Invoice[]; loading?: boolean }>()`, `defineEmits<{ select: [id: string] }>()`) and `defineModel<string>('query')` (Vue 3.4+) instead of verbose manual `modelValue` + `update:modelValue` boilerplate.
- **`[MUST]` Preserve Reactivity When Destructuring:** Vue 3.5 supports reactive props destructuring natively; when extracting properties from a composable or Pinia store, use `storeToRefs(store)` so reactive tracking is never silently lost!
- **`[MUST]` Unique SSR IDs (`useId()` in Vue 3.5+ / Nuxt `useId()`):** Bind `<label :for="inputId">` and `:aria-describedby="errorId"` via `useId()` to prevent SSR hydration attribute mismatches.

---

## 2. Intermediate: Accessible Overlays with `<Teleport>` & Native `<dialog>`

Rendering modals inside deeply nested card components traps them inside parent `overflow: hidden` or `transform` stacking contexts:
- Use `<Teleport to="body">` or native `<dialog ref="dialogEl">` (`useTemplateRef('dialogEl')` in Vue 3.5).
- Always pair `<Transition name="fade-scale">` with `@media (prefers-reduced-motion: reduce)` so spatial transforms collapse cleanly.

```vue
<script setup lang="ts">
import { computed, useId } from 'vue';

const props = defineProps<{
  label: string;
  hint?: string;
  error?: string;
}>();

const model = defineModel<string>({ required: true });
const baseId = useId();
const hintId = `${baseId}-hint`;
const errId = `${baseId}-err`;

const describedBy = computed(() =>
  [props.hint ? hintId : null, props.error ? errId : null].filter(Boolean).join(' ') || undefined
);
</script>

<template>
  <div class="field">
    <label :for="baseId" class="field-label">{{ label }}</label>
    <p v-if="hint" :id="hintId" class="field-hint">{{ hint }}</p>
    <input
      :id="baseId"
      v-model="model"
      class="field-input"
      :class="{ 'is-invalid': Boolean(error) }"
      :aria-invalid="Boolean(error)"
      :aria-describedby="describedBy"
    />
    <p v-if="error" :id="errId" role="alert" class="field-error">{{ error }}</p>
  </div>
</template>
```

---

## 3. Advanced: Nuxt SSR Data Fetching & Performance Hygiene

- **`[MUST]` Never call raw `$fetch()` directly in top-level `<script setup>`** during Nuxt SSR—it executes **twice** (once on server, once on client hydration)! Wrap initial page reads in `await useFetch()` or `await useAsyncData()`, reserving raw `$fetch()` strictly for client event handlers (`@submit`, `@click`).
- **`shallowRef` for Large Datasets (`[OPTIONAL]`):** When holding `10,000+` chart points or read-only table rows, store the array in `shallowRef<Row[]>([])` rather than deep `ref()` to eliminate deep Proxy traversal overhead.
