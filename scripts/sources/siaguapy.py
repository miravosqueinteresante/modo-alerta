from __future__ import annotations

import re
import unicodedata
from datetime import datetime

import requests

from sources.html_tables import parse_tables
from sources.http import get_with_retries

SIAGUAPY_URL = "https://siaguapy.mades.gov.py/alertas-hidrologicas"
USER_AGENT = "ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"


class SourceParseError(Exception):
    pass


def fetch_siaguapy(session: requests.Session, timeout: float = 15.0) -> str:
    response = get_with_retries(
        session, SIAGUAPY_URL, headers={"User-Agent": USER_AGENT}, timeout=timeout
    )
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
    tables = parse_tables(html)
    result: dict[str, dict] = {}
    found_table = False
    for table in tables:
        if not table:
            continue
        headers = [_strip_accents(_clean(cell).lower()) for cell in table[0]]
        if headers[:4] != ["estacion", "fecha", "nivel", "estado"]:
            continue
        found_table = True
        for row in table[1:]:
            if len(row) < 4:
                continue
            station = _clean(row[0])
            observed_at = _parse_date(row[1])
            value_m = _parse_level(row[2])
            if not station or observed_at is None or value_m is None:
                continue
            result[station] = {
                "station": station,
                "value_m": value_m,
                "status": _normalize_status(row[3]),
                "observed_at": observed_at,
                "source": "SIAGUAPY",
                "source_url": SIAGUAPY_URL,
            }
    if not found_table:
        raise SourceParseError("No se encontr? la tabla de estaciones de SIAGUAPY")
    return result
