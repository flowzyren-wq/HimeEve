# PRISTINE Enterprise & AI-Native UI Patterns — Module Index

**Purpose:** Production-ready architectural specifications for the complex interactive surfaces where generic AI code fails most often: dense data tables, multi-step forms, `Cmd+K` command palettes, workspace shells, collaborative editors, auth/billing flows, and streaming AI interfaces.

---

## Pattern Router

| Module | Difficulty | Modality | Load When... |
|---|---|---|---|
| [data-tables-and-grids.md](data-tables-and-grids.md) | Fundamental -> Expert | `[MUST]` (Tables) | Building sortable/filterable tables, bulk actions, sticky columns, virtualization, or responsive grids. |
| [forms-wizards-and-validation.md](forms-wizards-and-validation.md) | Fundamental -> Expert | `[MUST]` (Forms) | Building forms, multi-step wizards, OTP inputs, file dropzones, or dirty-state guards. |
| [command-palettes-and-search.md](command-palettes-and-search.md) | Intermediate -> Expert | `[SHOULD]` | Implementing `Cmd+K` / `Ctrl+K` launchers, instant search, faceted filters, or autocomplete. |
| [navigation-and-workspace-shells.md](navigation-and-workspace-shells.md) | Fundamental -> Advanced | `[MUST]` (Shells) | Designing collapsible sidebars, split panes, breadcrumbs, org switchers, or mobile nav. |
| [editors-canvases-and-collaboration.md](editors-canvases-and-collaboration.md) | Advanced -> Expert | `[OPTIONAL]` | Building undo/redo stacks, autosave indicators, inline comments, or accessible drag-and-drop. |
| [auth-billing-and-trust-flows.md](auth-billing-and-trust-flows.md) | Intermediate -> Advanced | `[MUST]` (Auth/Pay) | Designing login/passkeys, session-expiry recovery, pricing tables, checkout, or API key modals. |
| [ai-native-interfaces.md](ai-native-interfaces.md) | Intermediate -> Expert | `[MUST]` (AI UI) | Building streaming chat/agent UIs, smart scroll-lock, citation chips, tool drawers, or diff review. |

## Related Navigation
- Copy-Ready Component Code: [../templates/INDEX.md](../templates/INDEX.md)
- ARIA Keyboard State Machines: [../accessibility/aria-apg-widget-patterns.md](../accessibility/aria-apg-widget-patterns.md)
