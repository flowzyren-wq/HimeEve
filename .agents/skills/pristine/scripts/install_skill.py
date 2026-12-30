#!/usr/bin/env python3
"""PRISTINE Cross-Agent Portable Skill Installer.

Installs PRISTINE under its normalized agentskills.io directory name (`pristine`)
across supported coding agents:
- Claude Code:  .claude/skills/pristine      (or ~/.claude/skills/pristine)
- OpenAI Codex: .agents/skills/pristine      (or ~/.agents/skills/pristine) + agents/openai.yaml
- Cursor:       .cursor/skills/pristine      (or ~/.cursor/skills/pristine) + optional .cursor/rules/pristine.mdc
- Hermes Agent: ~/.hermes/skills/ui-ux/pristine (or project .agents/skills/pristine)
- Universal:    .agents/skills/pristine      (read by Codex, Cursor, Copilot, Gemini CLI, Hermes)
"""

from __future__ import annotations

import argparse
import json
import pathlib
import shutil
import sys
from typing import Dict, List

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
SKILL_ROOT = SCRIPT_DIR.parent

sys.path.insert(0, str(SCRIPT_DIR))
from validate_skill import validate_skill_dir  # noqa: E402

EXCLUDE_DIRS = {".git", "__pycache__", "versions", ".pytest_cache"}


def resolve_destinations(target: str, scope: str, base_dir: pathlib.Path) -> List[Dict[str, object]]:
    home = pathlib.Path.home()
    root = home if scope == "personal" else base_dir.resolve()

    mapping = {
        "claude": [{"agent": "claude", "path": root / ".claude" / "skills" / "pristine", "openai_yaml": False}],
        "codex": [{"agent": "codex", "path": root / ".agents" / "skills" / "pristine", "openai_yaml": True}],
        "universal": [{"agent": "universal", "path": root / ".agents" / "skills" / "pristine", "openai_yaml": True}],
        "cursor": [{"agent": "cursor", "path": root / ".cursor" / "skills" / "pristine", "openai_yaml": False}],
        "hermes": [
            {
                "agent": "hermes",
                "path": (home / ".hermes" / "skills" / "ui-ux" / "pristine")
                if scope == "personal"
                else (root / ".agents" / "skills" / "pristine"),
                "openai_yaml": False,
            }
        ],
    }
    if target == "all":
        seen = set()
        combined = []
        for k in ("claude", "codex", "cursor", "hermes"):
            for item in mapping[k]:
                p = str(item["path"])
                if p not in seen:
                    seen.add(p)
                    combined.append(item)
                elif item["openai_yaml"]:
                    for existing in combined:
                        if str(existing["path"]) == p:
                            existing["openai_yaml"] = True
        return combined
    return mapping[target]


def copy_skill_tree(src: pathlib.Path, dst: pathlib.Path, include_openai_yaml: bool) -> None:
    if dst.is_symlink() or dst.is_file():
        dst.unlink()
    elif dst.exists():
        shutil.rmtree(dst)

    def _ignore(cur_dir: str, names: List[str]) -> List[str]:
        ignored = [n for n in names if n in EXCLUDE_DIRS]
        if cur_dir.replace("\\", "/").endswith("benchmarks/results") and "artifacts" in names:
            ignored.append("artifacts")
        return ignored

    shutil.copytree(src, dst, ignore=_ignore)
    if include_openai_yaml:
        adapter_src = src / "adapters" / "openai.yaml"
        if adapter_src.exists():
            agents_dir = dst / "agents"
            agents_dir.mkdir(parents=True, exist_ok=True)
            shutil.copy2(adapter_src, agents_dir / "openai.yaml")


def main() -> int:
    ap = argparse.ArgumentParser(description="Install PRISTINE across Claude Code, Codex, Cursor, and Hermes Agent")
    ap.add_argument(
        "--target",
        choices=["claude", "codex", "cursor", "hermes", "universal", "all"],
        default="all",
        help="Target agent environment(s)",
    )
    ap.add_argument("--scope", choices=["project", "personal"], default="project", help="Project vs home directory install")
    ap.add_argument("--project-dir", type=pathlib.Path, default=pathlib.Path.cwd(), help="Target project root")
    ap.add_argument("--dry-run", action="store_true", help="Print planned install actions without writing files")
    ap.add_argument("--json", action="store_true", help="Emit JSON result")
    args = ap.parse_args()

    plan = resolve_destinations(args.target, args.scope, args.project_dir)
    results = []
    all_valid = True

    for item in plan:
        dst = pathlib.Path(str(item["path"]))
        with_openai = bool(item["openai_yaml"])
        if args.dry_run:
            results.append({"agent": item["agent"], "destination": str(dst), "dry_run": True, "openai_yaml": with_openai})
            continue

        dst.parent.mkdir(parents=True, exist_ok=True)
        copy_skill_tree(SKILL_ROOT, dst, include_openai_yaml=with_openai)
        # Strict validation (must pass exact lowercase directory-name match `pristine`!)
        val = validate_skill_dir(dst, allow_repo_root_case=False)
        if not val["valid"]:
            all_valid = False
        results.append({
            "agent": item["agent"],
            "destination": str(dst),
            "openai_yaml": with_openai,
            "strict_spec_valid": val["valid"],
            "errors": val["errors"],
        })

    payload = {"ok": all_valid, "scope": args.scope, "installed": results}
    if args.json:
        print(json.dumps(payload, indent=2))
    else:
        for r in results:
            if r.get("dry_run"):
                print(f"[DRY-RUN] {r['agent']:9s} -> {r['destination']} (openai.yaml={r['openai_yaml']})")
            else:
                st = "PASS" if r["strict_spec_valid"] else "FAIL"
                print(f"[{st}] Installed ({r['agent']}) -> {r['destination']}")
                for err in r["errors"]:
                    print(f"  ERROR: {err}")
    return 0 if all_valid else 1


if __name__ == "__main__":
    sys.exit(main())
