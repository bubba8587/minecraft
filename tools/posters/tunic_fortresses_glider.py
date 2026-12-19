#!/usr/bin/env python3
# dte:A3,C8
"""Field guide spread: two fortresses and stone from lava | the Glider (specs/posters.md "Field guides";
specs/field-guide.md: a scroll label on the left page's picture, an icon banner on the right).

Left page, brief on purpose (owner: the Deep-Sea Fortress "very briefly in comparison to the Nether fortress", the
generators "brief/mysterious"):
  pictures   one piece, BridgeStraight, built twice at one scale and angle (model3d/poses_fortresses_glider.py): as the
             Nether builds it and as a Deep-Sea Fortress does (specs/world-tweaks/deepsea-fortresses.md); three of its
             swaps (chest to barrel, nether wart to sea pickles, its guards drowned) and a sketched Heart of the Sea
             with a "?" for the courtyard's empty conduit frame; the stone generators as a table whose floors are
             shown and whose answers mostly aren't (specs/world-tweaks/generators.md): bedrock gives cobbled deepslate,
             blue ice gives netherrack, the rest "?";
  missing    the loot, the bubble lifts, the dolphins and maps; three generator answers left as "?" (blackstone,
             soul sand, end stone).
Right page, the Glider (specs/extra-recipes-mod.md "Glider"):
  pictures   a player gliding level on it, from behind and a little above as the third-person camera shows flight
             (vanilla's ElytraModel under the Glider's wings, spread as in level flight); "an elytra you can make" and
             its recipe; it turns wide where an elytra turns tight; a rocket takes it to about 1.0 blocks a tick, an
             elytra 1.7; 324 uses to the elytra's 432, a phantom membrane mends a quarter, at 1 it stops gliding (its broken icon, like the
             elytra's) and never breaks in the air; the Totem of the North Wind's boost (a tab to Totems); no enchanting table, books
             at the anvil: Mending, Unbreaking, and Parasitic with a tab to its entry on Mining (link parasitic_glider).
"""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE / "model3d"))
sys.path.insert(0, str(HERE))

import vanilla_jar  # noqa: E402
import book  # noqa: E402
import guidekit as gk  # noqa: E402
from sga import _sga_img_tag  # noqa: E402
from tunic_scuttler import scroll  # noqa: E402
from tunic_stoker import mark, page_tab, title_css  # noqa: E402

PAGES = book.pages("fortresses_glider")
LINKS = {"parasitic_glider": "beacons_mining"}
NOTES: list = []

T = gk.Theme(
    ink="#1E2430", accent="#2E8C9A", deep=(30, 84, 100), head="#2E6E7E", head2="#8A3A34", border="#24323E",
    card="#FAFCFC", paper="#EEF2F2",
    wash=("radial-gradient(ellipse 60% 40% at 24% 26%, rgba(220,150,130,.40), transparent 70%),"
          " radial-gradient(ellipse 55% 45% at 30% 74%, rgba(150,200,214,.45), transparent 70%),"
          " radial-gradient(ellipse 50% 50% at 76% 34%, rgba(190,220,244,.55), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 80% 84%, rgba(236,220,180,.4), transparent 70%)"),
    trim="linear-gradient(to right,#8A3A34,#2E8C9A 50%,#D8C27A)", corner="#A8B8C0")
RUST = (130, 50, 42)
SEA = (30, 84, 100)
SLATE = (80, 74, 100)
TWEAKS = REPO / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures"
RECIPES = REPO / "mods/bubbas_extra_recipes/src/main/resources/assets/bubbas_extra_recipes/textures"
TOTEMS = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures"


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def tex(name: str, tint: tuple[int, int, int] | None = None, path: Path | None = None) -> str:
    """A block texture's first frame (16x16), tinted as the game tints it."""
    im = (Image.open(path) if path else vanilla_jar.open_image(f"textures/{name}.png")).convert("RGBA")
    im = im.crop((0, 0, im.width, im.width)).resize((16, 16), Image.NEAREST)
    if tint:
        from PIL import ImageChops
        im = ImageChops.multiply(im, Image.new("RGBA", im.size, (*tint, 255)))
    return _uri(im)


def face(path: str) -> str:
    return _uri(vanilla_jar.open_image(path).convert("RGBA").crop((8, 8, 16, 16)))


def px(uri: str, w: int, extra: str = "") -> str:
    return f'<img class="px" src="{uri}" style="width:{w}px; vertical-align:middle; {extra}" />'


def num(t: str, size: int = 24, color: str = "") -> str:
    return f'<span class="num" style="font-size:{size}px;{f" color:{color};" if color else ""}">{t}</span>'


