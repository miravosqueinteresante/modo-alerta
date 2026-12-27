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


def dmh(station, value, change, observed="2026-12-27"):
    return {
        "station": station,
        "value_m": value,
        "change_cm": change,
        "observed_at": observed,
        "source": "DMH",
        "source_url": DMH_URL,
    }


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


def test_build_all_rivers_returns_six_keys_when_locations_have_six():
    locations = [
        {"id": "a", "station": "A", "siaguapy_station": "A"},
        {"id": "b", "station": "B", "siaguapy_station": None},
    ]
    result = build_all_rivers(locations, {"A": siag("A", 9.0, "normal")}, {}, {}, TODAY)
    assert set(result) == {"a", "b"}
    assert result["a"]["level"]["source"] == "SIAGUAPY"
    assert result["b"] is None
