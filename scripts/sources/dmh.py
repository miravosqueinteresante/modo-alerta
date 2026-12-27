from __future__ import annotations

import re
import unicodedata
from datetime import datetime

import requests
from bs4 import BeautifulSoup

DMH_URL = "https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php"
USER_AGENT = "ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"


class SourceParseError(Exception):
    pass


def fetch_dmh(session: requests.Session, timeout: float = 15.0) -> str:
    response = session.get(DMH_URL, headers={"User-Agent": USER_AGENT}, timeout=timeout)
    response.raise_for_status()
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


def parse_dmh(html: str) -> dict[str, dict]:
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
        if len(headers) < 4:
            continue
        if headers[0] != "localidad" or not headers[1].startswith("fecha"):
            continue
        if not headers[2].startswith("nivel") or not headers[3].startswith("variacion"):
            continue
        found_table = True
        for row in rows[1:]:
            cells = row.find_all(["td", "th"])
            if len(cells) < 4:
                continue
            station = _clean(cells[0].get_text(" ", strip=True))
            observed_at = _parse_date(cells[1].get_text(" ", strip=True))
            value_m = _number(_clean(cells[2].get_text(" ", strip=True)))
            change_cm = _parse_variation_cm(cells[3].get_text(" ", strip=True))
            if not station or observed_at is None or value_m is None or change_cm is None:
                continue
            result[station] = {
                "station": station,
                "value_m": round(value_m, 2),
                "change_cm": change_cm,
                "observed_at": observed_at,
                "source": "DMH",
                "source_url": DMH_URL,
            }
    if not found_table:
        raise SourceParseError("No se encontraron las tablas de DMH convencional")
    return result
