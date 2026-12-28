from __future__ import annotations

import hashlib
import re
import unicodedata
from datetime import datetime, timedelta
from email.utils import parsedate_to_datetime
from html.parser import HTMLParser
from urllib.parse import urlparse, urlunparse
from zoneinfo import ZoneInfo

from defusedxml import ElementTree as DefusedET

TZ = ZoneInfo("America/Asuncion")
USER_AGENT = "ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"
MAX_FEED_BYTES = 3 * 1024 * 1024
MAX_URL_LENGTH = 2048
MAX_TITLE_LENGTH = 200
MAX_SNIPPET_LENGTH = 200


class FeedParseError(Exception):
    pass


class AllFeedsFailedError(Exception):
    pass


def normalize_text(text: str | None) -> str:
    value = unicodedata.normalize("NFKD", text or "")
    value = "".join(char for char in value if not unicodedata.combining(char))
    value = value.lower()
    value = re.sub(r"[^a-z0-9]+", " ", value)
    return re.sub(r"\s+", " ", value).strip()


class _HtmlTextExtractor(HTMLParser):
    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.parts: list[str] = []
        self._skip_depth = 0

    def handle_starttag(self, tag: str, attrs) -> None:
        if tag.lower() in ("script", "style"):
            self._skip_depth += 1
        else:
            self.parts.append(" ")

    def handle_endtag(self, tag: str) -> None:
        if tag.lower() in ("script", "style") and self._skip_depth > 0:
            self._skip_depth -= 1
        else:
            self.parts.append(" ")

    def handle_data(self, data: str) -> None:
        if self._skip_depth == 0:
            self.parts.append(data)


def sanitize_text(raw: str | None, max_len: int) -> str | None:
    if raw is None:
        return None
    extractor = _HtmlTextExtractor()
    try:
        extractor.feed(str(raw))
        extractor.close()
        text = "".join(extractor.parts)
    except Exception:  # noqa: BLE001
        text = re.sub(r"<[^>]+>", " ", str(raw))
    text = re.sub(r"[\x00-\x1f\x7f]", " ", text)
    text = re.sub(r"\s+", " ", text).strip()
    if not text:
        return None
    return text[:max_len].strip()


def normalize_news_url(raw: str | None, allowed_hosts: set[str]) -> str | None:
    if not isinstance(raw, str):
        return None
    value = raw.strip()
    if not value or len(value) > MAX_URL_LENGTH:
        return None
    try:
        parsed = urlparse(value)
    except ValueError:
        return None
    scheme = parsed.scheme.lower()
    if scheme not in {"http", "https"}:
        return None
    if parsed.username or parsed.password:
        return None
    host = (parsed.hostname or "").lower()
    allowed = {hostname.lower() for hostname in allowed_hosts}
    if host not in allowed:
        return None
    if parsed.port not in (None, 443):
        return None
    if scheme == "http":
        parsed = parsed._replace(scheme="https")
    parsed = parsed._replace(fragment="")
    return urlunparse(parsed)


def _parse_pub_date(raw: str | None) -> str | None:
    if not raw:
        return None
    try:
        parsed = parsedate_to_datetime(raw.strip())
    except (TypeError, ValueError):
        return None
    if parsed is None:
        return None
    if parsed.tzinfo is None:
        parsed = parsed.replace(tzinfo=ZoneInfo("UTC"))
    return parsed.astimezone(TZ).isoformat(timespec="seconds")


def _element_text(item, tag: str) -> str:
    element = item.find(tag)
    if element is None:
        return ""
    return "".join(element.itertext())


def item_id(source_name: str, url: str) -> str:
    return hashlib.sha1(f"{source_name}|{url}".encode("utf-8")).hexdigest()[:12]


def strip_trailing_xml_junk(xml_text: str) -> str:
    """Drop trailing HTML/comments some WordPress caches append after </rss>."""
    if not isinstance(xml_text, str):
        return xml_text
    for closing in ("</rss>", "</feed>"):
        index = xml_text.rfind(closing)
        if index != -1:
            return xml_text[: index + len(closing)]
    return xml_text


