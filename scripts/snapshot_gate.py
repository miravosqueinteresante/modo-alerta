from __future__ import annotations

import argparse
import json
import math
import re
import sys
from datetime import date, datetime, timedelta
from pathlib import Path
from urllib.parse import urlparse
from zoneinfo import ZoneInfo

EXPECTED_IDS = [
    "asuncion",
    "concepcion",
    "villeta",
    "pilar",
    "encarnacion",
    "ciudad_del_este",
]
SIAGUAPY_IDS = {"asuncion", "concepcion", "villeta", "pilar"}
ALLOWED_STATUSES = {"normal", "alerta", "critico", "desastre", "sin_dato"}
ALLOWED_SIAGUAPY_STATUSES = {"normal", "alerta", "critico", "desastre"}
ALLOWED_CONDITIONS = {"clear", "cloudy", "rain", "storm", "unknown"}
ALLOWED_RIVER_SOURCES = {"SIAGUAPY", "DMH", "SEN"}
ALLOWED_TREND_SOURCES = {"DMH", "SEN"}
ALLOWED_MILESTONE_KINDS = {"min_historico", "ayer", "actual", "max_historico"}
ALLOWED_RECORDS = {"max_equal", "new_max"}
ALLOWED_NEWS_HOSTS = {
    "www.abc.com.py",
    "www.lanacion.com.py",
    "www.npy.com.py",
    "www.latribuna.com.py",
    "www.hoy.com.py",
}
ALLOWED_CONTACT_KINDS = {"short_code", "phone", "whatsapp"}
ALLOWED_CONTACT_SCOPES = {"national", "city"}
ALLOWED_CONTACT_COSTS = {"free", "not_verified"}
ALLOWED_CONTACT_CONFIDENCE = {"verified", "partial"}
ALLOWED_MAPS_HOSTS = {"maps.app.goo.gl", "maps.google.com", "www.google.com", "goo.gl"}
ALLOWED_SHELTER_ITEM_KEYS = {
    "id",
    "nombre",
    "zona",
    "grupo",
    "maps_url",
    "capacidad_familias",
    "familias_reportadas",
    "familias_fecha",
    "lat",
    "lon",
    "ocupacion_actual",
    "estado_operativo",
}
ALLOWED_SHELTER_REFERENCE_TYPES = {
    "plan_oficial",
    "comunicado_oficial",
    "referencia_oficial",
    "sin_dato_oficial",
}
ALLOWED_GUIDANCE_SECTIONS = {"antes", "durante", "despues"}
ALLOWED_LINK_KINDS = {"rutas_nacionales", "energia", "agua", "municipal", "otros"}
ALLOWED_EVENT_TYPES = {"ruta", "calle", "agua", "energia", "puente"}
ALLOWED_EVENT_STATUSES = {"clausurado", "habilitado", "precaucion", "restringido"}
TZ = ZoneInfo("America/Asuncion")


class GateError(Exception):
    pass


def _is_finite_number(value) -> bool:
    return (
        isinstance(value, (int, float))
        and not isinstance(value, bool)
        and math.isfinite(value)
    )


def _parse_datetime(value) -> datetime | None:
    if not isinstance(value, str) or not value:
        return None
    try:
        raw = value[:-1] + "+00:00" if value.endswith("Z") else value
        parsed = datetime.fromisoformat(raw)
    except ValueError:
        return None
    if parsed.tzinfo is None:
        return None
    return parsed


def _parse_date(value) -> date | None:
    if not isinstance(value, str):
        return None
    try:
        return date.fromisoformat(value)
    except ValueError:
        return None


def _is_https_url(value, allowed_hosts: set[str] | None = None) -> bool:
    if not isinstance(value, str) or not value or len(value) > 2048:
        return False
    try:
        parsed = urlparse(value)
    except ValueError:
        return False
    if parsed.scheme != "https" or not parsed.hostname or parsed.username or parsed.password:
        return False
    if allowed_hosts is not None and parsed.hostname.lower() not in allowed_hosts:
        return False
    return True


def _check_river_observation(observed_at, reference: datetime, label: str, errors: list[str]) -> None:
    observed = _parse_date(observed_at)
    if observed is None:
        errors.append(f"{label}: observed_at inválido")
        return
    age = (reference.date() - observed).days
    if age < 0 or age > 2:
        errors.append(f"{label}: observed_at fuera de rango (edad {age} días)")


