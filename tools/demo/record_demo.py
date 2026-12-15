"""Records the PondWise demonstration as JPEG frames with durations (one folder per scene).

Run the development server first (bash tools/run-dev.sh), then:
    python3 tools/demo/record_demo.py OUT_DIR
Each scene folder gets frames 00000.jpg ... and a list.txt for ffmpeg's concat demuxer.
"""
import asyncio
import math
import os
import sys

from playwright.async_api import async_playwright

URL = "http://localhost:8080/"
W, H, DSF = 1600, 900, 1.2          # 1920 x 1080 frames
FPS = 30

CAPTION_CSS = """
#demo-cap{position:fixed;left:50%;bottom:26px;transform:translateX(-50%);max-width:84%;z-index:99999;
 background:rgba(10,22,32,.86);color:#fff;font:600 21px/1.35 system-ui,sans-serif;padding:12px 20px;border-radius:12px;
 box-shadow:0 4px 16px rgba(0,0,0,.25);text-align:center}
#demo-cap:empty{display:none}
#demo-cursor{position:fixed;width:22px;height:22px;border-radius:50%;background:rgba(255,196,0,.85);
 border:2px solid #1b1b1b;z-index:99998;pointer-events:none;transform:translate(-50%,-50%);left:-50px;top:-50px;
 transition:none}
#demo-cursor.down{background:rgba(255,120,0,.95);width:30px;height:30px}
"""


class Recorder:
    def __init__(self, page, root):
        self.page = page
        self.root = root
        self.scene = None
        self.n = 0
        self.cursor = (W / 2, H / 2)

    def start(self, name):
        self.scene = os.path.join(self.root, name)
        os.makedirs(self.scene, exist_ok=True)
        self.list = open(os.path.join(self.scene, "list.txt"), "w")
        self.n = 0

    def end(self):
        # concat demuxer: repeat the last file so its duration is honoured
        self.list.write("file '%05d.jpg'\n" % (self.n - 1))
        self.list.close()

    async def shot(self, seconds=1 / FPS):
        path = os.path.join(self.scene, "%05d.jpg" % self.n)
        await self.page.screenshot(path=path, type="jpeg", quality=92)
        self.list.write("file '%05d.jpg'\nduration %.4f\n" % (self.n, seconds))
        self.n += 1

    async def caption(self, text):
        await self.page.evaluate("t => document.getElementById('demo-cap').textContent = t", text)

    async def move(self, x, y, frames=14):
        x0, y0 = self.cursor
        for i in range(1, frames + 1):
            f = 0.5 - 0.5 * math.cos(math.pi * i / frames)
            await self.page.evaluate("([x,y]) => {const c=document.getElementById('demo-cursor');c.style.left=x+'px';c.style.top=y+'px';}",
                                     [x0 + (x - x0) * f, y0 + (y - y0) * f])
            await self.shot()
        self.cursor = (x, y)

    async def click(self, selector, hold=0.25):
        box = await self.page.locator(selector).first.bounding_box()
        x, y = box["x"] + box["width"] / 2, box["y"] + box["height"] / 2
        await self.move(x, y)
        await self.page.evaluate("() => document.getElementById('demo-cursor').classList.add('down')")
        await self.shot(0.12)
        await self.page.locator(selector).first.click()
        await self.page.evaluate("() => document.getElementById('demo-cursor').classList.remove('down')")
        await self.shot(hold)

    async def click_xy(self, x, y, hold=0.25):
        await self.move(x, y)
        await self.page.evaluate("() => document.getElementById('demo-cursor').classList.add('down')")
        await self.shot(0.12)
        await self.page.mouse.click(x, y)
        await self.page.evaluate("() => document.getElementById('demo-cursor').classList.remove('down')")
        await self.shot(hold)

    async def scroll_to(self, selector, offset=70, frames=36):
        y1 = await self.page.evaluate(
            "([s,o]) => document.querySelector(s).getBoundingClientRect().top + window.scrollY - o", [selector, offset])
        y0 = await self.page.evaluate("() => window.scrollY")
        for i in range(1, frames + 1):
            f = 0.5 - 0.5 * math.cos(math.pi * i / frames)
            await self.page.evaluate("y => window.scrollTo(0, y)", y0 + (y1 - y0) * f)
            await self.shot()

    async def wait_done(self):
        await self.page.wait_for_function(
            "document.getElementById('status').textContent.startsWith('Done')", timeout=60000)


async def prepare(page):
    await page.add_style_tag(content=CAPTION_CSS)
    await page.evaluate("""() => { const c=document.createElement('div'); c.id='demo-cap'; document.body.appendChild(c);
        const k=document.createElement('div'); k.id='demo-cursor'; document.body.appendChild(k);
        document.documentElement.setAttribute('data-theme','light'); }""")


