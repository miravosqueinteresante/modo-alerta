EXPECTED_IDS = [
    "asuncion",
    "concepcion",
    "villeta",
    "pilar",
    "encarnacion",
    "ciudad_del_este",
]


def test_locations_keep_expected_ids_and_order(locations):
    assert [loc["id"] for loc in locations] == EXPECTED_IDS


def test_locations_have_paraguay_coordinates(locations):
    for loc in locations:
        assert -28.0 <= loc["latitude"] <= -19.0, loc["id"]
        assert -63.0 <= loc["longitude"] <= -54.0, loc["id"]


def test_siaguapy_coverage_is_four_stations_and_two_nulls(locations):
    covered = [loc["id"] for loc in locations if loc["siaguapy_station"]]
    assert covered == ["asuncion", "concepcion", "villeta", "pilar"]
    assert [loc["id"] for loc in locations if loc["siaguapy_station"] is None] == [
        "encarnacion",
        "ciudad_del_este",
    ]
    for loc in locations:
        assert loc["station"]


def test_ids_are_unique(locations):
    ids = [loc["id"] for loc in locations]
    assert len(ids) == len(set(ids)) == 6


def test_river_names_match_station_geography(locations):
    by_id = {loc["id"]: loc["river_name"] for loc in locations}
    assert by_id == {
        "asuncion": "Río Paraguay",
        "concepcion": "Río Paraguay",
        "villeta": "Río Paraguay",
        "pilar": "Río Paraguay",
        "encarnacion": "Río Paraná",
        "ciudad_del_este": "Río Paraná",
    }
