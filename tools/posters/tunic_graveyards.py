#!/usr/bin/env python3
# dte:A3
"""Field guide spread: Graveyards and Crypts (specs/posters.md "Field guides"; its place in the book:
specs/field-guide.md, pages from book.pages("graveyards")). Opens with corner titles, as TUNIC's p.39-40: THE
GRAVEYARDS over a yard's map on the left, THE CRYPTS over a crypt's cross-section on the right; each page reads alone.

Layers, all true to specs/graveyards.md and GraveTuning / YardKinds / CryptYardPiece (renders: model3d/poses_graveyards.py):
  pictures   a medium yard, overgrown (the commonest state), as CryptYardPiece lays it out: fence posts and iron bars,
             the one soul lantern on a gate post, graves every 4 rows and every other column, 2 clear of the path,
             an oak in a grave's spot, the crypt stairs with soul torches; one grave cut open (the resting dead
             under the plot, head at the stone); a yard's corner in each of the five states; a noble side hall with
             a Warding statue in the aisle and armoured dead in the niches; the noble crypt in section;
  numbers    sizes 7-9 / 11-13 / 15-19 / 21-27 picked 20/30/35/15 %, crypt 0/50/60/80 %; states 15/30/20/20/15 %,
             bars gone 0/12/20/45/85 %; 75 % of graves hold one of the resting dead, 70 % in leather, 15 % with a bow;
             wisps 96 blocks off, 6-12 from you, 48 at night; crypt floor 5 down; wealth by size; statues
             35/65/85 %; chest rolls 2-5 / 3-6 / 2 x (3-6 + 1); talisman 15/25 %, warding 12 %, shreds 15/35/50 %;
             noble armour 45 % (100 % in the sarcophagus), gems 35 % (100 %), 70 % a piece; gold/chain/iron 15/40/45 %;
  secrets    the wisps stop for whoever walks in (the note); the resting dead never wake and are free to rob; the
             crypt vault behind 35 % of noble far walls (fog, the note);
  links      halves only: the crypt vault's stair in fog (relic_vaults), the Warding statue in the aisle (totems), the
             noble dead in gemmed finery (gems); proposed: the Graveyard Explorer Map (camps), relic map shreds in crypt
             chests (relic_vaults), the Grave Talisman in crypt chests (totems), crypt sleepers waking (undead).
"""
from __future__ import annotations

import base64
import io
import sys
from functools import lru_cache
from pathlib import Path

from PIL import Image, ImageEnhance

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidebook as gb  # noqa: E402
import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402
import vanilla_jar  # noqa: E402
from tunic_gems import _tint_gem_uri  # noqa: E402
from tunic_relic_vaults import STEPS  # noqa: E402

LINKS = {"crypt_vault": "relic_vaults", "crypt_warding": "totems", "noble_gems": "gems", "crypt_shreds": "relic_vaults",
         "crypt_talisman": "totems", "crypt_sleepers": "undead", "graveyard_map": "camps",
         "true_unbreaking_crypts": "beacons_mining"}

NOTES = [
    gb.Note("why can't I see<br>them anymore?", 350, 372, size=30, rotate=-5.0,
            source='specs/graveyards.md "Will-o\'-wisps": once a player has walked into a yard, its wisps stop showing for '
                   'that player (found_yards); others who haven\'t found it still see them'),
    gb.Note("something behind<br>the far wall...?", 1560, 520, size=30, rotate=-3.0,
            source='specs/graveyards.md "Crypt vaults behind noble crypts": 35 % of noble crypts get a small relic vault '
                   'whose stair starts just behind the far wall, between the two chests'),
]

T = gk.Theme(
    ink="#1D2329", accent="#3E9DA8", deep=(40, 62, 70), head="#3D5560", head2="#6A5634", border="#232E35",
    card="#F7F6F0", paper="#ECEAE1",
    wash=("radial-gradient(ellipse 60% 45% at 24% 24%, rgba(176,204,198,.5), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 78% 76%, rgba(190,198,222,.45), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 72% 12%, rgba(214,226,196,.4), transparent 70%)"),
    trim="linear-gradient(to right,#2E4650,#3E9DA8 50%,#2E4650)", corner="#8DA3A6")
DEEP = T.deep
EARTH = (96, 74, 40)
SOUL = "#3E9DA8"
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"
TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"
S = 16  # the section's block size: the relic vault page draws the same stair at 16


# ---------- small pieces ----------

def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


@lru_cache(maxsize=None)
def tile(path: str) -> str:
    """A vanilla texture's first 16x16 frame."""
    im = vanilla_jar.open_image(f"textures/{path}.png").convert("RGBA")
    return _uri(im.crop((0, 0, im.width, im.width)))


def ta(name: str) -> str:
    return gk.b64(TA_TEX / f"{name}.png")


def px(src: str, w: float, extra: str = "") -> str:
    return f'<img class="px" src="{src}" style="width:{w}px; {extra}" />'


