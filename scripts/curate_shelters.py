"""Curaduría del directorio de refugios de Asunción (CLI y workflow).

Lee la matriz pública del Portal Municipal de Emergencia de Asunción y genera
`scripts/data/shelters.json` SIN datos personales (no copia contactos, teléfonos
ni nombres de responsables). El workflow `snapshot.yml` la ejecuta en cada
corrida como paso best-effort; si la fuente falla o viene incompleta, no
sobrescribe el archivo válido anterior.

Uso:
    python scripts/curate_shelters.py [--source-csv ruta.csv] [--out scripts/data/shelters.json]
"""
from __future__ import annotations

import argparse
import csv
import io
import json
import os
import re
import sys
import tempfile
from datetime import datetime, timedelta
from pathlib import Path
from zoneinfo import ZoneInfo

import requests

from sources.http import get_with_retries

TZ = ZoneInfo("America/Asuncion")
SOURCE_URL = "https://emergencia.asuncion.gov.py/"
CSV_URL = "https://emergencia.asuncion.gov.py/api/refugios"
USER_AGENT = "ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"
OUT_DEFAULT = Path(__file__).resolve().parent / "data" / "shelters.json"
MIN_SHELTER_ITEMS = 100


def _int_or_none(raw: str | None) -> int | None:
    if raw is None:
        return None
    text = raw.strip()
    if not text:
        return None
    text = re.sub(r"[^\d-]", "", text)
    if not text or text == "-":
        return None
    try:
        value = int(text)
    except ValueError:
        return None
    return value if 0 <= value <= 1_000_000 else None


def _coord(raw: str | None, low: float, high: float) -> float | None:
    if raw is None:
        return None
    text = raw.strip().replace(",", ".")
    if not text:
        return None
    try:
        value = float(text)
    except ValueError:
        return None
    return round(value, 6) if low <= value <= high else None


def _clean(raw: str | None, max_len: int) -> str | None:
    if raw is None:
        return None
    text = re.sub(r"\s+", " ", raw).strip()
    return text[:max_len] if text else None


def _maps_url(raw: str | None) -> str | None:
    if raw is None:
        return None
    value = raw.strip()
    if not value or len(value) > 300:
        return None
    if not value.startswith("https://"):
        return None
    if not any(
        value.startswith(prefix)
        for prefix in (
            "https://maps.app.goo.gl/",
            "https://maps.google.com/",
            "https://www.google.com/maps/",
            "https://goo.gl/maps/",
        )
    ):
        return None
    return value


def _latest_daily_column(headers: list[str]) -> tuple[int, str] | None:
    latest: tuple[int, str, tuple[int, int]] | None = None
    for index, header in enumerate(headers):
        match = re.fullmatch(r"(\d{1,2})/(\d{1,2})", header.strip())
        if not match:
            continue
        key = (int(match.group(2)), int(match.group(1)))
        if latest is None or key > latest[2]:
            latest = (index, header.strip(), key)
    if latest is None:
        return None
    return latest[0], latest[1]


