#!/usr/bin/env python3
# dte:A3
"""Field guide spread: Relic Maps and Relic Vaults (specs/posters.md "Field guides", specs/field-guide.md: a title across
the gutter, RELIC MAPS | & RELIC VAULTS, each half a title alone).

Every picture and cipher line is true to specs/totems-artifacts/relics.md and chisel.md:
  shreds      64 names (two shown, the rest "???" and a tab to the checklist), two sizes; shreds combine only with their own name and size; whole, a filled map
              with a red X on the vault's door; apprentice cartographers sell shreds;
  where       /4 vaults 400-2400 blocks from the world's middle, /9 1600-4800, never under an ocean; no /locate;
  dig         floor 12 under the ground, a 7-step stair, a stone wall after its top landing (no way in from above);
  the room    the real in-game screenshot (assets/relic_vault_real.png, a grand vault): 3 x 3 rune panel, pedestal,
              two vault blocks, the sitting guard;
  links      the Chisel and its runes (Wander's rune sites, Scuttler stations), the pedestal's statue and gemmed
              weapon (Totems, Gems), the sitting guard (the Sleeping Dead), the crypt vault behind a noble crypt
              (Graveyards, in fog), the 64 names (the checklist); under the Chisel a rune face "×14" and on the
              pedestal's "[BEGINNING]" a tab, both to the Beginning (its gates' 14 runes; its statue's plinth);
  secret      the held map shows the code in its top-left corner, faded (RelicMapRunesMixin); carve it with the Chisel,
              some runes already carved; all right, the runes light and each vault opens once per player; trial keys
              don't fit; the pedestal prize is free to take; only grand vaults may hold the Beginning or the End.
"""
from __future__ import annotations

import io
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageEnhance

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402
import vanilla_jar  # noqa: E402
from poses_treasures import rune_face  # noqa: E402
from sga import _sga_img_tag  # noqa: E402
from tunic_gems import _tint_gem_uri  # noqa: E402,F401  (kept importable for other spreads)

NOTES: list = []
PAGES = book.pages("relic_vaults")
LINKS = {"crypt_vault": "graveyards", "vault_guard": "undead", "vault_weapon_gems": "gems", "pedestal_statue": "totems",
         "rune_sites": "wander", "scuttler_runes": "scuttler", "crypt_shreds": "graveyards", "camp_shreds": "camps", "fabricator_shreds": "fabricators", "cairn_shreds": "endermen",
         "gate_runes": "beginning", "grand_pedestal_plinth": "beginning"}
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"
WA_TEX = REPO / "mods/bubbas_wanderings/src/main/resources/assets/bubbas_wanderings/textures/item"

TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"
CODE = "VKRE"  # the small vault's code, the same as poses_treasures.CODE's panel

T = gk.Theme(
    ink="#1E2234", accent="#C08A2E", deep=(46, 62, 112), head="#3E5288", head2="#8A5A2E", border="#2A3660",
    card="#FBF9F3", paper="#F1EEE6",
    wash=("radial-gradient(ellipse 60% 45% at 24% 26%, rgba(176,196,236,.55), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 78% 74%, rgba(232,206,150,.45), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 70% 14%, rgba(200,214,236,.4), transparent 70%)"),
    trim="linear-gradient(to right,#2E3E78,#C08A2E 50%,#2E3E78)", corner="#8E9CC0")


def _png_uri(im: Image.Image) -> str:
    import base64
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def tex(name: str) -> str:
    return _png_uri(vanilla_jar.open_image(f"textures/{name}.png").convert("RGBA").crop((0, 0, 16, 16)))


def ta(name: str) -> str:
    return gk.b64(TA_TEX / f"{name}.png")