def row(*parts: str, gap: int = 8) -> str:
    return f'<div style="display:flex; align-items:center; gap:{gap}px;">{"".join(parts)}</div>'


def q(size: int = 26, color: str = "#1E2430") -> str:
    return (f'<span style="display:inline-flex; width:{size + 8}px; height:{size + 8}px; border:2px dashed {color}; border-radius:4px;'
            f' align-items:center; justify-content:center; font:900 {size - 4}px Liberation Sans; color:{color};">?</span>')


def plus() -> str:
    return f'<span style="font:900 22px Liberation Sans; color:{T.ink};">+</span>'


def left_page(R: dict, B: dict, I: dict) -> str:
    c = lambda lines, col=T.deep: gk.cipher(lines, col)  # noqa: E731
    w = 400
    water = (63, 118, 228)
    lava, wat, ice = I["lava"], I["water"], I["blue_ice"]

    def gen(fluid: str, other: str, floor: str, out: str) -> str:
        return (row(px(fluid, 34, f"border:1.5px solid {T.ink};"), plus(), px(other, 34, f"border:1.5px solid {T.ink};"),
                    f'<span style="font:700 15px Liberation Sans; margin:0 2px;">/</span>', floor, gk.arrow(T.ink, 34), out, gap=7))
    on = lambda uri: px(uri, 30, f"border:1.5px solid {T.ink}; opacity:.95;")  # noqa: E731
    return f"""
    <!-- the two bridges, one piece, one scale -->
    <div class="abs" style="left:40px; top:40px; width:838px; height:560px; border:3px solid #10141A; border-radius:4px; overflow:hidden; z-index:1;
      background:linear-gradient(to right, #3A1612 0%, #5A2018 49.8%, #10141A 49.8%, #10141A 50.2%, #0E3A52 50.2%, #0A2236 100%);">
      <div class="abs" style="left:0; top:0; width:419px; height:520px; background:radial-gradient(ellipse 70% 40% at 50% 100%, rgba(255,120,40,.35), transparent 70%);"></div>
      <div class="abs" style="left:419px; top:0; width:419px; height:520px; background:radial-gradient(ellipse 70% 50% at 50% 0%, rgba(120,200,230,.30), transparent 70%);"></div>
      {gk.img(R["fg_nether_bridge"][0], 10, 112, w, z=3)}
      {gk.img(R["fg_sea_bridge"][0], 429, 112, w, z=3)}
      <div class="abs" style="left:24px; top:500px; z-index:5;">{c(["IN THE [NETHER]"], (240, 170, 140))}</div>
      <div class="abs" style="left:444px; top:500px; z-index:5;">{c(["ON THE DEEP SEA FLOOR"], (160, 220, 236))}</div>
    </div>
    <div class="abs" style="left:470px; top:20px; z-index:12;">{scroll("Under the Sea")}</div>

    {gk.card(40, 624, 838, 180, "THE SAME BUT", overflow=True, body=f'''
      <div class="abs" style="left:26px; top:60px;">{row(gk.img(B["chest"][0], 0, 0, 44, pixel=True).replace('class="abs px" ', 'class="px" ').replace("left:0px; top:0px; ", ""),
          gk.arrow(T.accent, 30), gk.img(B["barrel"][0], 0, 0, 44, pixel=True).replace('class="abs px" ', 'class="px" ').replace("left:0px; top:0px; ", ""), gap=8)}</div>
      <div class="abs" style="left:250px; top:64px;">{row(px(I["nether_wart"], 38), gk.arrow(T.accent, 30), px(I["sea_pickle"], 38), gap=8)}</div>
      <div class="abs" style="left:476px; top:64px;">{row(px(I["drowned"], 34, f"border:2px solid {T.ink};"), px(I["drowned"], 34, f"border:2px solid {T.ink};"), gap=6)}</div>
      <div class="abs" style="left:666px; top:46px;">{row(f'<img src="{I["heart_sketch"]}" style="width:62px;" />', num("?", 30), gap=4)}</div>
      <div class="abs" style="left:26px; top:118px;">{c(["BARRELS NOT CHESTS AND ONLY [DROWNED] INSIDE", "IN THE COURTYARD AN EMPTY FRAME"])}</div>''')}

    {gk.card(40, 830, 838, 300, "STONE FROM LAVA", alt=True, overflow=True, body=f'''
      <div class="abs" style="left:26px; top:66px; display:flex; flex-direction:column; gap:22px;">
        {gen(lava, wat, on(I["bedrock"]), px(I["cobbled_deepslate"], 38, f"border:2px solid {T.ink};"))}
        {gen(lava, ice, on(I["stone"]), px(I["netherrack"], 38, f"border:2px solid {T.ink};"))}</div>
      <div class="abs" style="left:448px; top:60px; display:flex; flex-direction:column; gap:14px;">
        {gen(lava, ice, on(I["magma"]), q())}
        {gen(I["soul_lava"], ice, on(I["soul_sand"]), q())}
        {row(px(lava, 34, f"border:1.5px solid {T.ink};"), plus(), px(wat, 34, f"border:1.5px solid {T.ink};"),
             f'<span style="font:700 15px Liberation Sans; margin:0 2px;">/</span>', px(I["ender_eye"], 30), gk.arrow(T.ink, 34), q(), gap=7)}</div>
      <div class="abs" style="left:26px; top:222px;">{c(["WHAT FORMS DEPENDS ON THE FLOOR", "AND ON THE WORLD"], SLATE)}</div>''')}
"""


