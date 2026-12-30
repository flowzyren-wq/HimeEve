# Rich Editors, Canvases, Undo/Redo & Collaborative UX

**Difficulty:** Advanced -> Expert  
**Default Modality:** `[OPTIONAL]` (Load for builders, editors, kanban boards, whiteboards, configuration studios)  
**Related:** [../frontend/state-async-and-resilience.md](../frontend/state-async-and-resilience.md), [../accessibility/keyboard-focus-and-roving-tabindex.md](../accessibility/keyboard-focus-and-roving-tabindex.md)

---

## 1. Reversible Command History (`Cmd+Z` / `Cmd+Shift+Z`)

Any workspace where users arrange blocks, edit nodes, or tweak parameters benefits massively from local undo/redo:
- Store immutable state snapshots or invertible `{ apply, invert, label }` patches capped at `~50–100` entries.
- Coalesce rapid typing or slider drags within a `400ms` window into a **single undo step** so pressing `Cmd+Z` undoes an entire word/drag rather than `1px` increments!

---

## 2. Accessible Drag-and-Drop Parity (WCAG 2.2 SC 2.5.7 Dragging Movements)

**`[MUST]` Pointer-only drag-and-drop fails WCAG 2.2 AA (`SC 2.5.7`)!** Every sortable list, kanban card, or resizable splitter must provide a **single-pointer or keyboard equivalent**:
1. **Keyboard Reorder:** Focus drag handle `<button aria-label="Reorder task: Ship v2">` -> `Space`/`Enter` grabs item (announce via `aria-live="assertive"`: *"Grabbed Ship v2, position 2 of 5. Use Up and Down arrows to move, Space to drop, Escape to cancel."*) -> `ArrowUp`/`ArrowDown` swaps index -> `Space` commits.
2. **Single-Tap Alternative:** Include `Move up` / `Move down` / `Move to column…` inside the item's `...` context menu so switch-device and motor-impaired users never have to hold-and-drag.

---

## 3. Autosave vs Explicit Save Contract

Never mix autosave and manual *Save* buttons ambiguously on the same screen:
- **Document / Canvas Mode (Autosave):** Omit the *Save* button; display a quiet status pill in the header (`Saved` -> `Saving…` -> `Offline — saved locally`). Provide *Version History* for rollback.
- **Infrastructure / Production Config Mode (Explicit Save):** Never autosave half-typed firewall rules or live webhook URLs! Buffer edits locally, show an explicit **`Unsaved changes`** bar (`[Discard] [Save & deploy]`), and show a diff summary if high-impact.
