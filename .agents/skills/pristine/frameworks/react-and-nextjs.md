# React 19 & Next.js Production UI Engineering Blueprint

**Difficulty:** Fundamental -> Expert  
**Default Modality:** `[MUST]` when working in React / Next.js repositories  
**Related:** [../frontend/architecture.md](../frontend/architecture.md), [../accessibility/aria-apg-widget-patterns.md](../accessibility/aria-apg-widget-patterns.md), [../templates/components/dialog-modal.tsx](../templates/components/dialog-modal.tsx)

---

## 1. Fundamental: Server vs Client Component Boundaries (`RSC`)

In Next.js App Router (and React 19 Server Components), pushing `'use client'` to the top of page layouts bloats client JS bundles and delays First Contentful Paint.

### `[MUST]` Leaf-Interactive Split Rule
- Keep **route layouts, static headers, prose, data-fetching wrappers, and table shells** as **Server Components** by default.
- Mark **only interactive leaves** (`'use client'`) that call `useState`, `useRef`, `useOptimistic`, browser DOM APIs, or event listeners (`SearchFilterBar`, `SortableHeaderButton`, `ThemeToggle`, `ModalTrigger`).
- Pass server-rendered JSX into client wrappers via **`children` slots** so server subtrees stay out of the client bundle!

```tsx
// GOOD: Client drawer wrapper receives pre-rendered Server Component content via children
"use client";
import { useState, useRef, useEffect, type ReactNode } from "react";

export function InspectorDrawer({ triggerLabel, title, children }: {
  triggerLabel: string;
  title: string;
  children: ReactNode;
}) {
  const [open, setOpen] = useState(false);
  const dialogRef = useRef<HTMLDialogElement>(null);

  useEffect(() => {
    const el = dialogRef.current;
    if (!el) return;
    if (open && !el.open) el.showModal();
    if (!open && el.open) el.close();
  }, [open]);

  return (
    <>
      <button type="button" className="btn-secondary" onClick={() => setOpen(true)}>
        {triggerLabel}
      </button>
      <dialog
        ref={dialogRef}
        className="drawer-sheet"
        aria-labelledby="drawer-title"
        onClose={() => setOpen(false)}
      >
        <header className="drawer-header">
          <h2 id="drawer-title">{title}</h2>
          <button type="button" className="icon-btn" aria-label="Close panel" onClick={() => setOpen(false)}>
            ✕
          </button>
        </header>
        <div className="drawer-body">{children}</div>
      </dialog>
    </>
  );
}
```

---

## 2. Intermediate: Eliminating `useEffect` Anti-Patterns

Overusing `useEffect` causes double-renders, stale state flashes, and race conditions:
1. **`[MUST]` Never compute derived state inside `useEffect`:**
   - **Bad:** `useEffect(() => setFiltered(items.filter(...)), [items, query])` (causes an extra render with stale `filtered`!).
   - **Good:** Compute inline during render (`const filtered = useMemo(() => ..., [items, query])` or plain `const filtered = items.filter(...)` for `< 500` items).
2. **`[MUST]` Reset component state on entity switch via `key`, not `useEffect`:**
   - `<ProfileForm key={selectedUser.id} user={selectedUser} />` cleanly resets local draft state when switching users without cascading effects.
3. **`[MUST]` Use `useId()` for SSR-Safe Accessible IDs:**
   - Never use `Math.random()` or module-global counters (`let id = 0`) for `htmlFor` / `aria-describedby`—they mismatch between Node SSR and client hydration! Always call React's built-in `const id = useId()`.

---

## 3. Advanced: Zero-CLS Fonts, Images & Streaming Skeletons

- **Typography (`next/font`):** Configure `display: 'swap'` and bind CSS variables (`variable: '--font-sans'`) on `<html>` so tokens reference `var(--font-sans)` cleanly.
- **Suspense Skeleton Geometry Parity (`[SHOULD]`):** Every `<Suspense fallback={<TableSkeleton rows={10} />}>` must match the **exact outer padding, header height (`44px`), and row height (`48px`)** of the resolved component so `CLS === 0.00` when streaming finishes.
- **Optimistic Mutations (`useOptimistic` + `useActionState`):** On high-frequency toggles (bookmarking, task completion, comment posting), reflect state immediately via `useOptimistic` while rolling back cleanly with an inline `role="alert"` message if the server action returns an error.

---

## 4. Expert: Preventing Hydration Mismatches on Themes, Dates & Locale

Formatting `new Date().toLocaleTimeString()` or reading `window.innerWidth` directly inside JSX throws React Error `#418/#425` because server UTC differs from the user's `Asia/Jakarta` browser timezone:
- Render deterministic ISO/UTC or server-formatted strings with explicit timezone (`14:30 WIB`) on initial pass, OR defer client-local relative formatting (`"3m ago"`) behind a lightweight `useHydrated()` hook while keeping `<time dateTime={iso}>` present on first paint.
- For Dark/Light theme switching, inject a tiny blocking `<script>` in root `<head>` setting `document.documentElement.dataset.theme` **before** body paint, paired with `suppressHydrationWarning` on `<html>` only.
