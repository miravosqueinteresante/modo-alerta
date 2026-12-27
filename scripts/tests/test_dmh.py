import pytest

from sources.dmh import SourceParseError, parse_dmh


def test_parse_fixture_reads_six_locations(fixtures_dir):
    html = (fixtures_dir / "dmh_convencional_2026-12-27.html").read_text(encoding="utf-8")
    parsed = parse_dmh(html)

    assert parsed["Asunción"]["value_m"] == 9.17
    assert parsed["Asunción"]["change_cm"] == 8.0
    assert parsed["Asunción"]["observed_at"] == "2026-12-27"
    assert parsed["Concepción"]["value_m"] == 9.62
    assert parsed["Concepción"]["change_cm"] == -7.0
    assert parsed["Villeta"]["value_m"] == 9.09
    assert parsed["Villeta"]["change_cm"] == 9.0
    assert parsed["Pilar"]["value_m"] == 9.37
    assert parsed["Pilar"]["change_cm"] == 12.0
    assert parsed["Encarnación"]["value_m"] == 10.28
    assert parsed["Encarnación"]["change_cm"] == 2.0
    assert parsed["Encarnación"]["observed_at"] == "2026-12-26"
    assert parsed["Ciudad del Este"]["value_m"] == 31.53
    assert parsed["Ciudad del Este"]["change_cm"] == -118.0
    assert parsed["Ciudad del Este"]["observed_at"] == "2026-12-26"
    assert all(row["source"] == "DMH" for row in parsed.values())


def test_parse_fixture_extracts_historical_min_and_max(fixtures_dir):
    html = (fixtures_dir / "dmh_convencional_2026-12-27.html").read_text(encoding="utf-8")
    parsed = parse_dmh(html)

    assert parsed["Pilar"]["min_historical"] == {"value_m": -0.49, "observed_at": "1944-10-06"}
    assert parsed["Pilar"]["max_historical"] == {"value_m": 10.05, "observed_at": "1983-05-29"}
    assert parsed["Asunción"]["min_historical"] == {"value_m": -1.61, "observed_at": "2024-11-02"}
    assert parsed["Asunción"]["max_historical"] == {"value_m": 9.17, "observed_at": "2026-12-27"}
    assert parsed["Ciudad del Este"]["min_historical"] == {"value_m": 2.71, "observed_at": "2021-07-05"}
    assert parsed["Ciudad del Este"]["max_historical"] == {"value_m": 33.33, "observed_at": "2026-12-23"}


def test_missing_historical_columns_become_none():
    html = """
    <table>
      <tr><th>LOCALIDAD</th><th>FECHA</th><th>NIVEL DEL DÍA</th><th>VARIACIÓN DIARIA</th></tr>
      <tr><td>Asunción</td><td>27-12-2026</td><td>9.17 m</td><td>8 cm</td></tr>
    </table>
    """
    parsed = parse_dmh(html)
    assert parsed["Asunción"]["min_historical"] is None
    assert parsed["Asunción"]["max_historical"] is None


def test_variation_in_meters_and_comma_decimal_are_normalized():
    html = """
    <table>
      <tr><th>LOCALIDAD</th><th>FECHA</th><th>NIVEL DEL DÍA</th><th>VARIACIÓN DIARIA</th></tr>
      <tr><td>Asunción</td><td>27-12-2026</td><td>9,17 m</td><td>-1,18 m</td></tr>
    </table>
    """
    parsed = parse_dmh(html)
    assert parsed["Asunción"]["change_cm"] == -118.0
    assert parsed["Asunción"]["value_m"] == 9.17


def test_table_without_expected_headers_raises():
    with pytest.raises(SourceParseError):
        parse_dmh("<html><body><table><tr><td>x</td></tr></table></body></html>")
