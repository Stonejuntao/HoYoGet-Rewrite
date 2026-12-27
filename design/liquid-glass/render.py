from playwright.sync_api import sync_playwright
import pathlib
base = pathlib.Path(__file__).resolve().parent
with sync_playwright() as p:
    b = p.chromium.launch(executable_path="/usr/local/bin/chromium", args=["--no-sandbox","--force-color-profile=srgb","--font-render-hinting=none"])
    for s, name in [("dark","concept_A_dark.png"),("light","concept_B_light.png"),("sheet","concept_C_sheet.png")]:
        pg = b.new_page(viewport={"width":390,"height":844}, device_scale_factor=2)
        pg.goto((base/"concept_glass.html").as_uri() + f"?s={s}")
        pg.wait_for_timeout(600)
        pg.screenshot(path=str(base/name))
        print("saved", name)
        pg.close()
    b.close()
