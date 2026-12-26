"""Check focus timing, stale timers, automatic idle and photo rotation with a virtual clock."""
import os
from pathlib import Path
from playwright.sync_api import sync_playwright
with sync_playwright() as p:
    b=p.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH'))
    page=b.new_page(offline=True)
    page.clock.install(time=1700000000)
    page.clock.pause_at(1700000010)
    page.goto((Path(__file__).resolve().parents[1]/'prototype/index.html').as_uri())
    # Avoid network and real time. A second navigation must replace the old fade.
    page.evaluate("""() => {
        prefs.sound=false;
        prefs.delay=15;
        document.dispatchEvent(new KeyboardEvent('keydown',{key:'ArrowRight'}));
    }""")
    def spotlight():
        return page.evaluate("document.querySelector('#feature').classList.contains('show')")
    assert spotlight()
    page.clock.fast_forward(1500)
    page.evaluate("document.dispatchEvent(new KeyboardEvent('keydown',{key:'ArrowRight'}))")
    assert "Disney+" in page.locator("#featureMark").text_content()
    page.clock.fast_forward(1999)
    assert spotlight()
    page.clock.fast_forward(1)
    assert not spotlight()
    page.clock.fast_forward(12999)
    assert not page.evaluate('sleeping')
    page.clock.fast_forward(1)
    assert page.evaluate('sleeping')
    page.clock.fast_forward(30000)
    assert page.evaluate('scene')==17
    page.evaluate("document.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter'}))")
    assert not page.evaluate('sleeping || stack.length>0')
    count=page.evaluate("scenes.length")
    for key,album in page.evaluate("collections").items():
        order=album["order"]
        page.evaluate("key=>{prefs.collection=key;scene=collections[key].order.at(-1)}",key)
        for i in order+[order[0]]:
            page.evaluate("nextScene()")
            assert page.evaluate("""i => {
                const img=document.querySelector('#land img.shown');
                return String(i)===screenView.dataset.scene && img.naturalWidth===1920 && img.naturalHeight===1080;
            }""",i), (key,i)
    print(f'Timing, idle, wake key, collection wrap and all {count} images passed.')
    b.close()
