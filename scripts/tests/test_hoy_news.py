from datetime import date, datetime
from zoneinfo import ZoneInfo

from build_news import load_news_config
from sources.hoy_news import (
    HOMEPAGE_URL,
    MAX_CANDIDATES,
    fetch_hoy_items,
    parse_article_metadata,
    parse_homepage_candidates,
)
from sources.news_rss import parse_feed, select_crisis_items

TZ = ZoneInfo("America/Asuncion")
NOW = datetime(2026, 12, 28, 15, 0, tzinfo=TZ)


class _Response:
    def __init__(self, text):
        self.text = text
        self.content = text.encode("utf-8")
        self.encoding = "utf-8"

    def raise_for_status(self):
        return None


class _Session:
    def __init__(self, homepage, article):
        self.homepage = homepage
        self.article = article
        self.urls = []

    def get(self, url, headers=None, timeout=None):
        self.urls.append(url)
        return _Response(self.homepage if url == HOMEPAGE_URL else self.article)


def test_homepage_candidates_are_filtered_https_and_capped(fixtures_dir):
    html = (fixtures_dir / "hoy_homepage_2026-12-28.html").read_text(encoding="utf-8")
    config = load_news_config()
    candidates = parse_homepage_candidates(html, config["keywords"], today=date(2026, 12, 28))
    assert 1 <= len(candidates) <= MAX_CANDIDATES
    for candidate in candidates:
        assert candidate["url"].startswith("https://www.hoy.com.py/")
        assert "/2026/12/" in candidate["url"]
        assert len(candidate["title"]) >= 20
    assert any("inundaci" in candidate["title"].lower() for candidate in candidates)
    assert all("señor barriga" not in candidate["title"].lower() for candidate in candidates)


def test_article_metadata_extracts_published_time_and_snippet(fixtures_dir):
    html = (fixtures_dir / "hoy_article_2026-12-28.html").read_text(encoding="utf-8")
    published, snippet = parse_article_metadata(html)
    assert published == "2026-12-28T13:43:18-03:00"
    assert snippet and "Meteorología" in snippet


def test_fetch_hoy_items_builds_valid_news_items(fixtures_dir, monkeypatch):
    homepage = (fixtures_dir / "hoy_homepage_2026-12-28.html").read_text(encoding="utf-8")
    article = (fixtures_dir / "hoy_article_2026-12-28.html").read_text(encoding="utf-8")
    config = {**load_news_config(), "enabled": True, "allowed_hosts": ["www.hoy.com.py"]}

    class _FixedDatetime(datetime):
        @classmethod
        def now(cls, tz=None):
            return NOW

    monkeypatch.setattr("sources.hoy_news.datetime", _FixedDatetime)
    session = _Session(homepage, article)
    items = fetch_hoy_items(session, config)
    assert items
    assert all(item["source"] == "HOY" for item in items)
    assert all(item["url"].startswith("https://www.hoy.com.py/") for item in items)
    assert all(item["published_at"] == "2026-12-28T13:43:18-03:00" for item in items)
    assert session.urls[0] == HOMEPAGE_URL
    assert len(session.urls) <= 1 + MAX_CANDIDATES


def test_frozen_hoy_rss_with_trailing_cache_comment_parses_but_is_stale(fixtures_dir):
    xml = (fixtures_dir / "rss_hoy_frozen_2023.xml").read_text(encoding="utf-8")
    assert xml.split("</rss>")[-1].strip()
    items = parse_feed(xml, {"name": "HOY", "allowed_hosts": ["www.hoy.com.py"]})
    assert items
    assert all(item["published_at"].startswith("2023-") for item in items)
    config = load_news_config()
    selected = select_crisis_items(
        items, config["keywords"], config["excluded_terms"], config["excluded_paths"], now=NOW
    )
    assert selected == []