def parse_feed(xml_text: str, source: dict) -> list[dict]:
    if not isinstance(xml_text, str) or not xml_text.strip():
        raise FeedParseError("Feed vacío")
    xml_text = strip_trailing_xml_junk(xml_text)
    try:
        root = DefusedET.fromstring(
            xml_text, forbid_dtd=True, forbid_entities=True, forbid_external=True
        )
    except Exception as exc:  # noqa: BLE001
        raise FeedParseError(f"XML inválido o no permitido: {exc}") from exc

    source_name = source["name"]
    allowed_hosts = set(source.get("allowed_hosts", []))
    items: list[dict] = []
    for node in root.findall(".//item"):
        title = sanitize_text(_element_text(node, "title"), MAX_TITLE_LENGTH)
        url = normalize_news_url(_element_text(node, "link"), allowed_hosts)
        published_at = _parse_pub_date(_element_text(node, "pubDate"))
        if not title or not url or not published_at:
            continue
        snippet = sanitize_text(_element_text(node, "description"), MAX_SNIPPET_LENGTH)
        items.append(
            {
                "id": item_id(source_name, url),
                "title": title,
                "source": source_name,
                "url": url,
                "published_at": published_at,
                "snippet": snippet,
            }
        )
    return items


def _compile_keywords(keywords: list[str]) -> list[tuple[str, re.Pattern[str]]]:
    compiled: list[tuple[str, re.Pattern[str]]] = []
    seen: set[str] = set()
    for raw in keywords:
        normalized = normalize_text(raw)
        if not normalized or normalized in seen:
            continue
        seen.add(normalized)
        compiled.append(
            (normalized, re.compile(rf"\b{re.escape(normalized)}\b"))
        )
    return compiled


def _token_set(title: str) -> set[str]:
    return {token for token in normalize_text(title).split() if token}


def _jaccard(left: set[str], right: set[str]) -> float:
    if not left and not right:
        return 1.0
    if not left or not right:
        return 0.0
    return len(left & right) / len(left | right)


def _parse_published(item: dict) -> datetime | None:
    raw = item.get("published_at")
    if not isinstance(raw, str):
        return None
    try:
        parsed = datetime.fromisoformat(raw)
    except ValueError:
        return None
    if parsed.tzinfo is None:
        parsed = parsed.replace(tzinfo=TZ)
    return parsed.astimezone(TZ)


def select_crisis_items(
    items: list[dict],
    keywords: list[str],
    excluded: list[str],
    excluded_paths: list[str],
    now: datetime,
    max_items: int = 8,
    max_per_source: int = 2,
) -> list[dict]:
    if now.tzinfo is None:
        now = now.replace(tzinfo=TZ)
    compiled_keywords = _compile_keywords(keywords)
    excluded_patterns = [
        re.compile(rf"\b{re.escape(pattern)}\b")
        for pattern in (normalize_text(term) for term in excluded)
        if pattern
    ]
    excluded_path_tokens = [path.lower() for path in excluded_paths if path]

    candidates: list[tuple[int, datetime, str, dict]] = []
    for item in items:
        title = item.get("title")
        if not isinstance(title, str) or not title.strip():
            continue
        published = _parse_published(item)
        if published is None:
            continue
        if published > now + timedelta(hours=1):
            continue
        if now - published > timedelta(days=7):
            continue

        title_norm = normalize_text(title)
        snippet_norm = normalize_text(item.get("snippet") or "")
        haystack = f"{title_norm} {snippet_norm}"
        if any(pattern.search(haystack) for pattern in excluded_patterns):
            continue
        url_path = urlparse(item.get("url") or "").path.lower()
        if any(token in url_path for token in excluded_path_tokens):
            continue

        title_hits = {
            keyword for keyword, pattern in compiled_keywords if pattern.search(title_norm)
        }
        snippet_hits = {
            keyword
            for keyword, pattern in compiled_keywords
            if pattern.search(snippet_norm)
        }
        if not title_hits and len(title_hits | snippet_hits) < 2:
            continue

        age = now - published
        recency_bonus = 2 if age <= timedelta(hours=24) else 1 if age <= timedelta(hours=72) else 0
        score = 2 * len(title_hits) + len(snippet_hits) + recency_bonus
        candidates.append((score, published, item.get("id", ""), item))

    candidates.sort(key=lambda entry: (-entry[0], -entry[1].timestamp(), entry[2]))

    selected: list[dict] = []
    kept_tokens: list[set[str]] = []
    per_source: dict[str, int] = {}
    for _score, _published, _item_id, item in candidates:
        if len(selected) >= max_items:
            break
        source = item.get("source") or ""
        if per_source.get(source, 0) >= max_per_source:
            continue
        tokens = _token_set(item["title"])
        if any(
            _jaccard(tokens, existing) >= 0.75
            or normalize_text(item["title"]) == normalize_text(existing_title)
            for existing, existing_title in zip(kept_tokens, [entry["title"] for entry in selected])
        ):
            continue
        selected.append(
            {
                "id": item.get("id", ""),
                "title": item["title"],
                "source": source,
                "url": item["url"],
                "published_at": item["published_at"],
                "snippet": item.get("snippet"),
            }
        )
        kept_tokens.append(tokens)
        per_source[source] = per_source.get(source, 0) + 1
    return selected
