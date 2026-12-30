# Error Recovery, Validation & System Feedback Architecture

**Difficulty:** Intermediate -> Expert  
**Default Modality:** `[MUST]`  
**Related:** [ux-writing-and-microcopy.md](ux-writing-and-microcopy.md), [../patterns/forms-wizards-and-validation.md](../patterns/forms-wizards-and-validation.md), [../accessibility/screen-readers-and-forced-colors.md](../accessibility/screen-readers-and-forced-colors.md)

---

## 1. Fundamental: The 4-Part Humane Error Anatomy

Every error message—inline field, banner, or modal—must answer up to 4 questions in **1–2 crisp sentences**:
1. **What happened?** (`Couldn't upload 'q4-ledger.csv'`)
2. **Why did it happen?** (`the file is 42 MB, which exceeds the 25 MB limit`)
3. **Is the user's existing work safe?** (`Your 3 other attachments remain attached`)
4. **What is the exact next step?** (`Split the CSV by quarter or upload a compressed .csv.gz file.`)

### `[MUST]` Absolute Error Bans
- Never blame or scold the user (*"You entered an illegal email!"*, *"Fatal user error!"*, *"Anda salah mengisi kolom!"*).
- Never expose raw backend exceptions, SQL queries, or internal identifiers (`PrismaClientKnownRequestError`, `ECONNREFUSED 10.0.4.12:5432`, `undefined is not an object`). Provide a short, copyable correlation ID (`Ref: #ERR-94B2`) when server support may be needed.
- Never clear valid form fields when one field fails validation (**data loss on validation failure is a `P0` UX defect**).

---

## 2. Intermediate: Validation Timing (“Reward Early, Punish Late”)

Validating on every keystroke (`onChange`) while a user is typing `alex@company.com` flashes angry red *"Invalid email!"* on keystroke #1 (`"a"`). Follow the **Reward Early, Validate on Blur** state machine:

| User Interaction State | Validation Behavior (`[MUST]`) |
|---|---|
| **Initial untouched field** | Neutral border; show constraints upfront in helper text (`Min. 12 characters`). |
| **Typing inside pristine field** | **Do NOT show format errors mid-typing** (except live password-requirement checklists that check off items positively as met!). |
| **`onBlur` (leaving non-empty field)** | Run synchronous/debounced validation; if invalid, show inline error (`aria-invalid="true"`, `aria-describedby="err-id"`). |
| **Typing inside already-invalid field** | Re-validate **immediately on keystroke** and clear the red error state **the instant** the input becomes valid (*Reward Early!*). |
| **`onSubmit` with errors** | Prevent submit, show inline errors on all invalid fields, render an error summary banner if form has `> 5` fields, and **move focus (`el.focus()`) to the first invalid input**. |

```tsx
// Reference React / TypeScript Accessible Field Error Wiring
export function EmailField({ value, error, onChange, onBlur }: {
  value: string;
  error?: string;
  onChange: (v: string) => void;
  onBlur: () => void;
}) {
  const hintId = "work-email-hint";
  const errId = "work-email-error";
  const describedBy = error ? `${hintId} ${errId}` : hintId;

  return (
    <div className="field-group">
      <label htmlFor="work-email" className="field-label">Work email</label>
      <p id={hintId} className="field-hint">Invoices and tax receipts are sent to this address.</p>
      <input
        id="work-email"
        name="email"
        type="email"
        autoComplete="email"
        inputMode="email"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        onBlur={onBlur}
        aria-invalid={Boolean(error)}
        aria-describedby={describedBy}
        className={error ? "input input-error" : "input"}
      />
      {error && (
        <p id={errId} role="alert" className="field-error">
          <svg width="16" height="16" viewBox="0 0 24 24" aria-hidden="true" className="icon-inline">
            <circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" strokeWidth="2" />
            <path d="M12 8v5M12 16h.01" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
          </svg>
          <span>{error}</span>
        </p>
      )}
    </div>
  );
}
```

---

## 3. Advanced: Distributed & Edge Failure Matrix (EN + ID)

| Failure Scenario | Bad Generic Message | Humanized Recovery Pattern (EN / ID) | UI Placement |
|---|---|---|---|
| **HTTP 401 Mid-Form Session Expiry** | `401 Unauthorized — Redirecting to /login` (wipes form!) | **EN:** *"Session expired. Your unsent changes are saved in this tab—sign in via popup to finish saving."*<br>**ID:** *"Sesi berakhir. Perubahan Anda tetap tersimpan di tab ini—masuk kembali untuk menyelesaikan penyimpanan."* | Non-destructive modal / slide-over preserving DOM state |
| **HTTP 403 Insufficient Role** | `Access Denied.` | **EN:** *"Only Billing Admins can download tax invoices. Request access from Dana Kim."*<br>**ID:** *"Hanya Admin Keuangan yang dapat mengunduh faktur pajak. Ajukan akses ke Admin."* | Contextual card inside workspace shell (keep nav intact!) |
| **HTTP 409 Optimistic Concurrency Conflict** | `Conflict error saving record.` | **EN:** *"Rina updated 'Shipping Address' 12s ago while you were editing. Compare changes before overwriting."*<br>**ID:** *"Rina memperbarui 'Alamat Pengiriman' 12 dtk lalu saat Anda mengedit. Bandingkan perubahan sebelum menyimpan."* | Inline diff banner (`[Keep mine]` / `[Use Rina's]`) |
| **HTTP 429 Rate Limit** | `Too many requests.` | **EN:** *"API test limit reached (10/min). Next request available in 18s."* (live countdown)<br>**ID:** *"Batas uji API tercapai (10/menit). Dapat dicoba kembali dalam 18 dtk."* | Inline button countdown (`disabled` until `0s`) |
| **HTTP 502/504 Upstream Timeout** | `Gateway Timeout 504` | **EN:** *"Payment gateway took too long to respond. Do not submit again yet—checking payment status automatically…"*<br>**ID:** *"Gerbang pembayaran belum merespons. Jangan bayar ulang dulu—sedang memeriksa status transaksi otomatis…"* | Idempotent status poller preventing double-charge! |

---

## 4. Expert: Preventing Double-Charge & Anxiety on Financial / Mutating Errors

When a network timeout occurs during **payment, transfer, or order placement**, telling the user *"Failed! Try again"* causes duplicate charges if the backend actually committed!
- **`[MUST]` Attach a client-generated `Idempotency-Key` UUID** to every mutating submission (`POST /orders`, `POST /transfers`) and preserve that exact key across retries of the same intent.
- **`[MUST]` Distinguish Deterministic Rejection from Unknown Outcome:**
  - **Deterministic 422 (`Card declined`):** Safe to invite immediate edit/retry.
  - **Ambiguous Timeout / Network Drop after `POST`:** Transition UI to **`Verifying status…`** and poll `GET /orders?idempotency_key=...` before re-enabling the payment button.