def icon_banner(icon: str, words: str) -> str:
    """A section ribbon holding an icon and a line of cipher, no name (the manual's controls pages)."""
    return (f'<div class="abs" style="left:150px; top:30px; z-index:8;"><svg width="620" height="100" viewBox="0 0 620 100">'
            f'<polygon points="14,26 74,26 74,84 14,84 34,55" fill="{T.head2}" stroke="#1A1418" stroke-width="3" stroke-linejoin="round"/>'
            f'<polygon points="606,26 546,26 546,84 606,84 586,55" fill="{T.head2}" stroke="#1A1418" stroke-width="3" stroke-linejoin="round"/>'
            f'<rect x="64" y="10" width="492" height="70" rx="8" fill="{T.head}" stroke="#1A1418" stroke-width="3.2"/></svg>'
            f'<div style="position:absolute; left:84px; top:14px; width:452px; height:62px; display:flex; align-items:center; gap:18px;">'
            f'<span style="background:#F4F0E0; border:2.6px solid #1A1418; border-radius:8px; padding:3px;">{px(icon, 46)}</span>'
            f'{_sga_img_tag(words, (255, 255, 255), scale=3, opacity=0.96)}</div></div>')


def right_page(R: dict, B: dict, I: dict) -> str:
    c = lambda lines, col=T.deep: gk.cipher(lines, col)  # noqa: E731
    grid = [["diamond", "bamboo", "diamond"], ["phantom_membrane", "", "phantom_membrane"], ["feather", "", "feather"]]
    cells = "".join(f'<div style="width:46px; height:46px; background:#C6C6C6; border:2px solid #555; box-shadow:inset 2px 2px #8B8B8B;'
                    f' display:flex; align-items:center; justify-content:center;">{px(I[k], 36) if k else ""}</div>'
                    for line in grid for k in line)
    bar = lambda frac, color: (f'<div style="width:150px; height:12px; background:#2A2A2A; border:2px solid {T.ink};">'  # noqa: E731
                               f'<div style="width:{frac * 100:.0f}%; height:100%; background:{color};"></div></div>')
    rw, rh = R["fg_glide"][1]
    gw = min(700, 350 * rw / rh)   # fitted inside the sky panel
    gh = gw * rh / rw
    book_row = lambda word, extra="": row(px(I["enchanted_book"], 28), kw(word), extra, gap=6)  # noqa: E731
    return f"""
    {icon_banner(I["glider"], "THE GLIDER")}
    <div class="abs" style="left:40px; top:140px; width:838px; height:400px; z-index:1; border-radius:6px;
      background:radial-gradient(ellipse 80% 70% at 50% 45%, rgba(255,255,255,.85), rgba(200,228,246,.55) 60%, transparent 100%);"></div>
    {gk.img(R["fg_glide"][0], 459 - gw / 2, 146 + (340 - gh) / 2, gw, z=4)}
    <div class="abs" style="left:60px; top:486px; z-index:6;">{c(["AN [ELYTRA] YOU CAN MAKE"])}</div>

    {gk.card(40, 560, 250, 262, "MAKE", body=f'''
      <div class="abs" style="left:28px; top:56px; display:grid; grid-template-columns:repeat(3, 50px); gap:2px;">{cells}</div>
      <div class="abs" style="left:28px; top:220px;">{row(gk.arrow(T.accent, 40), px(I["glider"], 30), gap=8)}</div>''')}

    {gk.card(310, 560, 568, 262, "TURNING", alt=True, overflow=True, body=f'''
      <svg class="abs" style="left:20px; top:52px;" width="280" height="160" viewBox="0 0 280 160">
        <path d="M20,140 C20,40 90,30 120,60" fill="none" stroke="#8A8A98" stroke-width="4" stroke-dasharray="7,6"/>
        <path d="M20,140 C40,20 220,10 260,70" fill="none" stroke="{T.accent}" stroke-width="4.5"/></svg>
      <div class="abs" style="left:132px; top:86px;">{px(I["elytra"], 30, "opacity:.75;")}</div>
      <div class="abs" style="left:252px; top:124px;">{px(I["glider"], 34)}</div>
      <div class="abs" style="left:310px; top:60px; display:flex; flex-direction:column; gap:12px;">
        {row(px(I["firework_rocket"], 30), px(I["elytra"], 28, "opacity:.75;"), num("1.7", 22, "#6A6A78"), gap=8)}
        {row(px(I["firework_rocket"], 30), px(I["glider"], 28), num("1.0", 24), gap=8)}
        {row(px(I["north_wind"], 30), px(I["firework_rocket"], 26), page_tab(book.page("totems")), gap=8)}</div>
      <div class="abs" style="left:20px; top:210px;">{c(["IT TURNS WIDE AND A [ROCKET] NEVER SLOWS IT"])}</div>''')}

    {gk.card(40, 846, 470, 282, "WEAR", body=f'''
      <div class="abs" style="left:24px; top:56px; display:flex; flex-direction:column; gap:12px;">
        {row(px(I["elytra"], 30, "opacity:.75;"), bar(1.0, "#7CC85A"), num("432", 22, "#6A6A78"), gap=10)}
        {row(px(I["glider"], 30), bar(0.75, "#7CC85A"), num("324", 24), gap=10)}
        {row(px(I["phantom_membrane"], 30), num("+¼", 24), gap=10)}
        {row(px(I["glider_broken"], 30), bar(0.01, "#C83A2A"), num("1", 24), gk.arrow(T.ink, 28), num("↓", 26), gap=10)}</div>
      <div class="abs" style="left:24px; top:232px;">{c(["AT ONE IT STOPS BUT NEVER BREAKS"], SLATE)}</div>''')}

    {gk.card(530, 846, 348, 282, "BOOKS", px(I["enchanted_book"], 22), alt=True, overflow=True, body=f'''
      <div class="abs" style="left:22px; top:58px;">{row(gk.img(B["enchanting_table"][0], 0, 0, 46).replace('class="abs" ', '').replace("left:0px; top:0px; ", ""),
                                                          px(I["glider"], 30), mark(False, 26), gap=10)}</div>
      <div class="abs" style="left:22px; top:122px; display:flex; flex-direction:column; gap:8px;">
        {book_row("MENDING")}{book_row("UNBREAKING")}{book_row("PARASITIC", page_tab(book.pages("beacons_mining")[1]))}</div>
      <div class="abs" style="left:22px; top:240px;">{c(["BOOKS AT THE [ANVIL] ONLY"], SLATE)}</div>''')}
"""


