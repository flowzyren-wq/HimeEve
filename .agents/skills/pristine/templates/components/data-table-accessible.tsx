import React, { useMemo, useState } from "react";

export interface LedgerRow {
  id: string;
  customer: string;
  date: string;
  amountCents: number;
  status: "Settled" | "Pending" | "Overdue";
}

type SortField = "date" | "amountCents" | "customer";

export function AccessibleDataTable({
  rows,
  loading = false,
  error,
  onRetry,
  onCreateFirst,
}: {
  rows: LedgerRow[];
  loading?: boolean;
  error?: string;
  onRetry?: () => void;
  onCreateFirst?: () => void;
}) {
  const [sortField, setSortField] = useState<SortField>("date");
  const [sortDir, setSortDir] = useState<"asc" | "desc">("desc");
  const [query, setQuery] = useState("");

  const toggleSort = (field: SortField) => {
    if (sortField === field) {
      setSortDir((d) => (d === "asc" ? "desc" : "asc"));
    } else {
      setSortField(field);
      setSortDir("desc");
    }
  };

  const visibleRows = useMemo(() => {
    const q = query.trim().toLowerCase();
    const filtered = q
      ? rows.filter((r) => r.customer.toLowerCase().includes(q) || r.id.toLowerCase().includes(q))
      : rows;
    return [...filtered].sort((a, b) => {
      const mul = sortDir === "asc" ? 1 : -1;
      if (sortField === "amountCents") return (a.amountCents - b.amountCents) * mul;
      return a[sortField].localeCompare(b[sortField]) * mul;
    });
  }, [rows, query, sortField, sortDir]);

  if (error) {
    return (
      <section role="alert" className="table-state-card">
        <h3>Couldn't load invoices</h3>
        <p>{error}</p>
        {onRetry && <button type="button" onClick={onRetry} className="btn-secondary">Retry loading</button>}
      </section>
    );
  }

  if (!loading && rows.length === 0) {
    return (
      <section className="table-state-card">
        <h3>No invoices yet</h3>
        <p>Create your first invoice to track customer settlement status.</p>
        {onCreateFirst && <button type="button" onClick={onCreateFirst} className="btn-primary">Create invoice</button>}
      </section>
    );
  }

  return (
    <div className="table-container">
      <div className="table-toolbar">
        <label htmlFor="ledger-filter" className="sr-only">Filter by customer or invoice ID</label>
        <input
          id="ledger-filter"
          type="search"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Filter customer or invoice ID…"
          className="input-search"
        />
        {query && (
          <button type="button" onClick={() => setQuery("")} className="btn-ghost">
            Clear filter
          </button>
        )}
      </div>

      <div className="table-scroll">
        <table className="pristine-table" aria-busy={loading}>
          <caption className="sr-only">Customer invoices ({visibleRows.length} shown)</caption>
          <thead>
            <tr>
              <th scope="col" aria-sort={sortField === "customer" ? (sortDir === "asc" ? "ascending" : "descending") : "none"}>
                <button type="button" onClick={() => toggleSort("customer")} className="th-btn">Customer</button>
              </th>
              <th scope="col" aria-sort={sortField === "date" ? (sortDir === "asc" ? "ascending" : "descending") : "none"}>
                <button type="button" onClick={() => toggleSort("date")} className="th-btn">Issued</button>
              </th>
              <th scope="col">Status</th>
              <th scope="col" className="num-col" aria-sort={sortField === "amountCents" ? (sortDir === "asc" ? "ascending" : "descending") : "none"}>
                <button type="button" onClick={() => toggleSort("amountCents")} className="th-btn th-btn--end">Amount</button>
              </th>
            </tr>
          </thead>
          <tbody>
            {visibleRows.length === 0 ? (
              <tr>
                <td colSpan={4} className="empty-filter-cell">
                  No invoices match "{query}".{" "}
                  <button type="button" onClick={() => setQuery("")} className="link-btn">Reset search</button>
                </td>
              </tr>
            ) : (
              visibleRows.map((row) => (
                <tr key={row.id}>
                  <td>
                    <span className="row-primary">{row.customer}</span>
                    <span className="row-code tabular">{row.id}</span>
                  </td>
                  <td className="tabular">{row.date}</td>
                  <td><span className={`status-pill status-${row.status.toLowerCase()}`}>{row.status}</span></td>
                  <td className="num-col tabular">${(row.amountCents / 100).toLocaleString("en-US", { minimumFractionDigits: 2 })}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
