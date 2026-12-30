# Keyboard Navigation, Roving Tabindex & Focus Restoration

**Difficulty:** Intermediate -> Expert  
**Modality:** `[MUST]`  
**Related:** [aria-apg-widget-patterns.md](aria-apg-widget-patterns.md), [../troubleshooting/accessibility-and-focus-traps.md](../troubleshooting/accessibility-and-focus-traps.md)

---

## 1. Roving `tabindex` Pattern (Single Tab Stop Per Composite Widget)

In a toolbar of 8 buttons, a tablist of 6 tabs, or a radio group of 4 plans, pressing `Tab` should enter the group **once** (on the active item, `tabindex="0"`), press `Tab` again to move **past** the entire group to the content panel, while **Arrow keys** move between items inside the group (`tabindex="-1"` on inactive siblings):

```ts
export function moveRovingFocus(items: HTMLElement[], currentIndex: number, delta: number): number {
  const enabled = items.filter((el) => !el.hasAttribute("disabled") && el.getAttribute("aria-disabled") !== "true");
  if (enabled.length === 0) return currentIndex;
  const curEl = items[currentIndex];
  const curPos = Math.max(0, enabled.indexOf(curEl));
  const nextEl = enabled[(curPos + delta + enabled.length) % enabled.length];

  items.forEach((el) => {
    el.tabIndex = el === nextEl ? 0 : -1;
  });
  nextEl.focus();
  return items.indexOf(nextEl);
}
```

---

## 2. Two-Tone Universal `:focus-visible` Ring (Readable on Any Background!)

A single blue focus ring disappears when placed on a blue primary button over a dark header! Use a **dual-halo focus indicator** (`inner contrast gap + outer ring`) that achieves `>= 3.0:1` over both light and dark surfaces:

```css
:where(a, button, input, select, textarea, summary, [tabindex]:not([tabindex="-1"])):focus-visible {
  outline: 2px solid var(--focus-ring);
  outline-offset: 2px;
  box-shadow: 0 0 0 2px var(--bg-canvas);
}
```
