from __future__ import annotations

from datetime import date

from sources.dmh import DMH_URL
from sources.sen_rios import SEN_URL
from sources.siaguapy import SIAGUAPY_URL

ALLOWED_STATUSES = {"normal", "alerta", "critico", "desastre", "sin_dato"}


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
    return {"station": station, "level": level, "trend": trend}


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
