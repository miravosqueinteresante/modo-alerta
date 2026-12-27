import json

import pytest

from sources.open_meteo import SourceParseError, parse_open_meteo, weather_code_to_condition


def test_parse_fixture_returns_hourly_series_with_offset(fixtures_dir):
    payload = json.loads(
        (fixtures_dir / "open_meteo_asuncion_2026-12-27.json").read_text(encoding="utf-8")
    )
    weather = parse_open_meteo(payload)

    assert weather["source"] == "Open-Meteo"
    assert weather["source_url"].startswith("https://open-meteo.com")
    assert "observed_at" not in weather
    assert weather["modeled_at"] == "2026-12-27T17:30:00-03:00"
    assert weather["temperature_c"] == 29.3
    assert weather["condition"] == "cloudy"
    assert len(weather["hourly"]) >= 12
    assert all(entry["time"].endswith("-03:00") for entry in weather["hourly"])
    assert weather["valid_from"] == weather["hourly"][0]["time"]
    assert weather["valid_until"] == weather["hourly"][-1]["time"]
    for entry in weather["hourly"]:
        assert isinstance(entry["precipitation_mm"], float)
        assert isinstance(entry["temperature_c"], float)


def test_weather_code_mapping():
    assert weather_code_to_condition(0) == "clear"
    assert weather_code_to_condition(1) == "clear"
    assert weather_code_to_condition(2) == "cloudy"
    assert weather_code_to_condition(45) == "cloudy"
    assert weather_code_to_condition(51) == "rain"
    assert weather_code_to_condition(61) == "rain"
    assert weather_code_to_condition(82) == "rain"
    assert weather_code_to_condition(95) == "storm"
    assert weather_code_to_condition(999) == "unknown"


def test_incomplete_payload_raises():
    with pytest.raises(SourceParseError):
        parse_open_meteo({"current": {"time": "2026-12-27T17:00"}})
