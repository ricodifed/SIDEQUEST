"""Cattura le schermate dell'applicazione usate nella documentazione INGSW (casi d'uso UC-1..UC-4).

Va eseguito contro uno stack con i dati demo, meglio se separato da quello della demo,
perche' accetta una missione e ne modifica lo stato:

    $env:FRONTEND_PORT=8083; docker compose -p sidequest-shots up -d --build --wait frontend
    python docs/ingsw/schermate.py http://localhost:8083
    docker compose -p sidequest-shots down -v

Richiede il pacchetto Python playwright con Chromium.
"""
import sys
from pathlib import Path

from playwright.sync_api import sync_playwright

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8083"
OUT = Path(__file__).resolve().parent / "img"
PASSWORD = "SideQuest!2026"
NAPOLI = {"latitude": 40.8395, "longitude": 14.2520}
DESKTOP = {"width": 1280, "height": 860}


def login(page, email):
    page.goto(f"{BASE}/login")
    page.get_by_test_id("login-email").fill(email)
    page.get_by_test_id("login-password").fill(PASSWORD)
    page.get_by_test_id("login-submit").click()
    page.wait_for_url(lambda url: "/login" not in url)


def shot(page, name, full_page=False):
    if full_page:
        # Finestra alta quanto la pagina: con full_page la barra fissa comparirebbe a meta' immagine.
        height = page.evaluate("document.documentElement.scrollHeight")
        page.set_viewport_size({"width": page.viewport_size["width"], "height": height})
    if page.locator(".leaflet-container").count():
        # La CSP vieta eval, quindi niente wait_for_function: si controllano le tile con i locator.
        for _ in range(40):
            loaded = page.locator(".leaflet-tile-loaded").count()
            if loaded and loaded == page.locator(".leaflet-tile").count():
                break
            page.wait_for_timeout(500)
    page.wait_for_timeout(1500)  # animazioni
    # JPEG: pdfLaTeX lo incorpora senza ricomprimerlo (compilazione rapida anche su Overleaf).
    page.screenshot(path=str(OUT / f"{name}.jpg"), type="jpeg", quality=85)
    print("ok", name)


def secret_mission_for(page, author_nickname):
    missions = page.request.get(f"{BASE}/api/missions?size=50").json()["items"]
    for m in missions:
        if m["mode"] == "TIMED_SECRET" and m["authorNickname"] == author_nickname and m["availability"] == "AVAILABLE":
            return m["id"]
    raise SystemExit("nessuna missione segreta disponibile per la schermata")


OUT.mkdir(exist_ok=True)
with sync_playwright() as p:
    browser = p.chromium.launch()

    # UC-1: editor della missione (Giulia)
    ctx = browser.new_context(viewport=DESKTOP, device_scale_factor=1.25, locale="it-IT")
    page = ctx.new_page()
    login(page, "giulia.esposito@sidequest.test")
    page.goto(f"{BASE}/missions/new")
    page.get_by_test_id("mission-title").fill("Il segreto del Chiostro di Santa Chiara")
    page.get_by_test_id("mission-summary").fill(
        "Entra nel chiostro maiolicato e scopri cosa raccontano le sue piastrelle. Hai venti minuti.")
    page.get_by_test_id("mode-secret").check()
    page.get_by_test_id("mission-duration").fill("20")
    page.get_by_test_id("objective-title").first.fill("Conta le colonne del chiostro")
    page.get_by_test_id("objective-verification").first.select_option("AUTO")
    page.get_by_test_id("objective-answer").fill("72")
    page.locator(".leaflet-container").first.click()  # luogo scelto con un clic sulla mappa
    shot(page, "app-uc1-editor", full_page=True)
    ctx.close()

    # UC-2 e UC-3: Anna accetta una missione segreta di Marco
    ctx = browser.new_context(viewport=DESKTOP, device_scale_factor=1.25, locale="it-IT")
    page = ctx.new_page()
    login(page, "anna.romano@sidequest.test")
    mission_id = secret_mission_for(page, "marco.russo")
    page.goto(f"{BASE}/missions/{mission_id}")
    page.get_by_test_id("accept-mission").wait_for()
    shot(page, "app-uc2-dettaglio")
    page.get_by_test_id("accept-mission").click()
    page.get_by_test_id("confirm-ok").wait_for()
    shot(page, "app-uc2-conferma")
    page.get_by_test_id("confirm-ok").click()
    page.wait_for_url("**/participations/**")
    page.get_by_test_id("countdown").wait_for()
    page.get_by_test_id("proof-text-0").fill("Santa Chiara")
    shot(page, "app-uc3-partecipazione", full_page=True)
    participation_url = page.url
    ctx.close()

    ctx = browser.new_context(viewport={"width": 390, "height": 844}, device_scale_factor=2, locale="it-IT",
                              is_mobile=True, has_touch=True)
    page = ctx.new_page()
    login(page, "anna.romano@sidequest.test")
    page.goto(participation_url)
    page.get_by_test_id("countdown").wait_for()
    shot(page, "app-uc3-mobile")
    ctx.close()

    # UC-4: missioni vicine con la posizione del dispositivo (visitatore)
    ctx = browser.new_context(viewport=DESKTOP, device_scale_factor=1.25, locale="it-IT",
                              permissions=["geolocation"], geolocation=NAPOLI)
    page = ctx.new_page()
    page.goto(f"{BASE}/nearby")
    page.get_by_test_id("nearby-locate").click()
    page.get_by_test_id("nearby-status").wait_for()
    page.wait_for_timeout(2500)
    shot(page, "app-uc4-vicine")
    ctx.close()

    browser.close()
