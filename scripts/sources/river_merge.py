from __future__ import annotations

from datetime import date, timedelta
from math import isfinite

from sources.dmh import DMH_URL
from sources.sen_rios import SEN_URL
from sources.siaguapy import SIAGUAPY_URL

ALLOWED_STATUSES = {"normal", "alerta", "critico", "desastre", "sin_dato"}
MIN_LEVEL_M = -5.0
MAX_LEVEL_M = 45.0
RECORD_TOLERANCE_M = 0.005


def _acceptable(entry: dict | None, today: date, max_age_days: int = 2) -> bool:
    if not entry:
        return False
    raw_date = entry.get("observed_at")
    if not raw_date:
        return False
    try:
        observed = date.fromisoformat(raw_date)
    except ValueError:
        return False
    age_days = (today - observed).days
    return 0 <= age_days <= max_age_days


def _valid_status(raw: str | None) -> str:
    return raw if raw in ALLOWED_STATUSES else "sin_dato"


def _valid_level(value_m) -> bool:
    return (
        isinstance(value_m, (int, float))
        and not isinstance(value_m, bool)
        and isfinite(value_m)
        and MIN_LEVEL_M <= value_m <= MAX_LEVEL_M
    )


def _historical_milestone(kind: str, raw: dict | None) -> dict | None:
    if not isinstance(raw, dict):
        return None
    value_m = raw.get("value_m")
    observed_at = raw.get("observed_at")
    if not _valid_level(value_m) or not isinstance(observed_at, str):
        return None
    try:
        date.fromisoformat(observed_at)
    except ValueError:
        return None
    return {
        "kind": kind,
        "value_m": round(float(value_m), 2),
        "observed_at": observed_at,
        "source": "DMH",
    }


def _build_milestones(
    level: dict | None,
    trend: dict | None,
    dmh_row: dict | None,
) -> list[dict]:
    if not level or not _valid_level(level.get("value_m")) or not level.get("observed_at"):
        return []

    current = {
        "kind": "actual",
        "value_m": round(float(level["value_m"]), 2),
        "observed_at": level["observed_at"],
        "source": level.get("source") or "DMH",
    }
    max_historico = _historical_milestone(
        "max_historico", (dmh_row or {}).get("max_historical")
    )
    min_historico = _historical_milestone(
        "min_historico", (dmh_row or {}).get("min_historical")
    )

    keep_max = max_historico is not None
    if max_historico is not None:
        diff = current["value_m"] - max_historico["value_m"]
        if diff >= -RECORD_TOLERANCE_M:
            current["record"] = (
                "max_equal" if abs(diff) <= RECORD_TOLERANCE_M else "new_max"
            )
            keep_max = False

    ayer = None
    if (
        trend
        and trend.get("change_cm") is not None
        and trend.get("observed_at") == level.get("observed_at")
        and trend.get("source") in {"DMH", "SEN"}
    ):
        try:
            level_day = date.fromisoformat(level["observed_at"])
        except ValueError:
            level_day = None
        if level_day is not None:
            change_cm = trend["change_cm"]
            if isinstance(change_cm, (int, float)) and not isinstance(change_cm, bool) and isfinite(change_cm):
                value = round(float(level["value_m"]) - float(change_cm) / 100.0, 2)
                if _valid_level(value):
                    ayer = {
                        "kind": "ayer",
                        "value_m": value,
                        "observed_at": (level_day - timedelta(days=1)).isoformat(),
                        "source": trend["source"],
                        "derived": True,
                    }

    milestones: list[dict] = []
    if min_historico is not None:
        milestones.append(min_historico)
    if ayer is not None:
        milestones.append(ayer)
    milestones.append(current)
    if keep_max and max_historico is not None:
        milestones.append(max_historico)

    order = {"min_historico": 0, "ayer": 1, "actual": 2, "max_historico": 3}
    milestones.sort(key=lambda entry: (entry["value_m"], order.get(entry["kind"], 9)))
    return milestones


def build_river(
    location: dict,
    siaguapy: dict[str, dict],
    dmh: dict[str, dict],
    sen: dict[str, dict],
    today: date,
) -> dict | None:
    station = location["station"]
    siag_station = location.get("siaguapy_station")
    siag = siaguapy.get(siag_station) if siag_station else None
    dmh_row = dmh.get(station)
    sen_row = sen.get(station)

    level = None
    if _acceptable(siag, today) and siag.get("value_m") is not None:
        level = {
            "value_m": siag["value_m"],
            "status": _valid_status(siag.get("status")),
            "observed_at": siag["observed_at"],
            "source": "SIAGUAPY",
            "source_url": SIAGUAPY_URL,
        }
    elif _acceptable(dmh_row, today) and dmh_row.get("value_m") is not None:
        level = {
            "value_m": dmh_row["value_m"],
            "status": "sin_dato",
            "observed_at": dmh_row["observed_at"],
            "source": "DMH",
            "source_url": DMH_URL,
        }
    elif _acceptable(sen_row, today) and sen_row.get("value_m") is not None:
        level = {
            "value_m": sen_row["value_m"],
            "status": "sin_dato",
            "observed_at": sen_row["observed_at"],
            "source": "SEN",
            "source_url": SEN_URL,
        }

    trend = None
    if _acceptable(dmh_row, today) and dmh_row.get("change_cm") is not None:
        trend = {
            "change_cm": dmh_row["change_cm"],
            "period": "24h",
            "observed_at": dmh_row["observed_at"],
            "source": "DMH",
            "source_url": DMH_URL,
        }
    elif _acceptable(sen_row, today) and sen_row.get("change_cm") is not None:
        trend = {
            "change_cm": sen_row["change_cm"],
            "period": "24h",
            "observed_at": sen_row["observed_at"],
            "source": "SEN",
            "source_url": SEN_URL,
        }

    if level is None and trend is None:
        return None
    return {
        "station": station,
        "level": level,
        "trend": trend,
        "milestones": _build_milestones(level, trend, dmh_row),
    }


def build_all_rivers(
    locations: list[dict],
    siaguapy: dict[str, dict],
    dmh: dict[str, dict],
    sen: dict[str, dict],
    today: date,
) -> dict[str, dict | None]:
    return {
        location["id"]: build_river(location, siaguapy, dmh, sen, today)
        for location in locations
    }