def _validate_river(location: dict, reference: datetime, errors: list[str]) -> None:
    loc_id = location.get("id")
    river = location.get("river")
    if not isinstance(river, dict):
        errors.append(f"{loc_id}: river faltante")
        return
    if not isinstance(river.get("station"), str) or not river.get("station", "").strip():
        errors.append(f"{loc_id}: station faltante")

    level = river.get("level")
    if not isinstance(level, dict):
        errors.append(f"{loc_id}: river.level faltante")
    else:
        source = level.get("source")
        status = level.get("status")
        if not _is_finite_number(level.get("value_m")) or not (-5 <= level["value_m"] <= 45):
            errors.append(f"{loc_id}: level.value_m inválido")
        if status not in ALLOWED_STATUSES:
            errors.append(f"{loc_id}: level.status inválido")
        if source not in ALLOWED_RIVER_SOURCES:
            errors.append(f"{loc_id}: level.source inválido")
        if not _is_https_url(level.get("source_url")):
            errors.append(f"{loc_id}: level.source_url inválido")
        _check_river_observation(
            level.get("observed_at"), reference, f"{loc_id}.level", errors
        )
        if loc_id in SIAGUAPY_IDS:
            if source != "SIAGUAPY":
                errors.append(f"{loc_id}: level debe venir de SIAGUAPY")
            if status not in ALLOWED_SIAGUAPY_STATUSES:
                errors.append(f"{loc_id}: level.status oficial inválido")
        else:
            if status != "sin_dato":
                errors.append(f"{loc_id}: status debe ser sin_dato (sin estado oficial)")
            if source == "SIAGUAPY":
                errors.append(f"{loc_id}: SIAGUAPY no cubre esta estación")
        if source != "SIAGUAPY" and status != "sin_dato":
            errors.append(f"{loc_id}: estado solo puede venir de SIAGUAPY")

    trend = river.get("trend")
    if not isinstance(trend, dict):
        errors.append(f"{loc_id}: river.trend faltante")
    else:
        if not _is_finite_number(trend.get("change_cm")) or not (
            -500 <= trend["change_cm"] <= 500
        ):
            errors.append(f"{loc_id}: trend.change_cm inválido")
        if trend.get("period") != "24h":
            errors.append(f"{loc_id}: trend.period debe ser 24h")
        if trend.get("source") not in ALLOWED_TREND_SOURCES:
            errors.append(f"{loc_id}: trend.source inválido")
        if not _is_https_url(trend.get("source_url")):
            errors.append(f"{loc_id}: trend.source_url inválido")
        _check_river_observation(
            trend.get("observed_at"), reference, f"{loc_id}.trend", errors
        )

    _validate_milestones(river, level, loc_id, errors)
    _validate_thresholds(river, loc_id, errors)


def _validate_thresholds(river: dict, loc_id: str, errors: list[str]) -> None:
    if "thresholds" not in river or river.get("thresholds") is None:
        return
    thresholds = river.get("thresholds")
    if not isinstance(thresholds, dict):
        errors.append(f"{loc_id}: river.thresholds inválido")
        return
    if loc_id not in SIAGUAPY_IDS:
        errors.append(f"{loc_id}: thresholds solo permitido en estaciones SIAGUAPY")
    values = []
    for field in ("alerta_m", "critico_m", "desastre_m"):
        value = thresholds.get(field)
        if not _is_finite_number(value) or not (-5 <= value <= 45):
            errors.append(f"{loc_id}: thresholds.{field} inválido")
        else:
            values.append(value)
    if len(values) == 3 and not (values[0] < values[1] < values[2]):
        errors.append(f"{loc_id}: thresholds debe cumplir alerta < critico < desastre")
    if thresholds.get("source") != "SIAGUAPY":
        errors.append(f"{loc_id}: thresholds.source inválido")
    if not _is_https_url(thresholds.get("source_url")):
        errors.append(f"{loc_id}: thresholds.source_url inválido")


def _is_text(value, max_len: int, min_len: int = 1) -> bool:
    return (
        isinstance(value, str)
        and min_len <= len(value.strip()) <= max_len
        and "<" not in value
        and ">" not in value
    )


def _validate_forecast(forecast, reference: datetime, errors: list[str]) -> None:
    if not isinstance(forecast, dict):
        errors.append("crisis.forecast inválido")
        return
    if forecast.get("organismo") != "DMH":
        errors.append("crisis.forecast.organismo inválido")
    if not _is_text(forecast.get("titulo"), 200):
        errors.append("crisis.forecast.titulo inválido")
    emitted = _parse_date(forecast.get("emitido_en"))
    valid_until = _parse_date(forecast.get("valido_hasta"))
    if emitted is None:
        errors.append("crisis.forecast.emitido_en inválido")
    elif emitted > reference.date() + timedelta(days=1):
        errors.append("crisis.forecast.emitido_en futuro")
    if valid_until is None:
        errors.append("crisis.forecast.valido_hasta inválido")
    elif emitted is not None and valid_until < emitted:
        errors.append("crisis.forecast.valido_hasta anterior a emitido_en")
    if not _is_https_url(forecast.get("fuente_url")):
        errors.append("crisis.forecast.fuente_url inválido")
    if forecast.get("verified_at") is not None and _parse_date(forecast.get("verified_at")) is None:
        errors.append("crisis.forecast.verified_at inválido")
    if not _is_text(forecast.get("nota"), 300, 0):
        errors.append("crisis.forecast.nota inválida")
    stations = forecast.get("estaciones")
    if not isinstance(stations, list) or not (1 <= len(stations) <= 6):
        errors.append("crisis.forecast.estaciones inválida")
        return
    seen: set[str] = set()
    for index, entry in enumerate(stations):
        label = f"crisis.forecast.estaciones[{index}]"
        if not isinstance(entry, dict):
            errors.append(f"{label}: inválido")
            continue
        loc_id = entry.get("location_id")
        if loc_id not in EXPECTED_IDS or loc_id in seen:
            errors.append(f"{label}: location_id inválido o duplicado")
        else:
            seen.add(loc_id)
        low, high = entry.get("min_m"), entry.get("max_m")
        if not _is_finite_number(low) or not _is_finite_number(high) or not (
            -5 <= low <= high <= 45
        ):
            errors.append(f"{label}: rango min_m/max_m inválido")
        if not _is_finite_number(entry.get("incertidumbre_m")) or not (
            0 <= entry["incertidumbre_m"] <= 5
        ):
            errors.append(f"{label}: incertidumbre_m inválido")
        since = _parse_date(entry.get("pico_desde"))
        until = _parse_date(entry.get("pico_hasta"))
        if since is None or until is None or since > until:
            errors.append(f"{label}: pico_desde/pico_hasta inválidos")