def num(text: str, size: int = 22, color: str = T.ink) -> str:
    return f'<span class="num" style="color:{color}; font-size:{size}px;">{text}</span>'


def kw(text: str, size: int = 15, color: str = T.ink) -> str:
    return f'<span class="kw" style="font-size:{size}px; color:{color};">{text}</span>'


def row(*parts: str, gap: int = 8) -> str:
    return f'<div style="display:flex; align-items:center; gap:{gap}px;">{"".join(parts)}</div>'


def page_tab(subject: str, late: bool = False) -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    n = book.pages(subject)[1 if late else 0]
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{T.ink};">'
            f'<span style="border:2px solid {T.ink}; border-radius:3px; padding:0 4px; background:#fff;">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{T.ink}"/></svg></span>')


def arrow_box(n: int, word: str, point: str = "right") -> str:
    """TUNIC's arrow box, as the relic vault page draws its own: a black box with a cipher word and a page, pointing
    off the picture (right)."""
    tip = '<svg width="18" height="44" viewBox="0 0 18 44" style="display:block;"><polygon points="0,0 18,22 0,44" fill="#0E0F14"/></svg>'
    box = (f'<div style="display:flex; align-items:center; gap:8px; height:44px; padding:0 10px; background:#0E0F14;">'
           f'{gk._sga_img_tag(word, (236, 230, 214), scale=2, opacity=0.95)}'
           f'<span style="font:900 20px Liberation Sans; color:#F4EEDC;">p.{n}</span></div>')
    if point == "left":
        tip = '<svg width="18" height="44" viewBox="0 0 18 44" style="display:block;"><polygon points="18,0 0,22 18,44" fill="#0E0F14"/></svg>'
        return f'<div style="display:flex; align-items:center;">{tip}{box}</div>'
    return f'<div style="display:flex; align-items:center;">{box}{tip}</div>'


