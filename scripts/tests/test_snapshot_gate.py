import copy
from datetime import date, datetime, timedelta
from zoneinfo import ZoneInfo

import pytest

from build_snapshot import build_crisis
from snapshot_gate import GateError, assert_valid, validate_snapshot

TZ = ZoneInfo("America/Asuncion")
GEN = datetime(2026, 12, 27, 17, 30, tzinfo=TZ)


def make_valid_snapshot(locations):
    start = datetime(2026, 12, 27, 17, 0, tzinfo=TZ)
    hourly = [
        {
            "time": (start + timedelta(hours=index)).isoformat(timespec="seconds"),
            "precipitation_mm": 0.5,
            "temperature_c": 28.0,
            "precipitation_probability_pct": 40.0,
        }
        for index in range(25)
    ]
    locs = []
    for loc in locations:
        has_siag = loc["siaguapy_station"] is not None
        observed = "2026-12-27" if has_siag else "2026-12-26"
        level_source = "SIAGUAPY" if has_siag else "DMH"
        status = "desastre" if has_siag else "sin_dato"
        level_url = (
            "https://siaguapy.mades.gov.py/alertas-hidrologicas"
            if has_siag
            else "https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php"
        )
        locs.append(
            {
                "id": loc["id"],
                "name": loc["name"],
                "department": loc["department"],
                "river_name": loc["river_name"],
                "latitude": loc["latitude"],
                "longitude": loc["longitude"],
                "river": {
                    "station": loc["station"],
                    "level": {
                        "value_m": 9.17,
                        "status": status,
                        "observed_at": observed,
                        "source": level_source,
                        "source_url": level_url,
                    },
                    "trend": {
                        "change_cm": 8.0,
                        "period": "24h",
                        "observed_at": observed,
                        "source": "DMH",
                        "source_url": "https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php",
                    },
                },
                "weather": {
                    "modeled_at": "2026-12-27T17:00:00-03:00",
                    "valid_from": "2026-12-27T17:00:00-03:00",
                    "valid_until": "2026-12-28T17:00:00-03:00",
                    "temperature_c": 29.8,
                    "apparent_temperature_c": 33.1,
                    "relative_humidity_pct": 74.0,
                    "cloud_cover_pct": 88.0,
                    "precipitation_mm": 0.0,
                    "weather_code": 3,
                    "wind_speed_kmh": 11.4,
                    "condition": "cloudy",
                    "hourly": copy.deepcopy(hourly),
                    "source": "Open-Meteo",
                    "source_url": "https://open-meteo.com/",
                },
            }
        )
    return {
        "schema_version": 1,
        "generated_at": "2026-12-27T17:30:00-03:00",
        "timezone": "America/Asuncion",
        "locations": locs,
        "news": {"generated_at": "2026-12-27T17:30:00-03:00", "items": []},
    }


def test_valid_snapshot_passes(locations):
    snapshot = make_valid_snapshot(locations)
    assert validate_snapshot(snapshot, GEN) == []
    assert_valid(snapshot, GEN)


def test_siaguapy_required_for_four_locations(locations):
    snapshot = make_valid_snapshot(locations)
    asuncion = snapshot["locations"][0]
    asuncion["river"]["level"]["source"] = "DMH"
    asuncion["river"]["level"]["status"] = "sin_dato"
    errors = validate_snapshot(snapshot, GEN)
    assert any("SIAGUAPY" in error for error in errors)


def test_encarnacion_status_must_be_sin_dato(locations):
    snapshot = make_valid_snapshot(locations)
    snapshot["locations"][4]["river"]["level"]["status"] = "desastre"
    errors = validate_snapshot(snapshot, GEN)
    assert any("sin_dato" in error for error in errors)


def test_missing_trend_and_missing_weather_fail(locations):
    snapshot = make_valid_snapshot(locations)
    snapshot["locations"][0]["river"]["trend"] = None
    snapshot["locations"][1]["weather"] = None
    errors = validate_snapshot(snapshot, GEN)
    assert any("trend faltante" in error for error in errors)
    assert any("weather faltante" in error for error in errors)


def test_stale_river_date_fails(locations):
    snapshot = make_valid_snapshot(locations)
    snapshot["locations"][0]["river"]["level"]["observed_at"] = "2026-12-24"
    errors = validate_snapshot(snapshot, GEN)
    assert any("observed_at fuera de rango" in error for error in errors)


