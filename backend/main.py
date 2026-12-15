import json
import os
import sqlite3
from contextlib import contextmanager
from datetime import datetime
from pathlib import Path
from zoneinfo import ZoneInfo

from fastapi import FastAPI, HTTPException
from fastapi.staticfiles import StaticFiles
from pydantic import BaseModel, ConfigDict, Field

from .mobile import router

app = FastAPI()
app.include_router(router)
H, P, B, D = "Hamburguesas", "Pizzas", "Bebidas", "Postres"
MENU = [
    ("Clásica de la casa", H, "Carne, cheddar, lechuga y tomate", 1500, 24),
    ("Doble BBQ", H, "Doble carne, tocino y salsa BBQ", 2200, 12),
    ("La del campus", H, "Carne, queso, tomate y pepinillos", 1600, 18),
    ("Cheddar smash", H, "Carne a la plancha y cheddar fundido", 1800, 15),
    ("Pepperoni", P, "Mozzarella, pepperoni y tomate", 1800, 14),
    ("Margarita", P, "Tomate, mozzarella y albahaca", 1600, 15),
    ("Cuatro quesos", P, "Mozzarella, gouda, parmesano y azul", 2000, 9),
    ("Pizza especial", P, "Pimientos, aceitunas y champiñones", 1900, 10),
    ("Gaseosa", B, "Cola helada · 355 ml", 500, 32),
    ("Limonada", B, "Limón y hierbabuena · 400 ml", 650, 20),
    ("Jugo de naranja", B, "Recién exprimido · 350 ml", 700, 20),
    ("Café helado", B, "Espresso con leche · 350 ml", 850, 12),
    ("Brownie", D, "Chocolate intenso · 1 porción", 650, 17),
    ("Copa de helado", D, "Vainilla, galleta y chocolate", 900, 14),
    ("Dona de chocolate", D, "Glaseado y grageas · 1 unidad", 500, 0),
]
STATES = ["Pendiente", "En preparación", "Entregado"]


def now():
    return datetime.now(ZoneInfo("America/Lima")).isoformat(timespec="seconds")


@contextmanager
def database(write=False):
    db = sqlite3.connect(os.getenv("DB_PATH", "app.sqlite"), timeout=8)
    db.row_factory = sqlite3.Row
    try:
        with db:
            if not db.execute(
                "SELECT 1 FROM sqlite_master WHERE name='orders'"
            ).fetchone():
                db.execute("BEGIN IMMEDIATE")
                db.execute(
                    "CREATE TABLE IF NOT EXISTS products(id INTEGER PRIMARY KEY,name TEXT,category TEXT,description TEXT,price INTEGER,stock INTEGER CHECK(stock>=0))"
                )
                db.execute("""CREATE TABLE IF NOT EXISTS orders(
                    id INTEGER PRIMARY KEY, token TEXT UNIQUE, customer TEXT, items TEXT,
                    total INTEGER, status TEXT, created TEXT, delivered TEXT)""")
                db.executemany(
                    "INSERT OR IGNORE INTO products VALUES(?,?,?,?,?,?)",
                    [(i, *p) for i, p in enumerate(MENU, 1)],
                )
                db.commit()
            db.execute("BEGIN IMMEDIATE" if write else "BEGIN")
            yield db
    finally:
        db.close()


def snapshot(db):
    today = now()[:10]
    products = [dict(p) for p in db.execute("SELECT * FROM products ORDER BY id")]
    orders = []
    for row in db.execute(
        "SELECT id,customer,items,total,status,created,delivered FROM orders ORDER BY id DESC"
    ):
        orders.append({**dict(row), "items": json.loads(row["items"])})
    sales = sum(o["total"] for o in orders if (o["delivered"] or "")[:10] == today)
    return {"today": today, "products": products, "orders": orders, "sales": sales}


class Input(BaseModel):
    model_config = ConfigDict(extra="forbid", str_strip_whitespace=True, strict=True)


class Line(Input):
    id: int = Field(gt=0, le=2147483647)
    qty: int = Field(gt=0, le=999)


class Purchase(Input):
    customer: str = Field(min_length=1, max_length=40)
    items: list[Line] = Field(min_length=1, max_length=15)
    token: str = Field(pattern=r"^[a-zA-Z0-9-]{16,64}$")


class Step(Input):
    id: int = Field(gt=0, le=2147483647)
    status: str = Field(max_length=20)


@app.get("/health")
def health():
    with database() as db:
        db.execute("SELECT id FROM products LIMIT 1")
    return {
        "status": "ok",
        "app": "foodexpress",
        "api": 1,
        "release": os.getenv("RELEASE", "local"),
    }


@app.get("/api/state")
def state():
    with database() as db:
        return snapshot(db)


@app.post("/api/orders")
def order(body: Purchase):
    if len({x.id for x in body.items}) != len(body.items):
        raise HTTPException(422, "Producto repetido")
    with database(True) as db:
        prior = db.execute(
            "SELECT * FROM orders WHERE token=?", (body.token,)
        ).fetchone()
        if prior:
            previous = {i["id"]: i["qty"] for i in json.loads(prior["items"])}
            if prior["customer"] != body.customer or previous != {
                x.id: x.qty for x in body.items
            }:
                raise HTTPException(409, "Este pedido ya se registró con otros datos.")
            return {**snapshot(db), "confirmed": prior["id"]}
        lines = []
        for x in body.items:
            if not db.execute(
                "UPDATE products SET stock=stock-? WHERE id=? AND stock>=?",
                (x.qty, x.id, x.qty),
            ).rowcount:
                raise HTTPException(
                    409,
                    "Stock insuficiente. Actualiza el catálogo y revisa el carrito.",
                )
            p = db.execute(
                "SELECT name,price FROM products WHERE id=?", (x.id,)
            ).fetchone()
            lines.append({**x.model_dump(), **dict(p)})
        total = sum(x["price"] * x["qty"] for x in lines)
        receipt = db.execute(
            "INSERT INTO orders(token,customer,items,total,status,created) VALUES(?,?,?,?,?,?)",
            (body.token, body.customer, json.dumps(lines), total, STATES[0], now()),
        )
        return {**snapshot(db), "confirmed": receipt.lastrowid}


@app.post("/api/advance")
def advance(body: Step):
    with database(True) as db:
        if body.status not in STATES[:2]:
            raise HTTPException(409, "Un pedido entregado ya no se puede modificar.")
        status = STATES[STATES.index(body.status) + 1]
        if not db.execute(
            "UPDATE orders SET status=?, delivered=? WHERE id=? AND status=?",
            (status, now() if status == STATES[2] else None, body.id, body.status),
        ).rowcount:
            raise HTTPException(409, "El pedido cambió. Actualiza la lista.")
        return snapshot(db)


for folder in ("public", "dist"):
    if Path(folder).is_dir():
        app.mount("/", StaticFiles(directory=folder, html=True))
        break
