from datetime import date, datetime, timedelta
from zoneinfo import ZoneInfo

from sources import basin_rain

TZ = ZoneInfo("America/Asuncion")
NOW = datetime(2026, 12, 28, 14, 0, tzinfo=TZ)


def _payload(days: int = 32, start: date = date(2026, 11, 27)) -> dict:
    times = [(start + timedelta(days=index)).isoformat() for index in range(days)]
    return {"daily": {"time": times, "precipitation_sum": [1.25] * days}}


def test_parse_daily_excludes_current_day_and_keeps_last_31():
    entries = basin_rain.parse_daily(_payload(), NOW.date())
    assert len(entries) == 31
    assert entries[-1] == {"date": "2026-12-27", "mm": 1.25}
    assert all(entry["date"] < "2026-12-28" for entry in entries)


def test_parse_daily_rejects_short_or_invalid_series():
    try:
        basin_rain.parse_daily(_payload(days=10), NOW.date())
    except basin_rain.BasinRainParseError:
        pass
    else:
        raise AssertionError("expected BasinRainParseError")
    payload = _payload()
    payload["daily"]["precipitation_sum"][0] = 9999
    entries = basin_rain.parse_daily(payload, NOW.date())
    assert len(entries) <= 30


def test_fetch_basin_rain_builds_two_basins_and_tolerates_one_failed_point(monkeypatch):
    calls = {"count": 0}

    def fake_fetch(session, lat, lon, generated_at, timeout=20.0):
        calls["count"] += 1
        if calls["count"] == 1:
            raise RuntimeError("timeout")
        return basin_rain.parse_daily(_payload(), generated_at.date())

    monkeypatch.setattr(basin_rain, "fetch_point_daily", fake_fetch)
    result = basin_rain.fetch_basin_rain(object(), NOW)
    assert result is not None
    assert result["provider"] == "Open-Meteo"
    assert result["modeled_at"] == "2026-12-28T14:00:00-03:00"
    assert [basin["id"] for basin in result["basins"]] == ["alto_paraguay", "alto_parana"]
    assert len(result["basins"][0]["points"]) == 2
    assert len(result["basins"][1]["points"]) == 3
    assert "no es observación oficial" in result["label"]


def test_fetch_basin_rain_returns_none_when_all_points_fail(monkeypatch):
    def always_fail(*args, **kwargs):
        raise RuntimeError("down")

    monkeypatch.setattr(basin_rain, "fetch_point_daily", always_fail)
    assert basin_rain.fetch_basin_rain(object(), NOW) is None
