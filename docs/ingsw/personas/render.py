"""Cattura le schede delle personas (personas.html) come immagini per la documentazione.

Uso: python docs/ingsw/personas/render.py  (richiede playwright con Chromium)
"""
from pathlib import Path

from playwright.sync_api import sync_playwright

HERE = Path(__file__).resolve().parent
OUT = HERE.parent / "img"

with sync_playwright() as p:
    browser = p.chromium.launch()
    page = browser.new_page(viewport={"width": 1100, "height": 1400}, device_scale_factor=1.5)
    page.goto((HERE / "personas.html").as_uri())
    for name in ("chiara", "davide", "roberta"):
        page.locator(f"#p-{name} .card").screenshot(path=str(OUT / f"persona-{name}.jpg"), type="jpeg", quality=85)
        print("ok", name)
    browser.close()
