import json
import re
from pathlib import Path

DATA_DIR = Path(__file__).resolve().parents[1] / "data"


def _load(name: str) -> dict:
    return json.loads((DATA_DIR / name).read_text(encoding="utf-8"))


def test_curated_shelters_have_no_pii_fields_and_no_invented_occupancy():
    shelters = _load("shelters.json")
    items = shelters["asuncion"]["items"]
    assert len(items) >= 100
    allowed_keys = {
        "id", "nombre", "zona", "grupo", "maps_url", "capacidad_familias",
        "familias_reportadas", "familias_fecha", "lat", "lon",
        "ocupacion_actual", "estado_operativo",
    }
    for item in items:
        assert set(item) <= allowed_keys
        assert item["ocupacion_actual"] is None
        assert item["estado_operativo"] is None
        for field in ("nombre", "zona", "grupo"):
            value = item.get(field) or ""
            assert not re.search(r"\d{6,}", value), field
            assert "@" not in value
    assert len({item["id"] for item in items}) == len(items)
    assert {ref["city_id"] for ref in shelters["references"]} >= {
        "pilar", "encarnacion", "concepcion", "villeta", "ciudad_del_este"
    }


def test_emergency_contacts_include_verified_national_lines_and_no_131():
    contacts = _load("emergency_contacts.json")
    by_id = {item["id"]: item for item in contacts["items"]}
    assert {"911", "132", "141"} <= set(by_id)
    for required in ("911", "132", "141"):
        assert by_id[required]["cost"] == "free"
        assert by_id[required]["confidence"] == "verified"
        assert by_id[required]["scope"] == "national"
        assert by_id[required]["dial"] == required
    assert "131" not in by_id


def test_forecast_and_guidance_are_curated_with_sources():
    forecast = _load("forecast_dmh.json")
    assert forecast["organismo"] == "DMH"
    assert forecast["emitido_en"] == "2026-12-23"
    assert forecast["fuente_url"].startswith("https://")
    assert {station["location_id"] for station in forecast["estaciones"]} == {
        "asuncion", "concepcion", "pilar"
    }
    guidance = _load("guidance.json")
    assert set(guidance["sections"]) == {"antes", "durante", "despues"}
    joined = " ".join(
        item["text"]
        for items in guidance["sections"].values()
        for item in items
    ).lower()
    assert "5 minutos" in joined
    assert "botas y guantes" in joined
    assert "sin tocar agua" in joined
    assert "cables" in joined
    assert "dengue" in joined