def _validate_emergency_contacts(contacts, errors: list[str]) -> None:
    if not isinstance(contacts, dict):
        errors.append("crisis.emergency_contacts inválido")
        return
    if _parse_datetime(contacts.get("generated_at")) is None:
        errors.append("crisis.emergency_contacts.generated_at inválido")
    if _parse_date(contacts.get("verified_at")) is None:
        errors.append("crisis.emergency_contacts.verified_at inválido")
    items = contacts.get("items")
    if not isinstance(items, list) or not (1 <= len(items) <= 40):
        errors.append("crisis.emergency_contacts.items inválido")
        return
    seen: set[str] = set()
    by_id: dict[str, dict] = {}
    for index, item in enumerate(items):
        label = f"crisis.emergency_contacts.items[{index}]"
        if not isinstance(item, dict):
            errors.append(f"{label}: inválido")
            continue
        item_id = item.get("id")
        if not isinstance(item_id, str) or not re.fullmatch(r"[a-z0-9_]{2,40}", item_id):
            errors.append(f"{label}: id inválido")
        elif item_id in seen:
            errors.append(f"{label}: id duplicado")
        else:
            seen.add(item_id)
            by_id[item_id] = item
        if not _is_text(item.get("label"), 120):
            errors.append(f"{label}: label inválido")
        if not _is_text(item.get("number"), 30):
            errors.append(f"{label}: number inválido")
        if not isinstance(item.get("dial"), str) or not re.fullmatch(r"[0-9+*#]{2,20}", item["dial"]):
            errors.append(f"{label}: dial inválido")
        if item.get("kind") not in ALLOWED_CONTACT_KINDS:
            errors.append(f"{label}: kind inválido")
        if item.get("scope") not in ALLOWED_CONTACT_SCOPES:
            errors.append(f"{label}: scope inválido")
        city_id = item.get("city_id")
        if item.get("scope") == "city" and city_id not in EXPECTED_IDS:
            errors.append(f"{label}: city_id inválido")
        if city_id is not None and city_id not in EXPECTED_IDS:
            errors.append(f"{label}: city_id inválido")
        if item.get("cost") not in ALLOWED_CONTACT_COSTS:
            errors.append(f"{label}: cost inválido")
        if item.get("confidence") not in ALLOWED_CONTACT_CONFIDENCE:
            errors.append(f"{label}: confidence inválido")
        if _parse_date(item.get("verified_at")) is None:
            errors.append(f"{label}: verified_at inválido")
        if not _is_https_url(item.get("source_url")):
            errors.append(f"{label}: source_url inválido")
        if item.get("note") is not None and not _is_text(item.get("note"), 220, 0):
            errors.append(f"{label}: note inválida")
    for required in ("911", "132", "141"):
        item = by_id.get(required)
        if item is None:
            errors.append(f"crisis.emergency_contacts: falta {required}")
        elif (
            item.get("scope") != "national"
            or item.get("cost") != "free"
            or item.get("confidence") != "verified"
            or item.get("kind") != "short_code"
            or item.get("dial") != required
        ):
            errors.append(f"crisis.emergency_contacts: {required} debe ser nacional, corto, gratuito y verificado")


