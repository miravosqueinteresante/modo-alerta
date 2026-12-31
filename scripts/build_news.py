from __future__ import annotations

import json
import sys
from datetime import datetime
from pathlib import Path
from zoneinfo import ZoneInfo

import requests

from sources.hoy_news import fetch_hoy_items
from sources.http import get_with_retries
from sources.news_rss import (
    AllFeedsFailedError,
    MAX_FEED_BYTES,
    USER_AGENT,
    parse_feed,
    select_crisis_items,
)

TZ = ZoneInfo("America/Asuncion")
SOURCES_PATH = Path(__file__).resolve().parent / "news_sources.json"


def load_news_config(path: Path = SOURCES_PATH) -> dict:
    return json.loads(Path(path).read_text(encoding="utf-8"))


def build_news_from_texts(
    feeds_xml: dict[str, str],
    sources: list[dict],
    now: datetime,
    config: dict | None = None,
    extra_items: list[dict] | None = None,
) -> dict:
    if now.tzinfo is None:
        now = now.replace(tzinfo=TZ)
    now = now.astimezone(TZ)
    cfg = config or load_news_config()
    items: list[dict] = []
    errors: list[str] = []
    successes = 0

    for source in sources:
        xml_text = feeds_xml.get(source["name"])
        if xml_text is None:
            errors.append(f"{source['name']}: feed no disponible")
            continue
        try:
            parsed = parse_feed(xml_text, source)
        except Exception as exc:  # noqa: BLE001
            errors.append(f"{source['name']}: {type(exc).__name__}: {exc}")
            continue
        successes += 1
        items.extend(parsed)

    if successes == 0 and not extra_items:
        raise AllFeedsFailedError("; ".join(errors) or "ningún feed respondió")
    if extra_items:
        items.extend(extra_items)

    selected = select_crisis_items(
        items,
        keywords=cfg["keywords"],
        excluded=cfg["excluded_terms"],
        excluded_paths=cfg["excluded_paths"],
        now=now,
    )
    return {
        "generated_at": now.isoformat(timespec="seconds"),
        "items": selected,
    }


def fetch_news(
    now: datetime,
    session: requests.Session | None = None,
    config: dict | None = None,
) -> dict:
    cfg = config or load_news_config()
    session = session or requests.Session()
    texts: dict[str, str] = {}
    for source in cfg["feeds"]:
        try:
            response = get_with_retries(
                session,
                source["url"],
                headers={"User-Agent": USER_AGENT},
                timeout=(10, 20),
            )
            content = response.content
            if len(content) > MAX_FEED_BYTES:
                raise ValueError(f"feed supera {MAX_FEED_BYTES} bytes")
            texts[source["name"]] = response.text
        except Exception as exc:  # noqa: BLE001
            print(
                f"AVISO feed {source['name']}: {type(exc).__name__}: {exc}",
                file=sys.stderr,
            )
    hoy_items: list[dict] = []
    hoy_cfg = cfg.get("hoy") or {}
    if hoy_cfg.get("enabled"):
        try:
            hoy_cfg = {**hoy_cfg, "keywords": cfg["keywords"]}
            hoy_items = fetch_hoy_items(session, hoy_cfg)
        except Exception as exc:  # noqa: BLE001
            print(f"AVISO feed HOY: {type(exc).__name__}: {exc}", file=sys.stderr)
    return build_news_from_texts(texts, cfg["feeds"], now, cfg, extra_items=hoy_items)
