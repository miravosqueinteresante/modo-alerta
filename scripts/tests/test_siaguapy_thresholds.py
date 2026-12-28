import pytest

from sources.siaguapy_thresholds import (
    THRESHOLD_URLS,
    ThresholdParseError,
    parse_thresholds,
)


def test_parse_fixture_thresholds_for_four_siaguapy_stations(fixtures_dir):
    expected = {
        "asuncion": (4.5, 5.5, 8.0),
        "concepcion": (6.0, 7.0, 8.0),
        "villeta": (5.5, 7.5, 8.0),
        "pilar": (8.0, 9.0, 9.5),
    }
    for slug, (alerta, critico, desastre) in expected.items():
        html = (fixtures_dir / f"siaguapy_umbrales_{slug}.html").read_text(encoding="utf-8")
        parsed = parse_thresholds(html, "https://siaguapy.mades.gov.py/historico-datos/x")
        assert parsed["alerta_m"] == alerta
        assert parsed["critico_m"] == critico
        assert parsed["desastre_m"] == desastre
        assert parsed["source"] == "SIAGUAPY"
        assert parsed["source_url"].startswith("https://siaguapy.mades.gov.py/")
    assert set(THRESHOLD_URLS) == {"Asunción", "Concepción", "Villeta", "Pilar"}


def test_invalid_order_or_missing_fields_raise():
    html = "Umbrales de Alerta Alerta: 5 m Crítico: 4 m Desastre: 8 m"
    with pytest.raises(ThresholdParseError):
        parse_thresholds(html, "https://example.com")
    with pytest.raises(ThresholdParseError):
        parse_thresholds("Umbrales de Alerta Alerta: 4 m", "https://example.com")
    with pytest.raises(ThresholdParseError):
        parse_thresholds(
            "Alerta: 4 m Crítico: 5 m Desastre: 99 m", "https://example.com"
        )