def test_weather_needs_twelve_future_hours_and_valid_window(locations):
    snapshot = make_valid_snapshot(locations)
    hourly = snapshot["locations"][0]["weather"]["hourly"]
    snapshot["locations"][0]["weather"]["hourly"] = hourly[:12]
    snapshot["locations"][1]["weather"]["valid_until"] = "2026-12-27T17:00:00-03:00"
    errors = validate_snapshot(snapshot, GEN)
    assert any("menos de 12 horas futuras" in error for error in errors)
    assert any("pronóstico vencido" in error for error in errors)


def test_invalid_schema_enum_and_nan_fail(locations):
    snapshot = make_valid_snapshot(locations)
    snapshot["schema_version"] = 2
    snapshot["locations"][0]["river"]["level"]["status"] = "inundado"
    snapshot["locations"][0]["weather"]["temperature_c"] = float("nan")
    snapshot["locations"][0]["weather"]["condition"] = "lava"
    errors = validate_snapshot(snapshot, GEN)
    assert any("schema_version" in error for error in errors)
    assert any("status inválido" in error for error in errors)
    assert any("temperature_c inválido" in error for error in errors)
    assert any("condition inválido" in error for error in errors)


def test_news_limits_urls_and_summary_rejected(locations):
    snapshot = make_valid_snapshot(locations)
    base_item = {
        "id": "a1b2c3d4e5f6",
        "title": "Crecida del río Paraguay",
        "source": "ABC Color",
        "url": "https://www.abc.com.py/nota",
        "published_at": "2026-12-27T10:00:00-03:00",
        "snippet": "Familias evacuadas.",
    }
    snapshot["news"]["items"] = [copy.deepcopy(base_item) for _ in range(9)]
    snapshot["news"]["items"][0]["url"] = "javascript:alert(1)"
    snapshot["news"]["items"][1]["url"] = "https://evil.example.com/nota"
    snapshot["news"]["items"][2]["summary"] = "resumen generado"
    errors = validate_snapshot(snapshot, GEN)
    assert any("supera 8" in error for error in errors)
    assert any("allowlist" in error for error in errors)
    assert any("summary" in error for error in errors)

    snapshot["news"]["items"] = []
    snapshot["news"] = None
    errors = validate_snapshot(snapshot, GEN)
    assert any("news faltante" in error for error in errors)


def _valid_milestones():
    return [
        {"kind": "min_historico", "value_m": -1.61, "observed_at": "2024-11-02", "source": "DMH"},
        {"kind": "ayer", "value_m": 9.09, "observed_at": "2026-12-26", "source": "DMH", "derived": True},
        {"kind": "actual", "value_m": 9.17, "observed_at": "2026-12-27", "source": "SIAGUAPY"},
        {"kind": "max_historico", "value_m": 9.50, "observed_at": "1983-06-13", "source": "DMH"},
    ]


def test_milestones_valid_are_accepted_and_absent_is_allowed(locations):
    snapshot = make_valid_snapshot(locations)
    snapshot["locations"][0]["river"]["milestones"] = _valid_milestones()
    assert validate_snapshot(snapshot, GEN) == []
    snapshot["locations"][0]["river"].pop("milestones")
    assert validate_snapshot(snapshot, GEN) == []


def test_milestones_record_conflicts_with_max_and_duplicate_kinds_fail(locations):
    snapshot = make_valid_snapshot(locations)
    bad = _valid_milestones()
    bad[2]["record"] = "max_equal"
    bad[1]["derived"] = False
    bad.append(dict(bad[0]))
    bad[0]["value_m"] = 99.0
    snapshot["locations"][0]["river"]["milestones"] = bad
    errors = validate_snapshot(snapshot, GEN)
    assert any("record" in error and "max_historico" in error for error in errors)
    assert any("derived" in error for error in errors)
    assert any("duplicado" in error for error in errors)
    assert any("value_m inválido" in error for error in errors)


def test_milestones_actual_must_match_level_and_limit_six(locations):
    snapshot = make_valid_snapshot(locations)
    milestones = _valid_milestones()
    milestones[2]["value_m"] = 1.0
    snapshot["locations"][0]["river"]["milestones"] = milestones
    errors = validate_snapshot(snapshot, GEN)
    assert any("actual" in error and "level" in error for error in errors)

    snapshot["locations"][0]["river"]["milestones"] = [
        {"kind": "ayer", "value_m": 9.0 + index, "observed_at": "2026-12-26", "source": "DMH", "derived": True}
        for index in range(7)
    ]
    errors = validate_snapshot(snapshot, GEN)
    assert any("milestones" in error for error in errors)


