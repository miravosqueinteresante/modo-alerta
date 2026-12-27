from pathlib import Path

from check_docs_links import check_links


def test_detects_broken_relative_links_and_ignores_external(tmp_path):
    docs = tmp_path / "docs"
    docs.mkdir()
    (docs / "ok.md").write_text("# OK\n", encoding="utf-8")
    (tmp_path / "README.md").write_text(
        "[ok](docs/ok.md) [web](https://example.com) [anchor](#seccion)\n",
        encoding="utf-8",
    )
    assert check_links(tmp_path) == []

    (docs / "guide.md").write_text(
        "[roto](missing.md) [ok](../README.md#seccion)\n",
        encoding="utf-8",
    )
    broken = check_links(tmp_path)
    assert broken == ["docs/guide.md: missing.md"]


def test_repository_docs_have_no_broken_local_links():
    root = Path(__file__).resolve().parents[2]
    assert check_links(root) == []
