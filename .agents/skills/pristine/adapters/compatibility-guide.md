# Multi-Agent Portability & Compatibility Specification

PRISTINE is built on the open **Agent Skills specification (`agentskills.io`, AAIF / Linux Foundation)** so a single canonical source tree runs across **Claude Code**, **OpenAI Codex**, **Cursor**, **Hermes Agent**, **GitHub Copilot / VS Code**, and **Gemini CLI** without forking core knowledge.

---

## 1. Verified Runtime Discovery & Frontmatter Matrix (2026)

| Agent Environment | Project Skill Path | Personal / Global Skill Path | Explicit Invocation | Frontmatter Constraints & Quirks |
|---|---|---|---|---|
| **Claude Code** | `.claude/skills/pristine/SKILL.md` | `~/.claude/skills/pristine/SKILL.md` | `/pristine` (or automatic task matching) | Follows symlinks; `claude.ai` ZIP upload & `/v1/skills` API **hard-reject** any frontmatter key outside the standard 6 (`name`, `description`, `license`, `compatibility`, `metadata`, `allowed-tools`). |
| **OpenAI Codex** | `.agents/skills/pristine/SKILL.md` (walked up to repo root) | `~/.agents/skills/pristine/SKILL.md` | `$pristine` or `/skills` (plus auto-match) | Reads optional `agents/openai.yaml` (`adapters/openai.yaml` copied on install) for UI chip display name & policy. |
| **Cursor** | `.cursor/skills/pristine/SKILL.md` or `.agents/skills/pristine/SKILL.md` (also reads `.claude/skills/`) | `~/.cursor/skills/pristine/SKILL.md` or `~/.agents/skills/pristine/SKILL.md` | `/pristine` in Agent chat (or auto-match) | Only `~/.cursor/skills/` syncs to Cursor Cloud Agents; also supports `.cursor/rules/*.mdc` (`adapters/cursor-rule.mdc`). |
| **Hermes Agent** | `.agents/skills/pristine/SKILL.md` (external read-only) | `~/.hermes/skills/ui-ux/pristine/SKILL.md` (primary read-write) | `skill_view("pristine")` / `/pristine` | 3-level progressive loader (`skills_list` -> `skill_view(name)` -> `skill_view(name, path)`). GitHub/URL installs copy `SKILL.md` **plus local files explicitly linked in `SKILL.md`**. Strict spec puts tags/category under `metadata:`. |
| **VS Code Copilot & Gemini CLI** | `.agents/skills/pristine/SKILL.md` | `~/.agents/skills/pristine/SKILL.md` | `/pristine` or auto-match | `.agents/skills/` acts as universal cross-client project folder alongside `.claude/skills/`. |
| **`skills-ref` Validator (`agentskills/agentskills`)** | `<parent>/pristine/SKILL.md` | Any `pristine/` folder | `skills-ref validate ./pristine` | Parses frontmatter with **`strictyaml`** (forbids inline `[a, b]` flow arrays!), requires `name` to be lowercase `[a-z0-9-]+` (`<=64` chars) and **exactly match the installed directory name (`pristine`)**. |

---

## 2. How PRISTINE Guarantees Zero-Friction Compatibility

1. **Strict 6-Field Block-YAML Frontmatter in `SKILL.md`:**
   - Uses *only* `name`, `description`, `license`, `compatibility`, and string-valued `metadata` keys in block YAML—zero `strictyaml` flow arrays, zero non-standard top-level keys (`hooks`, `argument-hint`, `disable-model-invocation`) that break Claude API or `skills-ref`.
2. **Lowercase `pristine` Install Target (`scripts/install_skill.py`):**
   - While the repository root is named `PRISTINE/` for human clarity, `scripts/install_skill.py` installs/links it into target runtimes under the exact lowercase directory `pristine/` (matching `name: pristine`) and optionally places `adapters/openai.yaml` at `pristine/agents/openai.yaml` for Codex.
3. **Hermes-Complete Relative Link Index:**
   - Every module and script in PRISTINE is linked via clean relative Markdown links (`config/...`, `core/...`, `anti-slop/...`, etc.) inside `SKILL.md` with zero `..` traversal, ensuring Hermes `skill_view("pristine", path)` and GitHub skill installers resolve every file.
4. **Graceful Tool Degradation:**
   - Core design, UX, anti-slop, mobile, motion, and accessibility procedures are pure Markdown and require **zero external binaries**.
   - When Python 3 is available, `pristine_audit.py` and `contrast_checker.py` provide deterministic static scoring using the Python standard library alone.
   - When Playwright + Pillow/NumPy are available, `visual_qa.py` and `pixel_diff.py` unlock full headless multi-viewport screenshot verification and masked pixel diffing.
