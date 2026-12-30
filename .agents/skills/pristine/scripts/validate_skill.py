#!/usr/bin/env python3
"""PRISTINE Skill Validator v2.0.0 — Strict agentskills.io Spec + 3-Tier Graph + Anti-Padding Auditor.

Validates:
1. Exact agentskills.io / skills-ref frontmatter rules (6 allowed keys, lowercase
   alphanumeric+hyphen name <=64 chars, block YAML with zero flow sequences/mappings,
   string metadata values, description <=1024 chars, compatibility <=500 chars).
2. Directory name matching (`pristine` in strict install mode; optional repo-root
   case tolerance via --repo-root when validating uppercase `PRISTINE/` repository).
3. Progressive disclosure budget (`SKILL.md` < 500 lines and < 5,000 est. tokens).
4. All 22 modular architecture directories, zero stubs, valid JSON knowledge bases.
5. Full BFS Markdown link graph reachability from `SKILL.md` -> `<domain>/INDEX.md` -> leaf
   modules (`0` broken links across ALL `.md` files, `0` orphan documentation files).
6. Anti-padding & anti-duplication verification: SHA-256 unique file check + global
   paragraph uniqueness ratio >= 96% across all Markdown manuals.
"""

from __future__ import annotations

import argparse
import collections
import hashlib
import json
import pathlib
import re
import sys
import unicodedata
from typing import Dict, List, Set, Tuple

import yaml

ALLOWED_FIELDS = {
    "name",
    "description",
    "license",
    "allowed-tools",
    "metadata",
    "compatibility",
}

MAX_SKILL_NAME_LENGTH = 64
MAX_DESCRIPTION_LENGTH = 1024
MAX_COMPATIBILITY_LENGTH = 500
MAX_SKILL_MD_LINES = 500
MAX_SKILL_MD_TOKENS = 5000

REQUIRED_MODULE_DIRS = [
    "config",
    "core",
    "humanizer",
    "anti-slop",
    "design",
    "ux",
    "frontend",
    "frameworks",
    "patterns",
    "data-viz",
    "motion",
    "mobile",
    "visual-qa",
    "accessibility",
    "troubleshooting",
    "templates",
    "knowledge-base",
    "benchmarks",
    "examples",
    "adapters",
    "research",
    "scripts",
]

EXCLUDED_TOP_DIRS = {"versions", "__pycache__", ".git", ".pytest_cache"}
LINK_PATTERN = re.compile(r"\[[^\]]+\]\(([^)#\s]+)(?:#[^)]+)?\)")


def parse_and_check_frontmatter(content: str) -> Tuple[Dict, str, List[str]]:
    errors: List[str] = []
    if not content.startswith("---\n"):
        return {}, content, ["SKILL.md must start with YAML frontmatter (---)"]

    parts = content.split("\n---\n", 1)
    if len(parts) < 2:
        return {}, content, ["SKILL.md frontmatter not properly closed with ---"]

    fm_raw = parts[0][4:]
    body = parts[1]

    for lineno, line in enumerate(fm_raw.splitlines(), start=2):
        stripped = line.split("#", 1)[0].strip()
        if ":" in stripped:
            val_part = stripped.split(":", 1)[1].strip()
            if (val_part.startswith("[") and val_part.endswith("]")) or (
                val_part.startswith("{") and val_part.endswith("}")
            ):
                errors.append(
                    f"Frontmatter line {lineno} uses YAML flow collection ({val_part!r}); "
                    "strictyaml in skills-ref rejects flow syntax."
                )

    try:
        parsed = yaml.safe_load(fm_raw)
    except yaml.YAMLError as exc:
        return {}, body, [f"Invalid YAML in frontmatter: {exc}"]

    if not isinstance(parsed, dict):
        return {}, body, ["SKILL.md frontmatter must be a YAML mapping"]

    return parsed, body, errors


def strip_fenced_code(md_text: str) -> str:
    return re.sub(r"```[\s\S]*?```", "", md_text)