def _validate_shelters(shelters, reference: datetime, errors: list[str]) -> None:
    if not isinstance(shelters, dict):
        errors.append("crisis.shelters inválido")
        return
    if _parse_datetime(shelters.get("generated_at")) is None:
        errors.append("crisis.shelters.generated_at inválido")
    if _parse_date(shelters.get("source_cutoff")) is None:
        errors.append("crisis.shelters.source_cutoff inválido")
    if _parse_date(shelters.get("verified_at")) is None:
        errors.append("crisis.shelters.verified_at inválido")
    valid_until = _parse_datetime(shelters.get("valid_until"))
    if valid_until is None:
        errors.append("crisis.shelters.valid_until inválido")
    # Un directorio curado vencido es una sección opcional degradada: la app
    # aplica fail-closed y oculta el listado, pero no debe bloquear el snapshot
    # principal de río/clima/noticias.
    national = shelters.get("national_context")
    if national is not None:
        if not isinstance(national, dict):
            errors.append("crisis.shelters.national_context inválido")
        else:
            count = national.get("count")
            if not isinstance(count, int) or isinstance(count, bool) or not (0 <= count <= 100000):
                errors.append("crisis.shelters.national_context.count inválido")
            if not _is_text(national.get("label"), 160):
                errors.append("crisis.shelters.national_context.label inválido")
            if not _is_https_url(national.get("source_url")):
                errors.append("crisis.shelters.national_context.source_url inválido")
    asuncion = shelters.get("asuncion")
    if not isinstance(asuncion, dict):
        errors.append("crisis.shelters.asuncion inválido")
    else:
        if not _is_text(asuncion.get("source_name"), 160):
            errors.append("crisis.shelters.asuncion.source_name inválido")
        if not _is_https_url(asuncion.get("source_url")):
            errors.append("crisis.shelters.asuncion.source_url inválido")
        items = asuncion.get("items")
        if not isinstance(items, list) or not (0 <= len(items) <= 500):
            errors.append("crisis.shelters.asuncion.items inválido")
        else:
            seen: set[str] = set()
            for index, item in enumerate(items):
                label = f"crisis.shelters.asuncion.items[{index}]"
                if not isinstance(item, dict):
                    errors.append(f"{label}: inválido")
                    continue
                extra = set(item.keys()) - ALLOWED_SHELTER_ITEM_KEYS
                if extra:
                    errors.append(f"{label}: claves no permitidas ({', '.join(sorted(extra))})")
                item_id = item.get("id")
                if not _is_text(item_id, 90) or item_id in seen:
                    errors.append(f"{label}: id inválido o duplicado")
                else:
                    seen.add(item_id)
                if not _is_text(item.get("nombre"), 120):
                    errors.append(f"{label}: nombre inválido")
                for field, max_len in (("zona", 100), ("grupo", 60)):
                    if item.get(field) is not None and not _is_text(item.get(field), max_len):
                        errors.append(f"{label}: {field} inválido")
                if item.get("maps_url") is not None and not _is_https_url(
                    item.get("maps_url"), ALLOWED_MAPS_HOSTS
                ):
                    errors.append(f"{label}: maps_url inválido")
                for field in ("capacidad_familias", "familias_reportadas"):
                    value = item.get(field)
                    if value is not None and (
                        not isinstance(value, int)
                        or isinstance(value, bool)
                        or not (0 <= value <= 100000)
                    ):
                        errors.append(f"{label}: {field} inválido")
                if item.get("familias_fecha") is not None and _parse_date(item.get("familias_fecha")) is None:
                    errors.append(f"{label}: familias_fecha inválido")
                lat, lon = item.get("lat"), item.get("lon")
                if (lat is None) != (lon is None):
                    errors.append(f"{label}: lat/lon deben ir juntos")
                elif lat is not None:
                    if not _is_finite_number(lat) or not (-90 <= lat <= 90):
                        errors.append(f"{label}: lat inválida")
                    if not _is_finite_number(lon) or not (-180 <= lon <= 180):
                        errors.append(f"{label}: lon inválida")
                if item.get("ocupacion_actual") is not None or item.get("estado_operativo") is not None:
                    errors.append(f"{label}: ocupacion_actual/estado_operativo deben ser null")
    references = shelters.get("references")
    if references is not None:
        if not isinstance(references, list) or len(references) > 20:
            errors.append("crisis.shelters.references inválido")
        else:
            for index, ref in enumerate(references):
                label = f"crisis.shelters.references[{index}]"
                if not isinstance(ref, dict):
                    errors.append(f"{label}: inválido")
                    continue
                if ref.get("city_id") not in EXPECTED_IDS:
                    errors.append(f"{label}: city_id inválido")
                if not _is_text(ref.get("city_name"), 60) or not _is_text(ref.get("title"), 160):
                    errors.append(f"{label}: city_name/title inválido")
                if not _is_text(ref.get("description"), 500):
                    errors.append(f"{label}: description inválida")
                if ref.get("tipo") not in ALLOWED_SHELTER_REFERENCE_TYPES:
                    errors.append(f"{label}: tipo inválido")
                if not _is_text(ref.get("source_name"), 160) or not _is_https_url(ref.get("source_url")):
                    errors.append(f"{label}: fuente inválida")
                if ref.get("nota") is not None and not _is_text(ref.get("nota"), 220, 0):
                    errors.append(f"{label}: nota inválida")


def _validate_guidance(guidance, errors: list[str]) -> None:
    if not isinstance(guidance, dict):
        errors.append("crisis.guidance inválido")
        return
    if not _is_text(guidance.get("version"), 40):
        errors.append("crisis.guidance.version inválido")
    if not _is_text(guidance.get("attribution"), 400) or not _is_text(guidance.get("disclaimer"), 300):
        errors.append("crisis.guidance attribution/disclaimer inválido")
    sections = guidance.get("sections")
    if not isinstance(sections, dict) or set(sections.keys()) != ALLOWED_GUIDANCE_SECTIONS:
        errors.append("crisis.guidance.sections inválido")
        return
    for key, items in sections.items():
        if not isinstance(items, list) or not (1 <= len(items) <= 8):
            errors.append(f"crisis.guidance.sections.{key} inválido")
            continue
        for index, item in enumerate(items):
            label = f"crisis.guidance.sections.{key}[{index}]"
            if not isinstance(item, dict) or set(item.keys()) != {"title", "text"}:
                errors.append(f"{label}: inválido")
                continue
            if not _is_text(item.get("title"), 80) or not _is_text(item.get("text"), 700):
                errors.append(f"{label}: title/text inválido")


