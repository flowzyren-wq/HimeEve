# Troubleshooting SSR Hydration, Theme FOUC & Async State Races

**Difficulty:** Intermediate -> Expert  
**Modality:** `[MUST]` for Next.js, Nuxt, SvelteKit, and async SPAs  
**Related:** [../frameworks/react-and-nextjs.md](../frameworks/react-and-nextjs.md), [../frontend/state-async-and-resilience.md](../frontend/state-async-and-resilience.md)

---

## Bug 1 — Blinding White Flash (FOUC) Before Dark Theme Loads

- **Cause:** Server HTML paints default light `:root` tokens; `useEffect` reads `localStorage.theme === 'dark'` 150ms later after JS downloads.
- **Zero-FOUC Fix:** Place this synchronous `<script>` inside `<head>` **before** stylesheets/body:
  ```html
  <script>
    (() => {
      try {
        const saved = localStorage.getItem('pristine-theme');
        const sysDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
        const theme = saved === 'dark' || saved === 'light' ? saved : (sysDark ? 'dark' : 'light');
        document.documentElement.dataset.theme = theme;
        document.documentElement.style.colorScheme = theme;
      } catch (_) {}
    })();
  </script>
  ```

---

## Bug 2 — Out-of-Order Search / Filter Responses Overwriting Newer Results

- **Symptom:** User types `"react"` quickly: request `"re"` (`450ms` slow) resolves **after** request `"react"` (`80ms` fast), overwriting the screen with stale `"re"` results!
- **Fix (`[MUST]`):** Cancel every superseded request via `AbortController` (or monotonic request counter):
  ```ts
  let activeController: AbortController | null = null;

  async function runSearch(query: string) {
    activeController?.abort();
    const controller = new AbortController();
    activeController = controller;
    try {
      const res = await fetch(`/api/items?q=${encodeURIComponent(query)}`, {
        signal: controller.signal,
      });
      const data = await res.json();
      renderResults(data);
    } catch (err) {
      if ((err as Error).name === "AbortError") return; // Expected cancellation
      renderError("Couldn't load search results. Check connection and retry.");
    }
  }
  ```

---

## Bug 3 — Invalid HTML Nesting Hydration Crashes

Browsers auto-mutate illegal DOM nesting *before* client framework hydration runs, causing catastrophic DOM tree mismatches:
- **Never put `<div>`, `<p>`, `<ul>`, or `<h3>` inside `<p>`!** (Browser forcefully closes `<p>` early.)
- **Never put `<button>` inside `<button>` or `<a>` inside `<button>`!** (For a clickable card with a secondary bookmark button inside it, use the **stretched-link pseudo-element pattern** on the card heading's `<a>`, keeping the bookmark `<button>` as a sibling with `position: relative; z-index: 2`!)
- **Never omit `<tbody>` inside `<table>`!** Browsers inject `<tbody>` automatically, breaking React/Vue virtual DOM child indices if `<tr>` is placed directly inside `<table>`.
