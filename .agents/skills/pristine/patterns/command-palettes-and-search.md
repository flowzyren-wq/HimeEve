# Command Palettes (`Cmd+K`), Instant Search & Faceted Discovery

**Difficulty:** Intermediate -> Expert  
**Default Modality:** `[SHOULD]` for `Operate` & `Read` workspaces  
**Related:** [../templates/components/command-palette.tsx](../templates/components/command-palette.tsx), [../accessibility/keyboard-focus-and-roving-tabindex.md](../accessibility/keyboard-focus-and-roving-tabindex.md)

---

## 1. Keyboard & Focus Architecture (`Combobox + Listbox` Inside `<dialog>`)

A command palette (`Cmd+K` / `Ctrl+K`) lets power users jump to any route, entity, or action in `< 1.5 seconds` without lifting hands from the keyboard:
1. **`[MUST]` Keep Real DOM Focus Inside the `<input role="combobox">`:**
   - Do **not** call `.focus()` on list items as the user presses `ArrowDown`—otherwise typing a 4th character drops keystrokes!
   - Instead, update `aria-activedescendant={activeOptionId}` on the `<input>` while scrolling the highlighted `[role="option"][aria-selected="true"]` into view via `el.scrollIntoView({ block: 'nearest' })`.
2. **`[MUST]` Guard Global Shortcut Listeners:**
   - Bind `Meta+k` / `Ctrl+k` at `window`, calling `e.preventDefault()` to suppress browser search bar hijack.
   - For single-key shortcuts (`/` to focus search, `c` to create issue), **always bail out immediately** if `e.target` is an `<input>`, `<textarea>`, `<select>`, or `[contenteditable="true"]`!

---

## 2. Ranking, Highlighting & Zero-Result Recovery

- **Empty Query State:** When `query === ""`, show **Recent items (`3–5`)** + **Pinned high-frequency actions** (`Create invoice`, `Switch theme`, `Invite member`)—never an empty blank box.
- **Deterministic Match Ranking:** Score candidates in strict priority tiers so results don't jump randomly:
  1. Exact title match (`100 pts`)
  2. Word-boundary prefix match (`80 pts` — `"inv"` matches `"Invoices"` above `"Archived invites"`)
  3. Substring match in title (`50 pts`)
  4. Keyword/alias match (`30 pts` — `"dark"` matches `"Toggle color theme"` via synonyms!)
  5. Subsequence fuzzy match (`15 pts`)
- **Debounce Strategy:** Local in-memory command lists (`< 1,000` items) filter **synchronously in `0ms`** (zero debounce lag!). Network entity search debounces by `150–220ms` with `AbortController` canceling superseded in-flight requests.
