from __future__ import annotations

import re
from datetime import datetime
from zoneinfo import ZoneInfo

import requests

from sources.http import get_with_retries

AVISOS_URL = "https://www.meteorologia.gov.py/avisos"
USER_AGENT = "ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"
TZ = ZoneInfo("America/Asuncion")


class AvisoParseError(Exception):
    pass


def _visible_text(html: str) -> str:
    cleaned = re.sub(r"<script.*?</script>", " ", html or "", flags=re.S | re.I)
    cleaned = re.sub(r"<style.*?</style>", " ", cleaned, flags=re.S | re.I)
    article = re.search(
        r'<article[^>]*class="[^"]*content[^"]*"[^>]*>(.*?)</article>',
        cleaned,
        flags=re.S | re.I,
    )
    body = article.group(1) if article else cleaned
    body = re.sub(r"<(?:br|/p|/div|/h[1-6]|/li)[^>]*>", "\n", body, flags=re.I)
    body = re.sub(r"<[^>]+>", " ", body)
    lines = [re.sub(r"\s+", " ", line).strip() for line in body.splitlines()]
    return "\n".join(line for line in lines if line)


def _field(text: str, label: str) -> str | None:
    match = re.search(rf"{label}\s*:\s*([^\n]+)", text, flags=re.I)
    if not match:
        return None
    value = re.sub(r"\s+", " ", match.group(1)).strip()
    return value or None


def parse_dmh_aviso(html: str) -> dict | None:
    text = _visible_text(html)
    lowered = text.lower()
    if "no hay aviso" in lowered and "fenómeno esperado" not in lowered and "fenomeno esperado" not in lowered:
        return None
    fenomeno = _field(text, r"Fen[oó]meno esperado")
    fecha = _field(text, r"Fecha")
    hora = _field(text, r"Hora de emisi[oó]n")
    zona = _field(text, r"Zona de cobertura")
    departamentos = _field(text, r"Departamentos afectados")
    if not all([fenomeno, fecha, hora, zona, departamentos]):
        if "no hay aviso" in lowered:
            return None
        raise AvisoParseError("Aviso DMH incompleto")
    fecha_match = re.search(r"(\d{1,2})/(\d{1,2})/(\d{4})", fecha or "")
    hora_match = re.search(r"(\d{1,2}):(\d{2})(?::(\d{2}))?", hora or "")
    if not fecha_match or not hora_match:
        raise AvisoParseError("Fecha u hora de emisión inválidas")
    try:
        emitted = datetime(
            int(fecha_match.group(3)),
            int(fecha_match.group(2)),
            int(fecha_match.group(1)),
            int(hora_match.group(1)),
            int(hora_match.group(2)),
            int(hora_match.group(3) or 0),
            tzinfo=TZ,
        )
    except ValueError as exc:
        raise AvisoParseError("Fecha u hora de emisión inválidas") from exc
    if len(fenomeno) > 300 or len(zona) > 200 or len(departamentos) > 300:
        raise AvisoParseError("Campos del aviso demasiado largos")
    return {
        "fenomeno": fenomeno[:300],
        "fecha": emitted.date().isoformat(),
        "hora": emitted.strftime("%H:%M:%S"),
        "emitido_en": emitted.isoformat(timespec="seconds"),
        "zona": zona[:200],
        "departamentos": departamentos[:300],
        "fuente_url": AVISOS_URL,
    }


def fetch_dmh_aviso(session: requests.Session, timeout: float = 20.0) -> dict | None:
    response = get_with_retries(
        session, AVISOS_URL, headers={"User-Agent": USER_AGENT}, timeout=timeout
    )
    response.encoding = response.apparent_encoding or "utf-8"
    return parse_dmh_aviso(response.text)
