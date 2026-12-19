#!/usr/bin/env python3
# dte:A3
"""Field guide spread: Wander, the sites and the visitors (specs/posters.md "Field guides", specs/field-guide.md: a corner
title, WANDER / SMALL THINGS OUT OF PLACE).

It teaches and hints only by showing; every line is true to specs/wanderings/ (README, sites, structures, visitors):
  sites      small things out of place, above ground and in caves; any try can be retried; a solved site pays one
             Wanderite with a rising four-note tune; six kinds drawn from their real blocks, each with what solves it
             (dig pattern, mushroom ring, twin boulders, stepping stones, pots on a bench, cold campfire);
  wanderite  red, the emerald laid on its side; its block;
  up high    a summit flagpole (y 100 and up) whose lantern lies 2 off; three in four have a resting skeleton beside
             (structures.md), drawn dark with a "?" and a tab to the Sleeping Dead;
  down deep  a cave rune pattern: runes repeat along the stone, one face blank, carved with the Chisel (sites.md), with
             a tab to the Relic Vaults' rune panel;
  far off    a weathered gate in fog behind the summit: a half-crumbled 5-wide frame on its stepped dais and paved
             apron, its runes on the front face only (too far to read), a "?" in its opening and an arrow box to the
             weathered gates' own page (WeatheredGatePiece; poses_fragments);
  visitors   the Wandering Trader, Explorer, Apothecary and Drover each show 3 Wanderite trades per visit; the Explorer's
             and two of the Apothecary's rows and prices then "...?" (visitors.md "Wanderite trades"), the other two "???"; the
             Apothecary's gems 3 and 4, with a tab to Infused Gems.
The "Seen It All" checklist of every kind is in the back of the book (tunic_checklists.py).
"""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402
import vanilla_jar  # noqa: E402
from poses_treasures import rune_face  # noqa: E402
from tunic_gems import SPEED, _tint_gem_uri  # noqa: E402
from tunic_relic_vaults import arrow_box  # noqa: E402

NOTES: list = []
PAGES = book.pages("wander")
LINKS = {"rune_sites": "relic_vaults", "apothecary_gems": "gems", "flagpole_dead": "undead", "post_wanderers": "camps", "wanderite_beacon_base": "beacons_mining",
         "weathered_gates": "gates"}
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"

WA = REPO / "mods/bubbas_wanderings/src/main/resources/assets/bubbas_wanderings/textures"
TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"

T = gk.Theme(
    ink="#26201E", accent="#B83A34", deep=(120, 44, 40), head="#A8423A", head2="#5A7A4A", border="#5A2A26",
    card="#FCFAF5", paper="#F4F0E6",
    wash=("radial-gradient(ellipse 60% 45% at 22% 26%, rgba(240,196,180,.5), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 78% 72%, rgba(196,222,176,.45), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 70% 14%, rgba(240,220,180,.4), transparent 70%)"),
    trim="linear-gradient(to right,#B83A34,#D8A040 50%,#5A8A4A)", corner="#C4AEA4")


