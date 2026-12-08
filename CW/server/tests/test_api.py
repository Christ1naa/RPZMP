from concurrent.futures import ThreadPoolExecutor
from contextlib import closing
import sqlite3

import pytest
from fastapi.testclient import TestClient

from app import create_app


RECORD_PATH = "/api/v1/records/demo-bill-1"
BILL = dict(
    title="Тестовий рахунок", type="BILL", deadline="2026-12-01",
    amountMinor=42_500, currency="UAH", isPaid=False,
)


@pytest.fixture
def client(tmp_path):
    with TestClient(create_app(tmp_path / "records.sqlite3")) as test_client:
        yield test_client


def test_health_and_openapi(client):
    assert client.get("/health").json() == {"status": "ok"}
    assert client.get("/docs").status_code == 200
    schema = client.get("/openapi.json").json()
    assert {"get", "put"} <= schema["paths"]["/api/v1/records/{id}"].keys()


def test_upsert_and_restart_preserve_exact_integer(tmp_path):
    path = tmp_path / "records.sqlite3"
    first = BILL | {"amountMinor": (1 << 63) - 1}
    with TestClient(create_app(path)) as client:
        assert client.get(RECORD_PATH).status_code == 404
        assert client.put(RECORD_PATH, json=first).status_code == 200
        assert client.put(RECORD_PATH, json=first).status_code == 200
        edited = first | {"isPaid": True, "title": "  Оновлено  "}
        response = client.put(RECORD_PATH, json=edited)
        assert response.status_code == 200
        assert response.json() == first | {"id": "demo-bill-1", "isPaid": True, "title": "Оновлено"}

    with TestClient(create_app(path)) as client:
        assert client.get(RECORD_PATH).json() == response.json()
    with closing(sqlite3.connect(path)) as connection:
        assert connection.execute("SELECT COUNT(*) FROM records").fetchone() == (1,)
        assert connection.execute("SELECT amount_minor FROM records").fetchone() == ((1 << 63) - 1,)


@pytest.mark.parametrize("overrides", [
    {"deadline": "20261201"}, {"deadline": "2026-02-29"}, {"deadline": 123},
    {"deadline": "0000-01-01"}, {"amountMinor": 0}, {"amountMinor": 1.0},
    {"amountMinor": True}, {"amountMinor": 1 << 63}, {"amountMinor": "5"},
    {"currency": "GBP"}, {"isPaid": 1}, {"title": " "}, {"title": "😀" * 61},
    {"recognizedText": "local"}, {"imagePath": "local"}, {"note": "local"},
    {"type": "DOCUMENT"}, {"amountMinor": None}, {"currency": None},
])
def test_bad_request_preserves_record(client, overrides):
    assert client.put(RECORD_PATH, json=BILL).status_code == 200
    assert client.put(RECORD_PATH, json=BILL | overrides).status_code == 422
    assert client.get(RECORD_PATH).json() == BILL | {"id": "demo-bill-1"}


def test_document_and_id_validation(client):
    doc = dict(title="Договір", type="DOCUMENT", deadline="0001-01-01", isPaid=False)
    assert client.put(RECORD_PATH, json=doc).json() == doc | {
        "id": "demo-bill-1", "amountMinor": None, "currency": None
    }
    assert client.get("/api/v1/records/a.b").status_code == 422
    assert client.put("/api/v1/records/" + "a" * 65, json=doc).status_code == 422


def test_concurrent_put_creates_one_complete_row(tmp_path):
    path = tmp_path / "records.sqlite3"
    with TestClient(create_app(path)) as client:
        def update(amount: int) -> None:
            data = BILL | {"title": str(amount), "amountMinor": amount}
            assert client.put(RECORD_PATH, json=data).json() == data | {"id": "demo-bill-1"}

        with ThreadPoolExecutor(max_workers=4) as executor:
            list(executor.map(update, range(1, 13)))
        final = client.get(RECORD_PATH).json()
        assert final["amountMinor"] == int(final["title"])
    with closing(sqlite3.connect(path)) as connection:
        assert connection.execute("SELECT COUNT(*) FROM records").fetchone() == (1,)


@pytest.mark.parametrize("method", ["get", "put"])
def test_failed_storage_returns_only_generic_message(tmp_path, method):
    path = tmp_path / "records.sqlite3"
    with TestClient(create_app(path)) as client:
        with closing(sqlite3.connect(path)) as connection, connection:
            connection.execute("DROP TABLE records")
        response = client.request(method, RECORD_PATH, **({"json": BILL} if method == "put" else {}))
        assert response.status_code == 503
        assert response.json() == {"detail": "Record storage unavailable"}
        assert client.get("/health").status_code == 200
