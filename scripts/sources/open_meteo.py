from __future__ import annotations

from datetime import datetime
from zoneinfo import ZoneInfo

import requests

from sources.http import get_with_retries

OPEN_METEO_URL = "https://api.open-meteo.com/v1/forecast"
USER_AGENT = "ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"
TZ = ZoneInfo("America/Asuncion")

CURRENT_FIELDS = (
    "temperature_2m",
    "relative_humidity_2m",
    "apparent_temperature",
    "precipitation",
    "weather_code",
    "cloud_cover",
    "wind_speed_10m",
)
HOURLY_FIELDS = (
    "temperature_2m",
    "precipitation",
    "precipitation_probability",
)


class SourceParseError(Exception):
    pass


def fetch_weather(
    session: requests.Session,
    lat: float,
    lon: float,
    now: datetime | None = None,
    timeout: float = 15.0,
) -> dict:
    params = {
        "latitude": lat,
        "longitude": lon,
        "current": ",".join(CURRENT_FIELDS),
        "hourly": ",".join(HOURLY_FIELDS),
        "timezone": "America/Asuncion",
        "forecast_hours": 25,
    }
    response = get_with_retries(
        session,
        OPEN_METEO_URL,
        params=params,
        headers={"User-Agent": USER_AGENT},
        timeout=timeout,
    )
    return parse_open_meteo(response.json())


def weather_code_to_condition(code: int) -> str:
    if code in (0, 1):
        return "clear"
    if code in (2, 3, 45, 48):
        return "cloudy"
    if 51 <= code <= 67 or 80 <= code <= 82:
        return "rain"
    if 95 <= code <= 99:
        return "storm"
    return "unknown"


def _local_iso(raw: str) -> str:
    value = datetime.fromisoformat(raw)
    if value.tzinfo is None:
        value = value.replace(tzinfo=TZ)
    else:
        value = value.astimezone(TZ)
    return value.isoformat(timespec="seconds")


def _number(raw, name: str) -> float:
    try:
        value = float(raw)
    except (TypeError, ValueError) as exc:
        raise SourceParseError(f"Valor numérico inválido en {name}") from exc
    if value != value or value in (float("inf"), float("-inf")):
        raise SourceParseError(f"Valor numérico inválido en {name}")
    return value


def parse_open_meteo(payload: dict) -> dict:
    try:
        current = payload["current"]
        hourly = payload["hourly"]
        times = hourly["time"]
        temperatures = hourly["temperature_2m"]
        precipitations = hourly["precipitation"]
        probabilities = hourly["precipitation_probability"]
    except (KeyError, TypeError) as exc:
        raise SourceParseError("Respuesta de Open-Meteo incompleta") from exc
    if not times or not (
        len(times) == len(temperatures) == len(precipitations) == len(probabilities)
    ):
        raise SourceParseError("Serie horaria de Open-Meteo inválida")

    modeled_at = _local_iso(str(current["time"]))
    entries = []
    for raw_time, raw_temp, raw_precip, raw_prob in zip(
        times, temperatures, precipitations, probabilities
    ):
        if raw_time is None or raw_temp is None or raw_precip is None or raw_prob is None:
            continue
        entries.append(
            {
                "time": _local_iso(str(raw_time)),
                "precipitation_mm": round(_number(raw_precip, "precipitation_mm"), 2),
                "temperature_c": round(_number(raw_temp, "temperature_c"), 2),
                "precipitation_probability_pct": round(
                    _number(raw_prob, "precipitation_probability_pct"), 1
                ),
            }
        )
    if not entries:
        raise SourceParseError("Open-Meteo no devolvió horas válidas")

    try:
        temperature_c = _number(current["temperature_2m"], "temperature_c")
        apparent_c = _number(current["apparent_temperature"], "apparent_temperature_c")
        humidity_pct = _number(current["relative_humidity_2m"], "relative_humidity_pct")
        cloud_pct = _number(current["cloud_cover"], "cloud_cover_pct")
        precipitation_mm = _number(current["precipitation"], "precipitation_mm")
        wind_kmh = _number(current["wind_speed_10m"], "wind_speed_kmh")
        weather_code_raw = _number(current["weather_code"], "weather_code")
    except KeyError as exc:
        raise SourceParseError("Respuesta de Open-Meteo incompleta") from exc
    if weather_code_raw != int(weather_code_raw):
        raise SourceParseError("weather_code inválido")
    weather_code = int(weather_code_raw)

    return {
        "modeled_at": modeled_at,
        "valid_from": entries[0]["time"],
        "valid_until": entries[-1]["time"],
        "temperature_c": round(temperature_c, 2),
        "apparent_temperature_c": round(apparent_c, 2),
        "relative_humidity_pct": round(humidity_pct, 1),
        "cloud_cover_pct": round(cloud_pct, 1),
        "precipitation_mm": round(precipitation_mm, 2),
        "weather_code": weather_code,
        "wind_speed_kmh": round(wind_kmh, 2),
        "condition": weather_code_to_condition(weather_code),
        "hourly": entries,
        "source": "Open-Meteo",
        "source_url": "https://open-meteo.com/",
    }
