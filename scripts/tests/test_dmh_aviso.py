import pytest

from sources.dmh_aviso import AvisoParseError, parse_dmh_aviso


def test_parse_active_aviso_fixture(fixtures_dir):
    html = (fixtures_dir / "dmh_aviso_activo.html").read_text(encoding="utf-8")
    aviso = parse_dmh_aviso(html)
    assert aviso is not None
    assert aviso["fenomeno"].startswith("Lluvias con tormentas eléctricas")
    assert aviso["fecha"] == "2026-12-27"
    assert aviso["hora"] == "23:02:46"
    assert aviso["emitido_en"] == "2026-12-27T23:02:46-03:00"
    assert aviso["zona"] == "Norte y este de la Región Oriental."
    assert "Canindeyú" in aviso["departamentos"]
    assert aviso["fuente_url"] == "https://www.meteorologia.gov.py/avisos"


def test_parse_no_aviso_fixture_returns_none(fixtures_dir):
    html = (fixtures_dir / "dmh_aviso_sin_aviso.html").read_text(encoding="utf-8")
    assert parse_dmh_aviso(html) is None


def test_incomplete_aviso_raises():
    with pytest.raises(AvisoParseError):
        parse_dmh_aviso("<article class='content'><h3>Fenómeno esperado: Lluvias</h3></article>")
