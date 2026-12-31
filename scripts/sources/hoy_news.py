"""Fuente HOY (portada HTML).

El feed RSS y el sitemap de HOY quedaron congelados en 2023 (verificado el
28/12/2026), por lo que no sirven para titulares actuales. Su portada sí publica
notas del día y `robots.txt` permite `/`. Este módulo lee SOLO la portada,
filtra enlaces recientes con posibles palabras de crisis, y para un máximo de 6
candidatos obtiene la fecha real y la descripción desde la página de la nota.
"""
from __future__ import annotations

import re
from datetime import date, datetime, timezone
from urllib.parse import urlparse, urlunparse
from zoneinfo import ZoneInfo

from sources.http import get_with_retries
from sources.news_rss import (
    MAX_SNIPPET_LENGTH,
    MAX_TITLE_LENGTH,
    USER_AGENT,
    item_id,
    normalize_news_url,
    normalize_text,
    sanitize_text,
)

HOMEPAGE_URL = "https://www.hoy.com.py/"
ALLOWED_HOSTS = {"www.hoy.com.py"}
TZ = ZoneInfo("America/Asuncion")
MAX_HOMEPAGE_BYTES = 1_200_000
MAX_ARTICLE_BYTES = 700_000
MAX_CANDIDATES = 6
_ARTICLE_PATH = re.compile(r"^/([a-z0-9-]+)/(\d{4})/(\d{2})/(\d{2})/[^/?#]+/?$", re.I)


def _strip_tags(raw: str) -> str:
    return re.sub(r"\s+", " ", re.sub(r"<[^>]+>", " ", raw or "")).strip()


def _normalize_article_url(raw: str) -> str | None:
    url = normalize_news_url(raw, ALLOWED_HOSTS)
    if url is None:
        return None
    parsed = urlparse(url)
    if not _ARTICLE_PATH.match(parsed.path):
        return None
    return urlunparse(parsed._replace(query="", fragment=""))


def _prefilter(title: str, keywords: list[str]) -> bool:
    normalized = normalize_text(title)
    for keyword in keywords:
        normalized_keyword = normalize_text(keyword)
        if normalized_keyword and re.search(rf"\b{re.escape(normalized_keyword)}\b", normalized):
            return True
    return False


def parse_homepage_candidates(
    html: str, keywords: list[str], today: date | None = None
) -> list[dict]:
    pairs = re.findall(
        r'<a[^>]+href="([^"]+)"[^>]*>(.*?)</a>', html or "", flags=re.S | re.I
    )
    candidates: list[dict] = []
    seen: set[str] = set()
    for raw_href, inner in pairs:
        href = raw_href.replace("&amp;", "&").strip()
        url = _normalize_article_url(href)
        if url is None or url in seen:
            continue
        if today is not None:
            match = _ARTICLE_PATH.match(urlparse(url).path)
            if match:
                try:
                    url_date = date(int(match.group(2)), int(match.group(3)), int(match.group(4)))
                except ValueError:
                    continue
                if (today - url_date).days < 0 or (today - url_date).days > 7:
                    continue
        title = sanitize_text(_strip_tags(inner), MAX_TITLE_LENGTH)
        if not title or len(title) < 20:
            continue
        if not _prefilter(title, keywords):
            continue
        seen.add(url)
        candidates.append({"title": title, "url": url})
        if len(candidates) >= MAX_CANDIDATES:
            break
    return candidates


def parse_article_metadata(html: str) -> tuple[str | None, str | None]:
    published: str | None = None
    for pattern in (
        r'<meta[^>]+property=["\']article:published_time["\'][^>]+content=["\']([^"\']+)["\']',
        r'<meta[^>]+content=["\']([^"\']+)["\'][^>]+property=["\']article:published_time["\']',
        r'"datePublished"\s*:\s*"([^"]+)"',
    ):
        match = re.search(pattern, html or "", flags=re.I | re.S)
        if not match:
            continue
        raw = match.group(1).strip()
        try:
            parsed = datetime.fromisoformat(raw.replace("Z", "+00:00"))
            if parsed.tzinfo is None:
                parsed = parsed.replace(tzinfo=timezone.utc)
            published = parsed.astimezone(TZ).isoformat(timespec="seconds")
            break
        except ValueError:
            continue
    snippet = None
    for pattern in (
        r'<meta[^>]+property=["\']og:description["\'][^>]+content=["\']([^"\']*)["\']',
        r'<meta[^>]+name=["\']description["\'][^>]+content=["\']([^"\']*)["\']',
        r'<meta[^>]+content=["\']([^"\']*)["\'][^>]+(?:property|name)=["\'](?:og:description|description)["\']',
    ):
        match = re.search(pattern, html or "", flags=re.I | re.S)
        if match:
            snippet = sanitize_text(match.group(1), MAX_SNIPPET_LENGTH)
            if snippet:
                break
    return published, snippet


def fetch_hoy_items(session, config: dict, timeout: float = 15.0) -> list[dict]:
    now = datetime.now(TZ)
    try:
        response = get_with_retries(
            session, HOMEPAGE_URL, headers={"User-Agent": USER_AGENT}, timeout=(10, timeout)
        )
        if len(response.content) > MAX_HOMEPAGE_BYTES:
            return []
        response.encoding = "utf-8"
        candidates = parse_homepage_candidates(
            response.text, config.get("keywords", []), today=now.date()
        )
    except Exception:  # noqa: BLE001 - HOY is optional; other feeds continue
        return []

    items: list[dict] = []
    for candidate in candidates:
        try:
            article = get_with_retries(
                session,
                candidate["url"],
                headers={"User-Agent": USER_AGENT},
                timeout=(10, timeout),
            )
            if len(article.content) > MAX_ARTICLE_BYTES:
                continue
            article.encoding = "utf-8"
            published, snippet = parse_article_metadata(article.text)
        except Exception:  # noqa: BLE001
            continue
        if not published:
            continue
        try:
            published_dt = datetime.fromisoformat(published)
            if (now - published_dt).days > 8:
                continue
        except Exception:  # noqa: BLE001
            continue
        items.append(
            {
                "id": item_id("HOY", candidate["url"]),
                "title": candidate["title"],
                "source": "HOY",
                "url": candidate["url"],
                "published_at": published,
                "snippet": snippet,
            }
        )
    return items
