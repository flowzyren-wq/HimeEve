# Screen Readers, Live Regions & Windows High-Contrast (`forced-colors`) Engineering

**Domain:** `accessibility` · **Difficulty:** `Intermediate -> Expert` · **Modality:** `[MUST]` for assistive technology parity

---

## 1. Pre-Mounted `aria-live` Regions (Why Dynamic Injection Fails)

- **`[MUST]`** Mount `aria-live="polite"` / `role="status"` containers **in the initial DOM empty**, then populate their text content asynchronously!
  - **Root cause:** NVDA, JAWS, and VoiceOver register live-region observers when the container mounts. Dynamically inserting `<div aria-live="polite">Saved!</div>` in a single render tick frequently fails to announce anything!

```html
<!-- Mounted once at app/form initialization -->
<div id="live-announcer" role="status" aria-live="polite" aria-atomic="true" class="sr-only"></div>

<script>
  function announcePolite(message) {
    const el = document.getElementById('live-announcer');
    el.textContent = ''; // Clear first so identical consecutive messages re-announce
    requestAnimationFrame(() => { el.textContent = message; });
  }
</script>
```

---

## 2.Accessible `.sr-only` Utility (Never `display: none`!)

- **`[MUST]`** Visually hide screen-reader-only labels/announcements using clip-rect geometry—**never** `display: none`, `visibility: hidden`, or `width: 0; height: 0` (which strip elements from the accessibility tree or break virtual cursor bounds):

```css
.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip-path: inset(50%);
  white-space: nowrap;
  border: 0;
}
```

---

## 3. Safari VoiceOver `list-style: none` Semantics Quirk

- **`[SHOULD]`** Know that WebKit/Safari intentionally strips `list` semantics from `<ul style="list-style: none">` outside `<nav>` to avoid screen-reader list spam on legacy sites. When an unbulleted `<ul>` genuinely represents a semantic list (pricing tiers, steps, search results), add `role="list"` explicitly (`<ul role="list" class="clean-list">`).

---

## 4. Expert: Windows High Contrast Mode (`@media (forced-colors: active)`)

- **`[MUST]`** In Windows Contrast Themes (`forced-colors: active`), the OS strips `box-shadow` and custom `background-color` tokens!
  1. Never rely **solely** on `box-shadow` for card boundaries, modal edges, or `:focus-visible` rings—always pair focus rings with `outline: 2px solid ...` (or `outline: 2px solid transparent` so `forced-colors` paints the system highlight outline automatically!).
  2. Set `stroke="currentColor"` / `fill="currentColor"` on inline `<svg>` icons so icons automatically invert with system `ButtonText` / `CanvasText` instead of disappearing black-on-black!
  3. Custom toggle switches (`role="switch"`) whose thumb uses `background-color` must declare `forced-color-adjust: auto` with `border: 1px solid ButtonText` and `background: Highlight` when `[aria-checked="true"]` inside `@media (forced-colors: active)`.
