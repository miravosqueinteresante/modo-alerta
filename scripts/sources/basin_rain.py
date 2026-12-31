from __future__ import annotations

from datetime import date, datetime

import requests

from sources.http import get_with_retries

OPEN_METEO_URL = "https://api.open-meteo.com/v1/forecast"
USER_AGENT = "ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"
SOURCE_URL = "https://open-meteo.com/"
LABEL = "Lluvia modelada en cuencas aguas arriba (no es observación oficial ni alerta)"

BASINS: list[dict] = [
    {
        "id": "alto_paraguay",
        "name": "Cuenca alta del Río Paraguay (Pantanal)",
        "points": [
            {"name": "Cáceres", "lat": -16.07, "lon": -57.68},
            {"name": "Corumbá", "lat": -19.01, "lon": -57.65},
            {"name": "Porto Murtinho", "lat": -21.70, "lon": -57.88},
        ],
    },
    {
        "id": "alto_parana",
        "name": "Cuenca alta del Río Paraná (Brasil/Itaipú)",
        "points": [
            {"name": "Foz do Iguaçu", "lat": -25.55, "lon": -54.58},
            {"name": "Guaíra", "lat": -24.08, "lon": -54.25},
            {"name": "Porto Primavera", "lat": -22.49, "lon": -52.96},
        ],
    },
]

MIN_DAILY_ENTRIES = 30
MAX_DAILY_ENTRIES = 31


class BasinRainParseError(Exception):
    pass


def parse_daily(payload: dict, before_date: date) -> list[dict]:
    try:
        daily = payload["daily"]
        times = daily["time"]
        values = daily["precipitation_sum"]
    except (KeyError, TypeError) as exc:
        raise BasinRainParseError("Respuesta diaria de Open-Meteo incompleta") from exc
    if not isinstance(times, list) or not isinstance(values, list) or len(times) != len(values):
        raise BasinRainParseError("Serie diaria de Open-Meteo inválida")
    entries: list[dict] = []
    for raw_time, raw_value in zip(times, values):
        if raw_time is None or raw_value is None:
            continue
        try:
            day = date.fromisoformat(str(raw_time))
            mm = float(raw_value)
        except (ValueError, TypeError):
            continue
        if day >= before_date:
            continue
        if mm != mm or not (0.0 <= mm <= 500.0):
            continue
        entries.append({"date": day.isoformat(), "mm": round(mm, 2)})
    entries.sort(key=lambda item: item["date"])
    entries = entries[-MAX_DAILY_ENTRIES:]
    if len(entries) < MIN_DAILY_ENTRIES:
        raise BasinRainParseError("Serie diaria insuficiente")
    return entries


def fetch_point_daily(
    session: requests.Session,
    lat: float,
    lon: float,
    generated_at: datetime,
    timeout: float = 20.0,
) -> list[dict]:
    params = {
        "latitude": lat,
        "longitude": lon,
        "daily": "precipitation_sum",
        "past_days": 31,
        "forecast_days": 1,
        "timezone": "America/Asuncion",
    }
    response = get_with_retries(
        session,
        OPEN_METEO_URL,
        params=params,
        headers={"User-Agent": USER_AGENT},
        timeout=timeout,
    )
    return parse_daily(response.json(), generated_at.date())


def fetch_basin_rain(
    session: requests.Session, generated_at: datetime, timeout: float = 20.0
) -> dict | None:
    basins_out: list[dict] = []
    for basin in BASINS:
        points_out: list[dict] = []
        for point in basin["points"]:
            try:
                daily = fetch_point_daily(
                    session, point["lat"], point["lon"], generated_at, timeout=timeout
                )
            except Exception:  # noqa: BLE001 - skip a failing proxy point
                continue
            points_out.append(
                {
                    "name": point["name"],
                    "lat": point["lat"],
                    "lon": point["lon"],
                    "daily": daily,
                }
            )
        if len(points_out) >= 2:
            basins_out.append(
                {"id": basin["id"], "name": basin["name"], "points": points_out}
            )
    if not basins_out:
        return None
    return {
        "modeled_at": generated_at.isoformat(timespec="seconds"),
        "provider": "Open-Meteo",
        "source_url": SOURCE_URL,
        "label": LABEL,
        "basins": basins_out,
    }
