# User Flows, Onboarding & Error Recovery

Great UX is felt in transitions between steps, edge-case handling, and safe recovery from mistakes—not static happy-path mocks.

---

## 1. Entry-to-Completion Flow Principles

1. **Immediate Value Before Friction:** On `Persuade` and interactive tool surfaces, let users interact with a live sample, calculator, or preview *before* demanding account creation.
2. **Inline Editing Over Modal Interruption:** For single-field renames, status switches, or quick filter changes, edit inline rather than opening a full modal dialog. Reserve modals for focused sub-tasks requiring confirmation or blocking attention.
3. **Preserve User Input Across Steps:** Multi-step wizards, tab switches, or failed submissions must **never** wipe already-typed form fields.

---

## 2. Empty States & First-Run Onboarding

Never render a blank box or a sterile `"No data found."` message. Every empty state requires three elements:
1. **Clear Context:** What belongs here (*"No API keys created yet"* or *"No deployments match `env:staging`"*).
2. **Brief Value / Why:** One concise sentence explaining what happens once populated (for first-run empty states) or why zero rows matched (for filtered empty states).
3. **Direct Next Action:**
   - *First-run empty state:* Primary button (`Create first API key` or `Load sample dataset`).
   - *Filtered/Search empty state:* Secondary button (`Clear all filters`) that immediately restores the list.

---

## 3. Proportional Destructive Action Safety

Match friction to **reversibility**, avoiding annoying `"Are you sure?"` modals on trivial actions:

| Risk Level | Examples | UX Pattern |
|---|---|---|
| **Low (Instantly Reversible)** | Archive email, remove filter, toggle setting, delete draft row | Execute immediately + show `5–8s` **Undo toast** (`Archived item · [Undo]`). |
| **Medium (Hard to Recreate)** | Delete team member, discard unsaved multi-field form, revoke webhook | Compact confirmation dialog naming the **exact item** (`Revoke webhook "Stripe Prod"?`) + explicit red action verb (`Revoke webhook`, never vague `OK`/`Yes`). |
| **High / Irreversible Infrastructure** | Delete production database, transfer workspace ownership | Impact summary listing what will break + type-to-confirm resource slug + explicit destructive CTA. |
