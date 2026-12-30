# PRISTINE Cross-Agent Host Adapters — Index

**Purpose:** Configure zero-friction skill discovery, progressive disclosure, and rule activation across Claude Code, OpenAI Codex, Cursor, Windsurf, Copilot, Gemini CLI, and Hermes Agent.

---

## Host Adapter Map

| File | Target Agent Host | Installation Path | Role |
|---|---|---|---|
| [compatibility-guide.md](compatibility-guide.md) | All Agent Hosts | Reference Manual | Cross-agent frontmatter rules, directory naming (`pristine`), and progressive-disclosure behavior |
| [claude-code-guide.md](claude-code-guide.md) | Claude Code | `.claude/skills/pristine/` | Slash invocation (`/pristine`), subagent delegation, and Playwright visual QA loop |
| [openai.yaml](openai.yaml) | OpenAI Codex | `.agents/skills/pristine/agents/openai.yaml` | Implicit/explicit `$pristine` chip UI metadata and default prompt |
| [cursor-rule.mdc](cursor-rule.mdc) | Cursor IDE | `.cursor/rules/pristine.mdc` | Glob-scoped activation across `*.{html,css,tsx,jsx,vue,svelte,kt,swift,md}` |
| [hermes-metadata.yaml](hermes-metadata.yaml) | Hermes Agent | `~/.hermes/skills/ui-ux/pristine/` | Skill Hub manifest (`v2.0.0`) with zero external API keys required |

## Automated Portable Installer
- Run `python3` [../scripts/install_skill.py](../scripts/install_skill.py) `--target all --project-dir <repo>` to install and validate across all agent directories simultaneously.