def _validate_links(links, label: str, errors: list[str]) -> None:
    if not isinstance(links, list) or not (1 <= len(links) <= 25):
        errors.append(f"{label}: links inválido")
        return
    seen: set[str] = set()
    for index, link in enumerate(links):
        item_label = f"{label}.links[{index}]"
        if not isinstance(link, dict):
            errors.append(f"{item_label}: inválido")
            continue
        link_id = link.get("id")
        if not _is_text(link_id, 60) or link_id in seen:
            errors.append(f"{item_label}: id inválido o duplicado")
        else:
            seen.add(link_id)
        if not _is_text(link.get("label"), 160):
            errors.append(f"{item_label}: label inválido")
        if not _is_https_url(link.get("url")):
            errors.append(f"{item_label}: url inválido")


def _validate_roads_services(section, reference: datetime, errors: list[str]) -> None:
    if not isinstance(section, dict):
        errors.append("crisis.roads_services inválido")
        return
    if _parse_datetime(section.get("updated_at")) is None:
        errors.append("crisis.roads_services.updated_at inválido")
    links = section.get("links")
    _validate_links(links, "crisis.roads_services", errors)
    if isinstance(links, list):
        for index, link in enumerate(links):
            if isinstance(link, dict) and link.get("kind") not in ALLOWED_LINK_KINDS:
                errors.append(f"crisis.roads_services.links[{index}]: kind inválido")
            if isinstance(link, dict) and link.get("note") is not None and not _is_text(link.get("note"), 220, 0):
                errors.append(f"crisis.roads_services.links[{index}]: note inválida")
    events = section.get("events")
    if not isinstance(events, list) or len(events) > 50:
        errors.append("crisis.roads_services.events inválido")
        return
    for index, event in enumerate(events):
        label = f"crisis.roads_services.events[{index}]"
        if not isinstance(event, dict):
            errors.append(f"{label}: inválido")
            continue
        if not _is_text(event.get("id"), 80):
            errors.append(f"{label}: id inválido")
        if event.get("tipo") not in ALLOWED_EVENT_TYPES or event.get("estado") not in ALLOWED_EVENT_STATUSES:
            errors.append(f"{label}: tipo/estado inválido")
        for field, max_len in (("jurisdiccion", 80), ("ubicacion", 160), ("descripcion", 400), ("fuente_nombre", 160)):
            if not _is_text(event.get(field), max_len):
                errors.append(f"{label}: {field} inválido")
        if not _is_https_url(event.get("fuente_url")):
            errors.append(f"{label}: fuente_url inválida")
        if _parse_datetime(event.get("vigencia_hasta")) is None:
            errors.append(f"{label}: vigencia_hasta inválida")
        if _parse_datetime(event.get("fecha_reporte_fuente")) is None and _parse_date(event.get("fecha_reporte_fuente")) is None:
            errors.append(f"{label}: fecha_reporte_fuente inválida")
        if _parse_date(event.get("verificado_en")) is None:
            errors.append(f"{label}: verificado_en inválido")


def _validate_official_alerts(section, reference: datetime, errors: list[str]) -> None:
    if not isinstance(section, dict):
        errors.append("crisis.official_alerts inválido")
        return
    if _parse_datetime(section.get("fetched_at")) is None:
        errors.append("crisis.official_alerts.fetched_at inválido")
    _validate_links(section.get("links"), "crisis.official_alerts", errors)
    aviso = section.get("dmh_aviso")
    if aviso is None:
        return
    if not isinstance(aviso, dict):
        errors.append("crisis.official_alerts.dmh_aviso inválido")
        return
    for field, max_len in (("fenomeno", 300), ("zona", 200), ("departamentos", 300)):
        if not _is_text(aviso.get(field), max_len):
            errors.append(f"crisis.official_alerts.dmh_aviso.{field} inválido")
    if _parse_date(aviso.get("fecha")) is None:
        errors.append("crisis.official_alerts.dmh_aviso.fecha inválida")
    if not isinstance(aviso.get("hora"), str) or not re.fullmatch(r"\d{2}:\d{2}:\d{2}", aviso["hora"]):
        errors.append("crisis.official_alerts.dmh_aviso.hora inválida")
    emitted = _parse_datetime(aviso.get("emitido_en"))
    if emitted is None:
        errors.append("crisis.official_alerts.dmh_aviso.emitido_en inválido")
    elif emitted > reference + timedelta(minutes=10):
        errors.append("crisis.official_alerts.dmh_aviso.emitido_en futuro")
    if not _is_https_url(aviso.get("fuente_url")):
        errors.append("crisis.official_alerts.dmh_aviso.fuente_url inválido")


