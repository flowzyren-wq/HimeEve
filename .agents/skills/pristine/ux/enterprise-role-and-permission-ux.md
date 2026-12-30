# Enterprise RBAC / ABAC Permissions, Approval Flows & Audit UX

**Difficulty:** Advanced -> Expert  
**Modality:** `[OPTIONAL]` (Load for B2B SaaS, multi-tenant admin, healthcare, finance)  
**Related:** [../templates/starters/enterprise-rbac-settings.html](../templates/starters/enterprise-rbac-settings.html), [../humanizer/error-recovery-and-system-feedback.md](../humanizer/error-recovery-and-system-feedback.md)

---

## 1. Hide vs Disable-With-Reason Decision Rule

When a user with `Viewer` or `Editor` role lacks permission for an action (`Delete workspace`, `Export PII`, `Manage SSO`), should you **hide** the button or **show it disabled**?

| Scenario | Correct UX Pattern | Why |
|---|---|---|
| **Entirely separate admin subsystem** irrelevant to daily contributors (e.g., Internal Super-Admin Tenant Billing) | **Hide navigation item completely** | Avoids cluttering everyday workspace with permanently unreachable destinations. |
| **Action inside a shared screen** that the user reasonably expects to exist (e.g., *Invite teammate*, *Approve invoice*, *Edit production env var*) | **Render disabled/locked with explicit reason & recovery** (`Locked icon + "Requires Admin role · Ask Rina"` or `[Request approval]`) | Silently hiding expected buttons makes users think the app is broken or spend 10 minutes hunting through menus! |

---

## 2. Accessibility Warning on `disabled` Buttons with Tooltips (`[MUST]`)

Native HTML `<button disabled>` removes the element from the `Tab` order and suppresses mouse/focus events in several browsers—meaning **keyboard and screen-reader users can never trigger a tooltip explaining *why* the button is disabled!**
- **Correct Pattern:** Either place a visible inline helper note right beside/below the disabled control (`Requires Owner permission`), OR use **`aria-disabled="true"`** on a focusable button (`tabindex="0"`), blocking click execution in JS while keeping `:focus-visible` and `aria-describedby="lock-reason"` reachable via keyboard!
