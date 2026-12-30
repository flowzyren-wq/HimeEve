<script lang="ts">
  interface MetricRow {
    id: string;
    service: string;
    region: string;
    p95Ms: number;
    errorRate: number;
  }

  let { rows = [] }: { rows: MetricRow[] } = $props();
  let query = $state("");
  let sortBy = $state<"service" | "p95Ms" | "errorRate">("p95Ms");
  let asc = $state(false);

  let filtered = $derived.by(() => {
    const q = query.trim().toLowerCase();
    const base = q ? rows.filter((r) => r.service.toLowerCase().includes(q) || r.region.toLowerCase().includes(q)) : rows;
    return [...base].sort((a, b) => {
      const dir = asc ? 1 : -1;
      if (sortBy === "service") return a.service.localeCompare(b.service) * dir;
      return (a[sortBy] - b[sortBy]) * dir;
    });
  });

  function setSort(col: "service" | "p95Ms" | "errorRate") {
    if (sortBy === col) asc = !asc;
    else { sortBy = col; asc = false; }
  }
</script>

<section class="grid-card" aria-label="Service telemetry">
  <div class="toolbar">
    <label for="svc-search" class="sr-only">Filter service or region</label>
    <input id="svc-search" type="search" bind:value={query} placeholder="Filter service or region…" />
    {#if query}
      <button type="button" onclick={() => (query = "")}>Clear</button>
    {/if}
  </div>

  <table>
    <thead>
      <tr>
        <th scope="col" aria-sort={sortBy === "service" ? (asc ? "ascending" : "descending") : "none"}>
          <button type="button" onclick={() => setSort("service")}>Service</button>
        </th>
        <th scope="col">Region</th>
        <th scope="col" class="num" aria-sort={sortBy === "p95Ms" ? (asc ? "ascending" : "descending") : "none"}>
          <button type="button" onclick={() => setSort("p95Ms")}>P95 Latency</button>
        </th>
        <th scope="col" class="num" aria-sort={sortBy === "errorRate" ? (asc ? "ascending" : "descending") : "none"}>
          <button type="button" onclick={() => setSort("errorRate")}>Error %</button>
        </th>
      </tr>
    </thead>
    <tbody>
      {#if filtered.length === 0}
        <tr><td colspan="4">No services match "{query}".</td></tr>
      {:else}
        {#each filtered as row (row.id)}
          <tr>
            <td>{row.service}</td>
            <td>{row.region}</td>
            <td class="num tabular">{row.p95Ms} ms</td>
            <td class="num tabular">{row.errorRate.toFixed(2)}%</td>
          </tr>
        {/each}
      {/if}
    </tbody>
  </table>
</section>