def _validate_basin_rain(section, reference: datetime, errors: list[str]) -> None:
    if section is None:
        return
    if not isinstance(section, dict):
        errors.append("crisis.basin_rain inválido")
        return
    modeled = _parse_datetime(section.get("modeled_at"))
    if modeled is None:
        errors.append("crisis.basin_rain.modeled_at inválido")
    elif modeled > reference + timedelta(minutes=15):
        errors.append("crisis.basin_rain.modeled_at futuro")
    if section.get("provider") != "Open-Meteo":
        errors.append("crisis.basin_rain.provider inválido")
    if not _is_https_url(section.get("source_url")):
        errors.append("crisis.basin_rain.source_url inválido")
    if not _is_text(section.get("label"), 220):
        errors.append("crisis.basin_rain.label inválido")
    if section.get("official_links") is not None:
        _validate_links(section.get("official_links"), "crisis.basin_rain", errors)
    basins = section.get("basins")
    if not isinstance(basins, list) or not (1 <= len(basins) <= 4):
        errors.append("crisis.basin_rain.basins inválida")
        return
    seen_basins: set[str] = set()
    for b_index, basin in enumerate(basins):
        label = f"crisis.basin_rain.basins[{b_index}]"
        if not isinstance(basin, dict):
            errors.append(f"{label}: inválido")
            continue
        b_id = basin.get("id")
        if not _is_text(b_id, 40) or b_id in seen_basins:
            errors.append(f"{label}: id inválido o duplicado")
        else:
            seen_basins.add(b_id)
        if not _is_text(basin.get("name"), 120):
            errors.append(f"{label}: name inválido")
        points = basin.get("points")
        if not isinstance(points, list) or not (2 <= len(points) <= 4):
            errors.append(f"{label}: points inválido")
            continue
        for p_index, point in enumerate(points):
            p_label = f"{label}.points[{p_index}]"
            if not isinstance(point, dict):
                errors.append(f"{p_label}: inválido")
                continue
            if not _is_text(point.get("name"), 80):
                errors.append(f"{p_label}: name inválido")
            lat, lon = point.get("lat"), point.get("lon")
            if not _is_finite_number(lat) or not (-90 <= lat <= 90):
                errors.append(f"{p_label}: lat inválida")
            if not _is_finite_number(lon) or not (-180 <= lon <= 180):
                errors.append(f"{p_label}: lon inválida")
            daily = point.get("daily")
            if not isinstance(daily, list) or not (30 <= len(daily) <= 31):
                errors.append(f"{p_label}: daily inválido")
                continue
            previous_date = None
            for d_index, entry in enumerate(daily):
                d_label = f"{p_label}.daily[{d_index}]"
                if not isinstance(entry, dict):
                    errors.append(f"{d_label}: inválido")
                    continue
                day = _parse_date(entry.get("date"))
                if day is None:
                    errors.append(f"{d_label}: date inválida")
                else:
                    if day >= reference.date():
                        errors.append(f"{d_label}: date debe ser anterior a generated_at")
                    if previous_date is not None and day <= previous_date:
                        errors.append(f"{d_label}: fechas deben ser crecientes")
                    previous_date = day
                mm = entry.get("mm")
                if not _is_finite_number(mm) or not (0 <= mm <= 500):
                    errors.append(f"{d_label}: mm inválido")
            if daily and previous_date is not None and previous_date < reference.date() - timedelta(days=3):
                errors.append(f"{p_label}: serie diaria demasiado vieja")


def _validate_crisis(snapshot: dict, reference: datetime, errors: list[str]) -> None:
    crisis = snapshot.get("crisis")
    if crisis is None:
        return
    if not isinstance(crisis, dict):
        errors.append("crisis inválida")
        return
    _validate_forecast(crisis.get("forecast"), reference, errors)
    _validate_emergency_contacts(crisis.get("emergency_contacts"), errors)
    _validate_shelters(crisis.get("shelters"), reference, errors)
    _validate_roads_services(crisis.get("roads_services"), reference, errors)
    _validate_official_alerts(crisis.get("official_alerts"), reference, errors)
    _validate_guidance(crisis.get("guidance"), errors)
    _validate_basin_rain(crisis.get("basin_rain"), reference, errors)


def _validate_milestones(river: dict, level, loc_id: str, errors: list[str]) -> None:
    if "milestones" not in river:
        return
    milestones = river.get("milestones")
    if not isinstance(milestones, list):
        errors.append(f"{loc_id}: milestones debe ser lista")
        return
    if not (1 <= len(milestones) <= 6):
        errors.append(f"{loc_id}: milestones debe tener entre 1 y 6 elementos")
    seen_kinds: set[str] = set()
    has_max = False
    actual_entries: list[dict] = []
    for index, entry in enumerate(milestones):
        label = f"{loc_id}.milestones[{index}]"
        if not isinstance(entry, dict):
            errors.append(f"{label}: inválido")
            continue
        kind = entry.get("kind")
        if kind not in ALLOWED_MILESTONE_KINDS:
            errors.append(f"{label}: kind inválido")
        elif kind in seen_kinds:
            errors.append(f"{label}: kind duplicado ({kind})")
        else:
            seen_kinds.add(kind)
        if not _is_finite_number(entry.get("value_m")) or not (
            -5 <= entry["value_m"] <= 45
        ):
            errors.append(f"{label}: value_m inválido")
        if _parse_date(entry.get("observed_at")) is None:
            errors.append(f"{label}: observed_at inválido")
        if entry.get("source") not in ALLOWED_RIVER_SOURCES:
            errors.append(f"{label}: source inválido")
        derived = entry.get("derived", False)
        if not isinstance(derived, bool):
            errors.append(f"{label}: derived debe ser booleano")
        elif derived and kind != "ayer":
            errors.append(f"{label}: derived solo permitido en ayer")
        elif kind == "ayer" and not derived:
            errors.append(f"{label}: ayer debe tener derived=true")
        record = entry.get("record")
        if record is not None:
            if kind != "actual":
                errors.append(f"{label}: record solo permitido en actual")
            elif record not in ALLOWED_RECORDS:
                errors.append(f"{label}: record inválido")
        if kind == "max_historico":
            has_max = True
        if kind == "actual":
            actual_entries.append(entry)

    if has_max and any(
        isinstance(entry, dict) and entry.get("record") is not None
        for entry in actual_entries
    ):
        errors.append(
            f"{loc_id}: milestones actual.record y max_historico son mutuamente excluyentes"
        )
    if isinstance(level, dict) and actual_entries:
        actual = actual_entries[0]
        if actual.get("value_m") != level.get("value_m"):
            errors.append(f"{loc_id}: milestones actual.value_m no coincide con level.value_m")
        if actual.get("observed_at") != level.get("observed_at"):
            errors.append(f"{loc_id}: milestones actual.observed_at no coincide con level.observed_at")


