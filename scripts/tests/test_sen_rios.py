from datetime import date

import pytest

from sources.sen_rios import SourceParseError, parse_sen


def test_parse_fixture_reads_six_locations(fixtures_dir):
    html = (fixtures_dir / "sen_lluvias_2026-12-27.html").read_text(encoding="utf-8")
    parsed = parse_sen(html, cut_date=date(2026, 12, 27))

    expected = {
        "Asunción": (9.17, 8.0),
        "Concepción": (9.62, -7.0),
        "Villeta": (9.09, 9.0),
        "Pilar": (9.37, 12.0),
        "Encarnación": (10.28, 2.0),
        "Ciudad del Este": (31.53, -118.0),
    }
    for station, (level, change) in expected.items():
        assert parsed[station]["value_m"] == level
        assert parsed[station]["change_cm"] == change
        assert parsed[station]["observed_at"] == "2026-12-27"
        assert parsed[station]["source"] == "SEN"
        assert parsed[station]["source_url"].startswith("https://sen.gov.py/")


def test_arrows_and_meter_units_are_normalized():
    html = """
    <table>
      <tr><th>Estación</th><th>Nivel</th><th>Desde ayer</th><th>Tendencia</th></tr>
      <tr><td>Río Paraguay</td></tr>
      <tr><td>Asunción</td><td>9,17</td><td>↑ +8 cm</td><td></td></tr>
      <tr><td>Ciudad del Este</td><td>31,53</td><td>↓ -1,18 m</td><td></td></tr>
      <tr><td>Pilar</td><td>9,37</td><td>↓ 12 cm</td><td></td></tr>
      <tr><td>Villeta</td><td>9,09</td><td>· 0 cm</td><td></td></tr>
    </table>
    """
    parsed = parse_sen(html, cut_date=date(2026, 12, 27))
    assert parsed["Asunción"]["change_cm"] == 8.0
    assert parsed["Ciudad del Este"]["change_cm"] == -118.0
    assert parsed["Pilar"]["change_cm"] == -12.0
    assert parsed["Villeta"]["change_cm"] == 0.0


def test_without_table_raises():
    with pytest.raises(SourceParseError):
        parse_sen("<html><body>sin tabla</body></html>", cut_date=date(2026, 12, 27))
