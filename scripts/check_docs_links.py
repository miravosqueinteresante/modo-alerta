from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

LINK_RE = re.compile(r"\[[^\]]*\]\(([^)]+)\)")
EXTERNAL_RE = re.compile(r"^(https?:|mailto:)", re.IGNORECASE)


def markdown_files(root: Path) -> list[Path]:
    files: list[Path] = []
    readme = root / "README.md"
    if readme.exists():
        files.append(readme)
    docs = root / "docs"
    if docs.exists():
        files.extend(sorted(docs.rglob("*.md")))
    return files


def check_links(root: Path) -> list[str]:
    root = Path(root).resolve()
    broken: list[str] = []
    for path in markdown_files(root):
        text = path.read_text(encoding="utf-8")
        for match in LINK_RE.finditer(text):
            raw = match.group(1).strip()
            if not raw or raw.startswith("#") or EXTERNAL_RE.match(raw):
                continue
            target = raw.split("#", 1)[0].strip()
            if not target:
                continue
            resolved = (path.parent / target).resolve()
            if not resolved.exists():
                broken.append(f"{path.relative_to(root).as_posix()}: {raw}")
    return broken


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Verifica enlaces locales de README y docs")
    parser.add_argument(
        "--root",
        type=Path,
        default=Path(__file__).resolve().parents[1],
    )
    args = parser.parse_args(argv)
    broken = check_links(args.root)
    if broken:
        for item in broken:
            print(f"ERROR enlace roto: {item}", file=sys.stderr)
        return 1
    print("OK: enlaces locales válidos")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