def _png(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def tex(name: str, tint: tuple[int, int, int] | None = None) -> str:
    im = vanilla_jar.open_image(f"textures/{name}.png").convert("RGBA").crop((0, 0, 16, 16))
    if tint:
        px = im.load()
        for y in range(16):
            for x in range(16):
                r, g, b, a = px[x, y]
                px[x, y] = (r * tint[0] // 255, g * tint[1] // 255, b * tint[2] // 255, a)
    return _png(im)


GRASS = (124, 189, 92)
WATER = (63, 118, 228)


def tiles(cells: dict[tuple[int, int], str], cols: int, rows: int, s: int = 26, bg: str | None = None) -> str:
    """A small picture made of whole block faces (top-down or side on), s px a block."""
    out = [f'<div style="position:relative; width:{cols * s}px; height:{rows * s}px;{f" background:{bg};" if bg else ""}">']
    for (x, y), uri in cells.items():
        out.append(f'<img class="px" src="{uri}" style="position:absolute; left:{x * s}px; top:{y * s}px; width:{s}px; height:{s}px;" />')
    out.append("</div>")
    return "".join(out)


def dig_pattern() -> str:
    g, c = tex("block/grass_block_top", GRASS), tex("block/coarse_dirt")
    cells = {(x, y): g for x in range(7) for y in range(7)}
    for d in (-2, -1, 0, 1, 2):
        cells[(3 + d, 3 + d)] = c
        cells[(3 + d, 3 - d)] = c
    return tiles(cells, 7, 7)


def mushroom_ring() -> str:
    g, m = tex("block/grass_block_top", GRASS), tex("block/red_mushroom")
    cells = {(x, y): g for x in range(7) for y in range(7)}
    pic = tiles(cells, 7, 7)
    ring = [(x, y) for x in range(1, 6) for y in range(1, 6) if max(abs(x - 3), abs(y - 3)) == 2 and not (abs(x - 3) == 2 and abs(y - 3) == 2)]
    ring += [(1, 1), (5, 1), (1, 5), (5, 5)][:0]
    spots = "".join(f'<img class="px" src="{m}" style="position:absolute; left:{x * 26}px; top:{y * 26}px; width:26px;" />' for x, y in ring)
    return f'<div style="position:relative;">{pic}{spots}</div>'


def twin_boulders() -> str:
    s, gs, ms = tex("block/cobblestone"), tex("block/grass_block_side"), tex("block/mossy_cobblestone")
    cells = {(x, 4): gs for x in range(8)}
    for x0, top in ((1, True), (4, False)):
        for dx in (0, 1):
            for y in (2, 3):
                cells[(x0 + dx, y)] = ms if (dx + y) % 2 else s
        if top:
            cells[(x0, 1)] = s
    return tiles(cells, 8, 5)


def stepping_stones() -> str:
    w, st, sand = tex("block/water_still", WATER), tex("block/stone"), tex("block/sand")
    cells = {}
    for x in range(9):
        for y in range(1, 5):
            cells[(x, y)] = w
        cells[(x, 5)] = sand
    cells[(0, 1)] = cells[(8, 1)] = sand
    for x in (0, 8):
        for y in range(1, 5):
            cells[(x, y)] = sand
    for x in (2, 4, 6):
        for y in range(1 if x != 4 else 2, 5):
            cells[(x, y)] = st
    return tiles(cells, 9, 6, 24)


def pot_bench() -> str:
    pot, poppy, dand = gk.item("flower_pot"), tex("block/poppy"), tex("block/dandelion")
    plank = tex("block/oak_planks")
    out = ['<div style="position:relative; width:210px; height:130px;">']
    out.append(f'<div style="position:absolute; left:8px; top:84px; width:196px; height:14px; background:url({plank}); background-size:14px; image-rendering:pixelated; border:2px solid {T.ink};"></div>')
    for x in (12, 186):
        out.append(f'<div style="position:absolute; left:{x}px; top:98px; width:12px; height:28px; background:url({plank}); background-size:14px; image-rendering:pixelated; border:2px solid {T.ink};"></div>')
    for i, plant in enumerate((poppy, poppy, None, poppy)):
        x = 14 + i * 48
        if plant:
            out.append(f'<img class="px" src="{plant}" style="position:absolute; left:{x + 4}px; top:24px; width:36px;" />')
        out.append(f'<img class="px" src="{pot}" style="position:absolute; left:{x}px; top:44px; width:44px;" />')
    out.append("</div>")
    return "".join(out)


def campfire() -> str:
    g = tex("block/grass_block_side")
    hill = {(x, y): g for x in range(7) for y in range(3, 5) if abs(x - 3) <= 1 + (y - 3) * 2}
    return (f'<div style="position:relative;">{tiles(hill, 7, 5)}'
            f'<img class="px" src="{gk.item("campfire")}" style="position:absolute; left:62px; top:30px; width:56px;" />'
            f'<img class="px" src="{gk.item("flint_and_steel")}" style="position:absolute; left:140px; top:4px; width:40px;" /></div>')


def page_tab(n: int) -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{T.ink};">'
            f'<span style="border:2px solid {T.ink}; border-radius:3px; padding:0 4px; background:#fff;">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{T.ink}"/></svg></span>')


def font_css() -> str:
    data = base64.b64encode(TITLE_FONT.read_bytes()).decode("ascii")
    return ("<style>@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + data + ") format('truetype'); }"
            f".ctitle {{ position:absolute; z-index:12; font-family:'Oranienbaum',serif; line-height:.9; color:{T.ink}; white-space:nowrap; }}</style>")


