# Production Readiness Contract for UI Changes — PRISTINE v3.0

Use this checklist for production-facing changes. Scale depth to risk: a typo fix does not need a full release review; payment, authentication, permissions, personal data, and destructive workflows do.

## 1. Correctness and Data Integrity

- Primary action has one clear outcome and cannot submit twice accidentally.
- Pending work exposes progress; controls are disabled only when necessary and explain why.
- Retry is safe: use idempotency keys or deduplication where the operation can duplicate a write.
- Optimistic updates have rollback/reconciliation behavior; concurrent edits surface conflicts rather than silently overwriting.
- Stale data is visibly identified when it could change a decision.
- Draft/input state survives recoverable errors and navigation when expected; sensitive content is not persisted casually.
- Empty, partial, permission-denied, offline, and server-error states have useful next actions.

## 2. Security and Privacy Review

- Render untrusted text as text; avoid unsafe HTML insertion. Sanitize only with an appropriate vetted sanitizer when rich text is required.
- Avoid secrets and personal data in URLs, analytics events, client logs, error messages, screenshots, and local storage.
- Enforce authorization server-side; hidden buttons and client route guards are not access control.
- Validate inputs on the server and encode output for its context. Client validation is for usability, not trust.
- Check CSRF/XSS/open-redirect risks in the actual app architecture; do not claim security from a visual/static check alone.
- External links, embedded content, clipboard, downloads, and file uploads have explicit trust and permission behavior.
- Consent is specific, informed, and reversible where applicable; do not use dark patterns or preselected optional consent.

## 3. Accessibility and Input Modes

- Every action is reachable and operable by keyboard, with logical order and visible focus.
- Native controls are preferred. Custom widgets implement the relevant ARIA APG interaction contract and manage focus correctly.
- Names, roles, values, error associations, status updates, and modal focus behavior are checked in the accessibility tree.
- Zoom/reflow, high contrast/forced colors, reduced motion, and touch use remain functional.
- Do not communicate status by color alone; provide text/icon/shape cues as appropriate.
- Touch targets and spacing work without requiring precise gestures; pointer hover is never the only discovery mechanism.

## 4. Performance and Resilience

- Set budgets appropriate to the product and establish a baseline before claiming improvement.
- Avoid blocking the critical rendering path with unnecessary JavaScript or fonts; reserve image dimensions and use responsive assets.
- Test slow network, request failure, offline (if supported), and long-running operations.
- Cancel or ignore obsolete requests; prevent stale responses from overwriting newer UI state.
- Large lists/charts use virtualization or canvas only when measured need justifies the complexity, and retain accessible alternatives.
- Watch layout shifts, input latency, route transition, memory growth, and repeated-render hot paths.
- Degrade gracefully when optional browser APIs, storage, or connectivity are unavailable.

## 5. Release Verification Matrix

For a high-risk change, record results for:

| Dimension | Minimum check |
|---|---|
| Main task | Start-to-finish successful path with realistic data |
| Failure/recovery | Network/server/validation failure and recovery path |
| Keyboard | Tab/Shift+Tab, activation, Escape, focus restoration |
| Screen reader semantics | Accessible name/role/state and dynamic announcement spot-check |
| Viewports | Small phone, wide phone/tablet, desktop; zoom/reflow where relevant |
| Visual states | Default, hover/focus, disabled, loading, empty, error, success |
| Privacy/security | No sensitive data in URLs/logs; authorization assumptions validated by responsible service |
| Performance | Measurements or explicit not-measured note; no fabricated before/after |
| Regression | Existing routes, handlers, and surrounding feature behavior preserved |

Record browser/OS/device, viewport, test fixture, and known gaps. A screenshot proves appearance only at that state and viewport; it does not prove functionality, accessibility conformance, or security.

## 6. Severity and Ship Decision

- **Block:** Data exposure/loss, unauthorized action, core task unavailable, keyboard trap on critical workflow, destructive action without adequate protection, major misleading information.
- **Fix before broad release or document owner/date:** Important recovery, contrast, responsive, assistive-tech, or reliability defect with affected users identified.
- **Accept with rationale:** Low-impact, bounded cosmetic issue or unsupported edge case with a clear follow-up.

Never mark a release “WCAG compliant,” “secure,” or “production-ready” solely because an automated tool passes. State the scope, evidence, and limits of verification.
