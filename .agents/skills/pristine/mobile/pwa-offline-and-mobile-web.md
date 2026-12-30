# Mobile Web Viewport Physics, Safe Areas & Offline PWA UX

**Difficulty:** Intermediate -> Expert  
**Modality:** `[SHOULD]` (`[MUST]` for mobile-first web apps)  
**Related:** [adaptive-layouts.md](adaptive-layouts.md), [../troubleshooting/mobile-touch-and-webview-quirks.md](../troubleshooting/mobile-touch-and-webview-quirks.md)

---

## 1. Dynamic Viewport Units (`svh`, `dvh`, `lvh`) & Safe Area Insets

Modern mobile browsers collapse and expand their URL bar dynamically during scroll:
- **`100svh` (Small Viewport Height):** Best for **hero sections** so nothing clips behind the expanded address bar AND the hero doesn't jump/reflow mid-scroll as the URL bar retracts!
- **`100dvh` (Dynamic Viewport Height):** Best for **fixed full-screen app shells / chat composers** (`height: 100dvh`).
- **Notch & Home Indicator Safe Areas:**
  ```html
  <meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover" />
  ```
  ```css
  .bottom-action-bar {
    padding-inline: max(16px, env(safe-area-inset-left)) max(16px, env(safe-area-inset-right));
    padding-bottom: calc(12px + env(safe-area-inset-bottom, 0px));
  }
  ```

---

## 2. Mobile Bottom Sheets vs Center Modals

On `< 640px` viewports, center modals force thumb-stretching to top-right `✕` buttons. Anchor action sheets and mobile filters to the **bottom edge** (`border-radius: 16px 16px 0 0`, `margin-bottom: 0`) with a visible drag pill + explicit `Close` / `Apply` buttons inside easy thumb reach!