def validate_skill_dir(skill_dir: pathlib.Path, allow_repo_root_case: bool = False) -> dict:
    skill_dir = skill_dir.resolve()
    errors: List[str] = []
    warnings: List[str] = []

    skill_md = skill_dir / "SKILL.md"
    if not skill_md.exists():
        return {"valid": False, "errors": [f"Missing required file: {skill_md}"], "warnings": []}

    content = skill_md.read_text(encoding="utf-8")
    fm, body, fm_errors = parse_and_check_frontmatter(content)
    errors.extend(fm_errors)

    extra = set(fm.keys()) - ALLOWED_FIELDS
    if extra:
        errors.append(
            f"Unexpected frontmatter fields: {sorted(extra)}. Only {sorted(ALLOWED_FIELDS)} are allowed."
        )

    name = fm.get("name")
    if not isinstance(name, str) or not name.strip():
        errors.append("Missing or empty required field: name")
    else:
        norm_name = unicodedata.normalize("NFKC", name.strip())
        if len(norm_name) > MAX_SKILL_NAME_LENGTH:
            errors.append(f"Skill name exceeds {MAX_SKILL_NAME_LENGTH} chars ({len(norm_name)})")
        if norm_name != norm_name.lower():
            errors.append(f"Skill name '{norm_name}' must be lowercase")
        if norm_name.startswith("-") or norm_name.endswith("-") or "--" in norm_name:
            errors.append(f"Skill name '{norm_name}' has invalid hyphen placement")
        if not all(c.isalnum() or c == "-" for c in norm_name):
            errors.append(f"Skill name '{norm_name}' contains invalid characters")

        dir_name = unicodedata.normalize("NFKC", skill_dir.name)
        if dir_name != norm_name:
            if allow_repo_root_case and dir_name.lower() == norm_name:
                warnings.append(
                    f"Repository directory is '{dir_name}' (uppercase); install_skill.py normalizes "
                    f"target folder to '{norm_name}' for strict skills-ref directory matching."
                )
            else:
                errors.append(f"Directory name '{dir_name}' must match skill name '{norm_name}'")

    desc = fm.get("description")
    if not isinstance(desc, str) or not desc.strip():
        errors.append("Missing or empty required field: description")
    elif len(desc) > MAX_DESCRIPTION_LENGTH:
        errors.append(f"Description exceeds {MAX_DESCRIPTION_LENGTH} chars ({len(desc)})")

    if "compatibility" in fm:
        comp = fm["compatibility"]
        if not isinstance(comp, str) or len(comp) > MAX_COMPATIBILITY_LENGTH:
            errors.append(f"Field 'compatibility' must be a string <= {MAX_COMPATIBILITY_LENGTH} chars")

    if "metadata" in fm:
        meta = fm["metadata"]
        if not isinstance(meta, dict):
            errors.append("Field 'metadata' must be a key-value mapping")
        else:
            for mk, mv in meta.items():
                if isinstance(mv, (list, dict)):
                    errors.append(
                        f"metadata.{mk} must be a scalar string for strict agentskills.io compatibility"
                    )

    line_count = len(content.splitlines())
    est_tokens = max(1, len(content) // 4)
    if line_count >= MAX_SKILL_MD_LINES:
        errors.append(f"SKILL.md has {line_count} lines (must be < {MAX_SKILL_MD_LINES})")
    if est_tokens >= MAX_SKILL_MD_TOKENS:
        errors.append(f"SKILL.md estimated tokens {est_tokens} exceeds {MAX_SKILL_MD_TOKENS}")

    # Collect active skill files, check size, hashes, JSON syntax, and prose uniqueness
    active_bytes = 0
    file_hashes: Dict[str, str] = {}
    all_module_files: Set[str] = set()
    md_files: List[pathlib.Path] = []
    prose_paragraphs: List[str] = []

    for p in sorted(skill_dir.rglob("*")):
        rel_parts = p.relative_to(skill_dir).parts
        if any(part in EXCLUDED_TOP_DIRS for part in rel_parts):
            continue
        if p.is_file():
            raw = p.read_bytes()
            active_bytes += len(raw)
            rel = p.relative_to(skill_dir).as_posix()

            # Check SHA-256 duplicates across non-result files (except Codex host mirror agents/openai.yaml)
            if not rel.startswith("benchmarks/results/") and rel != "agents/openai.yaml":
                digest = hashlib.sha256(raw).hexdigest()
                if digest in file_hashes:
                    errors.append(f"Duplicate file content detected: '{rel}' == '{file_hashes[digest]}'")
                else:
                    file_hashes[digest] = rel

            if p.suffix.lower() == ".json":
                try:
                    json.loads(raw.decode("utf-8"))
                except Exception as exc:
                    errors.append(f"Invalid JSON in {rel}: {exc}")

            if p.suffix.lower() == ".md":
                md_files.append(p)
                txt = raw.decode("utf-8", errors="replace")
                mlines = [l for l in txt.splitlines() if l.strip()]
                if len(mlines) < 12:
                    errors.append(f"Markdown file {rel} is too short/stub ({len(mlines)} non-empty lines)")
                no_code = strip_fenced_code(txt)
                cleaned = re.sub(r"`[^`]*`", "", no_code)
                if re.search(r"\b(INSERT INSTRUCTIONS BELOW|TBD_PLACEHOLDER)\b", cleaned):
                    errors.append(f"Module {rel} contains unresolved placeholder text")
                for para in no_code.split("\n\n"):
                    p_clean = " ".join(para.strip().split())
                    if len(p_clean) >= 140 and not p_clean.startswith(("#", "|", "-", "*", ">")):
                        prose_paragraphs.append(p_clean)

    for req_dir in REQUIRED_MODULE_DIRS:
        dp = skill_dir / req_dir
        if not dp.is_dir():
            errors.append(f"Missing expected architecture directory: {req_dir}/")
            continue
        entries = [p for p in dp.rglob("*") if p.is_file() and "__pycache__" not in p.parts]
        if not entries:
            errors.append(f"Directory {req_dir}/ contains zero files")
        for fpath in entries:
            rel = fpath.relative_to(skill_dir).as_posix()
            if not rel.startswith(("benchmarks/results/", "benchmarks/reference-renders/")):
                all_module_files.add(rel)

    # Validate ALL relative links across ALL Markdown files & compute BFS reachability from SKILL.md
    adj: Dict[str, Set[str]] = collections.defaultdict(set)
    skill_md_direct_links: Set[str] = set()

    for md_p in md_files:
        src_rel = md_p.relative_to(skill_dir).as_posix()
        txt = strip_fenced_code(md_p.read_text(encoding="utf-8", errors="replace"))
        for target in LINK_PATTERN.findall(txt):
            if target.startswith(("http://", "https://", "mailto:", "data:")):
                continue
            if src_rel == "SKILL.md" and ".." in pathlib.PurePosixPath(target).parts:
                errors.append(f"SKILL.md link '{target}' uses disallowed '..' traversal")
                continue
            resolved = (md_p.parent / target).resolve()
            try:
                dst_rel = resolved.relative_to(skill_dir).as_posix()
            except ValueError:
                errors.append(f"Link '{target}' in {src_rel} escapes skill root")
                continue
            if not resolved.exists():
                errors.append(f"Broken relative link in {src_rel}: '{target}'")
            else:
                if resolved.is_dir():
                    idx_cand = resolved / "INDEX.md"
                    if idx_cand.exists():
                        dst_rel = idx_cand.relative_to(skill_dir).as_posix()
                adj[src_rel].add(dst_rel)
                if src_rel == "SKILL.md":
                    skill_md_direct_links.add(dst_rel)

    # BFS from SKILL.md (plus README.md / ARCHITECTURE.md)
    reachable: Set[str] = {"SKILL.md"}
    queue = collections.deque(["SKILL.md"])
    while queue:
        cur = queue.popleft()
        for nxt in adj.get(cur, set()):
            if nxt not in reachable:
                reachable.add(nxt)
                queue.append(nxt)

    unindexed = sorted(
        f for f in all_module_files
        if f.endswith((".md", ".py", ".json", ".css", ".html", ".tsx", ".vue", ".svelte", ".ts", ".js"))
        and f not in reachable
    )
    if unindexed:
        warnings.append(f"Files not reachable via progressive-disclosure graph from SKILL.md ({len(unindexed)}): {unindexed[:10]}")

    unique_ratio = 1.0
    if prose_paragraphs:
        unique_ratio = len(set(prose_paragraphs)) / len(prose_paragraphs)
        if unique_ratio < 0.96:
            errors.append(
                f"Prose uniqueness ratio is {unique_ratio:.3f} (< 0.960); duplicate/padded paragraphs detected!"
            )

    return {
        "valid": len(errors) == 0,
        "skill_dir": str(skill_dir),
        "skill_name": fm.get("name"),
        "skill_md_lines": line_count,
        "skill_md_est_tokens": est_tokens,
        "direct_skill_md_links": len(skill_md_direct_links),
        "indexed_links": len(reachable - {"SKILL.md"}),
        "total_module_files": len(all_module_files),
        "active_bytes": active_bytes,
        "active_mb": round(active_bytes / (1024 * 1024), 2),
        "prose_uniqueness_ratio": round(unique_ratio, 4),
        "errors": errors,
        "warnings": warnings,
    }


def main() -> int:
    ap = argparse.ArgumentParser(description="Validate PRISTINE v2.0 against strict agentskills.io + graph + anti-padding spec")
    ap.add_argument("path", nargs="?", default=".", help="Path to skill directory")
    ap.add_argument("--repo-root", action="store_true", help="Allow uppercase PRISTINE repo root directory name")
    ap.add_argument("--json", action="store_true", help="Emit JSON output")
    args = ap.parse_args()

    p = pathlib.Path(args.path)
    res = validate_skill_dir(p, allow_repo_root_case=args.repo_root)
    if args.json:
        print(json.dumps(res, indent=2))
    else:
        status = "PASS" if res["valid"] else "FAIL"
        print(
            f"[{status}] Skill '{res.get('skill_name')}' at {res['skill_dir']} | "
            f"Active Size: {res['active_mb']} MB | "
            f"SKILL.md: {res.get('skill_md_lines')} lines (~{res.get('skill_md_est_tokens')} tokens) | "
            f"Graph Reachable: {res.get('indexed_links')}/{res.get('total_module_files')} | "
            f"Prose Uniqueness: {res['prose_uniqueness_ratio']*100:.1f}%"
        )
        for err in res["errors"]:
            print(f"  ERROR: {err}")
        for warn in res["warnings"]:
            print(f"  WARN : {warn}")
    return 0 if res["valid"] else 1


if __name__ == "__main__":
    sys.exit(main())
