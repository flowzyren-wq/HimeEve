# Async UI State Machines, Optimistic Mutations & Error Resilience

**Domain:** `frontend` · **Difficulty:** `Fundamental -> Expert` · **Modality:** `[MUST]` for every network-backed view and form

---

## 1. Fundamental: The Mandatory 6-State Surface Matrix

- **`[MUST]`** Every data-driven view (tables, feeds, charts, search results, detail drawers) must explicitly design and test **all 6 states**—never ship happy-path-only JSX:
  1. **`Initial Loading`:** Geometry-matched skeleton (`min-height` equal to populated content so `CLS == 0.00`), delayed by `150ms` so cached `<120ms` responses never flash a skeleton!
  2. **`Empty (Zero Records)`:** Domain-specific explanation of *what lives here* + primary creation CTA (`Create first webhook`) or sample-data loader—never a blank white box or sad emoji.
  3. **`Empty (Filtered / Zero Search Matches)`:** Echo the exact active query/filters (`No invoices match "INV-904" in Archived`) + one-click `Reset filters` `<button type="button">`.
  4. **`Populated (1..N Extremes)`:** Handle 1-char names (`"Li"`), 90-char German/Indonesian compound titles (`overflow-wrap: anywhere`), `$0.00`, and `$999,999,999.00` (`tabular-nums`).
  5. **`Partial / Stale Refreshing`:** Keep existing rows visible at `100%` legibility while showing a subtle inline refresh indicator (`Refreshing…`)—never wipe populated data back to a full-page spinner during background revalidation!
  6. **`Error / Degraded`:** Preserve user inputs, state the concrete failure (`Could not load billing history — HTTP 503`), and provide an immediate `Retry` button + request trace ID if available.

---

## 2. Intermediate: Double-Submit Prevention & Idempotent Mutations

- **`[MUST]`** Guard every mutation (`POST`/`PUT`/`DELETE`) with an explicit `inFlight` lock and idempotency key so double-clicks or flaky mobile retries never create duplicate charges or records:

```tsx
async function handleChargeSubmit(e: React.FormEvent<HTMLFormElement>) {
  e.preventDefault();
  if (status === 'submitting') return; // Hard re-entrancy guard
  setStatus('submitting');
  setError(null);

  try {
    await submitPayment({ amount, idempotencyKey: attemptKeyRef.current });
    setStatus('succeeded');
  } catch (err) {
    // Keep the SAME idempotencyKey if network timed out; rotate only on 4xx validation rejection!
    if (isValidationError(err)) attemptKeyRef.current = crypto.randomUUID();
    setError(formatHumanError(err));
    setStatus('error');
  }
}
```

- **`[MUST]`** Preserve button width during `submitting` state (swap icon slot to spinner or overlay spinner while keeping label text layout box) so neighboring Cancel/Save buttons do not jump horizontally.

---

## 3. Advanced: Race-Free Search / Filter `AbortController` Pattern

- **`[MUST]`** Cancel or ignore superseded async requests when users type rapidly or switch tabs (`Tab A -> Tab B`), preventing slow earlier responses from overwriting newer UI state:

```ts
let activeController: AbortController | null = null;

export async function fetchFilteredRows(query: string) {
  activeController?.abort();
  const controller = new AbortController();
  activeController = controller;

  const res = await fetch(`/api/events?q=${encodeURIComponent(query)}`, {
    signal: controller.signal,
  });
  if (!res.ok) throw new Error(`Server returned ${res.status}`);
  return res.json();
}
```

---

## 4. Expert: Optimistic UI with Rollback & Screen-Reader Announcement

- **`[SHOULD]`** Use optimistic updates **only** for high-probability (`>99%` success), low-risk reversible actions (starring, pinning, reordering, archiving, toggling preferences). **Never** fake optimistic success on payments, destructive permanent deletions, or permission revocations!
- **`[MUST]`** When an optimistic mutation fails on the server, roll back the exact item snapshot, restore keyboard focus if needed, and announce the rollback in an `aria-live="polite"` status banner with a `Retry` action.