def kw(text: str, size: int = 14) -> str:
    return f'<span style="font:900 {size}px Liberation Mono, monospace; letter-spacing:.5px; color:{T.ink};">{text}</span>'


def render_poster(out_png: Path = REPO / "build/posters/fortresses_glider_poster.png") -> Path:
    R = {k: gk.render(k) for k in ("fg_nether_bridge", "fg_sea_bridge", "fg_glide")}
    B = {k: gk.block(k) for k in ("chest", "barrel", "enchanting_table")}
    I = {k: gk.item(k) for k in ("nether_wart", "sea_pickle", "ender_eye", "diamond", "bamboo", "phantom_membrane", "feather",
                                 "elytra", "firework_rocket", "enchanted_book")}
    I.update(lava=tex("block/lava_still"), water=tex("block/water_still", (63, 118, 228)), blue_ice=tex("block/blue_ice"),
             bedrock=tex("block/bedrock"), cobbled_deepslate=tex("block/cobbled_deepslate"), stone=tex("block/stone"),
             netherrack=tex("block/netherrack"), magma=tex("block/magma"), soul_sand=tex("block/soul_sand"),
             soul_lava=tex("", path=TWEAKS / "block/soulfire_lava_still.png"),
             drowned=face("textures/entity/zombie/drowned.png"),
             glider=gk.b64(RECIPES / "item/glider.png"), glider_broken=gk.b64(RECIPES / "item/glider_broken.png"), north_wind=gk.b64(TOTEMS / "item/totem_of_north_wind.png"))
    I["heart_sketch"] = gk.sketch_sprite(gk.item("heart_of_the_sea"), px=240, seed=3, weight=2.2)
    html = gk.spread("Two fortresses and the Glider", T, PAGES, left_page(R, B, I), right_page(R, B, I), NOTES)
    return gk.render_spread(html.replace("</head>", title_css() + "</head>", 1), out_png)


if __name__ == "__main__":
    render_poster()
