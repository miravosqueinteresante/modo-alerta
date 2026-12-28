from __future__ import annotations

import argparse
import json
import os
import sys
import tempfile
from datetime import datetime
from pathlib import Path
from zoneinfo import ZoneInfo

import requests

from snapshot_gate import GateError, validate_snapshot
from sources.basin_rain import fetch_basin_rain
from sources.dmh import fetch_dmh, parse_dmh
from sources.dmh_aviso import fetch_dmh_aviso
from sources.open_meteo import fetch_weather
from sources.river_merge import build_all_rivers
from sources.sen_rios import fetch_sen, parse_sen
from sources.siaguapy import fetch_siaguapy, parse_siaguapy
from sources.siaguapy_thresholds import fetch_thresholds

TZ = ZoneInfo("America/Asuncion")
SCRIPTS_DIR = Path(__file__).resolve().parent
DEFAULT_LOCATIONS = SCRIPTS_DIR / "locations.json"
DATA_DIR = SCRIPTS_DIR / "data"
MAX_HTML_BYTES = 3 * 1024 * 1024
MAX_JSON_BYTES = 512 * 1024


def load_locations(path: Path = DEFAULT_LOCATIONS) -> list[dict]:
    return json.loads(Path(path).read_text(encoding="utf-8"))


def _load_data(name: str) -> dict:
    return json.loads((DATA_DIR / name).read_text(encoding="utf-8"))


def build_crisis(
    generated_at: datetime,
    basin_rain: dict | None,
    dmh_aviso: dict | None,
) -> dict:
    generated_iso = generated_at.isoformat(timespec="seconds")
    forecast = _load_data("forecast_dmh.json")
    contacts = _load_data("emergency_contacts.json")
    shelters = _load_data("shelters.json")
    links = _load_data("crisis_links.json")
    guidance = _load_data("guidance.json")
    return {
        "forecast": forecast,
        "emergency_contacts": {
            "generated_at": generated_iso,
            "verified_at": contacts["verified_at"],
            "source_note": contacts.get("source_note"),
            "items": contacts["items"],
        },
        "shelters": shelters,
        "roads_services": {
            "updated_at": generated_iso,
            "links": links["roads_services"],
            "events": [],
        },
        "official_alerts": {
            "fetched_at": generated_iso,
            "dmh_aviso": dmh_aviso,
            "links": links["official_alerts"],
        },
        "guidance": guidance,
        "basin_rain": (
            {**basin_rain, "official_links": links["basin_rain"]}
            if basin_rain is not None
            else None
        ),
    }


def build(
    locations: list[dict],
    rivers: dict[str, dict | None],
    weather_by_id: dict[str, dict | None],
    news: dict,
    generated_at: datetime,
    crisis: dict | None = None,
) -> dict:
    if generated_at.tzinfo is None:
        generated_at = generated_at.replace(tzinfo=TZ)
    generated_at = generated_at.replace(microsecond=0)
    snapshot = {
        "schema_version": 1,
        "generated_at": generated_at.isoformat(timespec="seconds"),
        "timezone": "America/Asuncion",
        "locations": [
            {
                "id": location["id"],
                "name": location["name"],
                "department": location["department"],
                "river_name": location.get("river_name"),
                "latitude": location["latitude"],
                "longitude": location["longitude"],
                "river": rivers.get(location["id"]),
                "weather": weather_by_id.get(location["id"]),
            }
            for location in locations
        ],
        "news": news,
    }
    if crisis is not None:
        snapshot["crisis"] = crisis
    return snapshot


def write_atomic(path: Path, text: str) -> None:
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, tmp_name = tempfile.mkstemp(
        prefix=f".{path.name}.", suffix=".tmp", dir=str(path.parent)
    )
    try:
        with os.fdopen(fd, "w", encoding="utf-8", newline="\n") as handle:
            handle.write(text)
            handle.flush()
            os.fsync(handle.fileno())
        os.replace(tmp_name, path)
    except BaseException:
        try:
            os.unlink(tmp_name)
        except FileNotFoundError:
            pass
        raise


