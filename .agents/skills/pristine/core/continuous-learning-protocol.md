# Continuous Learning from User Feedback & Validated Experience

**Difficulty:** Advanced  
**Default Modality:** `[OPTIONAL]` (Activate when user provides corrective feedback or a new empirical edge case is verified)  
**Executable Manager:** [../scripts/knowledge_learner.py](../scripts/knowledge_learner.py)  
**Validated Store:** [../knowledge-base/learned-patterns/validated-lessons.json](../knowledge-base/learned-patterns/validated-lessons.json)

---

## 1. Safe Knowledge Evolution Architecture

An AI Agent skill becomes brittle if unverified guesses overwrite core engineering manuals, yet stagnates if real-world lessons are forgotten. PRISTINE solves this with **Isolated Two-Phase Validated Learning**:

1. **Core Modules Remain Protected:** Foundational files (`SKILL.md`, `config/quality-thresholds.md`, `accessibility/`) are never silently mutated mid-task.
2. **Candidate Lessons Enter Staging First (`stage`):** When user feedback or browser QA reveals a reusable insight (e.g., a regional payment UX convention, a browser rendering quirk, or a framework hydration trap), stage it via `knowledge_learner.py stage`.
3. **Automated Safety & Deduplication Ratchet:**
   - Rejects any rule attempting to weaken WCAG contrast (`< 4.5:1`), remove `:focus-visible`, ignore `prefers-reduced-motion`, fabricate social proof, or weaken security boundaries.
   - Rejects duplicate rules (`> 0.72` Jaccard token overlap with existing lessons).
   - Requires concrete provenance/evidence (`>= 15` chars) and actionable `When / Why / How` phrasing (`>= 30` chars).
4. **Promotion to Validated Store (`promote`):** Only verified staged candidates are promoted to `validated-lessons.json`.

---

## 2. CLI Workflow for Recording Validated Feedback

```bash
# 1. Stage a newly verified lesson from user feedback or QA
python3 scripts/knowledge_learner.py stage   --domain "indonesian-fintech"   --modality "SHOULD"   --title "Keep Rp symbol attached via non-breaking space on narrow 320px cards"   --rule "Format IDR currency with Rp\u00A01.250.000 or white-space: nowrap so 'Rp' never wraps onto a separate line above the digits."   --evidence "Verified on 320x568 mobile checkout card inspection."

# 2. Promote verified staged candidate (using returned ID, e.g., LRN-A1B2C3)
python3 scripts/knowledge_learner.py promote --id LRN-A1B2C3

# 3. Query existing validated lessons before tackling similar domains
python3 scripts/knowledge_learner.py query "fintech"
```
