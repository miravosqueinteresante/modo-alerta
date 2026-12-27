from __future__ import annotations

import re
from datetime import date

import requests
from bs4 import BeautifulSoup

SEN_URL = "https://sen.gov.py/lluvias-y-rios/"
USER_AGENT = "ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"


class SourceParseError(Exception):
    pass


def fetch_sen(session: requests.Session, timeout: float = 15.0) -> str:
    response = session.get(SEN_URL, headers={"User-Agent": USER_AGENT}, timeout=timeout)
    response.raise_for_status()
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
    soup = BeautifulSoup(html or "", "html.parser")
    tables = soup.find_all("table")
    if not tables:
        raise SourceParseError("No se encontró la tabla de SEN")
    result: dict[str, dict] = {}
    found_rows = False
    for table in tables:
        for row in table.find_all("tr"):
            cells = row.find_all(["td", "th"])
            if len(cells) < 4:
                continue
            station = _clean(cells[0].get_text(" ", strip=True))
            level_text = _clean(cells[1].get_text(" ", strip=True))
            change_text = _clean(cells[2].get_text(" ", strip=True))
            value_m = _parse_level(level_text)
            change_cm = _parse_change_cm(change_text)
            if not station or value_m is None or change_cm is None:
                continue
            if station.lower() == "estación":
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
        raise SourceParseError("No se encontraron filas válidas en SEN")
    return result
