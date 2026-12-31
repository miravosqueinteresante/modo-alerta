import csv
import io
from datetime import datetime
from zoneinfo import ZoneInfo

import pytest

import curate_shelters

TZ = ZoneInfo("America/Asuncion")
NOW = datetime(2026, 12, 31, 10, 0, tzinfo=TZ)


def _csv(rows: int) -> str:
    output = io.StringIO()
    writer = csv.writer(output)
    writer.writerow(
        [
            "ID",
            "N°",
            "Nombre del refugio",
            "Zona",
            "GRUPO",
            "Cantidad de Familias",
            "Link Google Maps",
            "31/12",
            "lat",
            "lon",
        ]
    )
    for index in range(rows):
        writer.writerow(
            [
                f"asu-{index:03d}",
                index + 1,
                f"Refugio {index + 1}",
                "Centro",
                "A",
                "10",
                "https://maps.app.goo.gl/demo",
                str(index),
                "-25.28646",
                "-57.64700",
            ]
        )
    return output.getvalue()


def test_curate_from_csv_returns_privacy_safe_directory_with_48h_validity():
    payload = curate_shelters.curate_from_csv(_csv(100), now=NOW)
    items = payload["asuncion"]["items"]
    assert len(items) == 100
    assert payload["source_cutoff"] == "2026-12-31"
    assert payload["valid_until"] == "2027-01-02T23:59:59-03:00"
    allowed = {
        "id", "nombre", "zona", "grupo", "maps_url", "capacidad_familias",
        "familias_reportadas", "familias_fecha", "lat", "lon",
        "ocupacion_actual", "estado_operativo",
    }
    assert set(items[0]) <= allowed
    assert items[0]["ocupacion_actual"] is None
    assert items[0]["estado_operativo"] is None


def test_curate_rejects_incomplete_directory_and_keeps_existing_file(tmp_path):
    small = tmp_path / "small.csv"
    small.write_text(_csv(2), encoding="utf-8")
    out = tmp_path / "shelters.json"
    out.write_text('{"old": true}\n', encoding="utf-8")
    with pytest.raises(ValueError, match="incompleto"):
        curate_shelters.main(["--source-csv", str(small), "--out", str(out)])
    assert out.read_text(encoding="utf-8") == '{"old": true}\n'
