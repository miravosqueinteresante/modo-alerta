from __future__ import annotations

import re
from datetime import date

import requests

from sources.html_tables import parse_tables
from sources.http import get_with_retries

SEN_URL = "https://sen.gov.py/lluvias-y-rios/"
USER_AGENT = "ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"


class SourceParseError(Exception):
    pass


def fetch_sen(session: requests.Session, timeout: float = 15.0) -> str:
    response = get_with_retries(
        session, SEN_URL, headers={"User-Agent": USER_AGENT}, timeout=timeout
    )
    return response.text


def _clean(text: str) -> str:
    return re.sub(r"\s+", " ", text or "").strip()


def _parse_level(text: str) -> float | None:
    match = re.search(r"-?\d+(?:[.,]\d+)?", _clean(text))
    if not match:
        return None
    try:
        return round(float(match.group(0).replace(",", ".")), 2)
    except ValueError:
        return None


def _parse_change_cm(text: str) -> float | None:
    raw = _clean(text)
    match = re.search(r"([+-]?\d+(?:[.,]\d+)?)\s*(cm|m)\b", raw.lower())
    if not match:
        return None
    try:
        value = float(match.group(1).replace(",", "."))
    except ValueError:
        return None
    if match.group(2) == "m":
        value *= 100.0
    if raw.startswith("↓") and value > 0:
        value = -value
    elif raw.startswith("↑") and value < 0:
        value = abs(value)
    return round(value, 2)


def parse_sen(html: str, cut_date: date) -> dict[str, dict]:
    tables = parse_tables(html)
    if not tables:
        raise SourceParseError("No se encontr? la tabla de SEN")
    result: dict[str, dict] = {}
    found_rows = False
    for table in tables:
        for row in table:
            if len(row) < 4:
                continue
            station = _clean(row[0])
            value_m = _parse_level(row[1])
            change_cm = _parse_change_cm(row[2])
            if not station or value_m is None or change_cm is None:
                continue
            if station.lower() == "estaci?n":
                continue
            found_rows = True
            result[station] = {
                "station": station,
                "value_m": value_m,
                "change_cm": change_cm,
                "observed_at": cut_date.isoformat(),
                "source": "SEN",
                "source_url": SEN_URL,
            }
    if not found_rows:
        raise SourceParseError("No se encontraron filas v?lidas en SEN")
    return result
