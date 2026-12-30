# Troubleshooting Keyboard Focus Traps, Silent Live Regions & ARIA Bugs

**Difficulty:** Intermediate -> Expert  
**Modality:** `[MUST]`  
**Related:** [../accessibility/aria-apg-widget-patterns.md](../accessibility/aria-apg-widget-patterns.md), [../accessibility/screen-readers-and-forced-colors.md](../accessibility/screen-readers-and-forced-colors.md)

---

## Bug 1 — Focus Drops to `<body>` When Deleting an Item or Closing a Modal

- **Symptom:** Keyboard user presses `Delete` on row 4 (or `Escape` inside a custom modal); focus resets to `document.body`, forcing 30 `Tab` presses from the top of the page!
- **Exact Fix:**
  - **Modals / Drawers:** Save `const opener = document.activeElement as HTMLElement` on open (native `<dialog>.showModal()` handles this automatically when closed via `.close()`!), and call `opener?.focus()` after unmount if custom-built.
  - **Deleting List/Table Row `i`:** Move focus deterministically to **row `i` (the next item)**, or **row `i - 1`** if deleting the last row, or the **empty-state primary CTA** if `0` items remain!

---

## Bug 2 — `aria-live` Region Never Read by VoiceOver / NVDA

- **Root Cause:** Mounting `<div role="status" aria-live="polite">Saved!</div>` dynamically *at the exact same moment* as its text causes screen readers to ignore initial text—live regions only announce **mutations inside an already-registered container**!
- **Exact Fix:** Render `<div id="live-status" role="status" aria-live="polite" aria-atomic="true" class="sr-only"></div>` permanently in the layout shell on initial load, then inject/update its `textContent` when events occur.

---

## Bug 3 — `Blocked aria-hidden on an element because its descendant retained focus`

- **Symptom:** Chrome console warning + assistive tech freeze when closing a drawer using `aria-hidden="true"` while focus is still on the drawer's Close `<button>`.
- **Exact Fix:** Use HTML's native **`inert` attribute** (`drawerEl.inert = !isOpen`) alongside visibility/dialog APIs, AND blur/restore focus to the trigger button **before** hiding the container!
