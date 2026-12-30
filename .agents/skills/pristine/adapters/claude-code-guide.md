# PRISTINE — Claude Code Integration & Subagent Guide

**Level:** `Fundamental -> Advanced` · **Install Path:** `.claude/skills/pristine/` (project) or `~/.claude/skills/pristine/` (personal)

---

## 1. Installation & Discovery
- **`[MUST]`** Keep the installed skill folder lowercase (`pristine`) matching `name: pristine` in `SKILL.md`.
- Install automatically via:
  ```bash
  python3 scripts/install_skill.py --target claude --scope project --project-dir /path/to/repo
  ```
- Invoke explicitly via `/pristine <task>` or allow Claude Code to trigger PRISTINE automatically whenever UI/UX, styling, frontend components, charts, mobile screens, or user-facing microcopy are edited.

## 2. Subagent Delegation Pattern (`[OPTIONAL]` for `Tier-L / Tier-XL`)
When orchestrating complex multi-screen builds in Claude Code:
1. **Architect Pass (Main Agent):** Run `python3 scripts/skill_router.py "<prompt>"`, inspect repo tokens, and lock semantic tokens (`pristine-tokens.css` or existing theme).
2. **Implementation Pass:** Author components using only the `2–6` routed modules.
3. **Verification Subagent Pass:** Execute `python3 scripts/quality_gate.py <target>` (combining `pristine_audit.py`, `humanize_audit.py`, `contrast_checker.py`, and `visual_qa.py`) and inspect rendered mobile/desktop PNGs via `Read` before completing the turn.
