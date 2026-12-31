from __future__ import annotations

import re
import unicodedata
from datetime import datetime

import requests

from sources.html_tables import parse_tables
from sources.http import get_with_retries

DMH_URL = "https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php"
USER_AGENT = "ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"


class SourceParseError(Exception):
    pass


def fetch_dmh(session: requests.Session, timeout: float = 15.0) -> str:
    response = get_with_retries(
        session, DMH_URL, headers={"User-Agent": USER_AGENT}, timeout=timeout
    )
    return response.text


def _clean(text: str) -> str:
    return re.sub(r"\s+", " ", text or "").strip()


def _strip_accents(text: str) -> str:
    return "".join(
        c for c in unicodedata.normalize("NFKD", text) if not unicodedata.combining(c)
    )


def _number(raw: str) -> float | None:
    match = re.search(r"[+-]?\d+(?:[.,]\d+)?", raw)
    if not match:
        return None
    try:
        return float(match.group(0).replace(",", "."))
    except ValueError:
        return None


def _parse_variation_cm(text: str) -> float | None:
    raw = _clean(text)
    value = _number(raw)
    if value is None:
        return None
    lowered = raw.lower()
    if re.search(r"[+-]?\d+(?:[.,]\d+)?\s*m\b", lowered):
        value *= 100.0
    return round(value, 2)


def _parse_date(text: str) -> str | None:
    value = _clean(text)
    for fmt in ("%d-%m-%Y", "%d/%m/%Y"):
        try:
            return datetime.strptime(value, fmt).date().isoformat()
        except ValueError:
            continue
    return None


def _parse_historical(text: str) -> dict | None:
    raw = _clean(text)
    match = re.search(
        r"([+-]?\d+(?:[.,]\d+)?)\s*m\s*-->\s*(\d{2}-\d{2}-\d{4})",
        raw,
        re.IGNORECASE,
    )
    if not match:
        return None
    try:
        value_m = float(match.group(1).replace(",", "."))
    except ValueError:
        return None
    observed_at = _parse_date(match.group(2))
    if observed_at is None:
        return None
    return {"value_m": round(value_m, 2), "observed_at": observed_at}


def parse_dmh(html: str) -> dict[str, dict]:
    tables = parse_tables(html)
    result: dict[str, dict] = {}
    found_table = False
    for table in tables:
        if not table:
            continue
        headers = [_strip_accents(_clean(cell).lower()) for cell in table[0]]
        if len(headers) < 4:
            continue
        if headers[0] != "localidad" or not headers[1].startswith("fecha"):
            continue
        if not headers[2].startswith("nivel") or not headers[3].startswith("variacion"):
            continue
        found_table = True
        for row in table[1:]:
            if len(row) < 4:
                continue
            station = _clean(row[0])
            observed_at = _parse_date(row[1])
            value_m = _number(_clean(row[2]))
            change_cm = _parse_variation_cm(row[3])
            if not station or observed_at is None or value_m is None or change_cm is None:
                continue
            result[station] = {
                "station": station,
                "value_m": round(value_m, 2),
                "change_cm": change_cm,
                "observed_at": observed_at,
                "source": "DMH",
                "source_url": DMH_URL,
                "min_historical": _parse_historical(row[4]) if len(row) > 4 else None,
                "max_historical": _parse_historical(row[5]) if len(row) > 5 else None,
            }
    if not found_table:
        raise SourceParseError("No se encontraron las tablas de DMH convencional")
    return result
