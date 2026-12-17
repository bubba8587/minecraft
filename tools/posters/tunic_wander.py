#!/usr/bin/env python3
# dte:A3
"""Field guide spread, pages 26-27: Bubba's Wander (specs/posters.md "Field guides").

It teaches and hints only by showing; every line is true to specs/wanderings/ (README, sites, wanderite, visitors):
  sites      small things out of place, above ground and in caves; any try can be retried; a solved site pays one
             Wanderite with a rising four-note tune; six kinds drawn from their real blocks, each with what solves it
             (dig pattern, mushroom ring, twin boulders, stepping stones, pots on a bench, cold campfire);
  wanderite  red, the emerald laid on its side; its block;
  checklist  "Seen It All", the challenge with one criterion per kind: all 20 kinds;
  visitors   the Wandering Trader, Explorer, Apothecary and Drover each show 3 Wanderite trades per visit; real rows
             and prices (visitors.md "Wanderite trades").
"""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402
import vanilla_jar  # noqa: E402
from tunic_gems import _tint_gem_uri  # noqa: E402,F401  (kept importable for other spreads)

NOTES: list = []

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


KINDS = [("lone block", "block/mossy_cobblestone"), ("dig pattern", "block/coarse_dirt"), ("cold campfire", "i:campfire"),
         ("mushroom ring", "block/red_mushroom"), ("flower ring", "block/poppy"), ("standing stones", "block/calcite"),
         ("trilithon", "block/stone"), ("twin boulders", "block/cobblestone"), ("lily pad dive", "lily"),
         ("stepping stones", "block/andesite"), ("pots on a bench", "i:flower_pot"), ("complete the pattern", "block/podzol_top"),
         ("rune pattern", "chisel"), ("wishing well", "i:gold_nugget"), ("flagpole", "i:lantern"), ("look-through", "i:spyglass"),
         ("offering pedestals", "block/smooth_stone"), ("rune monolith", "block/sandstone"), ("hanging bell", "i:bell"),
         ("glide-through arch", "i:elytra")]
DONE = {0, 1, 3, 7, 10, 13, 18}   # a player part way there


