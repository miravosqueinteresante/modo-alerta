import pytest

from sources.siaguapy import SourceParseError, parse_siaguapy


def test_parse_fixture_reads_four_required_stations(fixtures_dir):
    html = (fixtures_dir / "siaguapy_alertas_2026-12-27.html").read_text(encoding="utf-8")
    parsed = parse_siaguapy(html)

    assert parsed["Asunción"] == {
        "station": "Asunción",
        "value_m": 9.17,
        "status": "desastre",
        "observed_at": "2026-12-27",
        "source": "SIAGUAPY",
        "source_url": "https://siaguapy.mades.gov.py/alertas-hidrologicas",
    }
    assert parsed["Concepción"]["value_m"] == 9.62
    assert parsed["Concepción"]["status"] == "desastre"
    assert parsed["Villeta"]["value_m"] == 9.09
    assert parsed["Villeta"]["status"] == "desastre"
    assert parsed["Pilar"]["value_m"] == 9.37
    assert parsed["Pilar"]["status"] == "critico"


def test_parse_fixture_ignores_tebicuary_and_has_no_trend(fixtures_dir):
    html = (fixtures_dir / "siaguapy_alertas_2026-12-27.html").read_text(encoding="utf-8")
    parsed = parse_siaguapy(html)

    assert "Villa Florida" not in parsed
    assert "Yuty" not in parsed
    assert all("trend" not in item for item in parsed.values())
    assert "Encarnación" not in parsed
    assert "Ciudad del Este" not in parsed


def test_parse_normalizes_comma_status_and_unknown_status():
    html = """
    <table>
      <tr><th>Estación</th><th>Fecha</th><th>Nivel</th><th>Estado</th></tr>
      <tr><td>Asunción</td><td>27/12/26</td><td>9,17 mts</td><td>Crítico</td></tr>
      <tr><td>Pilar</td><td>27/12/26</td><td>9.37 mts</td><td>Inundación</td></tr>
    </table>
    """
    parsed = parse_siaguapy(html)
    assert parsed["Asunción"]["value_m"] == 9.17
    assert parsed["Asunción"]["status"] == "critico"
    assert parsed["Pilar"]["status"] == "sin_dato"


def test_parse_without_table_raises():
    with pytest.raises(SourceParseError):
        parse_siaguapy("<html><body>sin tabla</body></html>")
