from datetime import date

from sources.dmh import DMH_URL
from sources.river_merge import build_all_rivers, build_river
from sources.sen_rios import SEN_URL
from sources.siaguapy import SIAGUAPY_URL


def siag(station, value, status, observed="2026-12-27"):
    return {
        "station": station,
        "value_m": value,
        "status": status,
        "observed_at": observed,
        "source": "SIAGUAPY",
        "source_url": SIAGUAPY_URL,
    }


def dmh(station, value, change, observed="2026-12-27", min_hist=None, max_hist=None):
    return {
        "station": station,
        "value_m": value,
        "change_cm": change,
        "observed_at": observed,
        "source": "DMH",
        "source_url": DMH_URL,
        "min_historical": min_hist,
        "max_historical": max_hist,
    }


def history(value, observed):
    return {"value_m": value, "observed_at": observed}


def milestones_by_kind(river):
    return {entry["kind"]: entry for entry in river["milestones"]}


def sen(station, value, change, observed="2026-12-27"):
    return {
        "station": station,
        "value_m": value,
        "change_cm": change,
        "observed_at": observed,
        "source": "SEN",
        "source_url": SEN_URL,
    }


TODAY = date(2026, 12, 27)
LOCATIONS = {
    "asuncion": {
        "id": "asuncion",
        "station": "Asunción",
        "siaguapy_station": "Asunción",
    },
    "encarnacion": {
        "id": "encarnacion",
        "station": "Encarnación",
        "siaguapy_station": None,
    },
}


def test_asuncion_uses_siaguapy_level_and_dmh_trend_with_separate_attribution():
    river = build_river(
        LOCATIONS["asuncion"],
        {"Asunción": siag("Asunción", 9.17, "desastre")},
        {"Asunción": dmh("Asunción", 9.17, 8.0)},
        {"Asunción": sen("Asunción", 9.17, 8.0)},
        TODAY,
    )
    assert river["station"] == "Asunción"
    assert river["level"] == {
        "value_m": 9.17,
        "status": "desastre",
        "observed_at": "2026-12-27",
        "source": "SIAGUAPY",
        "source_url": SIAGUAPY_URL,
    }
    assert river["trend"] == {
        "change_cm": 8.0,
        "period": "24h",
        "observed_at": "2026-12-27",
        "source": "DMH",
        "source_url": DMH_URL,
    }


def test_encarnacion_uses_dmh_with_status_sin_dato_and_never_siaguapy():
    river = build_river(
        LOCATIONS["encarnacion"],
        {"Asunción": siag("Asunción", 9.17, "desastre")},
        {"Encarnación": dmh("Encarnación", 10.28, 2.0, observed="2026-12-26")},
        {"Encarnación": sen("Encarnación", 10.28, 2.0)},
        TODAY,
    )
    assert river["level"]["source"] == "DMH"
    assert river["level"]["value_m"] == 10.28
    assert river["level"]["status"] == "sin_dato"
    assert river["level"]["observed_at"] == "2026-12-26"
    assert river["trend"]["source"] == "DMH"
    assert river["trend"]["observed_at"] == "2026-12-26"


def test_missing_siaguapy_falls_back_to_dmh_level_with_sin_dato():
    river = build_river(
        {**LOCATIONS["asuncion"], "id": "concepcion", "station": "Concepción", "siaguapy_station": "Concepción"},
        {},
        {"Concepción": dmh("Concepción", 9.62, -7.0)},
        {"Concepción": sen("Concepción", 9.62, -7.0)},
        TODAY,
    )
    assert river["level"]["source"] == "DMH"
    assert river["level"]["status"] == "sin_dato"
    assert river["trend"]["source"] == "DMH"


def test_missing_dmh_trend_falls_back_to_sen_while_level_stays_siaguapy():
    river = build_river(
        LOCATIONS["asuncion"],
        {"Asunción": siag("Asunción", 9.17, "desastre")},
        {"Asunción": dmh("Asunción", 9.17, None)},
        {"Asunción": sen("Asunción", 9.17, 7.5)},
        TODAY,
    )
    assert river["level"]["source"] == "SIAGUAPY"
    assert river["trend"]["source"] == "SEN"
    assert river["trend"]["change_cm"] == 7.5


def test_stale_siaguapy_skips_to_dmh_level():
    river = build_river(
        LOCATIONS["asuncion"],
        {"Asunción": siag("Asunción", 9.17, "desastre", observed="2026-12-24")},
        {"Asunción": dmh("Asunción", 9.10, 5.0)},
        {},
        TODAY,
    )
    assert river["level"]["source"] == "DMH"
    assert river["level"]["status"] == "sin_dato"


def test_unknown_siaguapy_status_becomes_sin_dato():
    river = build_river(
        LOCATIONS["asuncion"],
        {"Asunción": siag("Asunción", 9.17, "inundado")},
        {"Asunción": dmh("Asunción", 9.17, 8.0)},
        {},
        TODAY,
    )
    assert river["level"]["source"] == "SIAGUAPY"
    assert river["level"]["status"] == "sin_dato"