def leather(rgb: tuple[int, int, int]) -> str:
    """A dyed leather chestplate icon: the base tinted, the overlay on top, as the game draws it."""
    base = vanilla_jar.open_image("textures/item/leather_chestplate.png").convert("RGBA")
    over = vanilla_jar.open_image("textures/item/leather_chestplate_overlay.png").convert("RGBA")
    r, g, b, a = base.split()
    tint = Image.merge("RGBA", (r.point(lambda v: v * rgb[0] // 255), g.point(lambda v: v * rgb[1] // 255),
                                b.point(lambda v: v * rgb[2] // 255), a))
    tint.alpha_composite(over)
    return _uri(tint)


def flame(w: float, opacity: float = 1.0) -> str:
    """A will-o'-wisp: vanilla's soul_fire_flame particle."""
    return px(tile("particle/soul_fire_flame"), w, f"opacity:{opacity}; filter:drop-shadow(0 0 6px #7FE8F0);")


def font_css() -> str:
    data = base64.b64encode(TITLE_FONT.read_bytes()).decode("ascii")
    return ("<style>@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + data + ") format('truetype'); }"
            f".ctitle {{ position:absolute; z-index:12; font-family:'Oranienbaum',serif; line-height:.9; color:{T.ink};"
            " -webkit-text-stroke:1.5px #F7F6F0; paint-order:stroke fill; text-shadow:0 3px 0 rgba(62,157,168,.45); white-space:nowrap; }"
            f".cthe {{ position:absolute; z-index:12; font-family:'Oranienbaum',serif; font-size:30px; letter-spacing:4px; color:{T.ink}; }}"
            "</style>")


def corner_title(word: str, sub: str, left: float | None, top: float, right: float | None = None, size: int = 84,
                 cipher_sub: bool = False) -> str:
    """TUNIC's corner title: a small THE, the name in a condensed serif, a plain or cipher line under it."""
    side = f"left:{left}px;" if left is not None else f"right:{right}px; text-align:right;"
    under = (gk.cipher([sub], DEEP) if cipher_sub else
             f'<div style="font:700 21px Liberation Serif; letter-spacing:5px; color:{T.head};">{sub}</div>')
    return (f'<div class="abs" style="{side} top:{top}px; z-index:12;">'
            f'<div style="font-family:Oranienbaum,serif; font-size:30px; letter-spacing:4px; color:{T.ink}; line-height:1;">THE</div>'
            f'<div style="font-family:Oranienbaum,serif; font-size:{size}px; line-height:.92; color:{T.ink}; letter-spacing:2px;'
            f' -webkit-text-stroke:1.5px #F7F6F0; paint-order:stroke fill; text-shadow:0 3px 0 rgba(62,157,168,.45);">{word}</div>'
            f'<div style="margin-top:6px; display:inline-block;">{under}</div></div>')


# ---------- left page: the yard ----------

def yard_map(left: float, top: float, W: float) -> str:
    """The yard, its wisps rising over the graves and drifting to the stairs, the lantern and the way down marked."""
    uri, (w, h) = gk.render("gy_yard")
    H = W * h / w
    k = W / w
    stairs = (600 * k, 545 * k)        # the crypt stairs' top in the render
    lantern = (1068 * k, 1160 * k)
    wisps = [(430 * k, 860 * k, 26, .85), (560 * k, 1060 * k, 22, .7), (1010 * k, 600 * k, 24, .8), (1250 * k, 760 * k, 20, .6),
             (860 * k, 760 * k, 20, .75), (700 * k, 680 * k, 16, .55)]
    trail = "".join(f'<path d="M{x},{y - 8} Q{(x + stairs[0]) / 2},{min(y, stairs[1]) - 40} {stairs[0]},{stairs[1]}" fill="none" stroke="#5FC8D4"'
                    f' stroke-width="2.2" stroke-dasharray="2,7" stroke-linecap="round" opacity=".8"/>' for x, y, _, _ in wisps[:4])
    fl = "".join(f'<div class="abs" style="left:{x - s / 2}px; top:{y - s - 4}px; z-index:7;">{flame(s, o)}</div>' for x, y, s, o in wisps)
    return (f'<div class="abs" style="left:{left}px; top:{top}px; width:{W}px; height:{H}px;">'
            f'<img class="abs" src="{uri}" style="left:0; top:0; width:{W}px; z-index:5;" />'
            f'<svg class="abs" style="left:0; top:0; z-index:6; overflow:visible;" width="{W}" height="{H}">{trail}</svg>{fl}'
            f'<div class="abs" style="left:{stairs[0] + 34}px; top:{stairs[1] - 40}px; z-index:9;">{arrow_box(book.pages("graveyards")[1], "CRYPT", "left")}</div>'
            f'<div class="abs" style="left:{lantern[0] + 22}px; top:{lantern[1] + 6}px; z-index:9;">'
            f'{row(px(gk.item("soul_lantern"), 24), num("×1", 19))}</div>'
            f'</div>')


def resting_card(left: float, top: float, w: float, h: float) -> str:
    """One grave cut open: the resting dead under the plot; how often, how dressed, and the kinds by climate."""
    grave_uri, (gw, gh) = gk.render("gy_grave")
    sk, husk, stray = gk.render("undead_lying_skeleton")[0], gk.render("undead_lying_husk")[0], gk.render("undead_lying_stray")[0]
    gwid = w - 50
    gh_ = gwid * gh / gw
    climate = "".join(
        f'<div style="display:flex; flex-direction:column; align-items:center; gap:3px; width:{(w - 28) / 3:.0f}px;">'
        f'<img src="{im}" style="width:64px;" />{px(tile("block/" + b), 20, "border:1.6px solid " + T.ink + ";")}</div>'
        for im, b in ((sk, "grass_block_top"), (husk, "sand"), (stray, "snow")))
    return gk.card(left, top, w, h, "THE RESTING DEAD", px(leather((0x3C, 0x4A, 0x63)), 22), body=f'''
      <img class="abs" src="{grave_uri}" style="left:24px; top:46px; width:{gwid}px;" />
      <div class="abs" style="left:16px; top:{50 + gh_:.0f}px;">{gk.cipher(["UNDER MOST STONES", "[NEVER] WAKES"], DEEP)}</div>
      <div class="abs" style="left:16px; top:{112 + gh_:.0f}px; display:grid; grid-template-columns:auto auto; gap:6px 22px;">
        {row(px(tile("block/coarse_dirt"), 24, "border:1.6px solid " + T.ink + ";"), num("75%", 19))}
        {row(px(leather((0x3C, 0x4A, 0x63)), 26), num("70%", 19))}
        {row(px(gk.item("bow"), 26), num("15%", 19))}
        {row(px(gk.item("iron_pickaxe"), 26), px(gk.item("bone"), 22))}</div>
      <div class="abs" style="left:14px; top:{h - 86}px; display:flex; align-items:flex-end;">{climate}</div>''')


def wisp_card(left: float, top: float, w: float, h: float) -> str:
    face = _uri(vanilla_jar.open_image("textures/entity/player/wide/steve.png").convert("RGBA").crop((8, 8, 16, 16)))
    bars = px(tile("block/iron_bars"), 34)
    return gk.card(left, top, w, h, "WILL O WISPS", flame(20), alt=True, body=f'''
      <div class="abs" style="left:16px; top:46px;">{gk.cipher(["A FAINT [FLAME] SHOWS THE WAY", "TO A YARD YOU HAVE NOT FOUND"], EARTH)}</div>
      <div class="abs" style="left:18px; top:112px; display:flex; align-items:center; gap:6px;">
        {px(face, 34, "border:2px solid " + T.ink + ";")}
        <svg width="70" height="30"><line x1="2" y1="15" x2="68" y2="15" stroke="{T.ink}" stroke-width="2.4" stroke-dasharray="4,4"/></svg>
        {flame(34)}
        <svg width="170" height="30"><line x1="2" y1="15" x2="160" y2="15" stroke="{T.ink}" stroke-width="2.4" stroke-dasharray="4,4"/>
          <polygon points="158,8 170,15 158,22" fill="{T.ink}"/></svg>{bars}</div>
      <div class="abs" style="left:58px; top:146px;">{num("6-12", 19)}</div>
      <div class="abs" style="left:186px; top:146px;">{num("≤ 96", 19)}</div>
      <div class="abs" style="left:18px; top:176px; display:flex; align-items:center; gap:8px;">
        {px(tile("item/clock_32"), 28)}{flame(22)}{flame(18, .7)}{num("≤ 48", 19)}
        {gk.cipher(["OVER THE GRAVES"], EARTH)}</div>''')


def finding_row() -> str:
    """The cartographer's Graveyard Explorer Map: a compass and 8 emeralds."""
    return row(px(gk.item("emerald"), 26), num("8", 19), kw("+", 18), px(tile("item/compass_16"), 26),
               gk.arrow(T.accent, 30), px(gk.item("filled_map"), 32), page_tab("camps"), gap=6)


def sizes_card(left: float, top: float, w: float, h: float) -> str:
    """The four sizes to scale, how often each is picked and how often it has a crypt."""
    sizes = [("7-9", 9, "20%", "0"), ("11-13", 13, "30%", "50%"), ("15-19", 19, "35%", "60%"), ("21-27", 27, "15%", "80%")]
    k = 3.4
    cells = []
    x = 16
    for name, n, pick, crypt in sizes:
        side = n * k
        cells.append(
            f'<div class="abs" style="left:{x}px; top:{48 + 27 * k - side}px; width:{side}px; height:{side}px; border:2.4px solid {T.ink};'
            f' background:repeating-linear-gradient(0deg, rgba(62,157,168,.14) 0 {k}px, transparent {k}px {2 * k}px);"></div>'
            f'<div class="abs" style="left:{x - 6}px; top:{50 + 27 * k}px; width:{max(side, 40) + 12}px; text-align:center; line-height:1.05;">{num(name, 15)}<br>{num(pick, 17, T.head)}</div>'
            f'<div class="abs" style="left:{x + max(side, 40) / 2 - 24}px; top:{92 + 27 * k}px; display:flex; align-items:center; gap:2px;">'
            f'{px(tile("block/soul_torch"), 22)}{num(crypt, 16, T.accent)}</div>')
        x += max(side, 44) + 20
    return gk.card(left, top, w, h, "FOUR SIZES", "", body="".join(cells))


def states_strip(left: float, top: float, w: float) -> str:
    """The five states of breakdown, each a yard's corner by its gate, how often, and how much of the fence is gone."""
    states = [("kept", "KEPT", "15%", "0"), ("overgrown", "OVERGROWN", "30%", "12%"), ("sunken", "SUNKEN", "20%", "20%"),
              ("collapsed", "COLLAPSED", "20%", "45%"), ("nearly_gone", "NEARLY GONE", "15%", "85%")]
    cw = (w - 80) / 5
    out = []
    for i, (key, name, share, gone) in enumerate(states):
        uri, (iw, ih) = gk.render(f"gy_state_{key}")
        x = 40 + i * cw
        out.append(f'<img class="abs" src="{uri}" style="left:{x + 4}px; top:26px; width:{cw - 8}px; z-index:5;" />'
                   f'<div class="abs" style="left:{x}px; top:{30 + (cw - 8) * ih / iw:.0f}px; width:{cw}px; text-align:center;">'
                   f'{kw(name, 14)}<div style="display:flex; justify-content:center; align-items:center; gap:8px; margin-top:2px;">'
                   f'{num(share, 18, T.head)}<span style="display:inline-flex; align-items:center; gap:2px;">{px(tile("block/iron_bars"), 18, "opacity:.5;")}'
                   f'{num("−" + gone if gone != "0" else "0", 15, T.accent)}</span></div></div>')
        if i < 4:
            out.append(f'<div class="abs" style="left:{x + cw - 16}px; top:{18 + (cw - 8) * ih / iw / 2:.0f}px; z-index:6;">{gk.arrow("#9AA7A6", 30)}</div>')
    return (f'<div class="abs" style="left:{left}px; top:{top}px; width:{w}px; height:210px;">'
            f'<div class="abs" style="left:0; top:-8px; background:{T.head}; border:2.6px solid {T.border}; border-radius:8px; padding:6px 14px; z-index:8;">'
            f'{gk.head("YARDS FALL APART")}</div>{"".join(out)}</div>')


# ---------- right page: the crypts ----------

def hall_hero(left: float, top: float, w: float, h: float) -> str:
    """A noble side hall, candle-dark: the Warding statue whole in the aisle, the dead in their niches."""
    uri, (iw, ih) = gk.render("gy_hall")
    W = 900
    H = W * ih / iw
    glow = lambda x, y, r, a: (f'radial-gradient(circle {r}px at {x}px {y}px, rgba(255,190,100,{a}), rgba(255,150,60,{a / 3}) 45%,'  # noqa: E731
                               f' transparent 100%)')
    sx, sy = w * .5, h * .47
    return (f'<div class="abs" style="left:{left}px; top:{top}px; width:{w}px; height:{h}px; overflow:hidden; background:#0B0D0D;'
            f' border:2.6px solid {T.border}; border-radius:6px; z-index:3;">'
            f'<img src="{uri}" style="position:absolute; left:{w / 2 - .5 * W:.0f}px; top:{h * .47 - .39 * H:.0f}px; width:{W:.0f}px;'
            f' filter:brightness(.62) contrast(1.18) saturate(.85) sepia(.12);" />'
            f'<div class="abs" style="left:0; top:0; width:{w}px; height:{h}px; mix-blend-mode:screen;'
            f' background:{glow(sx, sy - 40, 150, .45)}, {glow(sx - 120, sy - 10, 80, .3)};"></div>'
            f'<div class="abs" style="left:0; top:0; width:{w}px; height:{h}px;'
            f' background:radial-gradient(ellipse 70% 70% at 50% 46%, transparent 40%, rgba(6,8,8,.8) 100%);"></div>'
            f'<div class="abs" style="left:{sx + 46}px; top:{sy - 50}px; z-index:5;">{page_tab("totems")}</div>'
            f'<div class="abs" style="left:18px; top:{h - 78}px; z-index:5;">{gk.cipher(["A [WARDING] STATUE IN THE AISLE", "KEEPS THE NOBLE DEAD ASLEEP"], (226, 214, 180))}</div>'
            f'</div>')


def _section_grid() -> tuple[dict, list]:
    """The noble crypt along its middle line, side on, north to the left (CryptYardPiece.vault and .noble; the stair to
    the vault from specs/totems-artifacts/relics.md). Columns are z from 13 before the stairs; row 3 is the ground."""
    T0 = 13                       # column of the stairs' top step
    G = 3                         # row of the yard's ground block
    floor = G + 5                 # feet row in the crypt
    grid: dict[tuple[int, int], str | None] = {}
    sprites: list = []
    cols = T0 + 32
    nw = ["polished_andesite", "stone_bricks", "polished_andesite", "cracked_stone_bricks", "polished_andesite",
          "chiseled_stone_bricks", "stone_bricks", "polished_andesite"]
    path = ["coarse_dirt", "gravel", "coarse_dirt", "moss_block", "coarse_dirt", "grass_block_top", "coarse_dirt", "gravel",
            "coarse_dirt", "coarse_dirt", "moss_block", "gravel", "coarse_dirt"]
    for c in range(cols):
        for r in range(G, 17):
            grid[(c, r)] = "grass_block_side" if r == G else "dirt" if r <= G + 2 else "stone"
    for c in range(T0):           # the yard's path along the gate line
        grid[(c, G)] = path[c % len(path)]
    for i in range(6):            # the stairs, one step per block, the bricks under each
        c, r = T0 + i, G + i
        grid[(c, r)] = "stair"
        grid[(c, r + 1)] = "stone_bricks"
        for rr in range(r - 3, r):
            grid[(c, rr)] = None if rr >= G else "sky"
        if i >= 4:
            grid[(c, r - 4)] = "stone_bricks"
    start = T0 + 7
    chamber, end = start + 4, start + 12
    for c in range(start - 1, end + 2):
        grid[(c, floor + 1)] = "polished_andesite" if c % 5 else "smooth_stone"
        grid[(c, floor - 4)] = nw[c % len(nw)]
        for r in range(floor - 3, floor + 1):
            grid[(c, r)] = None
    for r in range(floor - 4, floor + 2):
        grid[(end + 1, r)] = nw[(r * 3) % len(nw)]
    grid[(start - 1, floor - 3)] = nw[2]   # the doorway is three high
    mid = chamber + 4
    grid[(mid - 1, floor)] = "chiseled_stone_bricks"
    grid[(mid + 1, floor)] = "polished_andesite"
    for c in (mid - 1, mid, mid + 1):
        grid[(c, floor - 1)] = "slab_top"
    grid[(end, floor)] = "chiseled_stone_bricks"
    land = end + 2                # the vault's stair: its top landing at the crypt's floor, then 7 steps down
    grid[(land, floor + 1)] = "stone_bricks"
    for r in range(floor - 2, floor + 1):
        grid[(land, r)] = None
    for k in range(1, 8):
        c, r = land + k, floor + 1 + k
        grid[(c, r)] = STEPS[k - 1]
        for rr in range(r - 3, r):
            grid[(c, rr)] = None
    grid[(land + 8, floor + 8)] = "stone_bricks"
    for rr in range(floor + 5, floor + 8):
        grid[(land + 8, rr)] = None
    sprites += [("statue", chamber + 1, floor), ("noble", mid, floor), ("candle3", mid - 1, floor - 2),
                ("candle4", end, floor - 1), ("chest", end - 0.55, floor), ("torch", T0, G - 2), ("bars", T0 + 4, G - 1),
                ("bars", T0 + 4, G - 2), ("stone", T0 - 4, G - 1), ("stone", T0 - 8, G - 1), ("stone", T0 - 12, G - 1)]
    for i in (0, 1):              # the parapet round the top two steps (the side wall, beyond the line)
        sprites.append(("parapet", T0 + i, G - 1))
    return grid, sprites


def section() -> tuple[str, int, int, dict]:
    """The noble crypt in section, the vault's stair leaving behind the far wall into fog; returns html, size, marks."""
    grid, sprites = _section_grid()
    cols = max(c for c, _ in grid) + 1
    rows = 17
    out = []
    stair = tile("block/stone_bricks")
    for (c, r), k in sorted(grid.items()):
        X, Y = c * S, r * S
        if k is None:
            out.append(f'<div class="abs" style="left:{X}px; top:{Y}px; width:{S}px; height:{S}px; background:#2B2E3E;"></div>')
        elif k == "sky":
            continue
        elif k == "stair":
            out.append(f'<div class="abs" style="left:{X}px; top:{Y}px; width:{S}px; height:{S}px; background:#2B2E3E;"></div>'
                       f'<img class="abs px" src="{stair}" style="left:{X}px; top:{Y}px; width:{S}px; height:{S}px;'
                       f' clip-path:polygon(0 0, 50% 0, 50% 50%, 100% 50%, 100% 100%, 0 100%);" />')
        elif k == "slab_top":
            out.append(f'<div class="abs" style="left:{X}px; top:{Y}px; width:{S}px; height:{S}px; background:#2B2E3E;"></div>'
                       f'<img class="abs px" src="{tile("block/smooth_stone_slab_side")}" style="left:{X}px; top:{Y}px; width:{S}px; height:{S / 2}px; object-fit:cover; object-position:top;" />')
        else:
            out.append(f'<img class="abs px" src="{tile("block/" + k)}" style="left:{X}px; top:{Y}px; width:{S}px; height:{S}px;" />')
    side = {n: gk.render(f"gy_side_{n}") for n in ("noble", "statue", "chest")}
    k = S / 204.8                                       # side renders: 204.8 px a block, cropped with 20 px round
    for name, c, r in sprites:
        X, Y = c * S, r * S
        if name in side:
            uri, (w, h) = side[name]
            W = w * k
            Hh = h * k
            bottom = Y + S + 20 * k
            out.append(f'<img class="abs" src="{uri}" style="left:{X + S / 2 - W / 2:.1f}px; top:{bottom - Hh:.1f}px; width:{W:.1f}px; z-index:3;" />')
        elif name in ("candle3", "candle4"):
            out.append(f'<img class="abs px" src="{tile("item/candle")}" style="left:{X}px; top:{Y}px; width:{S}px; z-index:3;'
                       f' filter:drop-shadow(0 0 4px #FFC860);" />')
        elif name == "torch":
            out.append(f'<img class="abs px" src="{tile("block/soul_torch")}" style="left:{X}px; top:{Y}px; width:{S}px; z-index:3;'
                       f' filter:drop-shadow(0 0 5px #7FE8F0);" />')
        elif name == "bars":
            out.append(f'<img class="abs px" src="{tile("block/iron_bars")}" style="left:{X}px; top:{Y}px; width:{S}px; z-index:2;" />')
        elif name == "parapet":
            out.append(f'<img class="abs px" src="{tile("block/stone_bricks")}" style="left:{X}px; top:{Y}px; width:{S}px; filter:brightness(.8);" />')
        elif name == "stone":
            out.append(f'<img class="abs px" src="{gravestone_side()}" style="left:{X}px; top:{Y}px; width:{S}px; height:{S}px; z-index:2;" />')
    W, H = cols * S, rows * S
    marks = {"land": (cols - 9) * S, "floor": 8 * S, "ground": 3 * S, "vault_floor": 16 * S, "far": (cols - 10) * S}
    return "".join(out), W, H, marks


@lru_cache(maxsize=None)
def gravestone_side() -> str:
    """A gravestone seen side-on (the model's own profile: a 4-deep stone on a 6-deep plinth), from its texture."""
    tex = Image.open(REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures/block/gravestone.png").convert("RGBA")
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    im.paste(tex.crop((5, 14, 11, 16)), (5, 14))
    im.paste(tex.crop((6, 4, 10, 14)), (6, 4))
    im.paste(tex.crop((7, 2, 9, 4)), (7, 2))
    return _uri(im)


def section_card(left: float, top: float, w: float, h: float) -> str:
    html, W, H, m = section()
    land = m["land"]
    fog_left = land + 2.2 * S
    paper = "247,246,240"
    fog = (f'<div class="abs" style="left:{fog_left}px; top:{7 * S}px; width:{W - fog_left + 4}px; height:{H - 7 * S}px; z-index:6;'
           f' background:linear-gradient(to right, rgba({paper},.0), rgba({paper},.86) 26%, rgba({paper},.97) 60%);"></div>'
           f'<div class="abs" style="left:{fog_left}px; top:{7 * S}px; width:{W - fog_left + 4}px; height:{H - 7 * S}px; z-index:6;'
           f' background-image:radial-gradient(circle, rgba({paper},1) 42%, transparent 50%); background-size:6px 6px;'
           f' -webkit-mask-image:linear-gradient(to right, transparent, #000 40%);"></div>'
           f'<div class="abs" style="left:{fog_left + 2.4 * S}px; top:{8.6 * S}px; z-index:7; font:400 78px/1 Oranienbaum, serif; color:{T.head};">?</div>'
           f'<div class="abs" style="left:{fog_left + 4.8 * S}px; top:{10.6 * S}px; z-index:7;">{num("35%", 18, T.head)}</div>')
    bracket = lambda x, y0, y1, label: (  # noqa: E731
        f'<svg class="abs" style="left:{x}px; top:{y0}px; z-index:8; overflow:visible;" width="30" height="{y1 - y0}">'
        f'<line x1="6" y1="0" x2="6" y2="{y1 - y0}" stroke="{T.ink}" stroke-width="2.4"/>'
        f'<line x1="0" y1="0" x2="12" y2="0" stroke="{T.ink}" stroke-width="2.4"/><line x1="0" y1="{y1 - y0}" x2="12" y2="{y1 - y0}" stroke="{T.ink}" stroke-width="2.4"/>'
        f'<text x="14" y="{(y1 - y0) / 2 + 9}" font-family="Liberation Sans" font-weight="900" font-size="24" fill="{T.ink}" stroke="{T.card}" stroke-width="4" paint-order="stroke">{label}</text></svg>')
    body = (f'<div class="abs" style="left:18px; top:58px; width:{W}px; height:{H}px;">{html}{fog}'
            f'{bracket(-14 + 9.2 * S, 4 * S, 9 * S, "5")}'
            f'<div class="abs" style="left:{W - 168}px; top:{H - 52}px; z-index:9;">{arrow_box(book.pages("relic_vaults")[1], "VAULT")}</div>'
            f'</div>'
            f'<div class="abs" style="left:18px; top:{58 + H + 6}px;">{gk.cipher(["FIVE DOWN, AND THE [NOBLE] LIES UNDER A STONE LID"], DEEP)}</div>')
    return gk.card(left, top, w, h, "THE WAY DOWN", px(gk.item("candle"), 22), body=body, overflow=True)


def noble_card(left: float, top: float, w: float, h: float) -> str:
    """The noble dead in burial finery (the gems page's sleeper at its own scale): armour and gems in the sarcophagus
    and the side halls, the metals."""
    dead_uri, _ = gk.render("gy_noble_dead")
    gem = _tint_gem_uri("gem", (196, 40, 60))
    glint = lambda size: (f'<svg width="{size}" height="{size}" viewBox="0 0 20 20"><path d="M10,0 L12.4,7.6 L20,10 L12.4,12.4 L10,20 L7.6,12.4 L0,10 L7.6,7.6 Z" '  # noqa: E731
                          f'fill="#FFFFFF" stroke="{T.ink}" stroke-width="1.2"/></svg>')
    cell = lambda t: f'<div style="text-align:center;">{num(t, 17)}</div>'  # noqa: E731
    lid = px(tile("block/smooth_stone_slab_side"), 24, "border:1.6px solid " + T.ink + "; height:12px; object-fit:cover; object-position:top;")
    metals = "".join(row(px(gk.item(f"{m}_chestplate"), 20), num(p, 14), gap=2) for m, p in (("golden", "15%"), ("chainmail", "40%"), ("iron", "45%")))
    return gk.card(left, top, w, h, "NOBLE DEAD", px(gem, 22), alt=True, body=f'''
      <div class="abs" style="left:0; top:42px; width:{w}px; height:84px;">
        <img src="{dead_uri}" style="position:absolute; left:{w / 2 - 60}px; top:10px; width:121px;" />
        <span style="position:absolute; left:{w / 2 - 4}px; top:20px;">{glint(14)}</span>
        <span style="position:absolute; left:{w / 2 + 30}px; top:44px;">{glint(10)}</span></div>
      <div class="abs" style="left:12px; top:132px; display:grid; grid-template-columns:40px 62px 62px auto; gap:3px 6px; align-items:center;">
        <span></span><div style="text-align:center;">{px(gk.item("iron_chestplate"), 24)}</div><div style="text-align:center;">{px(gem, 22)}</div>
        <div>{page_tab("gems")}</div>
        {lid}{cell("100%")}{cell("100%")}<span></span>
        {px(tile("block/polished_andesite"), 24, "border:1.6px solid " + T.ink + ";")}{cell("45%")}{cell("35%")}
        <div style="display:flex; align-items:center; gap:2px;">{px(gem, 14)}{num("70%", 14)}</div></div>
      <div class="abs" style="left:10px; top:{h - 34}px; display:flex; gap:7px;">{metals}</div>''')


def crypts_card(left: float, top: float, w: float, h: float) -> str:
    """The three crypts side by side: the yards they lie under, their dead, statue, chest and what the chest may hold."""
    shred, talisman, warding = ta("relic_map_shred_4"), ta("grave_talisman"), ta("totem_of_warding")
    statue = gk.render("tr_statue_warding")[0]
    zombie = gk.render("undead_lying_zombie")[0]
    cols = [
        ("PAUPER", ["cobblestone", "packed_mud", "bone_block_side"], ("S", "M"), "~20", "35%", "2-5", ["bone", "rotten_flesh", "coal"],
         "—", "15%", ""),
        ("FAMILY", ["stone_bricks", "mossy_stone_bricks", "polished_andesite"], ("S", "M", "L"), "~6", "65%", "3-6",
         ["candle", "gold_nugget", "iron_ingot"], "15%", "35%", ""),
        ("NOBLE", ["polished_andesite", "chiseled_stone_bricks", "stone_bricks"], ("M", "L"), "~11", "85% ×3", "2 × 3-6 +1",
         ["gold_ingot", "diamond", "golden_apple", "enchanted_book"], "25%", "50%", "12%"),
    ]
    lab_w = 120
    cw = (w - lab_w - 70) / 3
    rows_y = {"dead": 90, "statue": 122, "chest": 154, "talisman": 186, "shred": 218}
    out = [f'<div class="abs" style="left:10px; top:{rows_y[k]}px; width:{lab_w}px; height:32px; display:flex; justify-content:flex-end; align-items:center; gap:4px;">{lab}</div>'
           for k, lab in (("dead", f'<img src="{zombie}" style="width:50px;" />'),
                          ("statue", f'<img src="{statue}" style="height:32px;" />'),
                          ("chest", px(gk.block("chest")[0], 28)),
                          ("talisman", px(talisman, 26) + px(warding, 26)),
                          ("shred", px(shred, 26)))]
    for i, (name, blocks, sizes, dead, st, rolls, loot, tal, shr, ward) in enumerate(cols):
        x = lab_w + 20 + i * cw
        wall = "".join(px(tile("block/" + b), 20, "border:1.4px solid " + T.ink + ";") for b in blocks)
        tags = "".join(f'<span style="font:900 13px Liberation Sans; border:1.8px solid {T.ink}; border-radius:3px; padding:0 4px; background:#fff;">{z}</span>' for z in sizes)
        c = lambda k, inner: (f'<div class="abs" style="left:{x}px; top:{rows_y[k]}px; width:{cw - 8}px; height:32px; display:flex;'  # noqa: E731
                              f' justify-content:center; align-items:center; gap:4px;">{inner}</div>')
        out.append(
            f'<div class="abs" style="left:{x}px; top:46px; width:{cw - 8}px; display:flex; flex-direction:column; align-items:center; gap:4px;">'
            f'{kw(name, 16)}<div style="display:flex; align-items:center; gap:2px;">{wall}<span style="width:8px"></span>{tags}</div></div>'
            + c("dead", num(dead, 19)) + c("statue", num(st, 19, T.accent))
            + c("chest", num(rolls, 15) + "".join(px(gk.item(it), 20) for it in loot))
            + c("talisman", num(tal, 19) + (f'<span style="width:10px"></span>{num(ward, 19)}' if ward else ""))
            + c("shred", num(shr, 19)))
    tab_x = w - 60
    out += [f'<div class="abs" style="left:{tab_x}px; top:{rows_y[k] + 6}px;">{page_tab(s_)}</div>'
            for k, s_ in (("dead", "undead"), ("statue", "totems"), ("talisman", "totems"), ("shred", "relic_vaults"))]
    out.append(f'<div class="abs" style="left:{tab_x}px; top:{rows_y["chest"] + 6}px;">{page_tab("beacons_mining", late=True)}</div>')
    out.append(f'<div class="abs" style="left:{lab_w + 20}px; top:{h - 32}px;">{gk.cipher(["THE BIGGER THE YARD, THE RICHER ITS CRYPT"], DEEP)}</div>')
    return gk.card(left, top, w, h, "THREE CRYPTS", "", body="".join(out))


def build_html() -> str:
    left = f"""
    {corner_title("GRAVEYARDS", "CRYPT YARDS", 44, 36)}
    {yard_map(346, 40, 536)}
    <div class="abs" style="left:356px; top:600px; z-index:9;">{finding_row()}</div>
    {resting_card(40, 196, 280, 486)}
    {wisp_card(40, 698, 430, 214)}
    {sizes_card(488, 698, 390, 214)}
    {states_strip(40, 934, 838)}
    """
    right = f"""
    {corner_title("CRYPTS", "UNDER THE YARDS", None, 36, right=44, size=84, cipher_sub=True)}
    {hall_hero(40, 40, 560, 400)}
    {noble_card(618, 196, 260, 244)}
    {section_card(40, 456, 838, 376)}
    {crypts_card(40, 846, 838, 286)}
    """
    html = gk.spread("Graveyards and Crypts", T, book.pages("graveyards"), left, right, NOTES)
    return html.replace("</head>", font_css() + "</head>", 1)


def render_graveyards_poster(out_png: Path = REPO / "build/posters/graveyards_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_graveyards_poster()