def corner_title() -> str:
    """WANDER in the top corner, its plain subtitle under, as the manual's place names."""
    return ('<div class="ctitle" style="left:56px; top:30px; font-size:128px; letter-spacing:4px;">WANDER</div>'
            f'<div class="ctitle" style="left:62px; top:150px; font-size:30px; letter-spacing:3px; color:{T.head};">SMALL THINGS OUT OF PLACE</div>')


def wall_post(uri: str, x: float, y: float, s: int) -> str:
    """A wall's post side on: the middle half of a block."""
    return (f'<div style="position:absolute; left:{x + s / 4}px; top:{y}px; width:{s / 2}px; height:{s}px; background:url({uri});'
            f' background-size:{s}px; background-position:-{s / 4}px 0; image-rendering:pixelated; box-shadow:inset 0 0 0 1.5px rgba(30,24,22,.55);"></div>')


def flagpole() -> str:
    """A summit flagpole side on: a pole of cobblestone walls, its lantern lying 2 blocks off, someone lying 2 blocks
    the other side (drawn dark: the Sleeping Dead's page), the summit above y 100."""
    s = 38
    g, gs, d = tex("block/grass_block_top", GRASS), tex("block/grass_block_side"), tex("block/dirt")
    st, cob, mos = tex("block/stone"), tex("block/cobblestone"), tex("block/mossy_cobblestone")
    cells = {}
    for x in range(1, 8):
        cells[(x, 6)] = gs
    for x in range(0, 9):
        cells[(x, 7)] = gs if x in (0, 8) else d
        cells[(x, 8)] = st if x % 3 else d
    out = [f'<div style="position:relative; width:{9 * s}px; height:{9 * s}px;">', tiles(cells, 9, 9, s)]
    for i, y in enumerate((5, 4, 3, 2)):
        out.append(wall_post(mos if i == 1 else cob, 4 * s, y * s, s))
    lantern = gk.item("lantern")
    skel = gk.render("undead_lying_skeleton")
    sw = int(2.4 * s)
    out.append(f'<img class="px" src="{lantern}" style="position:absolute; left:{6 * s + 2}px; top:{5 * s + 6}px; width:{s}px; transform:rotate(80deg);" />')
    out.append(f'<img class="px" src="{lantern}" style="position:absolute; left:{4 * s}px; top:{1 * s}px; width:{s}px; opacity:.28;" />')
    out.append(f'<svg style="position:absolute; left:0; top:0; overflow:visible;" width="{9 * s}" height="{9 * s}">'
               f'<rect x="{4 * s + 2}" y="{s + 2}" width="{s - 4}" height="{s - 4}" fill="none" stroke="{T.accent}" stroke-width="2.4" stroke-dasharray="6,4"/>'
               f'<path d="M{6.6 * s},{5.1 * s} C{6.8 * s},{3 * s} {6.2 * s},{1.6 * s} {5.15 * s},{1.5 * s}" fill="none" stroke="{T.accent}" stroke-width="3" stroke-dasharray="7,5"/>'
               f'<polygon points="{5.05 * s},{1.5 * s} {5.45 * s},{1.25 * s} {5.45 * s},{1.75 * s}" fill="{T.accent}"/>'
               f'<line x1="-6" y1="{7.5 * s}" x2="{9 * s + 6}" y2="{7.5 * s}" stroke="{T.ink}" stroke-width="2.2" stroke-dasharray="8,6"/>'
               f'<text x="{9 * s - 4}" y="{7.5 * s - 8}" text-anchor="end" font-family="Liberation Sans" font-weight="900" font-size="22" fill="#fff"'
               f' stroke="{T.ink}" stroke-width="4" paint-order="stroke">Y 100 ↑</text></svg>')
    out.append(f'<img src="{skel[0]}" style="position:absolute; left:{0.7 * s}px; top:{6 * s - sw * skel[1][1] / skel[1][0] + 20}px; width:{sw}px;'
               f' filter:grayscale(.6) brightness(.9); opacity:.62;" />')
    out.append(f'<div style="position:absolute; left:{0.2 * s}px; top:{4.3 * s}px; width:{3.2 * s}px; height:{2 * s}px;'
               f' background:radial-gradient(ellipse 50% 50% at 50% 55%, rgba(252,250,245,.55), rgba(252,250,245,0));"></div>')
    out.append(f'<div style="position:absolute; left:{1.45 * s}px; top:{3.2 * s}px; font:400 64px/1 Oranienbaum, serif; color:{T.head};">?</div>')
    out.append(f'<div style="position:absolute; left:{0.2 * s}px; top:{4.1 * s}px;">{page_tab(book.page("undead"))}</div>')
    out.append("</div>")
    return "".join(out)