def curate_from_csv(text: str, now: datetime | None = None) -> dict:
    now = (now or datetime.now(TZ)).astimezone(TZ)
    rows = list(csv.reader(io.StringIO(text)))
    header_index = None
    for index, row in enumerate(rows):
        if any("Nombre del refugio" in cell for cell in row):
            header_index = index
            break
    if header_index is None:
        raise ValueError("No se encontró la fila de encabezados de refugios")
    headers = rows[header_index]
    col = {name.strip(): idx for idx, name in enumerate(headers)}
    latest = _latest_daily_column(headers)
    daily_index = latest[0] if latest else None
    daily_month, daily_day = (int(x) for x in latest[1].split("/")) if latest else (0, 0)
    cutoff_year = now.year
    source_cutoff = None
    if latest:
        try:
            source_cutoff = datetime(cutoff_year, daily_month, daily_day, tzinfo=TZ).date().isoformat()
        except ValueError:
            source_cutoff = None
    if source_cutoff is None:
        source_cutoff = now.date().isoformat()

    items = []
    seen_ids: set[str] = set()
    for row_index, row in enumerate(rows[header_index + 1:], start=1):
        if len(row) <= 2 or not row[2].strip():
            continue
        number = _clean(row[1], 20) if len(row) > 1 else None
        item_id = _clean(row[0], 120) or f"asu-{number or row_index:0>3}"
        if item_id in seen_ids:
            continue
        seen_ids.add(item_id)
        name = _clean(row[2], 120)
        if not name:
            continue
        zona = _clean(row[col["Zona"]] if "Zona" in col and len(row) > col["Zona"] else None, 100)
        grupo = _clean(row[col["GRUPO"]] if "GRUPO" in col and len(row) > col["GRUPO"] else None, 60)
        maps_url = _maps_url(row[col["Link Google Maps"]] if "Link Google Maps" in col and len(row) > col["Link Google Maps"] else None)
        capacity = _int_or_none(row[col["Cantidad de Familias"]] if "Cantidad de Familias" in col and len(row) > col["Cantidad de Familias"] else None)
        families = _int_or_none(row[daily_index] if daily_index is not None and len(row) > daily_index else None)
        # Coordinates live in the last two columns of the sheet (header misaligned
        # because of multiline cells): latitude then longitude.
        lat = _coord(row[-2] if len(row) >= 2 else None, -90.0, 90.0)
        lon = _coord(row[-1] if len(row) >= 2 else None, -180.0, 180.0)
        if lat is not None and not (-28.0 <= lat <= -19.0):
            lat = None
        if lon is not None and not (-63.0 <= lon <= -54.0):
            lon = None
        if lat is None or lon is None:
            lat = lon = None
        items.append(
            {
                "id": item_id[:90],
                "nombre": name,
                "zona": zona,
                "grupo": grupo,
                "maps_url": maps_url,
                "capacidad_familias": capacity,
                "familias_reportadas": families,
                "familias_fecha": source_cutoff if families is not None else None,
                "lat": lat,
                "lon": lon,
                "ocupacion_actual": None,
                "estado_operativo": None,
            }
        )

    if len(items) < MIN_SHELTER_ITEMS:
        raise ValueError(
            f"Directorio de refugios incompleto: {len(items)} items "
            f"(mínimo {MIN_SHELTER_ITEMS})"
        )
    verified_at = now.date().isoformat()
    valid_until = (now + timedelta(days=2)).replace(hour=23, minute=59, second=59, microsecond=0)
    return {
        "generated_at": now.isoformat(timespec="seconds"),
        "source_cutoff": source_cutoff,
        "verified_at": verified_at,
        "valid_until": valid_until.isoformat(timespec="seconds"),
        "national_context": {
            "count": 230,
            "label": "Albergues activos informados por Cecam",
            "source": "La Nación",
            "source_url": "https://www.lanacion.com.py/pais/2026/12/27/la-sen-intensifica-asistencia-ante-inundaciones-que-afectan-a-casi-46000-familias",
            "date": "2026-12-27",
            "note": "Cifra agregada de contexto; no es un directorio ni informa ocupación.",
        },
        "asuncion": {
            "source_name": "Municipalidad de Asunción · Portal Municipal de Emergencia",
            "source_url": SOURCE_URL,
            "source_cutoff": source_cutoff,
            "tipo": "oficial_municipal",
            "nota": "Capacidad prevista (no ocupación). Celdas vacías = sin dato. Validar ubicaciones antes de uso operativo.",
            "items": items,
        },
        "references": [
            {
                "city_id": "pilar",
                "city_name": "Pilar",
                "title": "Plan de Contingencia Municipal 2026 · albergues previstos",
                "description": "El plan oficial detalla el Polideportivo Roberto Cabañas (Villa Paso) y la Cruz Roja Filial Pilar. Es un plan de contingencia, no un reporte de apertura u ocupación actual.",
                "tipo": "plan_oficial",
                "source_name": "Municipalidad de Pilar",
                "source_url": "https://pilar.gov.py/plan-de-contingencia-municipal/",
                "date": "2026",
                "nota": "Estado operativo y ocupación: sin dato oficial.",
            },
            {
                "city_id": "encarnacion",
                "city_name": "Encarnación",
                "title": "Albergue Ex DIBEN habilitado",
                "description": "Comunicado municipal del 14/12/2026 informa el albergue del Ex DIBEN como punto de resguardo. No publica dirección, capacidad ni ocupación.",
                "tipo": "comunicado_oficial",
                "source_name": "Municipalidad de Encarnación",
                "source_url": "https://encarnacion.gov.py/noticias/comunicado-urgente-alerta-por-lluvias-intensas-en-encarnacion/",
                "date": "2026-12-14",
                "nota": "Estado operativo y ocupación: sin dato oficial.",
            },
            {
                "city_id": "concepcion",
                "city_name": "Concepción",
                "title": "Refugios en barrios y COE municipal",
                "description": "Reportes oficiales mencionan el COE en la Casa de la Cultura y refugios en San Luis, General Díaz, Pa'i Pintos y Aquino Cué, sin listado nominal público. OPS/OMS informó 16 refugios al 17/12/2026.",
                "tipo": "referencia_oficial",
                "source_name": "OPS/OMS · Reporte de Situación #3",
                "source_url": "https://paho.org/sites/default/files/2026/12/sitrep3el-ninodic201226.pdf",
                "date": "2026-12-20",
                "nota": "Sin listado nominal, direcciones ni ocupación oficial verificada.",
            },
            {
                "city_id": "villeta",
                "city_name": "Villeta",
                "title": "Sin listado oficial nominal verificado",
                "description": "No se encontró un directorio oficial publicado por la Municipalidad de Villeta. Consultá al COE municipal o a la Municipalidad antes de trasladarte.",
                "tipo": "sin_dato_oficial",
                "source_name": "Modo Alerta · verificación 27/12/2026",
                "source_url": "https://municipalidadvilleta.gov.py/contacto/",
                "date": "2026-12-27",
                "nota": "Sin listado, direcciones, capacidad ni ocupación oficial verificada.",
            },
            {
                "city_id": "ciudad_del_este",
                "city_name": "Ciudad del Este",
                "title": "Sin listado oficial nominal verificado",
                "description": "No se encontró un directorio oficial publicado en el sitio municipal. Consultá al COE de Ciudad del Este o a la Municipalidad antes de trasladarte.",
                "tipo": "sin_dato_oficial",
                "source_name": "Modo Alerta · verificación 27/12/2026",
                "source_url": "https://mcde.gov.py/",
                "date": "2026-12-27",
                "nota": "Sin listado, direcciones, capacidad ni ocupación oficial verificada.",
            },
        ],
    }