def _glyph(ch: str) -> Image.Image:
    font = vanilla_jar.open_image("textures/font/ascii_sga.png")
    c = ord(ch)
    return font.crop(((c % 16) * 8, (c // 16) * 8, (c % 16) * 8 + 8, (c // 16) * 8 + 8)).getchannel("A")


def relic_map(px: int = 128, runes: bool = True) -> str:
    """A finished relic map as vanilla draws it: explorer-map land and water, the red X on the vault's door, and
    (held in hand) the code in faded ink in its top-left corner. Pixel art, 128 map pixels."""
    rnd = random.Random(24)
    bg = vanilla_jar.open_image("textures/map/map_background.png").convert("RGBA").resize((px + 16, px + 16), Image.Resampling.NEAREST)
    m = Image.new("RGBA", (px, px), (0, 0, 0, 0))
    p = m.load()
    lake = [(rnd.uniform(0, px), rnd.uniform(0, px), rnd.uniform(14, 30)) for _ in range(3)]
    lake = [(96, 30, 26), (112, 52, 20), (22, 104, 22)]
    for y in range(px):
        for x in range(px):
            river = abs(x - (64 + 22 * math.sin(y / 17.0))) < 3.2 and y > 40
            water = river or any((x - cx) ** 2 + (y - cy) ** 2 < r * r for cx, cy, r in lake)
            if water:
                p[x, y] = (88, 112, 172, 255) if (x + y) % 4 else (70, 92, 150, 255)
            else:
                p[x, y] = (196, 156, 96, 255) if (x - y) % 6 < 2 else (214, 182, 124, 255)
    # outline the water (vanilla's explorer maps darken the shore)
    q = m.copy().load()
    for y in range(1, px - 1):
        for x in range(1, px - 1):
            if q[x, y][2] > 140 and any(q[x + dx, y + dy][2] < 140 for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                p[x, y] = (46, 58, 96, 255)
    x_img = vanilla_jar.open_image("textures/map/decorations/red_x.png").convert("RGBA").resize((14, 14), Image.Resampling.NEAREST)
    m.alpha_composite(x_img, (84, 82))
    if runes:
        ink = Image.new("RGBA", (px, px), (0, 0, 0, 0))
        for i, ch in enumerate(CODE):
            g = _glyph(ch)
            col = Image.new("RGBA", (8, 8), (40, 30, 30, int(255 * 0.56)))
            ink.paste(col, (6 + (i % 2) * 10, 6 + (i // 2) * 10), g)
        m.alpha_composite(ink)
    bg.alpha_composite(m, (8, 8))
    return _png_uri(bg)


def ring_map() -> str:
    """Where the vaults are, from above: /4 between 400 and 2400 blocks of the world's middle, /9 between 1600 and 4800;
    none under an ocean."""
    s = 360
    c = s / 2
    k = 170 / 4800
    r = lambda b: b * k  # noqa: E731
    out = [f'<svg width="{s}" height="{s}" viewBox="0 0 {s} {s}" style="overflow:visible">',
           f'<defs><pattern id="hatch" width="7" height="7" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">'
           f'<line x1="0" y1="0" x2="0" y2="7" stroke="#B88A36" stroke-width="2.2" opacity=".55"/></pattern>'
           f'<pattern id="hatch2" width="9" height="9" patternUnits="userSpaceOnUse" patternTransform="rotate(-45)">'
           f'<line x1="0" y1="0" x2="0" y2="9" stroke="#3E5288" stroke-width="2" opacity=".45"/></pattern></defs>']
    out.append(f'<path d="M{c},{c - r(4800)} a{r(4800)},{r(4800)} 0 1,0 0.01,0 M{c},{c - r(1600)} a{r(1600)},{r(1600)} 0 1,1 -0.01,0" fill="url(#hatch2)" fill-rule="evenodd" stroke="{T.head}" stroke-width="2.4"/>')
    out.append(f'<path d="M{c},{c - r(2400)} a{r(2400)},{r(2400)} 0 1,0 0.01,0 M{c},{c - r(400)} a{r(400)},{r(400)} 0 1,1 -0.01,0" fill="url(#hatch)" fill-rule="evenodd" stroke="{T.accent}" stroke-width="2.4"/>')
    # an ocean: no vault under it
    ox, oy = c + 108, c - 72
    out.append(f'<path d="M{ox - 40},{oy + 4} C{ox - 44},{oy - 30} {ox - 6},{oy - 46} {ox + 24},{oy - 34} C{ox + 52},{oy - 22} {ox + 50},{oy + 22} {ox + 26},{oy + 38} '
               f'C{ox + 4},{oy + 52} {ox - 36},{oy + 40} {ox - 40},{oy + 4} Z" fill="#8CA6D4" stroke="{T.ink}" stroke-width="2"/>')
    # sites (seeded): none in the ocean
    for ang, dist in ((200, 900), (320, 1900), (80, 1300), (150, 2100), (20, 3600), (250, 4100), (110, 2900), (290, 3700), (190, 3000)):
        a = math.radians(ang)
        x, y = c + r(dist) * math.cos(a), c + r(dist) * math.sin(a)
        out.append(f'<g stroke="#B0302C" stroke-width="3.2" stroke-linecap="round"><line x1="{x - 5}" y1="{y - 5}" x2="{x + 5}" y2="{y + 5}"/>'
                   f'<line x1="{x - 5}" y1="{y + 5}" x2="{x + 5}" y2="{y - 5}"/></g>')
    out.append(f'<circle cx="{c}" cy="{c}" r="4" fill="{T.ink}"/>')
    lab = lambda x, y, t, col: (f'<text x="{x}" y="{y}" font-family="Liberation Sans" font-weight="900" font-size="16" fill="{col}" '  # noqa: E731
                                f'stroke="{T.card}" stroke-width="4.5" paint-order="stroke">{t}</text>')
    out.append(lab(c - 34, c - r(2400) - 8, "400-2400", T.accent))
    out.append(lab(c - 40, c + r(4800) - 10, "1600-4800", T.head))
    out.append('</svg>')
    return "".join(out)


SECTION_TEX = ("grass_block_side", "dirt", "stone", "stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "deepslate_tiles",
               "polished_deepslate", "polished_diorite", "quartz_block_bottom", "chiseled_quartz_block", "vault_front_on",
               "iron_door_bottom", "iron_door_top", "polished_tuff", "red_wool")
STEPS = ["stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "stone_bricks", "mossy_stone_bricks", "stone_bricks", "cracked_stone_bricks"]


def _ground(cols: int, rows: int) -> dict[tuple[int, int], str | None]:
    return {(x, y): "grass_block_side" if y == 0 else "dirt" if y <= 2 else "stone" for y in range(rows) for x in range(cols)}


def _room(grid: dict, wall0: int, wall1: int, floor: int, door: bool = True) -> None:
    """The vault room side on: deepslate tile walls and ceiling, sea lanterns every 3, the checker floor, the iron door."""
    for x in range(wall0, wall1 + 1):
        grid[(x, floor - 5)] = "deepslate_tiles"
        grid[(x, floor)] = "polished_diorite" if x % 2 else "quartz_block_bottom"
        for y in range(floor - 4, floor):
            grid[(x, y)] = "deepslate_tiles" if x in (wall0, wall1) else None
    grid[(wall0, floor)] = grid[(wall1, floor)] = "polished_deepslate"
    for x in range(wall0 + 3, wall1, 3):
        grid[(x, floor - 5)] = "sea"
    if door:
        grid[(wall0, floor - 2)] = "iron_door_top"
        grid[(wall0, floor - 1)] = "iron_door_bottom"


def _stair(grid: dict, door_x: int, floor: int) -> int:
    """The 7-step stair rising west from the landing at door_x; returns the top landing's column."""
    grid[(door_x, floor)] = "stone_bricks"
    for y in range(floor - 3, floor):
        grid[(door_x, y)] = None
    for k in range(1, 8):
        x, fy = door_x - k, floor - k
        grid[(x, fy)] = STEPS[k - 1]
        for y in range(fy - 3, fy):
            grid[(x, y)] = None
        for y in range(fy + 1, floor + 1):
            grid[(x, y)] = "stone"
    top = door_x - 8
    grid[(top, floor - 7)] = "stone_bricks"
    for y in range(floor - 10, floor - 7):
        grid[(top, y)] = None
    return top


def _cells(grid: dict, S: int, x0: int = 0) -> str:
    t = {k: tex(f"block/{k}") for k in SECTION_TEX}
    sea = _png_uri(vanilla_jar.open_image("textures/block/sea_lantern.png").convert("RGBA").crop((0, 0, 16, 16)))
    out = []
    for (x, y), k in grid.items():
        if x < x0:
            continue
        X = (x - x0) * S
        if k is None:
            out.append(f'<div class="abs" style="left:{X}px; top:{y * S}px; width:{S}px; height:{S}px; background:#2B2E3E;"></div>')
        else:
            out.append(f'<img class="abs px" src="{sea if k == "sea" else t[k]}" style="left:{X}px; top:{y * S}px; width:{S}px; height:{S}px;" />')
    return "".join(out)


def section(S: int = 16) -> str:
    """A named vault, side on, in real block textures: ground, 12 blocks to the floor, a 7-step stair from the door that
    ends at a stone wall below the surface, so the way in is to dig."""
    x0, cols, rows, floor = 3, 26, 13, 12
    grid = _ground(cols, rows)
    _room(grid, 14, 25, floor)
    grid[(20, 11)] = "chiseled_quartz_block"
    grid[(24, 11)] = "vault_front_on"
    for y in (9, 10):
        grid[(25, y)] = "polished_tuff"
    top = _stair(grid, 13, floor)
    for y in range(floor - 10, floor - 6):
        grid[(top - 1, y)] = "stone_bricks"           # the wall after the top landing
    red = tex("block/red_wool")
    carpet = "".join(f'<img class="abs px" src="{red}" style="left:{(x - x0) * S}px; top:{floor * S - 2}px; width:{S}px; height:3px;" />' for x in range(15, 20))
    w, h = (cols - x0) * S, rows * S
    dx = (13.5 - x0) * S
    over = (f'<svg class="abs" style="left:0; top:-26px; overflow:visible;" width="{w}" height="{h + 26}">'
            f'<g stroke="#B0302C" stroke-width="4" stroke-linecap="round"><line x1="{dx - 6}" y1="28" x2="{dx + 6}" y2="40"/>'
            f'<line x1="{dx - 6}" y1="40" x2="{dx + 6}" y2="28"/></g>'
            f'<line x1="{dx}" y1="{26 + S}" x2="{dx}" y2="{26 + 9 * S}" stroke="#F4E6B0" stroke-width="3" stroke-dasharray="6,5"/>'
            f'<line x1="{w + 12}" y1="26" x2="{w + 12}" y2="{26 + floor * S}" stroke="{T.ink}" stroke-width="2.4"/>'
            f'<line x1="{w + 6}" y1="26" x2="{w + 18}" y2="26" stroke="{T.ink}" stroke-width="2.4"/>'
            f'<line x1="{w + 6}" y1="{26 + floor * S}" x2="{w + 18}" y2="{26 + floor * S}" stroke="{T.ink}" stroke-width="2.4"/>'
            f'<text x="{w + 22}" y="{26 + 7 * S}" font-family="Liberation Sans" font-weight="900" font-size="26" fill="{T.ink}">12</text>'
            f'<text x="{(4.6 - x0) * S}" y="{26 + 4.4 * S}" font-family="Liberation Sans" font-weight="900" font-size="22" fill="#F4E6B0" stroke="{T.ink}" stroke-width="4" paint-order="stroke">7</text>'
            f'</svg>')
    return (f'<div class="abs" style="width:{w}px; height:{h}px; border:2.4px solid {T.ink}; box-sizing:content-box;">'
            f'{_cells(grid, S, x0)}{carpet}{over}</div>')


def arrow_box(n: int, word: str, point: str = "left") -> str:
    """TUNIC's arrow box: a black box with a cipher word and a page number, pointing off the picture."""
    tip = ('<svg width="18" height="44" viewBox="0 0 18 44" style="display:block;"><polygon points="18,0 0,22 18,44" fill="#0E0F14"/></svg>'
           if point == "left" else
           '<svg width="18" height="44" viewBox="0 0 18 44" style="display:block;"><polygon points="0,0 18,22 0,44" fill="#0E0F14"/></svg>')
    box = (f'<div style="display:flex; align-items:center; gap:8px; height:44px; padding:0 10px; background:#0E0F14;">'
           f'{_sga_img_tag(word, (236, 230, 214), scale=2, opacity=0.95)}'
           f'<span style="font:900 20px Liberation Sans; color:#F4EEDC;">p.{n}</span></div>')
    return f'<div style="display:flex; align-items:center;">{tip + box if point == "left" else box + tip}</div>'


def crypt_section(S: int = 16) -> str:
    """A crypt vault, side on: no map and no wall at the top; its stair starts behind a noble crypt's far wall, at the
    crypt's floor, 5 under the ground (7 more down to the vault's floor); a small room with a chest, no panel, no guard.
    The crypt itself is in fog: its page is Graveyards."""
    cols, rows, floor = 22, 13, 12
    grid = _ground(cols, rows)
    _room(grid, 13, 21, floor)
    grid[(19, 11)] = "chiseled_quartz_block"
    top = _stair(grid, 12, floor)
    for y in range(1, floor - 6):
        grid[(top - 1, y)] = "stone_bricks"           # the crypt's far wall
        for x in range(0, top - 1):
            grid[(x, y)] = None if y < floor - 7 else "stone_bricks"
    chest = gk.block("chest")[0]
    red = tex("block/red_wool")
    carpet = "".join(f'<img class="abs px" src="{red}" style="left:{x * S}px; top:{floor * S - 2}px; width:{S}px; height:3px;" />' for x in range(14, 19))
    w, h = cols * S, rows * S
    fw = (top + 0.5) * S
    paper = "241,238,230"
    fog = (f'<div class="abs" style="left:0; top:{0.6 * S}px; width:{fw + 0.8 * S}px; height:{5.6 * S}px; z-index:3;'
           f' background:radial-gradient(ellipse 70% 75% at 40% 50%, rgba({paper},.98) 55%, rgba({paper},.75) 80%, rgba({paper},0));"></div>'
           f'<div class="abs" style="left:{fw / 2 - 14}px; top:{0.9 * S}px; z-index:4; font:400 72px/1 Oranienbaum, serif; color:{T.head};">?</div>')
    return (f'<div class="abs" style="width:{w}px; height:{h}px; border:2.4px solid {T.ink}; box-sizing:content-box;">'
            f'{_cells(grid, S)}{carpet}'
            f'<img class="abs" src="{chest}" style="left:{20 * S - 1}px; top:{11 * S - 2}px; width:{S + 2}px;" />{fog}'
            f'<div class="abs" style="left:-14px; top:{h - 30}px; z-index:6;">{arrow_box(book.pages("graveyards")[1], "CRYPT")}</div></div>')


def font_css() -> str:
    import base64
    data = base64.b64encode(TITLE_FONT.read_bytes()).decode("ascii")
    return ("<style>@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + data + ") format('truetype'); }"
            ".gtitle { position:absolute; z-index:12; font-family:'Oranienbaum',serif; font-size:92px; line-height:1; letter-spacing:3px;"
            f" color:{T.ink}; -webkit-text-stroke:2px #FBF9F3; paint-order:stroke fill; text-shadow:0 4px 0 rgba(192,138,46,.55); white-space:nowrap; }}</style>")


def gutter_title() -> tuple[str, str]:
    """RELIC MAPS on the left page, & RELIC VAULTS on the right: one title over the fold, each half a title alone."""
    return ('<div class="gtitle" style="right:34px; top:34px; text-align:right;">RELIC MAPS</div>',
            '<div class="gtitle" style="left:34px; top:34px;">&amp; RELIC VAULTS</div>')


def sparkle(color: str, size: int = 18) -> str:
    """A gem's glint: a four-point star in its colour."""
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 20 20"><path d="M10,0 L12.4,7.6 L20,10 L12.4,12.4 L10,20 L7.6,12.4 L0,10 L7.6,7.6 Z" '
            f'fill="{color}" stroke="{T.ink}" stroke-width="1.2"/></svg>')


SHOT_CROP = (240, 180, 1040, 720)   # the guard, the panel, the pedestal and a vault
SHOT_W = 520


def screenshot() -> str:
    """The real grand vault, as played, lightly lifted for print."""
    im = Image.open(HERE / "assets/relic_vault_real.png").convert("RGB").crop(SHOT_CROP)
    im = im.point([int(30 + ((i / 255) ** 0.72) * 222) for i in range(256)] * 3)
    im = ImageEnhance.Color(im).enhance(1.12)
    im = im.resize((SHOT_W, int(SHOT_W * im.height / im.width)), Image.Resampling.LANCZOS)
    return _png_uri(im)


def page_tab(n: int) -> str:
    """The manual's cross-reference: a little page with its number and a pointer, as TUNIC's own."""
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{T.ink};">'
            f'<span style="border:2px solid {T.ink}; border-radius:3px; padding:0 4px; background:#fff;">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{T.ink}"/></svg></span>')


def tag(n: int, x: float, y: float, tx: float, ty: float, text: str) -> str:
    """A numbered leader on the screenshot: a dot at (x, y), a label at (tx, ty)."""
    return (f'<svg class="abs" style="left:0; top:0; overflow:visible; z-index:8;" width="1" height="1"><line x1="{x}" y1="{y}" x2="{tx}" y2="{ty}" '
            f'stroke="#FFF6DC" stroke-width="2.4"/><circle cx="{x}" cy="{y}" r="5" fill="#FFF6DC" stroke="{T.ink}" stroke-width="2"/></svg>'
            f'<div class="abs kw" style="left:{tx - 10}px; top:{ty - 15}px; z-index:9; background:#FFF6DC; color:{T.ink}; border:2.2px solid {T.ink};'
            f' border-radius:5px; padding:2px 8px; font-size:17px;">{text}</div>')


def build_html() -> str:
    deep, ink = T.deep, T.ink
    shred4, shred9, whole, chisel = ta("relic_map_shred_4"), ta("relic_map_shred_9"), ta("relic_map_shred_whole"), ta("chisel")
    emerald, key, nsword, filled = gk.item("emerald"), gk.item("trial_key"), gk.item("netherite_sword"), gk.item("filled_map")
    found, solved, vault = gk.block("tr_panel_found"), gk.block("tr_panel_solved"), gk.block("vault_iso")
    st_end = gk.render("tr_statue_end")
    arrow = gk.arrow(T.accent)
    tl, tr = gutter_title()
    lbl = lambda s: f'<span class="kw" style="font-size:15px; color:{ink};">{s}</span>'  # noqa: E731
    ok = f'<svg width="30" height="30" viewBox="0 0 30 30"><path d="M5,16 L12,23 L25,7" fill="none" stroke="#3C8A4A" stroke-width="5" stroke-linecap="round"/></svg>'
    no = f'<svg width="30" height="30" viewBox="0 0 30 30"><g stroke="#B0302C" stroke-width="5" stroke-linecap="round"><line x1="6" y1="6" x2="24" y2="24"/><line x1="6" y1="24" x2="24" y2="6"/></g></svg>'
    plus = f'<span style="font:900 30px Liberation Sans; color:{ink};">+</span>'

    def shred(uri: str, name: str, frac: str) -> str:
        return (f'<div style="display:flex; flex-direction:column; align-items:center; gap:2px;"><img class="px" src="{uri}" style="width:58px;" />'
                f'{lbl(name)}<span class="kw" style="font-size:15px; color:{T.accent};">{frac}</span></div>')

    combine = lambda items, mark: (f'<div style="display:flex; align-items:center; gap:12px;">{items}{mark}</div>')  # noqa: E731
    # the names the examples use, and the rest left to the checklist ("Leave things missing")
    names = (f'<div style="display:flex; flex-direction:column; gap:6px;">'
             + "".join(f'<span class="kw" style="font-size:15px; letter-spacing:0; color:{ink};">{n}</span>' for n in ("GILDED OWL", "SUNKEN BELL"))
             + f'<span style="font:400 44px/1 Oranienbaum, serif; color:{ink}; opacity:.55;">???</span></div>')

    left = f"""
    {tl}
    <div class="abs" style="left:60px; top:146px; width:540px;">
      {gk.cipher(["TORN [RELIC MAP] SHREDS LIE IN OLD CHESTS", "EACH SHRED NAMES ONE RELIC", "SIXTY FOUR NAMES IN EVERY WORLD", "EACH NAME AND SIZE HAS ONE VAULT", "AND NO COMPASS POINTS THERE"], deep)}
    </div>
    <img class="abs px" src="{shred4}" style="left:640px; top:150px; width:104px; transform:rotate(-8deg);" />
    <img class="abs px" src="{shred9}" style="left:752px; top:196px; width:84px; transform:rotate(7deg);" />
    <div class="abs num" style="left:676px; top:258px; color:{T.accent};">/4</div>
    <div class="abs num" style="left:778px; top:284px; color:{T.head};">/9</div>
    <div class="abs" style="left:64px; top:322px;">{gk.cipher(["[CARTOGRAPHER]S SELL THEM TOO"], deep)}</div>
    <img class="abs px" src="{emerald}" style="left:440px; top:322px; width:30px;" />
    <div class="abs" style="left:510px; top:322px; display:flex; align-items:center; gap:8px;">{gk.cipher(["AND [CRYPTS]"], deep)}{page_tab(book.pages("graveyards")[1])}{gk.cipher(["[CAMPS]"], deep)}{page_tab(book.page("camps"))}{page_tab(book.page("fabricators"))}{page_tab(book.pages("endermen")[1])}</div>

    {gk.card(56, 380, 806, 282, "ONLY ITS OWN", f'<img class="px" src="{filled}" style="width:22px;" />', body=f'''
      <div class="abs" style="left:24px; top:56px;">{combine(shred(shred4, "GILDED OWL", "1/4") + plus + shred(shred4, "GILDED OWL", "2/4"), ok)}</div>
      <div class="abs" style="left:24px; top:160px;">{combine(shred(shred4, "GILDED OWL", "1/4") + plus + shred(shred9, "GILDED OWL", "1/9"), no)}</div>
      <div class="abs" style="left:322px; top:56px;">{combine(shred(shred4, "GILDED OWL", "1/4") + plus + shred(shred4, "SUNKEN BELL", "1/4"), no)}</div>
      <div class="abs" style="left:322px; top:172px;">{gk.cipher(["SAME NAME AND SIZE", "WHOLE IT BECOMES A [MAP]"], deep)}</div>
      <div class="abs" style="left:626px; top:54px; padding-left:12px; border-left:2px dashed {T.border};">{names}</div>
      <div class="abs" style="left:742px; top:136px;">{page_tab(book.pages("checklists")[1])}</div>''')}

    <div class="abs" style="left:66px; top:704px; width:330px; height:330px; transform:rotate(-3deg); z-index:6;">
      <img class="px" src="{relic_map()}" style="width:330px; box-shadow:0 0 0 2.6px {ink};" />
    </div>
    <div class="abs" style="left:70px; top:1050px; width:380px;">{gk.cipher(["THE [X] IS THE VAULT DOOR"], deep)}</div>

    <div class="abs" style="left:470px; top:690px; background:{T.head}; border:2.6px solid {T.border}; border-radius:8px; padding:6px 14px;">{gk.head("WHERE")}</div>
    <div class="abs" style="left:490px; top:716px;">{ring_map()}</div>
    <div class="abs" style="left:530px; top:1078px; width:380px;">{gk.cipher(["NEVER UNDER THE SEA"], deep)}</div>
    """

    shot = screenshot()
    k = SHOT_W / (SHOT_CROP[2] - SHOT_CROP[0])
    at = lambda x, y: ((x - SHOT_CROP[0]) * k, (y - SHOT_CROP[1]) * k)  # noqa: E731  (screenshot pixel to page)
    sh = int((SHOT_CROP[3] - SHOT_CROP[1]) * k)
    guard_tab = f'GUARD {page_tab(book.page("undead"))}'
    wanderite = gk.b64(WA_TEX / "wanderite.png")
    quartz = gk.block("chiseled_quartz_iso")
    st_end = gk.render("tr_statue_end")
    c1 = 132 + sh + 18
    c2 = c1 + 300 + 18
    right = f"""
    {tr}
    <div class="abs" style="left:56px; top:132px; width:{SHOT_W}px; height:{sh}px; border:2.6px solid {ink}; border-radius:6px; overflow:hidden; box-sizing:content-box;">
      <img src="{shot}" style="width:{SHOT_W}px; display:block;" />
    </div>
    <div class="abs" style="left:56px; top:132px;">
      {tag(1, *at(495, 470), 40, 34, guard_tab)}
      {tag(2, *at(640, 330), 196, 34, "RUNE PANEL")}
      {tag(3, *at(640, 492), 300, 300, "PEDESTAL")}
      {tag(4, *at(996, 462), 420, 34, "VAULT")}
    </div>

    {gk.card(600, 132, 262, sh, "PEDESTAL", f'<img class="px" src="{nsword}" style="width:22px;" />', alt=True, overflow=True, body=f'''
      {gk.stand(quartz, st_end, 12, 116, 104, 64)}
      <span class="abs num" style="left:122px; top:120px; color:{ink};">/</span>
      <img class="abs px" src="{quartz[0]}" style="left:144px; top:116px; width:104px; z-index:5;" />
      <img class="abs px" src="{nsword}" style="left:168px; top:62px; width:60px; transform:rotate(135deg); z-index:6;
           filter:drop-shadow(0 0 3px rgba(170,110,255,.8));" />
      <div class="abs" style="left:206px; top:76px; z-index:7;">{sparkle("#E0483E", 20)}</div>
      <div class="abs" style="left:178px; top:106px; z-index:7;">{sparkle("#5FD0E8", 16)}</div>
      <div class="abs" style="left:46px; top:232px;">{page_tab(book.page("totems"))}</div>
      <div class="abs" style="left:178px; top:232px;">{page_tab(book.page("gems"))}</div>
      <div class="abs" style="left:14px; top:262px;">{gk.cipher(["FREE TO TAKE", "ONLY A [/9] MAY HOLD", "[BEGINNING] OR [END]"], deep)}</div>
      <div class="abs" style="left:212px; top:316px;">{page_tab(book.page("beginning"))}</div>''')}

    {gk.card(56, c1, 806, 300, "CARVE THE CODE", f'<img class="px" src="{chisel}" style="width:24px;" />', overflow=True, body=f'''
      <div class="abs" style="left:22px; top:50px;">{gk.cipher(["THE [MAP] IN YOUR HAND KNOWS IT", "SOME RUNES ARE CARVED ALREADY"], deep)}</div>
      <div class="abs" style="left:456px; top:50px;">{gk.cipher(["ALL RIGHT AND THEY LIGHT", "EACH [VAULT] OPENS ONCE FOR YOU", "A [TRIAL KEY] DOES NOT FIT"], deep)}</div>
      <img class="abs px" src="{relic_map(runes=True)}" style="left:22px; top:160px; width:118px; transform:rotate(-4deg);" />
      <div class="abs" style="left:146px; top:204px;">{gk.arrow("#B9A88A", 40)}</div>
      <img class="abs" src="{found[0]}" style="left:192px; top:138px; width:142px;" />
      <div class="abs" style="left:344px; top:136px; display:flex; flex-direction:column; align-items:center; gap:3px;">{gk.mouse(T)}<img class="px" src="{chisel}" style="width:40px;" />
        <div style="display:flex; align-items:center; gap:3px; margin-top:4px;"><img class="px" src="{wanderite}" style="width:20px;" />{page_tab(book.page("wander"))}</div>
        <div style="display:flex; align-items:center; gap:3px;"><img class="px" src="{tex("block/sculk")}" style="width:20px; border:1.6px solid {ink};" />{page_tab(book.page("scuttler"))}</div>
        <div style="display:flex; align-items:center; gap:3px;"><img class="px" src="{_png_uri(rune_face("stone_bricks", "q", "carved"))}" style="width:20px; border:1.6px solid {ink};" /><span class="num" style="font-size:15px; color:{ink};">×14</span>{page_tab(book.page("beginning"))}</div></div>
      <div class="abs" style="left:412px; top:194px;">{arrow}</div>
      <img class="abs" src="{solved[0]}" style="left:466px; top:138px; width:142px;" />
      <div class="abs" style="left:626px; top:204px;">{arrow}</div>
      <img class="abs px" src="{vault[0]}" style="left:688px; top:150px; width:96px;" />
      <div class="abs" style="left:700px; top:254px; display:flex; align-items:center; gap:2px;"><img class="px" src="{key}" style="width:32px;" />{no}</div>''')}

    {gk.card(56, c2, 806, 1132 - c2, "DIG", f'<img class="px" src="{gk.item("iron_pickaxe")}" style="width:22px;" />', overflow=True, body=f'''
      <div class="abs" style="left:8px; top:52px;">{crypt_section()}</div>
      <div class="abs" style="left:372px; top:52px;">{section()}</div>
      <div class="abs" style="left:200px; top:262px;">{gk.cipher(["NO [MAP]"], deep)}</div>
      <div class="abs" style="left:372px; top:262px;">{gk.cipher(["THE STAIR ENDS IN A WALL: [DIG]"], deep)}</div>''')}
    """
    html = gk.spread("Relic Vaults", T, PAGES, left, right, NOTES)
    return html.replace("</head>", font_css() + "</head>", 1)


def render_relic_vaults_poster(out_png: Path = REPO / "build/posters/relic_vaults_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_relic_vaults_poster()
