from concurrent.futures import ThreadPoolExecutor

import pytest
from fastapi.testclient import TestClient

from backend import main, mobile


@pytest.fixture()
def api(tmp_path, monkeypatch):
    monkeypatch.setenv("DB_PATH", str(tmp_path / "demo.sqlite"))
    monkeypatch.setattr(mobile, "APK", tmp_path / "test.apk")
    return TestClient(main.app)


def cart(**kwargs):
    return {
        "token": "demo-order-test-001",
        "customer": " Luna ",
        "items": [{"id": 1, "qty": 2}, {"id": 9, "qty": 1}],
        **kwargs,
    }


def test_cycle(api, monkeypatch):
    assert api.get("/health").json()["app"] == "foodexpress"
    s = api.get("/api/state").json()
    assert len(s["products"]) == 15 and len({x["category"] for x in s["products"]}) == 4
    added = api.post("/api/orders", json=cart()).json()
    assert added["confirmed"] == 1 and added["sales"] == 0
    assert added["orders"][0]["total"] == 3500
    assert api.post("/api/orders", json=cart()).json() == added
    assert api.post("/api/orders", json=cart(customer="Sol")).status_code == 409
    assert added["products"][0]["stock"] == 22 and added["products"][8]["stock"] == 31

    def advance(status):
        return api.post("/api/advance", json={"id": 1, "status": status})

    assert advance("En preparación").status_code == 409
    assert advance("Pendiente").json()["orders"][0]["status"] == "En preparación"
    assert advance("Pendiente").status_code == 409
    assert advance("En preparación").json()["sales"] == 3500
    assert advance("Entregado").status_code == 409
    assert advance("En preparación").status_code == 409
    assert TestClient(main.app).get("/api/state").json()["sales"] == 3500
    monkeypatch.setattr(main, "now", lambda: "2039-01-02")
    later = api.get("/api/state").json()
    assert later["sales"] == 0 and len(later["orders"]) == 1


@pytest.mark.parametrize(
    "body",
    [
        cart(customer="  "),
        cart(items=[]),
        cart(items=[{"id": 1, "qty": -1}]),
        cart(items=[{"id": 1, "qty": 0}]),
        cart(items=[{"id": 1, "qty": 1, "price": 1}]),
        cart(items=[{"id": 1, "qty": 1}] * 2),
        cart(items=[{"id": 1, "qty": 2}, {"id": 15, "qty": 1}]),
        cart(items=[{"id": 100, "qty": 2}]),
        cart(items=[{"id": 1, "qty": 25}]),
    ],
)
def test_invalid_and_rollback(api, body):
    before = api.get("/api/state").json()
    assert api.post("/api/orders", json=body).status_code in (409, 422)
    assert before == api.get("/api/state").json()


def test_competing(api):
    def buy(index):
        return api.post(
            "/api/orders",
            json=cart(token=f"simultaneous-test-{index}", items=[{"id": 1, "qty": 24}]),
        ).status_code

    with ThreadPoolExecutor(2) as pool:
        assert sorted(pool.map(buy, [1, 2])) == [200, 409]
    assert api.get("/api/state").json()["products"][0]["stock"] == 0


def test_apk(api):
    assert api.get("/api/android").json()["download"] is None
    assert api.get("/android/foodexpress.apk").status_code == 404
    mobile.APK.write_bytes(b"test")
    assert api.get(api.get("/api/android").json()["download"]).content == b"test"
