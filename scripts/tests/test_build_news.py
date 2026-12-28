import json
from datetime import datetime
from zoneinfo import ZoneInfo

import pytest

from build_news import build_news_from_texts, fetch_news, load_news_config
from sources.news_rss import AllFeedsFailedError, MAX_FEED_BYTES

TZ = ZoneInfo("America/Asuncion")
NOW = datetime(2026, 12, 27, 21, 0, tzinfo=TZ)
FILES = {
    "ABC Color": "rss_abc_2026-12-27.xml",
    "La Nación": "rss_lanacion_2026-12-27.xml",
    "NPY": "rss_npy_2026-12-27.xml",
    "La Tribuna": "rss_latribuna_2026-12-27.xml",
}


def _xmls(fixtures_dir):
    return {
        name: (fixtures_dir / filename).read_text(encoding="utf-8")
        for name, filename in FILES.items()
    }


def test_build_news_with_four_real_feeds_returns_valid_items(fixtures_dir):
    config = load_news_config()
    news = build_news_from_texts(_xmls(fixtures_dir), config["feeds"], NOW, config)

    assert news["generated_at"] == "2026-12-27T21:00:00-03:00"
    items = news["items"]
    assert 0 < len(items) <= 8
    counts = {}
    for entry in items:
        assert set(entry) == {"id", "title", "source", "url", "published_at", "snippet"}
        assert "summary" not in entry
        assert len(entry["id"]) == 12
        assert entry["url"].startswith("https://")
        counts[entry["source"]] = counts.get(entry["source"], 0) + 1
    assert all(count <= 2 for count in counts.values())


def test_build_news_ids_are_stable(fixtures_dir):
    config = load_news_config()
    first = build_news_from_texts(_xmls(fixtures_dir), config["feeds"], NOW, config)
    second = build_news_from_texts(_xmls(fixtures_dir), config["feeds"], NOW, config)
    assert [entry["id"] for entry in first["items"]] == [
        entry["id"] for entry in second["items"]
    ]


def test_partial_feed_failure_still_returns_news(fixtures_dir):
    config = load_news_config()
    xmls = _xmls(fixtures_dir)
    xmls.pop("NPY")
    news = build_news_from_texts(xmls, config["feeds"], NOW, config)
    assert 0 < len(news["items"]) <= 8
    assert all(entry["source"] != "NPY" for entry in news["items"])


def test_build_news_includes_extra_hoy_items(fixtures_dir):
    config = load_news_config()
    extra = [
        {
            "id": "a1b2c3d4e5f6",
            "title": "Crecida del río Paraguay: evacúan familias en Asunción",
            "source": "HOY",
            "url": "https://www.hoy.com.py/nacionales/2026/12/27/crecida-rio-paraguay",
            "published_at": "2026-12-27T18:00:00-03:00",
            "snippet": "Familias evacuadas por la crecida.",
        }
    ]
    news = build_news_from_texts(
        _xmls(fixtures_dir), config["feeds"], NOW, config, extra_items=extra
    )
    assert any(item["source"] == "HOY" for item in news["items"])
    assert len(news["items"]) <= 8


def test_all_feeds_failing_raises():
    config = load_news_config()
    bad_xml = {
        "ABC Color": "<rss>",
        "La Nación": "<rss>",
        "NPY": "<rss>",
        "La Tribuna": "<rss>",
    }
    with pytest.raises(AllFeedsFailedError):
        build_news_from_texts(bad_xml, config["feeds"], NOW, config)
    with pytest.raises(AllFeedsFailedError):
        build_news_from_texts({}, config["feeds"], NOW, config)


class _FakeResponse:
    def __init__(self, text, status=200):
        self.text = text
        self.content = text.encode("utf-8")
        self.status_code = status

    def raise_for_status(self):
        if self.status_code >= 400:
            raise RuntimeError(f"HTTP {self.status_code}")


class _FakeSession:
    def __init__(self, responses):
        self.responses = responses

    def get(self, url, headers=None, timeout=None):
        result = self.responses[url]
        if isinstance(result, Exception):
            raise result
        return result


def test_fetch_news_tolerates_one_feed_error_and_oversize(fixtures_dir):
    config = load_news_config()
    xmls = _xmls(fixtures_dir)
    responses = {}
    for index, source in enumerate(config["feeds"]):
        if index == 0:
            responses[source["url"]] = RuntimeError("timeout")
        elif index == 1:
            responses[source["url"]] = _FakeResponse("x" * (MAX_FEED_BYTES + 1))
        else:
            responses[source["url"]] = _FakeResponse(xmls[source["name"]])
    news = fetch_news(NOW, session=_FakeSession(responses), config=config)
    assert 0 < len(news["items"]) <= 8
    assert all(entry["source"] not in {"ABC Color", "La Nación"} for entry in news["items"])
