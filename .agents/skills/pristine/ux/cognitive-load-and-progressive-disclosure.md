# Cognitive Load Budgeting & Progressive Disclosure UX

**Difficulty:** Intermediate -> Expert  
**Modality:** `[SHOULD]`  
**Related:** [research.md](research.md), [../core/decision-framework.md](../core/decision-framework.md)

---

## 1. Tesler's Law (Conservation of Complexity)

Every domain has irreducible complexity (e.g., configuring a cron schedule or database backup policy). **Your job is to absorb 80% of that complexity into smart defaults and progressive disclosure rather than dumping 28 simultaneous inputs onto the initial screen:**
1. **Tier 1 (Visible Immediately — 80% Use Case):** The `3–5` fields every user needs (`Backup frequency: Daily at 02:00 WIB`, `Retention: 30 days`, `[Enable backups]`).
2. **Tier 2 (Inline Disclosure — `<details>` / `"Advanced options"`):** Custom cron expressions, encryption KMS ARN, region replication (`20%` power-user path).
3. **Live Human-Readable Preview:** Whenever a user edits technical syntax (cron `0 2 * * 1-5`, regex, IAM policy, webhook retry backoff), render an instant plain-language translation right below the field (*"Runs at 02:00 WIB, Monday through Friday · Next run: Mon, Dec 14"*).

---

## 2. Eliminating Unnecessary Decisions (Smart Defaults)

- Pre-select the safest, most common option (`HTTPS`, `UTF-8`, user's detected timezone with visible change dropdown).
- Show **counts beside filter facets** (`Active (42)`, `Failed (3)`, `Archived (0)`) so users never click a filter only to discover an empty table!
