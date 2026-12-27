import re
from pathlib import Path

EMAIL_RE = re.compile(r"[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}")
WINDOWS_USER_PATH_RE = re.compile(
    r"C:[\\/]+Users[\\/]+(?!<usuario>)[^\\/\s`\"']+", re.IGNORECASE
)
FIXTURES_DIR = Path(__file__).resolve().parent / "fixtures"
REPO_ROOT = Path(__file__).resolve().parents[2]


def test_fixture_emails_are_redacted():
    checked = 0
    for path in sorted(FIXTURES_DIR.iterdir()):
        if path.suffix.lower() not in {".xml", ".html", ".json"}:
            continue
        checked += 1
        text = path.read_text(encoding="utf-8", errors="replace")
        for email in EMAIL_RE.findall(text):
            assert email.endswith(".invalid"), f"correo sin redactar en {path.name}: {email}"
    assert checked > 0


def test_docs_do_not_expose_local_windows_user_paths():
    files = [REPO_ROOT / "README.md", *(REPO_ROOT / "docs").rglob("*.md")]
    for path in files:
        text = path.read_text(encoding="utf-8")
        assert not WINDOWS_USER_PATH_RE.search(text), f"ruta local en {path}"
