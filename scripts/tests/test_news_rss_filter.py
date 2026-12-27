import json
from datetime import datetime, timedelta
from zoneinfo import ZoneInfo

from sources.news_rss import parse_feed, select_crisis_items

TZ = ZoneInfo("America/Asuncion")
NOW = datetime(2026, 12, 27, 21, 0, tzinfo=TZ)
CONFIG = json.load(open("scripts/news_sources.json", encoding="utf-8"))


def item(title, source="ABC Color", hours_ago=2, snippet="", url=None, item_id="a1b2c3d4e5f6"):
    published = NOW - timedelta(hours=hours_ago)
    return {
        "id": item_id,
        "title": title,
        "source": source,
        "url": url or f"https://www.abc.com.py/{item_id}",
        "published_at": published.isoformat(timespec="seconds"),
        "snippet": snippet,
    }


def select(items, **kwargs):
    defaults = dict(
        keywords=CONFIG["keywords"],
        excluded=CONFIG["excluded_terms"],
        excluded_paths=CONFIG["excluded_paths"],
        now=NOW,
    )
    defaults.update(kwargs)
    return select_crisis_items(items, **defaults)


def test_real_corpus_has_at_least_30_labeled_headlines(fixtures_dir):
    corpus = json.loads((fixtures_dir / "corpus_titulares.json").read_text(encoding="utf-8"))
    assert len(corpus) >= 30
    assert any(entry["crisis"] for entry in corpus)
    assert any(not entry["crisis"] for entry in corpus)


def test_corpus_negatives_are_never_selected_and_recall_is_high(fixtures_dir):
    corpus = json.loads((fixtures_dir / "corpus_titulares.json").read_text(encoding="utf-8"))
    items = [
        {
            "id": f"{index:012x}",
            "title": entry["title"],
            "source": entry["source"],
            "url": entry["url"],
            "published_at": entry["published_at"],
            "snippet": entry["snippet"],
        }
        for index, entry in enumerate(corpus)
    ]
    selected = select(items, max_items=100, max_per_source=100)
    selected_titles = {item["title"] for item in selected}

    false_positives = [
        entry["title"]
        for entry in corpus
        if not entry["crisis"] and entry["title"] in selected_titles
    ]
    positives = [entry for entry in corpus if entry["crisis"]]
    true_positives = [entry for entry in positives if entry["title"] in selected_titles]

    assert false_positives == []
    assert len(true_positives) >= int(0.8 * len(positives))


def test_word_boundary_prevents_sen_substring_false_positives():
    items = [
        item("Senador presenta proyecto de ley", item_id="000000000001"),
        item("El presente informe anual", item_id="000000000002"),
        item("Ruta 2 registra largas filas", item_id="000000000003"),
        item("Puerto de Asunción opera con normalidad", item_id="000000000004"),
        item("Boxeo: suspenden pelea por temporal", item_id="000000000005"),
        item("Fútbol: partido suspendido por lluvias intensas", item_id="000000000006"),
        item("Municipalidad anuncia bacheo", snippet="Obras por temporal", item_id="000000000007"),
    ]
    assert select(items) == []


def test_high_signal_headlines_are_selected():
    items = [
        item("Crecida del río Paraguay afecta a Asunción", source="ABC Color", item_id="000000000011"),
        item("SEN y DMH emiten informe sobre lluvias intensas", source="La Nación", item_id="000000000012"),
        item("Evacuados en Alberdi por la crecida", source="NPY", item_id="000000000013"),
        item("El Niño presiona las previsiones de cosecha", source="La Tribuna", item_id="000000000014"),
    ]
    selected = select(items)
    assert {entry["title"] for entry in selected} == {entry["title"] for entry in items}


def test_old_and_future_items_are_excluded():
    items = [
        item("Crecida del río Paraguay afecta a Asunción", hours_ago=8 * 24, item_id="000000000021"),
        item("Inundaciones en Asunción", hours_ago=-2, item_id="000000000022"),
        item("Inundaciones en Asunción", hours_ago=3, item_id="000000000023"),
    ]
    selected = select(items)
    assert len(selected) == 1
    assert selected[0]["id"] == "000000000023"


def test_dedupe_similar_titles_and_cap_per_source_and_total():
    similar = [
        item("Crecida del río Paraguay afecta a Asunción", source="ABC Color", item_id="000000000031"),
        item("Crecida del río Paraguay afecta a Asunción", source="La Nación", item_id="000000000032"),
    ]
    assert len(select(similar)) == 1

    many = []
    sources = ["ABC Color", "La Nación", "NPY", "La Tribuna"]
    headlines = [
        "Inundaciones en Asunción",
        "Evacuados en Alberdi",
        "Crecida del río Paraguay",
        "Tormenta en Pilar",
        "Temporal en Encarnación",
        "Anegamiento en Villeta",
        "Albergue en Concepción",
        "Desborde del río Paraná",
        "Damnificados en Humaitá",
        "Lluvias intensas en Itapúa",
        "Emergencia hidrológica en Ñeembucú",
        "Refugio en San Pedro",
    ]
    for index, headline in enumerate(headlines):
        source = sources[index // 3]
        many.append(
            item(
                headline,
                source=source,
                hours_ago=(index % 3) + 1,
                item_id=f"{index:012d}",
            )
        )
    selected = select(many)
    assert len(selected) == 8
    counts = {}
    for entry in selected:
        counts[entry["source"]] = counts.get(entry["source"], 0) + 1
    assert all(count <= 2 for count in counts.values())


def test_ranking_prefers_more_title_keywords_and_recency():
    items = [
        item("Inundaciones en Asunción", source="ABC Color", hours_ago=30, item_id="000000000041"),
        item("Inundaciones y crecida del río Paraguay", source="La Nación", hours_ago=2, item_id="000000000042"),
        item("Tormenta y temporal en Asunción", source="NPY", hours_ago=5, item_id="000000000043"),
    ]
    selected = select(items, max_per_source=2)
    assert selected[0]["id"] == "000000000042"


def test_parse_npy_and_la_tribuna_fixtures(fixtures_dir):
    npy_source = CONFIG["feeds"][2]
    tribuna_source = CONFIG["feeds"][3]
    npy = parse_feed((fixtures_dir / "rss_npy_2026-12-27.xml").read_text(encoding="utf-8"), npy_source)
    tribuna = parse_feed(
        (fixtures_dir / "rss_latribuna_2026-12-27.xml").read_text(encoding="utf-8"), tribuna_source
    )
    assert len(npy) > 0
    assert len(tribuna) > 0
    assert any("crecida" in entry["title"].lower() for entry in npy)
    assert all(entry["url"].startswith("https://www.npy.com.py/") for entry in npy)
    assert all(entry["url"].startswith("https://www.latribuna.com.py/") for entry in tribuna)