def kind_icon(ref: str) -> str:
    if ref.startswith("i:"):
        return gk.item(ref[2:])
    if ref == "lily":
        return tex("block/lily_pad", (32, 128, 48))
    if ref == "chisel":
        return gk.b64(TA_TEX / "chisel.png")
    return tex(ref)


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
    {gk.ribbon("WANDER", T)}
    <div class="abs" style="left:60px; top:146px; width:520px;">
      {gk.cipher(["SMALL THINGS OUT OF PLACE", "ALL OVER THE WORLD", "ON HILLS AND DOWN IN CAVES", "PUT ONE RIGHT FOR [WANDERITE]", "A WRONG TRY CAN BE TRIED AGAIN"], deep)}
    </div>
    <svg class="abs" style="left:0; top:0;" width="918" height="1172" viewBox="0 0 918 1172">
      <circle cx="724" cy="238" r="112" fill="#F6E6E0" stroke="{T.accent}" stroke-width="2.2" stroke-dasharray="10,7"/>
    </svg>
    <img class="abs px" src="{wanderite}" style="left:656px; top:170px; width:136px;" />
    <img class="abs px" src="{wblock}" style="left:796px; top:300px; width:48px;" />
    <div class="abs" style="left:60px; top:336px; display:flex; align-items:center; gap:14px;">{gk.arcs(40, T.accent)}{gk.cipher(["IT PAYS WITH A RISING TUNE"], deep)}</div>

    {vignette(56, 420, "DIG", dig_pattern(), "DIG THE MIDDLE")}
    {vignette(332, 420, "RING", mushroom_ring(), "STAND IN IT", True)}
    {vignette(608, 420, "TWINS", twin_boulders(), "MAKE THEM ALIKE")}
    {vignette(56, 744, "STONES", stepping_stones(), "RAISE THE LOW ONE", True)}
    {vignette(332, 744, "BENCH", pot_bench(), "MATCH EVERY POT")}
    {vignette(608, 744, "EMBERS", campfire(), "LIGHT IT", True)}
    """

    rows = []
    for i, (name, ref) in enumerate(KINDS):
        # as in the manual: a kind you have found reads plain, one still to find stays in cipher
        label = (f'<span class="kw" style="font-size:16px; color:#F4E6C0; text-transform:uppercase;">{name}</span>' if i in DONE
                 else gk.cipher([name.upper().replace("-", " ")], (232, 214, 170)).replace("margin:6px 0", "margin:0"))
        mark = (f'<svg width="26" height="26" viewBox="0 0 26 26" style="position:absolute; left:0; top:0;"><g stroke="{T.accent}" stroke-width="3.4" stroke-linecap="round">'
                f'<line x1="5" y1="5" x2="21" y2="21"/><line x1="21" y1="5" x2="5" y2="21"/></g></svg>') if i in DONE else ""
        rows.append(f'<div style="display:flex; align-items:center; gap:10px; height:44px; border-bottom:1.6px solid rgba(232,200,120,.45);">'
                    f'<div style="position:relative; flex:none; width:26px; height:26px; border:2.4px solid #E8C878; border-radius:3px;">{mark}</div>'
                    f'{px(kind_icon(ref), 26)}{label}</div>')
    checklist = (f'<div class="abs" style="left:56px; top:40px; width:806px; height:600px; background:#2E5A5E; border:2.6px solid #1E3436; border-radius:10px;'
                 f' box-shadow:inset 0 0 0 7px #2E5A5E, inset 0 0 0 9px #E8C878;">'
                 f'<div class="abs" style="left:0; width:806px; top:26px; display:flex; justify-content:center; align-items:center; gap:12px;">'
                 f'{gk.cipher(["[SEEN IT ALL]"], (232, 200, 120))}</div>'
                 f'<div class="abs" style="left:52px; top:90px; width:330px;">{"".join(rows[:10])}</div>'
                 f'<div class="abs" style="left:424px; top:90px; width:330px;">{"".join(rows[10:])}</div></div>')

    egg = lambda n: gk.b64(WA / f"item/{n}_spawn_egg.png")  # noqa: E731
    visitors = [(gk.item("wandering_trader_spawn_egg"), "TRADER", [(gk.item("music_disc_pigstep"), 4)]),
                (egg("wandering_explorer"), "EXPLORER", [(gk.item("coast_armor_trim_smithing_template"), 4)]),
                (egg("wandering_apothecary"), "APOTHECARY", [(gk.item("golden_apple"), 6), (gk.item("potion"), 2)]),
                (egg("wandering_drover"), "DROVER", [(gk.item("axolotl_bucket"), 3), (gk.item("goat_horn"), 2), (gk.item("sniffer_egg"), 2)])]
    vis_html = ""
    for i, (e, name, trades) in enumerate(visitors):
        t = "".join(f'<div style="display:flex; align-items:center; gap:4px;">{px(it, 42)}<span class="kw" style="font-size:18px; color:{ink};">{n}</span>{px(wanderite, 24)}</div>' for it, n in trades)
        vis_html += (f'<div class="abs" style="left:{18 + i * 196}px; top:58px; width:180px; display:flex; flex-direction:column; align-items:center; gap:8px;">'
                     f'{px(e, 64)}<span class="kw" style="font-size:16px; color:{ink};">{name}</span>{t}</div>')

    right = f"""
    {checklist}
    <div class="abs" style="left:80px; top:660px;">{gk.cipher(["ONE OF EACH KIND AND YOU HAVE SEEN IT ALL"], deep)}</div>
    {gk.card(56, 724, 806, 408, "WANDERING VISITORS", px(wanderite, 22), alt=True, body=f'''
      {vis_html}
      <div class="abs" style="left:22px; top:316px;">{gk.cipher(["EACH SHOWS THREE [WANDERITE] TRADES A VISIT", "RARE THINGS FOR A FEW RED STONES"], deep)}</div>''')}
    """
    return gk.spread("Wander", T, (26, 27), left, right, NOTES)


def render_wander_poster(out_png: Path = REPO / "build/posters/wander_puzzles_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_wander_poster()
