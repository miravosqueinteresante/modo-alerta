#!/usr/bin/env python3
"""Healthcheck del snapshot publicado para detectar datos viejos o pronóstico vencido."""
from __future__ import annotations

import argparse
import json
import sys
import time
from datetime import date, datetime
from zoneinfo import ZoneInfo

import requests

TZ = ZoneInfo("America/Asuncion")
USER_AGENT = "ModoAlerta-healthcheck/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"


def _parse_datetime(value) -> datetime | None:
    if not isinstance(value, str):
        return None
    try:
        parsed = datetime.fromisoformat(value.replace("Z", "+00:00"))
    except ValueError:
        return None
    if parsed.tzinfo is None:
        parsed = parsed.replace(tzinfo=TZ)
    return parsed.astimezone(TZ)


def _parse_date(value) -> date | None:
    if not isinstance(value, str):
        return None
    try:
        return date.fromisoformat(value)
    except ValueError:
        return None


def assess_health(
    snapshot: dict,
    now: datetime,
    *,
    max_age_minutes: int = 60,
    forecast_warn_days: int = 3,
) -> tuple[list[str], list[str]]:
    errors: list[str] = []
    warnings: list[str] = []
    generated = _parse_datetime(snapshot.get("generated_at"))
    if generated is None:
        errors.append("snapshot.generated_at inválido o ausente")
    else:
        age_minutes = (now - generated).total_seconds() / 60.0
        if age_minutes > max_age_minutes:
            errors.append(
                f"snapshot desactualizado: {int(age_minutes)} min "
                f"(límite {max_age_minutes} min)"
            )
        elif age_minutes < -10:
            errors.append("snapshot.generated_at está en el futuro")

    crisis = snapshot.get("crisis") if isinstance(snapshot.get("crisis"), dict) else {}
    forecast = crisis.get("forecast") if isinstance(crisis.get("forecast"), dict) else None
    if forecast is not None:
        valid_until = _parse_date(forecast.get("valido_hasta"))
        if valid_until is None:
            errors.append("crisis.forecast.valido_hasta inválido")
        else:
            days_left = (valid_until - now.date()).days
            if days_left < 0:
                errors.append(
                    f"pronóstico DMH vencido el {valid_until.isoformat()}; actualizar boletín"
                )
            elif days_left <= forecast_warn_days:
                warnings.append(
                    f"pronóstico DMH vence en {days_left} día(s) "
                    f"({valid_until.isoformat()}); actualizar boletín DMH"
                )

    shelters = crisis.get("shelters") if isinstance(crisis.get("shelters"), dict) else None
    if shelters is not None:
        shelters_until = _parse_datetime(shelters.get("valid_until"))
        if shelters_until is not None and shelters_until <= now:
            warnings.append(
                f"refugios vencidos desde {shelters_until.isoformat()}; "
                "la app oculta el listado (fail-closed)"
            )
    return errors, warnings


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Verifica salud del snapshot publicado")
    parser.add_argument("--url", required=True)
    parser.add_argument("--max-age-minutes", type=int, default=60)
    parser.add_argument("--forecast-warn-days", type=int, default=3)
    parser.add_argument("--timeout", type=float, default=20.0)
    args = parser.parse_args(argv)
    try:
        response = requests.get(
            args.url,
            params={"v": str(int(time.time()))},
            headers={"User-Agent": USER_AGENT, "Cache-Control": "no-cache"},
            timeout=args.timeout,
        )
        response.raise_for_status()
        snapshot = response.json()
        if not isinstance(snapshot, dict):
            raise ValueError("snapshot no es un objeto JSON")
    except Exception as exc:  # noqa: BLE001
        print(f"ERROR healthcheck: {type(exc).__name__}: {exc}", file=sys.stderr)
        return 1

    errors, warnings = assess_health(
        snapshot,
        datetime.now(TZ),
        max_age_minutes=args.max_age_minutes,
        forecast_warn_days=args.forecast_warn_days,
    )
    for warning in warnings:
        print(f"AVISO: {warning}", file=sys.stderr)
    if errors:
        for error in errors:
            print(f"ERROR: {error}", file=sys.stderr)
        return 1
    print(
        f"OK: snapshot {snapshot.get('generated_at')} sano "
        f"(máximo {args.max_age_minutes} min)"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