async def main(out):
    async with async_playwright() as p:
        browser = await p.chromium.launch(channel="chrome",
                                          args=["--use-gl=swiftshader", "--enable-webgl", "--ignore-gpu-blocklist"])
        ctx = await browser.new_context(viewport={"width": W, "height": H}, device_scale_factor=DSF)
        page = await ctx.new_page()
        await page.goto(URL, wait_until="load")
        await page.wait_for_function("!document.getElementById('run').disabled", timeout=60000)
        await prepare(page)
        r = Recorder(page, out)

        r.start("02_problem")
        await r.caption("Problem P018: new housing must not increase peak runoff. How large must the detention pond be?")
        await r.shot(4.0)
        await r.scroll_to("#design", offset=60)
        await r.caption("Step 1: choose a site on the real land-cover map (ESA WorldCover over Copernicus elevation)")
        await r.shot(2.5)
        r.end()

        r.start("03_site")
        box = await page.locator("#map").bounding_box()
        await r.caption("Tap the map to move the site square; the size slider sets its area")
        await r.click_xy(box["x"] + box["width"] * 0.42, box["y"] + box["height"] * 0.30, hold=1.2)
        await r.click("#presets button:nth-child(2)", hold=1.0)
        await r.click("#presets button:nth-child(1)", hold=1.2)
        await r.caption("Ready-made greenfield sites: open cropland next to existing settlements")
        await r.shot(1.5)
        r.end()

        r.start("04_inputs")
        await r.caption("Step 2: describe the layout (40% roofs, 25% paving), soil group and the design rules")
        await r.click("#roof", hold=0.6)
        await r.click("#outlet", hold=0.3)
        await page.keyboard.press("Escape")
        await r.shot(0.8)
        await r.caption("The storm is ERA5 rainfall of Cyclone Fengal (2024), interpolated to the site; a CSV can be uploaded")
        await r.shot(2.4)
        await r.caption("Step 3: the Java core designs the pond (here through the JVM bridge; TeaVM in the published app)")
        await r.click("#run", hold=0.2)
        await r.wait_done()
        await r.shot(1.4)
        r.end()

        r.start("05_results")
        await r.scroll_to("#results", offset=60)
        await r.caption("Result: the smallest pond and two-stage outlet that keep the peak at the pre-development value")
        await r.shot(4.0)
        await r.scroll_to("#chart-q", offset=140, frames=30)
        await r.caption("Hydrographs: before development, after without a pond, and after leaving the pond")
        await r.shot(3.0)
        await r.click("#zoom", hold=0.4)
        await r.caption("Zoomed to the peak: the pond cuts 0.443 m³/s back to 0.351 m³/s (allowed 0.357 m³/s)")
        await r.shot(3.6)
        r.end()

        r.start("06_pond")
        await r.scroll_to("#drawing", offset=120)
        await r.caption("Plan and long section with the levels reached, and a 3D view of the excavation")
        await r.shot(2.5)
        v = await page.locator("#view3d").bounding_box()
        cx, cy = v["x"] + v["width"] * 0.5, v["y"] + v["height"] * 0.55
        await r.move(cx, cy)
        await page.mouse.move(cx, cy)
        await page.mouse.down()
        for i in range(45):
            await page.mouse.move(cx + 3.5 * (i + 1), cy)
            await page.evaluate("([x,y]) => {const c=document.getElementById('demo-cursor');c.style.left=x+'px';c.style.top=y+'px';}",
                                [cx + 3.5 * (i + 1), cy])
            await r.shot()
        await page.mouse.up()
        r.cursor = (cx + 157.5, cy)
        await r.shot(1.5)
        r.end()

        r.start("07_checks")
        await r.scroll_to("#t-scen", offset=150)
        await r.caption("Wetter and drier storms: the outlet meets the rule for both design storms (0.5 x and 1.0 x)")
        await r.shot(3.6)
        await r.click("#depth-run", hold=0.3)
        await page.wait_for_function("document.getElementById('depth-status').textContent.startsWith('Deeper')", timeout=60000)
        await r.caption("Land take against depth: deeper ponds need less land")
        await r.shot(3.2)
        await r.scroll_to("#validation", offset=60)
        await r.caption("Every run checks itself: design rule, mass balance, an independent lower bound, bank safety")
        await r.shot(4.5)
        r.end()

        r.start("08_single")
        await r.scroll_to("#design", offset=60, frames=30)
        await r.caption("Why two stages? Switch to a single orifice and design again")
        await page.select_option("#outlet", "single")
        sel = await page.locator("#outlet").bounding_box()
        await r.move(sel["x"] + sel["width"] / 2, sel["y"] + sel["height"] / 2)
        await r.shot(1.0)
        await r.click("#run", hold=0.2)
        await r.wait_done()
        await r.scroll_to("#t-scen", offset=150)
        await r.caption("With one orifice the small storm leaves at 0.170 m³/s, above its pre-development peak of 0.115 m³/s")
        await r.shot(4.5)
        await page.select_option("#outlet", "twoStage")
        await page.click("#run")
        await r.wait_done()
        r.end()

        await ctx.close()

        # Mobile: the same page on a phone-sized screen
        m = await browser.new_context(viewport={"width": 390, "height": 844}, device_scale_factor=2,
                                      is_mobile=True, has_touch=True)
        mp = await m.new_page()
        await mp.goto(URL + "?auto", wait_until="load")
        await mp.wait_for_function("document.getElementById('status').textContent.startsWith('Done')", timeout=60000)
        await mp.add_style_tag(content="#demo-cap{display:none}")
        mdir = os.path.join(out, "mobile_raw")
        os.makedirs(mdir, exist_ok=True)
        stops = ["#design", "#results", "#chart-q", "#drawing", "#validation"]
        for i, s in enumerate(stops):
            await mp.evaluate("s => document.querySelector(s).scrollIntoView({block:'start'})", s)
            await mp.evaluate("() => window.scrollBy(0, -70)")
            await mp.wait_for_timeout(500)
            await mp.screenshot(path=os.path.join(mdir, "%02d.jpg" % i), type="jpeg", quality=92)
        await m.close()
        await browser.close()


if __name__ == "__main__":
    asyncio.run(main(sys.argv[1]))
