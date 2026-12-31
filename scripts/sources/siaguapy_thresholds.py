from __future__ import annotations

import re

import requests

from sources.http import get_with_retries

USER_AGENT = "ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"

THRESHOLD_URLS: dict[str, str] = {
    "Asunción": "https://siaguapy.mades.gov.py/historico-datos/12/asuncion",
    "Concepción": "https://siaguapy.mades.gov.py/historico-datos/8/concepcion",
    "Villeta": "https://siaguapy.mades.gov.py/historico-datos/11/villeta",
    "Pilar": "https://siaguapy.mades.gov.py/historico-datos/16/pilar",
}

MIN_LEVEL_M = -5.0
MAX_LEVEL_M = 45.0


class ThresholdParseError(Exception):
    pass


def _text(html: str) -> str:
    cleaned = re.sub(r"<script.*?</script>", " ", html or "", flags=re.S | re.I)
    cleaned = re.sub(r"<style.*?</style>", " ", cleaned, flags=re.S | re.I)
    cleaned = re.sub(r"<[^>]+>", " ", cleaned)
    return re.sub(r"\s+", " ", cleaned)


def _number(pattern: str, text: str, label: str) -> float:
    match = re.search(pattern, text, flags=re.I)
    if not match:
        raise ThresholdParseError(f"Umbral faltante: {label}")
    try:
        return round(float(match.group(1).replace(",", ".")), 2)
    except ValueError as exc:
        raise ThresholdParseError(f"Umbral inválido: {label}") from exc


def parse_thresholds(html: str, source_url: str) -> dict:
    text = _text(html)
    alerta = _number(r"Alerta:\s*([+-]?\d+(?:[.,]\d+)?)\s*m\b", text, "alerta")
    critico = _number(r"Cr[ií]tico:\s*([+-]?\d+(?:[.,]\d+)?)\s*m\b", text, "critico")
    desastre = _number(r"Desastre:\s*([+-]?\d+(?:[.,]\d+)?)\s*m\b", text, "desastre")
    values = (alerta, critico, desastre)
    if not all(MIN_LEVEL_M <= value <= MAX_LEVEL_M for value in values):
        raise ThresholdParseError("Umbral fuera de rango")
    if not (alerta < critico < desastre):
        raise ThresholdParseError("Umbrales no crecientes")
    return {
        "alerta_m": alerta,
        "critico_m": critico,
        "desastre_m": desastre,
        "source": "SIAGUAPY",
        "source_url": source_url,
    }


def fetch_thresholds(session: requests.Session, timeout: float = 15.0) -> dict[str, dict]:
    result: dict[str, dict] = {}
    for station, url in THRESHOLD_URLS.items():
        try:
            response = get_with_retries(
                session, url, headers={"User-Agent": USER_AGENT}, timeout=timeout
            )
            result[station] = parse_thresholds(response.text, url)
        except Exception:  # noqa: BLE001 - one station failing must not break the snapshot
            continue
    if not result:
        raise ThresholdParseError("No se pudieron obtener umbrales de SIAGUAPY")
    return result