def _validate_weather(location: dict, reference: datetime, errors: list[str]) -> None:
    loc_id = location.get("id")
    weather = location.get("weather")
    if not isinstance(weather, dict):
        errors.append(f"{loc_id}: weather faltante")
        return
    modeled_at = _parse_datetime(weather.get("modeled_at"))
    valid_from = _parse_datetime(weather.get("valid_from"))
    valid_until = _parse_datetime(weather.get("valid_until"))
    if modeled_at is None:
        errors.append(f"{loc_id}: weather.modeled_at inválido")
    elif modeled_at > reference + timedelta(minutes=10):
        errors.append(f"{loc_id}: weather.modeled_at futuro")
    if valid_from is None or valid_until is None:
        errors.append(f"{loc_id}: ventana de pronóstico inválida")
    else:
        if valid_until <= valid_from:
            errors.append(f"{loc_id}: valid_until debe ser mayor que valid_from")
        if valid_until <= reference:
            errors.append(f"{loc_id}: pronóstico vencido en generated_at")
    if not _is_finite_number(weather.get("temperature_c")) or not (
        -10 <= weather["temperature_c"] <= 50
    ):
        errors.append(f"{loc_id}: weather.temperature_c inválido")
    if weather.get("condition") not in ALLOWED_CONDITIONS:
        errors.append(f"{loc_id}: weather.condition inválido")
    optional_ranges = {
        "apparent_temperature_c": (-10, 50),
        "relative_humidity_pct": (0, 100),
        "cloud_cover_pct": (0, 100),
        "precipitation_mm": (0, 500),
        "wind_speed_kmh": (0, 300),
    }
    for field, (low, high) in optional_ranges.items():
        if field in weather:
            value = weather[field]
            if not _is_finite_number(value) or not (low <= value <= high):
                errors.append(f"{loc_id}: weather.{field} inválido")
    if "weather_code" in weather:
        code = weather["weather_code"]
        if not isinstance(code, int) or isinstance(code, bool) or not (0 <= code <= 99):
            errors.append(f"{loc_id}: weather.weather_code inválido")
    if weather.get("source") != "Open-Meteo":
        errors.append(f"{loc_id}: weather.source inválido")
    if not _is_https_url(weather.get("source_url")):
        errors.append(f"{loc_id}: weather.source_url inválido")

    hourly = weather.get("hourly")
    if not isinstance(hourly, list) or not hourly:
        errors.append(f"{loc_id}: weather.hourly vacío")
        return
    if len(hourly) > 25:
        errors.append(f"{loc_id}: weather.hourly supera 25 entradas")
    future_count = 0
    for index, entry in enumerate(hourly):
        if not isinstance(entry, dict):
            errors.append(f"{loc_id}: hourly[{index}] inválido")
            continue
        entry_time = _parse_datetime(entry.get("time"))
        if entry_time is None:
            errors.append(f"{loc_id}: hourly[{index}].time inválido")
        elif entry_time > reference:
            future_count += 1
        if not _is_finite_number(entry.get("precipitation_mm")) or not (
            0 <= entry["precipitation_mm"] <= 500
        ):
            errors.append(f"{loc_id}: hourly[{index}].precipitation_mm inválido")
        if not _is_finite_number(entry.get("temperature_c")) or not (
            -10 <= entry["temperature_c"] <= 50
        ):
            errors.append(f"{loc_id}: hourly[{index}].temperature_c inválido")
        if "precipitation_probability_pct" in entry:
            probability = entry["precipitation_probability_pct"]
            if not _is_finite_number(probability) or not (0 <= probability <= 100):
                errors.append(
                    f"{loc_id}: hourly[{index}].precipitation_probability_pct inválido"
                )
    if future_count < 12:
        errors.append(f"{loc_id}: hourly con menos de 12 horas futuras ({future_count})")


