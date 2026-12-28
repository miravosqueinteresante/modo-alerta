import json
from datetime import datetime
from zoneinfo import ZoneInfo

import build_snapshot
from sources.open_meteo import parse_open_meteo

TZ = ZoneInfo("America/Asuncion")
NOW = datetime(2026, 12, 27, 17, 30, tzinfo=TZ)


def _fixture(fixtures_dir, name):
    return (fixtures_dir / name).read_text(encoding="utf-8")


def _patch_success(monkeypatch, fixtures_dir):
    weather_payload = json.loads(
        _fixture(fixtures_dir, "open_meteo_asuncion_2026-12-27.json")
    )
    weather = parse_open_meteo(weather_payload)
    monkeypatch.setattr(
        build_snapshot,
        "fetch_siaguapy",
        lambda session: _fixture(fixtures_dir, "siaguapy_alertas_2026-12-27.html"),
    )
    monkeypatch.setattr(
        build_snapshot,
        "fetch_dmh",
        lambda session: _fixture(fixtures_dir, "dmh_convencional_2026-12-27.html"),
    )
    monkeypatch.setattr(
        build_snapshot,
        "fetch_sen",
        lambda session: _fixture(fixtures_dir, "sen_lluvias_2026-12-27.html"),
    )
    monkeypatch.setattr(
        build_snapshot, "fetch_weather", lambda session, lat, lon: weather
    )
    monkeypatch.setattr(
        build_snapshot,
        "_news_from_feeds",
        lambda now, session=None: {
            "generated_at": now.isoformat(timespec="seconds"),
            "items": [],
        },
    )


def test_build_creates_schema_one_with_six_locations(locations):
    generated_at = NOW
    rivers = {
        loc["id"]: {
            "station": loc["station"],
            "level": None,
            "trend": None,
        }
        for loc in locations
    }
    weather = {"asuncion": {"temperature_c": 30.0}}
    snapshot = build_snapshot.build(
        locations, rivers, weather, {"generated_at": "x", "items": []}, generated_at
    )
    assert snapshot["schema_version"] == 1
    assert snapshot["generated_at"] == "2026-12-27T17:30:00-03:00"
    assert snapshot["timezone"] == "America/Asuncion"
    assert [loc["id"] for loc in snapshot["locations"]] == [
        "asuncion",
        "concepcion",
        "villeta",
        "pilar",
        "encarnacion",
        "ciudad_del_este",
    ]
    assert snapshot["locations"][0]["weather"] == {"temperature_c": 30.0}
    assert snapshot["locations"][0]["river_name"] == "Río Paraguay"
    assert snapshot["locations"][4]["river_name"] == "Río Paraná"
    assert snapshot["locations"][5]["river_name"] == "Río Paraná"
    assert snapshot["news"] == {"generated_at": "x", "items": []}


def test_main_success_writes_out_and_fallback_atomically(
    monkeypatch, tmp_path, fixtures_dir
):
    _patch_success(monkeypatch, fixtures_dir)
    out = tmp_path / "pages" / "snapshot.json"
    fallback = tmp_path / "fallback_snapshot.json"

    exit_code = build_snapshot.main(
        ["--out", str(out), "--fallback-out", str(fallback)], now=NOW
    )

    assert exit_code == 0
    written = json.loads(out.read_text(encoding="utf-8"))
    assert written["schema_version"] == 1
    assert len(written["locations"]) == 6
    assert written["news"]["items"] == []
    for location in written["locations"]:
        assert location["river"]["milestones"], location["id"]
        weather = location["weather"]
        assert weather["weather_code"] == 3
        assert weather["relative_humidity_pct"] == 74.0
        assert weather["cloud_cover_pct"] == 88.0
        assert all(
            "precipitation_probability_pct" in entry for entry in weather["hourly"]
        )
    assert json.loads(fallback.read_text(encoding="utf-8")) == written
    assert not list(tmp_path.rglob("*.tmp"))


def test_main_failure_does_not_overwrite_existing_files(
    monkeypatch, tmp_path, fixtures_dir
):
    _patch_success(monkeypatch, fixtures_dir)

    def fail(session):
        raise RuntimeError("SIAGUAPY caído")

    monkeypatch.setattr(build_snapshot, "fetch_siaguapy", fail)
    out = tmp_path / "snapshot.json"
    fallback = tmp_path / "fallback.json"
    out.write_text("OLD-OUT", encoding="utf-8")
    fallback.write_text("OLD-FALLBACK", encoding="utf-8")

    exit_code = build_snapshot.main(
        ["--out", str(out), "--fallback-out", str(fallback)], now=NOW
    )

    assert exit_code == 1
    assert out.read_text(encoding="utf-8") == "OLD-OUT"
    assert fallback.read_text(encoding="utf-8") == "OLD-FALLBACK"
    assert not list(tmp_path.rglob("*.tmp"))


def test_main_failure_in_news_does_not_overwrite_existing_files(
    monkeypatch, tmp_path, fixtures_dir
):
    _patch_success(monkeypatch, fixtures_dir)
    out = tmp_path / "snapshot.json"
    fallback = tmp_path / "fallback.json"
    out.write_text("OLD-OUT", encoding="utf-8")
    fallback.write_text("OLD-FALLBACK", encoding="utf-8")

    def fail_news(now, session=None):
        raise RuntimeError("los 4 feeds fallaron")

    exit_code = build_snapshot.main(
        ["--out", str(out), "--fallback-out", str(fallback)],
        now=NOW,
        news_builder=fail_news,
    )

    assert exit_code == 1
    assert out.read_text(encoding="utf-8") == "OLD-OUT"
    assert fallback.read_text(encoding="utf-8") == "OLD-FALLBACK"


def test_main_success_with_news_items(monkeypatch, tmp_path, fixtures_dir):
    _patch_success(monkeypatch, fixtures_dir)
    out = tmp_path / "snapshot.json"

    def news_builder(now, session=None):
        return {
            "generated_at": now.isoformat(timespec="seconds"),
            "items": [
                {
                    "id": "a1b2c3d4e5f6",
                    "title": "Crecida del río Paraguay afecta a Asunción",
                    "source": "ABC Color",
                    "url": "https://www.abc.com.py/nota",
                    "published_at": "2026-12-27T10:00:00-03:00",
                    "snippet": "Familias evacuadas.",
                }
            ],
        }

    exit_code = build_snapshot.main(
        ["--out", str(out)], now=NOW, news_builder=news_builder
    )

    assert exit_code == 0
    written = json.loads(out.read_text(encoding="utf-8"))
    assert len(written["news"]["items"]) == 1
    assert written["news"]["items"][0]["url"] == "https://www.abc.com.py/nota"


def test_main_does_not_touch_fallback_without_flag(
    monkeypatch, tmp_path, fixtures_dir
):
    _patch_success(monkeypatch, fixtures_dir)
    out = tmp_path / "snapshot.json"
    fallback = tmp_path / "fallback.json"
    fallback.write_text("KEEP-ME", encoding="utf-8")

    exit_code = build_snapshot.main(["--out", str(out)], now=NOW)

    assert exit_code == 0
    assert out.exists()
    assert fallback.read_text(encoding="utf-8") == "KEEP-ME"
