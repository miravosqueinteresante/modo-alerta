from __future__ import annotations

import re
import unicodedata
from datetime import datetime

import requests
from bs4 import BeautifulSoup

SIAGUAPY_URL = "https://siaguapy.mades.gov.py/alertas-hidrologicas"
USER_AGENT = "ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"


class SourceParseError(Exception):
    pass


def fetch_siaguapy(session: requests.Session, timeout: float = 15.0) -> str:
    response = session.get(SIAGUAPY_URL, headers={"User-Agent": USER_AGENT}, timeout=timeout)
    response.raise_for_status()
    return response.text


def _clean(text: str) -> str:
    return re.sub(r"\s+", " ", text or "").strip()


def _strip_accents(text: str) -> str:
    return "".join(
        c for c in unicodedata.normalize("NFKD", text) if not unicodedata.combining(c)
    )


def _parse_level(text: str) -> float | None:
    match = re.search(r"-?\d+(?:[.,]\d+)?", _clean(text))
    if not match:
        return None
    try:
        return float(match.group(0).replace(",", "."))
    except ValueError:
        return None


def _parse_date(text: str) -> str | None:
    value = _clean(text)
    for fmt in ("%d/%m/%y", "%d/%m/%Y"):
        try:
            return datetime.strptime(value, fmt).date().isoformat()
        except ValueError:
            continue
    return None


def _normalize_status(text: str) -> str:
    key = _strip_accents(_clean(text).lower())
    mapping = {
        "normal": "normal",
        "sin inconvenientes": "normal",
        "alerta": "alerta",
        "critico": "critico",
        "desastre": "desastre",
    }
    return mapping.get(key, "sin_dato")


def parse_siaguapy(html: str) -> dict[str, dict]:
    soup = BeautifulSoup(html or "", "html.parser")
    result: dict[str, dict] = {}
    found_table = False
    for table in soup.find_all("table"):
        rows = table.find_all("tr")
        if not rows:
            continue
        headers = [
            _strip_accents(_clean(cell.get_text(" ", strip=True)).lower())
            for cell in rows[0].find_all(["th", "td"])
        ]
        if headers[:4] != ["estacion", "fecha", "nivel", "estado"]:
            continue
        found_table = True
        for row in rows[1:]:
            cells = row.find_all(["td", "th"])
            if len(cells) < 4:
                continue
            station = _clean(cells[0].get_text(" ", strip=True))
            observed_at = _parse_date(cells[1].get_text(" ", strip=True))
            value_m = _parse_level(cells[2].get_text(" ", strip=True))
            if not station or observed_at is None or value_m is None:
                continue
            result[station] = {
                "station": station,
                "value_m": value_m,
                "status": _normalize_status(cells[3].get_text(" ", strip=True)),
                "observed_at": observed_at,
                "source": "SIAGUAPY",
                "source_url": SIAGUAPY_URL,
            }
    if not found_table:
        raise SourceParseError("No se encontró la tabla de estaciones de SIAGUAPY")
    return result
