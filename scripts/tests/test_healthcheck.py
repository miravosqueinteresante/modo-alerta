from datetime import datetime
from zoneinfo import ZoneInfo

from check_published_health import assess_health

TZ = ZoneInfo("America/Asuncion")
NOW = datetime(2026, 12, 31, 10, 0, tzinfo=TZ)


def _snapshot(generated_at="2026-12-31T09:30:00-03:00", forecast="2027-01-05", shelters="2027-01-02T23:59:59-03:00"):
    return {
        "generated_at": generated_at,
        "crisis": {
            "forecast": {"valido_hasta": forecast},
            "shelters": {"valid_until": shelters},
        },
    }


def test_fresh_snapshot_passes_with_no_errors():
    errors, warnings = assess_health(_snapshot(), NOW, max_age_minutes=60, forecast_warn_days=3)
    assert errors == []
    assert warnings == []


def test_stale_snapshot_fails():
    errors, _warnings = assess_health(
        _snapshot(generated_at="2026-12-31T07:00:00-03:00"),
        NOW,
        max_age_minutes=60,
    )
    assert any("desactualizado" in error for error in errors)


def test_expired_forecast_is_error_and_expired_shelters_only_warning():
    errors, warnings = assess_health(
        _snapshot(forecast="2026-12-30", shelters="2026-12-30T23:59:59-03:00"),
        NOW,
    )
    assert any("pronóstico DMH vencido" in error for error in errors)
    assert any("refugios vencidos" in warning.lower() for warning in warnings)


def test_forecast_near_expiry_warns():
    errors, warnings = assess_health(_snapshot(forecast="2027-01-02"), NOW, forecast_warn_days=3)
    assert errors == []
    assert any("pronóstico DMH" in warning for warning in warnings)