def test_mixed_dates_are_kept_per_block():
    river = build_river(
        LOCATIONS["asuncion"],
        {"Asunción": siag("Asunción", 9.17, "desastre", observed="2026-12-27")},
        {"Asunción": dmh("Asunción", 9.17, 8.0, observed="2026-12-26")},
        {},
        TODAY,
    )
    assert river["level"]["observed_at"] == "2026-12-27"
    assert river["trend"]["observed_at"] == "2026-12-26"


def test_all_sources_missing_returns_none():
    assert build_river(LOCATIONS["asuncion"], {}, {}, {}, TODAY) is None


def test_milestones_pilar_has_four_points_sorted_by_height():
    river = build_river(
        {**LOCATIONS["asuncion"], "id": "pilar", "station": "Pilar", "siaguapy_station": "Pilar"},
        {"Pilar": siag("Pilar", 9.37, "critico")},
        {
            "Pilar": dmh(
                "Pilar",
                9.37,
                12.0,
                min_hist=history(-0.49, "1944-10-06"),
                max_hist=history(10.05, "1983-05-29"),
            )
        },
        {},
        TODAY,
    )
    assert [entry["kind"] for entry in river["milestones"]] == [
        "min_historico",
        "ayer",
        "actual",
        "max_historico",
    ]
    by_kind = milestones_by_kind(river)
    assert by_kind["min_historico"] == {
        "kind": "min_historico",
        "value_m": -0.49,
        "observed_at": "1944-10-06",
        "source": "DMH",
    }
    assert by_kind["ayer"] == {
        "kind": "ayer",
        "value_m": 9.25,
        "observed_at": "2026-12-26",
        "source": "DMH",
        "derived": True,
    }
    assert by_kind["actual"] == {
        "kind": "actual",
        "value_m": 9.37,
        "observed_at": "2026-12-27",
        "source": "SIAGUAPY",
    }
    assert by_kind["max_historico"]["value_m"] == 10.05


def test_milestones_record_max_equal_omits_max_historico():
    river = build_river(
        LOCATIONS["asuncion"],
        {"Asunción": siag("Asunción", 9.17, "desastre")},
        {
            "Asunción": dmh(
                "Asunción",
                9.17,
                8.0,
                min_hist=history(-1.61, "2024-11-02"),
                max_hist=history(9.17, "2026-12-27"),
            )
        },
        {},
        TODAY,
    )
    kinds = [entry["kind"] for entry in river["milestones"]]
    assert "max_historico" not in kinds
    actual = milestones_by_kind(river)["actual"]
    assert actual["record"] == "max_equal"
    ayer = milestones_by_kind(river)["ayer"]
    assert ayer["value_m"] == 9.09


def test_milestones_record_new_max_when_actual_exceeds_history():
    river = build_river(
        LOCATIONS["asuncion"],
        {"Asunción": siag("Asunción", 9.30, "desastre")},
        {
            "Asunción": dmh(
                "Asunción",
                9.17,
                8.0,
                min_hist=history(-1.61, "2024-11-02"),
                max_hist=history(9.17, "2026-12-27"),
            )
        },
        {},
        TODAY,
    )
    kinds = [entry["kind"] for entry in river["milestones"]]
    assert "max_historico" not in kinds
    assert milestones_by_kind(river)["actual"]["record"] == "new_max"


def test_milestones_ayer_omitted_when_level_and_trend_dates_differ():
    river = build_river(
        LOCATIONS["asuncion"],
        {"Asunción": siag("Asunción", 9.17, "desastre", observed="2026-12-27")},
        {
            "Asunción": dmh(
                "Asunción",
                9.17,
                8.0,
                observed="2026-12-26",
                min_hist=history(-1.61, "2024-11-02"),
            )
        },
        {},
        TODAY,
    )
    assert "ayer" not in milestones_by_kind(river)


def test_milestones_without_history_only_actual_and_ayer():
    river = build_river(
        LOCATIONS["asuncion"],
        {"Asunción": siag("Asunción", 9.17, "desastre")},
        {"Asunción": dmh("Asunción", 9.17, 8.0)},
        {},
        TODAY,
    )
    assert [entry["kind"] for entry in river["milestones"]] == ["ayer", "actual"]


def test_build_all_rivers_returns_six_keys_when_locations_have_six():
    locations = [
        {"id": "a", "station": "A", "siaguapy_station": "A"},
        {"id": "b", "station": "B", "siaguapy_station": None},
    ]
    result = build_all_rivers(locations, {"A": siag("A", 9.0, "normal")}, {}, {}, TODAY)
    assert set(result) == {"a", "b"}
    assert result["a"]["level"]["source"] == "SIAGUAPY"
    assert result["b"] is None
