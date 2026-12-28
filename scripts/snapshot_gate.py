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
}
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
