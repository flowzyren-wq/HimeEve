# Zero-Dependency Semantic HTML, ES Modules & Web Components

**Difficulty:** Fundamental -> Expert  
**Default Modality:** `[SHOULD]` for standalone previews, sandboxes, and embeddable widgets  
**Related:** [../templates/components/vanilla-web-components.js](../templates/components/vanilla-web-components.js), [../frontend/implementation.md](../frontend/implementation.md)

---

## 1. Offline & Sandboxed Preview Self-Sufficiency (`[MUST]`)

In sandboxed iframe viewers (`sandbox="allow-scripts"` with zero external network access) or embedded documentation previews:
1. **Zero External CDN Dependencies:** External `<link href="https://fonts.googleapis.com/...">`, Tailwind Play CDN scripts, external Lucide/FontAwesome scripts, and `https://unsplash.com/...` image URLs fail silently in offline sandboxes!
2. **Self-Contained Craft Stack:**
   - Inline `<style>` with semantic `:root` and `[data-theme="dark"]` CSS custom properties.
   - Crisp system font stacks (`'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', system-ui, sans-serif` and `'JetBrains Mono', ui-monospace, SFMono-Regular, monospace`).
   - Embedded inline `<svg>` icons (`currentColor`) and inline SVG data visualizations or procedural CSS/SVG artwork.

---

## 2. Accessible Custom Elements Pattern

When encapsulating reusable widgets without a framework build step, author clean Custom Elements that participate natively in forms (`static formAssociated = true`) or wrap light-DOM semantic elements:

```js
class PristineTabs extends HTMLElement {
  connectedCallback() {
    this.tabs = Array.from(this.querySelectorAll('[role="tab"]'));
    this.panels = Array.from(this.querySelectorAll('[role="tabpanel"]'));
    this.addEventListener('click', (e) => {
      const tab = e.target.closest('[role="tab"]');
      if (tab) this.activate(tab, false);
    });
    this.addEventListener('keydown', (e) => this.onKeyDown(e));
  }

  activate(nextTab, moveFocus = true) {
    this.tabs.forEach((t, i) => {
      const active = t === nextTab;
      t.setAttribute('aria-selected', String(active));
      t.tabIndex = active ? 0 : -1;
      if (this.panels[i]) this.panels[i].hidden = !active;
    });
    if (moveFocus) nextTab.focus();
  }

  onKeyDown(e) {
    const idx = this.tabs.indexOf(document.activeElement);
    if (idx < 0) return;
    const rtl = getComputedStyle(this).direction === 'rtl';
    const nextKey = rtl ? 'ArrowLeft' : 'ArrowRight';
    const prevKey = rtl ? 'ArrowRight' : 'ArrowLeft';
    if (e.key === nextKey) { e.preventDefault(); this.activate(this.tabs[(idx + 1) % this.tabs.length]); }
    if (e.key === prevKey) { e.preventDefault(); this.activate(this.tabs[(idx - 1 + this.tabs.length) % this.tabs.length]); }
    if (e.key === 'Home')  { e.preventDefault(); this.activate(this.tabs[0]); }
    if (e.key === 'End')   { e.preventDefault(); this.activate(this.tabs[this.tabs.length - 1]); }
  }
}
customElements.define('pristine-tabs', PristineTabs);
```