def test_assert_valid_raises_gate_error(locations):
    snapshot = make_valid_snapshot(locations)
    snapshot["news"] = None
    with pytest.raises(GateError):
        assert_valid(snapshot, GEN)


def _valid_crisis():
    daily = [
        {"date": (date(2026, 11, 26) + timedelta(days=index)).isoformat(), "mm": 2.0}
        for index in range(31)
    ]
    basin_rain = {
        "modeled_at": "2026-12-27T17:30:00-03:00",
        "provider": "Open-Meteo",
        "source_url": "https://open-meteo.com/",
        "label": "Lluvia modelada en cuencas aguas arriba (no es observación oficial ni alerta)",
        "basins": [
            {
                "id": "alto_paraguay",
                "name": "Cuenca alta del Río Paraguay (Pantanal)",
                "points": [
                    {"name": "Cáceres", "lat": -16.07, "lon": -57.68, "daily": daily},
                    {"name": "Corumbá", "lat": -19.01, "lon": -57.65, "daily": daily},
                ],
            }
        ],
    }
    aviso = {
        "fenomeno": "Lluvias con tormentas",
        "fecha": "2026-12-27",
        "hora": "10:00:00",
        "emitido_en": "2026-12-27T10:00:00-03:00",
        "zona": "Norte y este de la Región Oriental",
        "departamentos": "Sur de Concepción, San Pedro",
        "fuente_url": "https://www.meteorologia.gov.py/avisos",
    }
    return build_crisis(GEN, basin_rain, aviso)


def test_crisis_section_is_optional_and_valid_crisis_passes(locations):
    snapshot = make_valid_snapshot(locations)
    assert validate_snapshot(snapshot, GEN) == []
    snapshot["crisis"] = _valid_crisis()
    assert validate_snapshot(snapshot, GEN) == []


def test_thresholds_valid_and_invalid(locations):
    snapshot = make_valid_snapshot(locations)
    snapshot["locations"][0]["river"]["thresholds"] = {
        "alerta_m": 4.5, "critico_m": 5.5, "desastre_m": 8.0,
        "source": "SIAGUAPY", "source_url": "https://siaguapy.mades.gov.py/historico-datos/12/asuncion",
    }
    assert validate_snapshot(snapshot, GEN) == []
    snapshot["locations"][0]["river"]["thresholds"]["critico_m"] = 3.0
    errors = validate_snapshot(snapshot, GEN)
    assert any("thresholds" in error for error in errors)

    snapshot = make_valid_snapshot(locations)
    snapshot["locations"][4]["river"]["thresholds"] = {
        "alerta_m": 4.5, "critico_m": 5.5, "desastre_m": 8.0,
        "source": "SIAGUAPY", "source_url": "https://siaguapy.mades.gov.py/historico-datos/12/asuncion",
    }
    errors = validate_snapshot(snapshot, GEN)
    assert any("thresholds solo permitido" in error for error in errors)


def test_crisis_contacts_require_911_132_141_and_safe_dial(locations):
    snapshot = make_valid_snapshot(locations)
    crisis = _valid_crisis()
    crisis["emergency_contacts"]["items"] = [
        item for item in crisis["emergency_contacts"]["items"] if item["id"] != "141"
    ]
    snapshot["crisis"] = crisis
    errors = validate_snapshot(snapshot, GEN)
    assert any("falta 141" in error for error in errors)

    crisis = _valid_crisis()
    crisis["emergency_contacts"]["items"][0]["dial"] = "911; rm -rf"
    snapshot["crisis"] = crisis
    errors = validate_snapshot(snapshot, GEN)
    assert any("dial" in error for error in errors)


