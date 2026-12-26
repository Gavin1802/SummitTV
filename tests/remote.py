"""Run after scripts/preview.py. Requires Playwright and Chromium."""
import os
import json
import tempfile
from pathlib import Path
from playwright.sync_api import sync_playwright

ROOT = Path(__file__).resolve().parents[1]
errors, requests = [], []
with sync_playwright() as playwright:
    browser = playwright.chromium.launch(executable_path=os.environ.get("CHROMIUM_PATH"))
    for file in ["prototype/index.html", "build/SummitTV-0.2.1.html"]:
        page = browser.new_page(viewport={"width":1280,"height":800},offline=True)
        page.on("pageerror", lambda error: errors.append(str(error)))
        page.on("request",lambda r:requests.append(r.url) if r.url.startswith("http") else None)
        page.set_default_timeout(45000)
        page.goto((ROOT/file).as_uri())
        page.wait_for_selector('img.shown', state='attached')
        press = page.keyboard.press
        def active(name):
            loc=page.locator("button.active")
            assert loc.count()==1 and loc.get_attribute("aria-label")==name, (name,loc.all_inner_texts())
            assert loc.evaluate("b=>document.activeElement===b")
        active("Netflix")
        assert page.locator("#screen").get_attribute("data-scene")=="16"
        assert page.locator('#weather').is_hidden()
        assert not page.locator('#feature.show').count()
        press("ArrowLeft")
        active("Gaming PC")
        press("Enter")
        active("Back")
        press("Escape")
        active("Gaming PC")
        press("ArrowRight")
        for app in ["Netflix","Prime Video","Disney+","YouTube","Nintendo Switch","Gaming PC"]:
            active(app)
            press("ArrowRight")
        press("ArrowDown")
        active("All apps")
        press("Enter")
        press("ArrowRight")
        press("Enter")
        assert page.locator("#title").inner_text()=="Prime Video"
        press("Escape")
        active("Prime Video")
        press("Escape")
        active("All apps")
        press("ArrowRight")
        press("Enter")
        active("Nintendo Switch")
        press("Escape")
        press("ArrowRight")
        press("Enter")
        active("Customize home")
        press("Escape")
        press("ArrowUp")
        active("Netflix")
        press("i")
        assert page.locator(".sleeping").count()==1
        press("Enter")
        active("Netflix")
        assert page.locator("#shade").is_hidden()
        press("n")
        page.wait_for_selector('#screen[data-scene="17"]')
        for w,h in [(960,600),(1280,720),(1920,1080),(3840,2160)]:
            page.set_viewport_size({"width":w,"height":h})
            assert page.evaluate("""() => {
                const r=document.querySelector('main').getBoundingClientRect();
                return [...document.querySelectorAll('nav button')].every(b=>{
                    const q=b.getBoundingClientRect();
                    return q.left>=r.left&&q.right<=r.right&&q.top>=r.top&&q.bottom<=r.bottom;
                })
            }"""), (w,h)
        assert not requests, requests
        page.set_viewport_size({"width":1280,"height":800})
        page.click("#edit")
        assert page.input_value("#collection")=="night" and page.input_value("#scene")=="16"
        page.select_option("#collection","all")
        assert page.locator("#scene option").count()==28
        page.select_option("#collection","sky")
        assert page.locator("#scene option").count()==5
        page.select_option("#scene","24")
        page.select_option("#mode","demo")
        page.select_option("#delay","15")
        with page.expect_download() as export:
            page.click("#export")
        with tempfile.TemporaryDirectory() as d:
            dest=Path(d)/'profile.json'
            export.value.save_as(dest)
            cfg=json.loads(dest.read_text())
            assert cfg["collection"]=="sky" and cfg["scene"]==24
            assert cfg["delay"]==15 and cfg["place"] is None and cfg["unit"]=="F"
        page.click("#apply")
        page.wait_for_selector('#screen[data-scene="24"]')
        page.reload()
        page.wait_for_selector('#screen[data-scene="24"]')
        press("n")
        page.wait_for_selector('#screen[data-scene="26"]')
        assert page.locator("#temp").inner_text()=="34°F"
        assert not requests
        page.route("https://geocoding-api.open-meteo.com/**", lambda route:route.fulfill(
            json={"results":[{"name":"Test City","country_code":"US","latitude":45.01,"longitude":-107.5}]}))
        page.route("https://api.open-meteo.com/**", lambda route:route.fulfill(
            json={"current":{"temperature_2m":46.8,"is_day":1,"weather_code":0}}))
        page.click("#edit")
        page.select_option("#mode","live")
        page.fill("#city","Test City")
        page.click("#find")
        page.wait_for_selector("#cityOptions option",state="attached")
        page.click("#apply")
        page.wait_for_function("document.getElementById('temp').textContent==='47°F'")
        assert len(requests)==2 and 'fahrenheit' in requests[-1]
        page.evaluate("""() => {
            const old={...defaults,scene:0};
            delete old.collection;
            localStorage.setItem(storageKey,JSON.stringify(old));
        }""")
        page.reload()
        page.wait_for_selector('#screen[data-scene="0"]')
        assert page.evaluate("prefs.collection")=="all"
        requests.clear()
        page.close()
        print(file,"passed",flush=True)
    browser.close()
assert not errors, errors