RUNE_ROW = "DMSDM"   # 3 runes repeating; the sixth face is blank, and wants S


def rune_wall() -> str:
    """A cave rune pattern side on: stone around a row of carved runes, the last face blank."""
    s = 60
    plain = {k: _png(rune_face(k, "", "blank")) for k in ("stone", "andesite")}
    cells = {}
    for y in range(3):
        for x in range(6):
            cells[(x, y)] = plain["andesite" if (x * 7 + y * 3) % 5 == 0 else "stone"]
    for x, ch in enumerate(RUNE_ROW):
        cells[(x, 1)] = _png(rune_face("stone", ch, "carved"))
    grid = (f'<div style="position:absolute; left:0; top:0; width:{6 * s}px; height:{3 * s}px;'
            f' background-image:linear-gradient(to right, rgba(20,18,24,.28) 1.5px, transparent 1.5px), linear-gradient(rgba(20,18,24,.28) 1.5px, transparent 1.5px);'
            f' background-size:{s}px {s}px;"></div>'
            f'<div style="position:absolute; left:{5 * s + 3}px; top:{s + 3}px; width:{s - 6}px; height:{s - 6}px; border:2.4px dashed #F4E6C0; box-sizing:border-box;"></div>')
    return f'<div style="position:relative;">{tiles(cells, 6, 3, s)}{grid}</div>'


def weathered_gate() -> str:
    """A Weathered Ruined Gate far off in fog: the render faded, a "?" in its opening, an arrow box to its own page."""
    uri, (w, h) = gk.render("fr_weathered_gate")
    gw = 124
    gh = round(gw * h / w)
    card = "252,250,245"
    return (f'<div class="abs" style="left:0; top:0; width:160px; height:{gh + 60}px;">'
            f'<img src="{uri}" style="position:absolute; left:18px; top:44px; width:{gw}px; opacity:.72; filter:grayscale(.25);" />'
            f'<div style="position:absolute; left:-6px; top:30px; width:{gw + 48}px; height:{gh + 30}px;'
            f' background:radial-gradient(ellipse 60% 60% at 50% 50%, rgba({card},0) 40%, rgba({card},.6) 72%, rgba({card},1) 100%);"></div>'
            f'<div style="position:absolute; left:{18 + gw * 0.5:.0f}px; top:{44 + gh * 0.14:.0f}px; font:400 30px/1 Oranienbaum, serif; color:{T.ink}; opacity:.7;">?</div>'
            f'<div style="position:absolute; left:0; top:0; transform:scale(.72); transform-origin:0 0;">{arrow_box(book.page("gates"), "FAR")}</div>'
            '</div>')