def test_crisis_shelters_reject_pii_fields_and_invented_occupancy(locations):
    snapshot = make_valid_snapshot(locations)
    crisis = _valid_crisis()
    item = crisis["shelters"]["asuncion"]["items"][0]
    item["contacto"] = "Persona 0981 000000"
    snapshot["crisis"] = crisis
    errors = validate_snapshot(snapshot, GEN)
    assert any("claves no permitidas" in error for error in errors)

    crisis = _valid_crisis()
    crisis["shelters"]["asuncion"]["items"][0]["ocupacion_actual"] = 0.75
    snapshot["crisis"] = crisis
    errors = validate_snapshot(snapshot, GEN)
    assert any("ocupacion_actual" in error for error in errors)

    crisis = _valid_crisis()
    crisis["shelters"]["valid_until"] = "not-a-date"
    snapshot["crisis"] = crisis
    errors = validate_snapshot(snapshot, GEN)
    assert any("valid_until" in error for error in errors)


def test_expired_curated_shelters_do_not_block_core_snapshot(locations):
    snapshot = make_valid_snapshot(locations)
    crisis = _valid_crisis()
    crisis["shelters"]["valid_until"] = "2026-12-27T00:00:00-03:00"
    snapshot["crisis"] = crisis
    assert validate_snapshot(snapshot, GEN) == []


def test_crisis_forecast_guidance_basin_and_aviso_validation(locations):
    snapshot = make_valid_snapshot(locations)
    crisis = _valid_crisis()
    crisis["forecast"]["estaciones"][0]["min_m"] = 10.0
    crisis["forecast"]["estaciones"][0]["max_m"] = 9.0
    crisis["guidance"]["sections"].pop("durante")
    crisis["basin_rain"]["basins"][0]["points"][0]["daily"] = crisis["basin_rain"]["basins"][0]["points"][0]["daily"][:10]
    crisis["official_alerts"]["dmh_aviso"]["emitido_en"] = "2026-12-28T10:00:00-03:00"
    snapshot["crisis"] = crisis
    errors = validate_snapshot(snapshot, GEN)
    assert any("min_m/max_m" in error for error in errors)
    assert any("guidance.sections" in error for error in errors)
    assert any("daily inválido" in error for error in errors)
    assert any("emitido_en futuro" in error for error in errors)


def test_news_allowlist_accepts_hoy_and_rejects_other_hosts(locations):
    snapshot = make_valid_snapshot(locations)
    base = {
        "id": "a1b2c3d4e5f6",
        "title": "Crecida del río Paraguay",
        "source": "HOY",
        "url": "https://www.hoy.com.py/nacionales/2026/12/28/nota",
        "published_at": "2026-12-27T10:00:00-03:00",
        "snippet": "Familias evacuadas.",
    }
    snapshot["news"]["items"] = [base]
    assert validate_snapshot(snapshot, GEN) == []
    snapshot["news"]["items"] = [{**base, "url": "https://hoy.com.py/nacionales/2026/12/28/nota"}]
    errors = validate_snapshot(snapshot, GEN)
    assert any("allowlist" in error for error in errors)


def test_new_weather_fields_are_optional_for_old_snapshots(locations):
    snapshot = make_valid_snapshot(locations)
    weather = snapshot["locations"][0]["weather"]
    for field in (
        "apparent_temperature_c",
        "relative_humidity_pct",
        "cloud_cover_pct",
        "precipitation_mm",
        "weather_code",
        "wind_speed_kmh",
    ):
        weather.pop(field)
    for entry in weather["hourly"]:
        entry.pop("precipitation_probability_pct")
    snapshot["locations"][0].pop("river_name")
    assert validate_snapshot(snapshot, GEN) == []


def test_new_weather_fields_reject_out_of_range_values(locations):
    snapshot = make_valid_snapshot(locations)
    weather = snapshot["locations"][0]["weather"]
    weather["relative_humidity_pct"] = 101.0
    weather["cloud_cover_pct"] = -1.0
    weather["precipitation_mm"] = -0.1
    weather["wind_speed_kmh"] = 301.0
    weather["weather_code"] = 3.5
    weather["hourly"][0]["precipitation_probability_pct"] = 100.1
    snapshot["locations"][1]["river_name"] = " "
    errors = validate_snapshot(snapshot, GEN)
    assert any("relative_humidity_pct" in error for error in errors)
    assert any("cloud_cover_pct" in error for error in errors)
    assert any("precipitation_mm" in error for error in errors)
    assert any("wind_speed_kmh" in error for error in errors)
    assert any("weather_code" in error for error in errors)
    assert any("precipitation_probability_pct" in error for error in errors)
    assert any("river_name" in error for error in errors)