def collect_snapshot(
    generated_at: datetime,
    session: requests.Session | None = None,
    news: dict | None = None,
    locations_path: Path = DEFAULT_LOCATIONS,
) -> tuple[dict, list[str]]:
    locations = load_locations(locations_path)
    session = session or requests.Session()
    warnings: list[str] = []

    def fetch_source(label: str, fn):
        try:
            return fn()
        except Exception as exc:  # noqa: BLE001
            warnings.append(f"{label}: {type(exc).__name__}: {exc}")
            return None

    siag_html = fetch_source(
        "SIAGUAPY",
        lambda: _limited_text(fetch_siaguapy(session), MAX_HTML_BYTES, "SIAGUAPY"),
    )
    dmh_html = fetch_source(
        "DMH",
        lambda: _limited_text(fetch_dmh(session), MAX_HTML_BYTES, "DMH"),
    )
    sen_html = fetch_source(
        "SEN",
        lambda: _limited_text(fetch_sen(session), MAX_HTML_BYTES, "SEN"),
    )

    siaguapy = {}
    dmh = {}
    sen = {}
    if siag_html is not None:
        try:
            siaguapy = parse_siaguapy(siag_html)
        except Exception as exc:  # noqa: BLE001
            warnings.append(f"SIAGUAPY parser: {type(exc).__name__}: {exc}")
    if dmh_html is not None:
        try:
            dmh = parse_dmh(dmh_html)
        except Exception as exc:  # noqa: BLE001
            warnings.append(f"DMH parser: {type(exc).__name__}: {exc}")
    if sen_html is not None:
        try:
            sen = parse_sen(sen_html, cut_date=generated_at.date())
        except Exception as exc:  # noqa: BLE001
            warnings.append(f"SEN parser: {type(exc).__name__}: {exc}")

    rivers = build_all_rivers(locations, siaguapy, dmh, sen, generated_at.date())
    thresholds = fetch_source(
        "Umbrales SIAGUAPY", lambda: fetch_thresholds(session)
    ) or {}
    for location in locations:
        river = rivers.get(location["id"])
        threshold = thresholds.get(location["station"])
        if river is not None and threshold is not None:
            river["thresholds"] = threshold
    weather_by_id: dict[str, dict | None] = {}
    for location in locations:
        try:
            weather_by_id[location["id"]] = fetch_weather(
                session, location["latitude"], location["longitude"]
            )
        except Exception as exc:  # noqa: BLE001
            warnings.append(
                f"Open-Meteo {location['id']}: {type(exc).__name__}: {exc}"
            )
            weather_by_id[location["id"]] = None

    basin_rain = fetch_source(
        "Lluvia en cuencas", lambda: fetch_basin_rain(session, generated_at)
    )
    dmh_aviso = fetch_source(
        "Aviso DMH", lambda: fetch_dmh_aviso(session)
    )
    if news is None:
        news = _news_from_feeds(generated_at, session=session)
    crisis = build_crisis(generated_at, basin_rain, dmh_aviso)
    snapshot = build(locations, rivers, weather_by_id, news, generated_at, crisis=crisis)
    return snapshot, warnings


def _news_from_feeds(generated_at: datetime, session=None) -> dict:
    from build_news import fetch_news

    return fetch_news(generated_at, session=session)


def _limited_text(response, limit: int, label: str) -> str:
    if isinstance(response, str):
        if len(response.encode("utf-8")) > limit:
            raise ValueError(f"{label}: respuesta supera {limit} bytes")
        return response
    if len(response.content) > limit:
        raise ValueError(f"{label}: respuesta supera {limit} bytes")
    return response.text


def main(
    argv: list[str] | None = None,
    *,
    now: datetime | None = None,
    session: requests.Session | None = None,
    news_builder=None,
) -> int:
    parser = argparse.ArgumentParser(description="Construye snapshot.json de Modo Alerta")
    parser.add_argument("--out", required=True, type=Path)
    parser.add_argument("--fallback-out", type=Path, default=None)
    args = parser.parse_args(argv)

    generated_at = (now or datetime.now(TZ)).astimezone(TZ).replace(microsecond=0)
    builder = news_builder or (lambda dt, session=None: _news_from_feeds(dt, session=session))
    try:
        news = builder(generated_at, session=session)
    except Exception as exc:  # noqa: BLE001
        print(f"ERROR noticias: {type(exc).__name__}: {exc}", file=sys.stderr)
        return 1

    snapshot, warnings = collect_snapshot(
        generated_at, session=session, news=news
    )
    for warning in warnings:
        print(f"AVISO: {warning}", file=sys.stderr)

    try:
        gate_errors = validate_snapshot(snapshot, generated_at)
    except GateError as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1
    if gate_errors:
        for error in gate_errors:
            print(f"ERROR compuerta: {error}", file=sys.stderr)
        return 1

    try:
        text = json.dumps(snapshot, ensure_ascii=False, indent=2, allow_nan=False) + "\n"
    except ValueError as exc:
        print(f"ERROR: JSON inválido: {exc}", file=sys.stderr)
        return 1

    write_atomic(args.out, text)
    if args.fallback_out is not None:
        write_atomic(args.fallback_out, text)
    print(
        f"OK: snapshot generado ({len(snapshot['locations'])} ubicaciones, "
        f"{len(snapshot['news']['items'])} noticias) -> {args.out}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