def build_html() -> str:
    deep, ink = T.deep, T.ink
    wanderite = gk.b64(WA / "item/wanderite.png")
    wblock = gk.b64(WA / "block/wanderite_block.png")
    px = lambda uri, w, extra="": f'<img class="px" src="{uri}" style="width:{w}px;{extra}" />'  # noqa: E731

    def vignette(x: int, y: int, title: str, pic: str, line: str, alt: bool = False) -> str:
        return gk.card(x, y, 254, 300, title, px(wanderite, 22), alt=alt, body=f'''
          <div class="abs" style="left:0; top:52px; width:250px; height:190px; display:flex; align-items:center; justify-content:center;">{pic}</div>
          <div class="abs" style="left:14px; top:254px;">{gk.cipher([line], deep)}</div>''')

    left = f"""
    {corner_title()}
    <div class="abs" style="left:60px; top:196px; width:520px;">
      {gk.cipher(["ALL OVER THE WORLD", "ON HILLS AND DOWN IN CAVES", "PUT ONE RIGHT FOR [WANDERITE]", "A WRONG TRY CAN BE TRIED AGAIN"], deep)}
    </div>
    <svg class="abs" style="left:0; top:0;" width="918" height="1172" viewBox="0 0 918 1172">
      <circle cx="724" cy="238" r="112" fill="#F6E6E0" stroke="{T.accent}" stroke-width="2.2" stroke-dasharray="10,7"/>
    </svg>
    <img class="abs px" src="{wanderite}" style="left:656px; top:170px; width:136px;" />
    <img class="abs px" src="{wblock}" style="left:796px; top:300px; width:48px;" />
    <div class="abs" style="left:790px; top:354px;">{page_tab(book.page("beacons_mining"))}</div>
    <div class="abs" style="left:60px; top:346px; display:flex; align-items:center; gap:14px;">{gk.arcs(40, T.accent)}{gk.cipher(["IT PAYS WITH A RISING TUNE"], deep)}</div>
    <div class="abs" style="left:470px; top:358px; display:flex; align-items:center; gap:6px;">
      <svg width="26" height="26" viewBox="0 0 26 26"><rect x="1.5" y="1.5" width="23" height="23" rx="3" fill="#2E5A5E" stroke="#E8C878" stroke-width="2.4"/>
        <g stroke="{T.accent}" stroke-width="3.4" stroke-linecap="round"><line x1="6" y1="6" x2="20" y2="20"/><line x1="20" y1="6" x2="6" y2="20"/></g></svg>
      {page_tab(book.page("checklists"))}</div>

    {vignette(56, 420, "DIG", dig_pattern(), "DIG THE MIDDLE")}
    {vignette(332, 420, "RING", mushroom_ring(), "STAND IN IT", True)}
    {vignette(608, 420, "TWINS", twin_boulders(), "MAKE THEM ALIKE")}
    {vignette(56, 744, "STONES", stepping_stones(), "RAISE THE LOW ONE", True)}
    {vignette(332, 744, "BENCH", pot_bench(), "MATCH EVERY POT")}
    {vignette(608, 744, "EMBERS", campfire(), "LIGHT IT", True)}
    """

    egg = lambda n: gk.b64(WA / f"item/{n}_spawn_egg.png")  # noqa: E731
    gem_rare, gem_travel = _tint_gem_uri("gem", (196, 76, 214)), _tint_gem_uri("gem", SPEED)
    # two visitors' trades seen (a few of the Apothecary's, then "...?"), two left as "???" ("Leave things missing")
    visitors = [(gk.item("wandering_trader_spawn_egg"), "TRADER", None),
                (egg("wandering_explorer"), "EXPLORER", [(gk.item("coast_armor_trim_smithing_template"), 4)]),
                (egg("wandering_apothecary"), "APOTHECARY", [(gem_rare, 3), (gem_travel, 4)]),
                (egg("wandering_drover"), "DROVER", None)]
    vis_html = ""
    for i, (e, name, trades) in enumerate(visitors):
        t = ("".join(f'<div style="display:flex; align-items:center; gap:4px;">{px(it, 42)}<span class="kw" style="font-size:18px; color:{ink};">{n}</span>{px(wanderite, 24)}</div>' for it, n in trades)
             + (f'<span style="font:900 24px Liberation Sans; color:{ink}; opacity:.6;">…?</span>' if len(trades) > 1 else "")
             if trades else f'<span style="font:400 54px/1 Oranienbaum, serif; color:{ink}; opacity:.55; margin-top:14px;">???</span>')
        vis_html += (f'<div class="abs" style="left:{18 + i * 196}px; top:62px; width:180px; display:flex; flex-direction:column; align-items:center; gap:8px;">'
                     f'{px(e, 72)}<span class="kw" style="font-size:16px; color:{ink};">{name}</span>{t}</div>')
    vis_html += f'<div class="abs" style="left:{18 + 2 * 196 + 150}px; top:{62 + 72 + 8 + 20 + 8 + 30}px;">{page_tab(book.page("gems"))}</div>'

    right = f"""
    {gk.card(56, 44, 395, 590, "SUMMIT", px(gk.item("lantern"), 22), body=f'''
      <div class="abs" style="left:26px; top:70px;">{flagpole()}</div>
      <div class="abs" style="left:14px; top:46px;">{weathered_gate()}</div>
      <div class="abs" style="left:22px; top:456px;">{gk.cipher(["ON THE HIGHEST HILLTOPS", "A POLE HAS LOST ITS LIGHT", "SOMEONE OFTEN RESTS BESIDE IT"], deep)}</div>''')}
    {gk.card(467, 44, 395, 590, "DEEP", px(gk.b64(TA_TEX / "chisel.png"), 22), alt=True, overflow=True, body=f'''
      <div class="abs" style="left:0; top:40px; width:390px; height:398px; background:#1D1B22;"></div>
      <div class="abs" style="left:15px; top:112px; box-shadow:0 0 0 3px #0E0D12, 0 0 26px 10px #0E0D12;">{rune_wall()}</div>
      <div class="abs" style="left:{15 + 5 * 60 + 14}px; top:{112 + 60 + 2}px; font:400 60px/1 Oranienbaum, serif; color:#F4E6C0;">?</div>
      <div class="abs" style="left:210px; top:340px; display:flex; align-items:center; gap:8px;">{gk.mouse(T)}{px(gk.b64(TA_TEX / "chisel.png"), 46)}{page_tab(book.pages("relic_vaults")[1])}</div>
      <div class="abs" style="left:22px; top:456px;">{gk.cipher(["DOWN IN CAVES ONLY", "RUNES REPEAT ALONG THE STONE", "CARVE THE ONE THAT IS MISSING"], deep)}</div>''')}
    {gk.card(56, 654, 806, 478, "WANDERING VISITORS", px(wanderite, 22), alt=True, body=f'''
      {vis_html}
      <div class="abs" style="left:22px; top:382px;">{gk.cipher(["EACH SHOWS THREE [WANDERITE] TRADES A VISIT", "RARE THINGS FOR A FEW RED STONES"], deep)}</div>
      <div class="abs" style="left:22px; top:438px; display:flex; align-items:center; gap:8px;">{gk.cipher(["THEY STOP AT [TRADER POSTS]"], deep)}{page_tab(book.pages("camps")[1])}</div>''')}
    """
    html = gk.spread("Wander", T, PAGES, left, right, NOTES)
    return html.replace("</head>", font_css() + "</head>", 1)


def render_wander_poster(out_png: Path = REPO / "build/posters/wander_puzzles_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_wander_poster()