def _validate_news(snapshot: dict, reference: datetime, errors: list[str]) -> None:
    news = snapshot.get("news")
    if not isinstance(news, dict):
        errors.append("news faltante")
        return
    generated = _parse_datetime(news.get("generated_at"))
    if generated is None:
        errors.append("news.generated_at inválido")
    elif generated > reference + timedelta(minutes=10):
        errors.append("news.generated_at futuro")
    elif reference - generated > timedelta(hours=3):
        errors.append("news.generated_at demasiado viejo respecto del snapshot")
    items = news.get("items")
    if not isinstance(items, list):
        errors.append("news.items debe ser lista")
        return
    if len(items) > 8:
        errors.append("news.items supera 8 elementos")
    for index, item in enumerate(items):
        label = f"news.items[{index}]"
        if not isinstance(item, dict):
            errors.append(f"{label}: inválido")
            continue
        if "summary" in item:
            errors.append(f"{label}: no debe incluir summary")
        if not isinstance(item.get("id"), str) or not re.fullmatch(r"[0-9a-f]{12}", item["id"]):
            errors.append(f"{label}: id inválido")
        title = item.get("title")
        if (
            not isinstance(title, str)
            or not title.strip()
            or len(title) > 200
            or "<" in title
            or ">" in title
        ):
            errors.append(f"{label}: title inválido")
        source = item.get("source")
        if not isinstance(source, str) or not source.strip():
            errors.append(f"{label}: source inválido")
        if not _is_https_url(item.get("url"), ALLOWED_NEWS_HOSTS):
            errors.append(f"{label}: url inválida o fuera de allowlist")
        if _parse_datetime(item.get("published_at")) is None:
            errors.append(f"{label}: published_at inválido")
        snippet = item.get("snippet")
        if snippet is not None and (
            not isinstance(snippet, str)
            or len(snippet) > 200
            or "<" in snippet
            or ">" in snippet
        ):
            errors.append(f"{label}: snippet inválido")


def validate_snapshot(snapshot: dict, reference_time: datetime) -> list[str]:
    errors: list[str] = []
    if not isinstance(snapshot, dict):
        return ["snapshot no es un objeto JSON"]
    if snapshot.get("schema_version") != 1:
        errors.append("schema_version debe ser 1")
    if snapshot.get("timezone") != "America/Asuncion":
        errors.append("timezone debe ser America/Asuncion")
    generated_at = _parse_datetime(snapshot.get("generated_at"))
    if generated_at is None:
        errors.append("generated_at inválido")
        return errors
    if reference_time.tzinfo is None:
        reference_time = reference_time.replace(tzinfo=TZ)
    max_age = timedelta(days=3)
    if abs(reference_time - generated_at) > max_age:
        errors.append("reference_time demasiado lejos de generated_at")

    locations = snapshot.get("locations")
    if not isinstance(locations, list):
        errors.append("locations debe ser lista")
        return errors
    ids = [loc.get("id") if isinstance(loc, dict) else None for loc in locations]
    if ids != EXPECTED_IDS:
        errors.append("locations debe contener los 6 IDs esperados en orden")
    if len(locations) != 6:
        errors.append("locations debe tener exactamente 6 elementos")

    for location in locations:
        if not isinstance(location, dict):
            errors.append("location inválida")
            continue
        loc_id = location.get("id", "?")
        if not isinstance(location.get("name"), str) or not location["name"].strip():
            errors.append(f"{loc_id}: name faltante")
        river_name = location.get("river_name")
        if river_name is not None and (
            not isinstance(river_name, str)
            or not river_name.strip()
            or len(river_name) > 80
        ):
            errors.append(f"{loc_id}: river_name inválido")
        lat = location.get("latitude")
        lon = location.get("longitude")
        if not _is_finite_number(lat) or not (-90 <= lat <= 90):
            errors.append(f"{loc_id}: latitude inválida")
        if not _is_finite_number(lon) or not (-180 <= lon <= 180):
            errors.append(f"{loc_id}: longitude inválida")
        _validate_river(location, generated_at, errors)
        _validate_weather(location, generated_at, errors)

    _validate_news(snapshot, generated_at, errors)
    _validate_crisis(snapshot, generated_at, errors)
    return errors


def assert_valid(snapshot: dict, reference_time: datetime) -> None:
    errors = validate_snapshot(snapshot, reference_time)
    if errors:
        raise GateError("\n".join(errors))


def _reference_time(snapshot: dict, mode: str, now: datetime | None = None) -> datetime:
    if mode == "generated_at":
        parsed = _parse_datetime(snapshot.get("generated_at"))
        if parsed is None:
            raise GateError("generated_at inválido")
        return parsed
    reference = now or datetime.now(TZ)
    if reference.tzinfo is None:
        reference = reference.replace(tzinfo=TZ)
    return reference


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Valida snapshot.json de Modo Alerta")
    parser.add_argument("--file", required=True, type=Path)
    parser.add_argument(
        "--reference",
        choices=["now", "generated_at"],
        default="now",
        help="Reloj de referencia para frescura",
    )
    args = parser.parse_args(argv)
    try:
        snapshot = json.loads(args.file.read_text(encoding="utf-8"))
    except Exception as exc:  # noqa: BLE001
        print(f"ERROR: no se pudo leer JSON: {exc}", file=sys.stderr)
        return 1
    try:
        reference = _reference_time(snapshot, args.reference)
        errors = validate_snapshot(snapshot, reference)
    except GateError as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1
    if errors:
        for error in errors:
            print(f"ERROR: {error}", file=sys.stderr)
        return 1
    print("OK: snapshot válido")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
