# UX Research, Task Prioritization & Cognitive Load

Visual polish cannot rescue an interface built around the wrong task priority. Execute lightweight, high-leverage UX framing before layout composition.

---

## 1. Jobs-to-be-Done (JTBD) Screen Framing

For every screen or component, answer three concrete questions:
1. **Triggering Situation:** *When the user opens this screen, what just happened?* (e.g., an alert fired at 2 AM; they are comparing annual vs monthly plans; they want to revoke a leaked API token in `<10` seconds).
2. **Primary Job (Top 80% Frequency):** What single action or question accounts for most visits? Place it in the **primary scan zone** with zero prerequisite clicks.
3. **Failure Mode:** What confusion, accidental click, or missing context causes users to abandon or make a costly mistake?

---

## 2. Task Priority Tiers (The 1 — 3 — Rest Rule)

Sort every element proposed for a screen into four tiers:
- **Tier 1 — Primary Focal Anchor (Max 1 per screen):** The dominant task workspace, live artifact, or primary value proposition + 1 primary CTA.
- **Tier 2 — Supporting Context (2–3 clusters):** Filters, key summary metrics (`<= 4` KPIs; `8` equal KPI cards create scan paralysis), or immediate secondary actions.
- **Tier 3 — Progressive Disclosure (On-Demand):** Advanced filters, bulk export options, rarely changed configuration, audit history -> move into expandable sections, drawers, or secondary tabs.
- **Tier 4 — Cut:** Redundant explanatory paragraphs repeating what the heading already says, decorative stock illustrations, duplicate CTAs within the same viewport.

---

## 3. Applied Cognitive Ergonomics Laws

1. **Hick's Law (Choice Restraint):** Limit top-level navigation to `4–7` items (`<= 5` on mobile bottom bars). Group settings into clear named categories of `3–6` controls rather than a flat list of `30` toggles.
2. **Fitts's Law (Target Size & Distance):** Place confirm/next actions close to the input locus; separate destructive actions (`Delete`) spatially from frequent actions (`Save`) so minor cursor slip never destroys data.
3. **Recognition Over Recall (Nielsen H6):** Show current units (`ms`, `USD`, `GB`), active filter pills with one-click `×` clear, and inline format examples (`e.g., prod-api-east`) *outside* the input placeholder so hints stay visible while typing.
4. **Anti-Duplication Rule:** Never show the same metric or status twice in the same viewport (e.g., a KPI card saying `"Total Users: 142"` directly above a table header saying `"142 Total Users"`).