def write_atomic(path: Path, text: str) -> None:
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, tmp_name = tempfile.mkstemp(
        prefix=f".{path.name}.", suffix=".tmp", dir=str(path.parent)
    )
    try:
        with os.fdopen(fd, "w", encoding="utf-8", newline="\n") as handle:
            handle.write(text)
            handle.flush()
            os.fsync(handle.fileno())
        os.replace(tmp_name, path)
    except BaseException:
        try:
            os.unlink(tmp_name)
        except FileNotFoundError:
            pass
        raise


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Genera shelters.json curado sin PII")
    parser.add_argument("--source-csv", type=Path, default=None)
    parser.add_argument("--out", type=Path, default=OUT_DEFAULT)
    args = parser.parse_args(argv)
    if args.source_csv is not None:
        text = args.source_csv.read_text(encoding="utf-8")
    else:
        response = get_with_retries(
            requests.Session(),
            CSV_URL,
            headers={"User-Agent": USER_AGENT},
            timeout=(10, 30),
        )
        response.encoding = "utf-8"
        text = response.text
    payload = curate_from_csv(text)
    write_atomic(
        args.out,
        json.dumps(payload, ensure_ascii=False, indent=1) + "\n",
    )
    count = len(payload["asuncion"]["items"])
    with_coords = sum(1 for item in payload["asuncion"]["items"] if item["lat"] is not None)
    print(
        f"OK: {count} refugios de Asunción ({with_coords} con coordenadas), "
        f"corte {payload['source_cutoff']}, vigencia hasta {payload['valid_until']} -> {args.out}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
