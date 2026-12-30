# Design Tokens Architecture & Decision Tree

Every visual property (color, font, spacing, radius, shadow, z-index, motion curve) must route through a structured token layer. Raw magic hex codes and ad-hoc pixel guesses cause theme drift and broken dark modes.

---

## 1. The PRISTINE Token Decision Tree (Run in Phase 2 / Phase 5)

```text
Does the target repository already define tokens?
 (Check: CSS :root variables, tailwind.config.*, @theme block,
  theme.ts, Theme.kt, Color.xcassets, tokens.json, DESIGN.md)
 │
 ├── YES ──► EXTEND MODE:
 │            1. Map every new component strictly to existing semantic tokens.
 │            2. Never introduce a parallel `--my-primary` or raw `#hex` scale.
 │            3. Add a new semantic token ONLY if a genuinely missing role is needed,
 │               following the project's exact naming convention.
 │
 └── NO ───► Did the user provide brand colors/fonts/references?
              ├── YES ──► Anchor primitives to user brand assets; derive accessible
              │            light/dark semantic roles verified via contrast_checker.py.
              └── NO ───► BOOTSTRAP MODE:
                           Synthesize a clean 3-tier token block tailored to the
                           Surface Mode and Art Direction Brief.
```

---

## 2. Three-Tier Token Hierarchy

Never bind components directly to raw palette steps (`--blue-600`) in component markup; bind to **semantic roles** so theming, high-contrast modes, and brand updates require zero component edits.

### Tier 1 — Primitive Tokens (Palette & Raw Scales)
```css
:root {
  /* Neutrals (tinted subtly toward domain temperature) */
  --slate-25:  #f8fafc;
  --slate-50:  #f1f5f9;
  --slate-100: #e2e8f0;
  --slate-200: #cbd5e1;
  --slate-500: #64748b;
  --slate-600: #475569;
  --slate-800: #1e293b;
  --slate-900: #0f172a;
  --slate-950: #090d16;

  /* Domain Primary (example: Precision Emerald) */
  --emerald-50:  #ecfdf5;
  --emerald-500: #10b981;
  --emerald-600: #059669;
  --emerald-700: #047857;

  /* Spatial, Radius, Motion Scales */
  --space-1: 0.25rem; /* 4px */
  --space-2: 0.5rem;  /* 8px */
  --space-3: 0.75rem; /* 12px */
  --space-4: 1rem;    /* 16px */
  --space-6: 1.5rem;  /* 24px */
  --space-8: 2rem;    /* 32px */
  --space-12: 3rem;   /* 48px */

  --radius-xs: 4px;
  --radius-sm: 6px;
  --radius-md: 10px;
  --radius-lg: 16px;

  --ease-out-quart: cubic-bezier(0.25, 1, 0.5, 1);
  --ease-out-expo:  cubic-bezier(0.16, 1, 0.3, 1);
  --duration-fast:  140ms;
  --duration-base:  200ms;
}
```

### Tier 2 — Semantic Tokens (Surfaces, Ink, Borders, Actions, Status)
```css
:root, [data-theme="light"] {
  --bg-canvas:        var(--slate-25);
  --bg-surface:       #ffffff;
  --bg-subtle:        var(--slate-50);
  --bg-elevated:      #ffffff;

  --ink-primary:      var(--slate-900); /* 16.8:1 on white */
  --ink-secondary:    var(--slate-600); /* 7.5:1 on white  */
  --ink-muted:        #526075;          /* 6.2:1 on white, 5.8:1 on slate-25 */
  --ink-on-accent:    #ffffff;

  --border-subtle:    var(--slate-100);
  --border-strong:    var(--slate-200);
  --focus-ring:       var(--emerald-600);

  --accent-primary:   var(--emerald-700); /* >= 5.4:1 with white ink */
  --accent-hover:     #065f46;
  --accent-subtle:    var(--emerald-50);

  --shadow-sm: 0 1px 2px rgba(15, 23, 42, 0.05);
  --shadow-md: 0 4px 12px rgba(15, 23, 42, 0.07), 0 1px 2px rgba(15, 23, 42, 0.04);
}

[data-theme="dark"] {
  --bg-canvas:        var(--slate-950);
  --bg-surface:       #111726;
  --bg-subtle:        #182032;
  --bg-elevated:      #1e293b;

  --ink-primary:      #f1f5f9; /* 15.9:1 on canvas */
  --ink-secondary:    #cbd5e1; /* 11.4:1 on canvas */
  --ink-muted:        #94a3b8; /* 6.4:1 on surface */
  --ink-on-accent:    #06281e;

  --border-subtle:    rgba(255, 255, 255, 0.08);
  --border-strong:    rgba(255, 255, 255, 0.16);
  --focus-ring:       #34d399;

  --accent-primary:   #34d399; /* 10.2:1 with --ink-on-accent */
  --accent-hover:     #6ee7b7;
  --accent-subtle:    rgba(52, 211, 153, 0.12);
}
```

### Tier 3 — Component Tokens (Scoped Only Where Reusable)
Use component-level aliases (`--btn-height-md: 36px`, `--sidebar-width: 248px`, `--table-row-height: 40px`) when coordinating shared dimensions across primitives.

---

## 3. Framework Mapping Rules

- **Tailwind CSS v4:** Map semantic CSS variables inside `@theme inline { --color-canvas: var(--bg-canvas); ... }` so `bg-canvas text-ink-primary border-subtle` utilities resolve cleanly.
- **Tailwind CSS v3:** Map `colors: { canvas: 'var(--bg-canvas)', ... }` in `tailwind.config.*`.
- **Jetpack Compose:** Map to `MaterialTheme.colorScheme` (`surface`, `surfaceContainerLow`, `onSurface`, `onSurfaceVariant`, `primary`, `outlineVariant`) + custom `CompositionLocal` only for domain extensions.
- **SwiftUI:** Map to semantic Asset Catalog colors / `Color(.systemBackground)`, `Color(.secondarySystemGroupedBackground)`, `Color.primary`, `Color.secondary`.
