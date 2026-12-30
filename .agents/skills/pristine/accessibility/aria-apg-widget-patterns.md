# W3C ARIA Authoring Practices (APG) Widget State Machines

**Difficulty:** Intermediate -> Expert  
**Modality:** `[MUST]` when building interactive composite widgets  
**Related:** [../knowledge-base/aria-widget-contracts.json](../knowledge-base/aria-widget-contracts.json), [keyboard-focus-and-roving-tabindex.md](keyboard-focus-and-roving-tabindex.md)

---

## 1. Golden Rule: Native HTML First, Exact APG Contract Second

| Need | Prefer Native HTML | Use Custom ARIA Only When... |
|---|---|---|
| Modal / Drawer | `<dialog>` + `.showModal()` | Legacy container constraints require portal `role="dialog" aria-modal="true"`. |
| Collapsible Section | `<details><summary>` | Coordinated single-open accordion group (`<button aria-expanded aria-controls>`). |
| Single Option Select | `<select>` | Async searchable multi-tag combobox (`role="combobox"` + `role="listbox"`). |
| Action Button | `<button type="button">` | **Never** replace `<button>` with `<div role="button">`! |

---

## 2. Critical Distinctions Agents Frequently Confuse

1. **`role="menu"` vs `<nav>` Disclosure:**
   - **Site navigation dropdown** (Marketing *Products / Pricing* links): Use `<nav>` + `<button aria-expanded="false">` + `<ul><li><a href="...">`. Do **NOT** add `role="menu"` or `role="menuitem"`, which switches screen readers into desktop application-menu mode!
   - **Application action menu** (*Edit, Duplicate, Archive, Delete* on a row): Use `role="menu"` + `role="menuitem"` with `ArrowUp`/`ArrowDown` roving tabindex and `Escape` close.
2. **`aria-selected` vs `aria-pressed` vs `aria-checked`:**
   - `aria-selected`: Valid **only** on `tab`, `option`, `gridcell`, `row`, `columnheader`, `treeitem`.
   - `aria-pressed`: Valid on toggle `<button>` (`Mute`, `Bold`, `Grid view`).
   - `aria-checked`: Valid on `checkbox`, `radio`, `switch`, `menuitemcheckbox`, `menuitemradio`.
3. **Label in Name (`WCAG 2.5.3`):** If a button displays visible text `"Create project"`, never set `aria-label="New item"`—voice-control users saying *"Click Create project"* will fail to activate it! Any `aria-label` must **begin with** the exact visible text (`aria-label="Create project in Engineering workspace"`).
