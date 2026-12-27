import json

import pytest

from sources.news_rss import (
    FeedParseError,
    normalize_news_url,
    parse_feed,
    sanitize_text,
)

SOURCES = json.load(open("scripts/news_sources.json", encoding="utf-8"))["feeds"]
ABC = SOURCES[0]
LA_NACION = SOURCES[1]


def test_parse_abc_fixture_extracts_clean_items(fixtures_dir):
    xml = (fixtures_dir / "rss_abc_2026-12-27.xml").read_text(encoding="utf-8")
    items = parse_feed(xml, ABC)

    assert len(items) >= 50
    first = items[0]
    assert set(first) == {"id", "title", "source", "url", "published_at", "snippet"}
    assert len(first["id"]) == 12
    assert first["source"] == "ABC Color"
    assert first["url"].startswith("https://www.abc.com.py/")
    assert first["published_at"].endswith("-03:00")
    assert all(item["url"].startswith("https://www.abc.com.py/") for item in items)
    assert all(item["title"] and len(item["title"]) <= 200 for item in items)


def test_parse_la_nacion_fixture_upgrades_http_to_https(fixtures_dir):
    xml = (fixtures_dir / "rss_lanacion_2026-12-27.xml").read_text(encoding="utf-8")
    raw_has_http = "http://www.lanacion.com.py" in xml
    items = parse_feed(xml, LA_NACION)

    assert raw_has_http
    assert len(items) >= 50
    assert all(item["url"].startswith("https://www.lanacion.com.py/") for item in items)
    assert all(item["source"] == "La Nación" for item in items)


def test_url_allowlist_and_scheme_rules():
    allowed = {"www.abc.com.py"}
    assert normalize_news_url("https://www.abc.com.py/nota", allowed) == "https://www.abc.com.py/nota"
    assert normalize_news_url("http://www.abc.com.py/nota", allowed) == "https://www.abc.com.py/nota"
    assert normalize_news_url("javascript:alert(1)", allowed) is None
    assert normalize_news_url("file:///etc/passwd", allowed) is None
    assert normalize_news_url("data:text/html,hola", allowed) is None
    assert normalize_news_url("https://www.abc.com.py:8443/nota", allowed) is None
    assert normalize_news_url("https://user@www.abc.com.py/nota", allowed) is None
    assert normalize_news_url("https://evil.example.com/nota", allowed) is None
    assert normalize_news_url("https://www.abc.com.py/" + "a" * 2100, allowed) is None
    assert normalize_news_url(None, allowed) is None


def test_dtd_and_entities_are_rejected():
    malicious = """<?xml version="1.0"?>
    <!DOCTYPE rss [<!ENTITY xxe SYSTEM "file:///etc/passwd">]>
    <rss><channel><item><title>&xxe;</title>
    <link>https://www.abc.com.py/nota</link>
    <pubDate>Sun, 27 Dec 2026 10:00:00 +0000</pubDate>
    </item></channel></rss>"""
    with pytest.raises(FeedParseError):
        parse_feed(malicious, ABC)


def test_malformed_and_empty_xml_handling():
    with pytest.raises(FeedParseError):
        parse_feed("<rss><channel>", ABC)
    empty = """<?xml version="1.0"?><rss><channel></channel></rss>"""
    assert parse_feed(empty, ABC) == []


def test_html_control_chars_and_truncation_are_cleaned():
    cleaned = sanitize_text(
        "<script>alert(1)</script><p>Hola &amp; mundo</p>\x00\x07", 200
    )
    assert cleaned == "Hola & mundo"
    long_text = sanitize_text("a" * 250, 200)
    assert long_text is not None and len(long_text) == 200
    assert sanitize_text("   <b></b>  ", 200) is None


def test_items_without_valid_link_or_date_are_skipped():
    xml = """<?xml version="1.0"?>
    <rss><channel>
      <item><title>Sin link</title><pubDate>Sun, 27 Dec 2026 10:00:00 +0000</pubDate></item>
      <item><title>Link malo</title><link>javascript:alert(1)</link><pubDate>Sun, 27 Dec 2026 10:00:00 +0000</pubDate></item>
      <item><title>Sin fecha</title><link>https://www.abc.com.py/nota</link></item>
      <item><title>Válido</title><link>https://www.abc.com.py/ok</link><pubDate>Sun, 27 Dec 2026 10:00:00 +0000</pubDate></item>
    </channel></rss>"""
    items = parse_feed(xml, ABC)
    assert len(items) == 1
    assert items[0]["title"] == "Válido"
