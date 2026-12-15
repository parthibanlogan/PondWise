"""Prints the pandoc HTML documents to A4 PDF with headless Chrome: python3 print_pdf.py HTML_DIR PDF_DIR"""
import asyncio, glob, os, sys
from playwright.async_api import async_playwright

async def main(src, dst):
    os.makedirs(dst, exist_ok=True)
    async with async_playwright() as p:
        b = await p.chromium.launch(channel="chrome")
        pg = await b.new_page()
        for f in sorted(glob.glob(os.path.join(src, "*.html"))):
            await pg.goto("file://" + os.path.abspath(f), wait_until="load")
            name = os.path.splitext(os.path.basename(f))[0]
            await pg.pdf(path=os.path.join(dst, name + ".pdf"), format="A4", print_background=True,
                         display_header_footer=True, header_template="<span></span>",
                         footer_template='<div style="font-size:8px;width:100%;text-align:center;color:#5a6575">PondWise (P018) &middot; '
                         + name.replace("_", " ") + ' &middot; page <span class="pageNumber"></span> of <span class="totalPages"></span></div>',
                         margin={"top": "16mm", "bottom": "18mm", "left": "15mm", "right": "15mm"})
            print("printed", name)
        await b.close()

asyncio.run(main(sys.argv[1], sys.argv[2]))
