"""Run after scripts/preview.py. Install Playwright and Chromium for this optional test."""
import os
from pathlib import Path
from playwright.sync_api import sync_playwright

ROOT = Path(__file__).resolve().parents[1]
errors = []
requests = []
with sync_playwright() as playwright:
    browser = playwright.chromium.launch(executable_path=os.environ.get("CHROMIUM_PATH"))
    page = browser.new_page(viewport={"width": 1280, "height": 800}, offline=True)
    page.on("pageerror", lambda error: errors.append(str(error)))
    page.on("request",lambda r:requests.append(r.url) if r.url.startswith("http") else None)
    press = page.keyboard.press
    def active(name):
        loc = page.locator("button.active")
        assert loc.count() == 1 and loc.get_attribute("aria-label") == name, (name, loc.all_inner_texts())
        assert loc.evaluate("b=>document.activeElement===b")
    for file in ["prototype/index.html", "build/SummitTV-Preview.html"]:
        page.goto((ROOT/file).as_uri())
        for theme in "123":
            press(theme)
            active("Netflix")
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
            if theme == "2":
                active("YouTube")
                press("ArrowDown")
            active("All apps")
            press("Enter")
            active("Netflix")
            press("ArrowRight")
            press("Enter")
            assert "Prime Video" == page.locator("#title").inner_text()
            press("Escape")
            active("Prime Video")
            press("Escape")
            active("All apps")
            press("ArrowRight")
            active("Inputs")
            press("Enter")
            active("Nintendo Switch")
            press("Escape")
            press("ArrowRight")
            active("Settings")
            press("Enter")
            active("Alpine")
            press("Escape")
            press("ArrowUp")
            if theme=="2": press("ArrowUp")
            active("Netflix")
        for w,h in [(960,600),(1280,720),(1920,1080),(3840,2160)]:
            page.set_viewport_size({"width":w,"height":h})
            for theme in "123":
                press(theme)
                assert page.evaluate("""() => {
                    const r=document.querySelector('main').getBoundingClientRect();
                    return [...document.querySelectorAll('nav button')].every(b=>{
                      const q=b.getBoundingClientRect();
                      return q.left>=r.left&&q.right<=r.right&&q.top>=r.top&&q.bottom<=r.bottom;
                    })
                }"""), (w,h,theme)
        print(file,"passed")
    browser.close()
assert not errors, errors
assert not requests, requests
print("All layouts passed offline")
