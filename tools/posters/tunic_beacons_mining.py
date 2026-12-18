#!/usr/bin/env python3
# dte:A3
"""Field guide spread: Beacons | Mining, two subjects on one spread, each page wholly its own (specs/posters.md
"Field guides"; specs/field-guide.md). Opens with item cards (TUNIC p.17 "MAGIC ITEMS": a name label on a framed
panel, the thing itself breaking out of its corner), not bestiary cards: these are tools, not creatures.

Beacons (left page), true to specs/reworked-beacons.md and ReworkedBeaconsTuning:
  pictures   a sky beacon on a full 4-layer iron pyramid, its beam; the one item slot; what goes in it (gems, totems,
             a Fabricator's heart); the area from above with every living thing in it and the corner dust that
             flashes when the effect changes; a paired beacon underground, the top one hung upside down;
  numbers    layers cap Base Power I / III / V / VI and reach 20 / 30 / 40 / 50 (vanilla's); a pair reaches 3x as far
             sideways (60 / 90 / 120 / 150) and 10 past each pyramid up and down; pulse every 4 s;
  secrets    a beacon placed under a block hangs upside down and pairs with one below it; corners flash on a change.
Mining (right page), true to specs/reworked-mining.md and MiningTuning:
  pictures   seconds per block for a wooden, iron and diamond pickaxe on stone and deepslate, vanilla's beside it; the tink and cloud of a
             block that won't drop; Efficiency V and Unbreaking; a few finds from stone and deepslate and a gap, the
             diamond; True Unbreaking, its crypt and "???" for the rest; Parasitic beside it (a heart for durability, at the
             table, never with True Unbreaking or Mending); the quartz set;
  numbers    the curve (MiningReports.curve); Efficiency V on deepslate; Unbreaking III lasts x7 (vanilla x4); three quartz pieces and "...?";
             a few base blocks and a gap beside Wanderite; finds
             1 in 200 stone, 1 in 125 deepslate, Fortune doubles each level; True Unbreaking 20 % in noble crypts; quartz 1.6x on Nether blocks, 220 uses (iron 250);
  secrets    a diamond can come out of plain deepslate.
Links (LINKS): Parasitic on the Glider (fortresses_glider), quartz gear in lava treasure (lava_fishing), a blast's finds in stone (creepers_drowned).
Proposed (PROPOSED_LINKS): Wanderite as a beacon base (wander), gems and totems in the slot (gems, totems), the
Fabricator's paired beacon (fabricators, not built: "?" and an arrow box), True Unbreaking in noble crypts
(graveyards), Haste gems on the mining curve (gems).
"""
from __future__ import annotations

import base64
import colorsys
import io
import json
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidebook as gb  # noqa: E402
import guidekit as gk  # noqa: E402
import vanilla_jar  # noqa: E402

PAGES = book.pages("beacons_mining")
LINKS = {"lava_treasure_quartz": "lava_fishing", "blast_finds": "creepers_drowned", "wanderite_beacon_base": "wander",
         "gems_in_beacons": "gems", "totems_in_beacons": "totems", "true_unbreaking_crypts": "graveyards", "haste_mining": "gems",
         "fabricator_pair": "fabricators", "parasitic_glider": "fortresses_glider"}
PROPOSED_LINKS: dict = {}

MINING = REPO / "mods/bubbas_reworked_mining/src/main/resources/assets/bubbas_reworked_mining/textures/item"
TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"
IG_TEX = REPO / "mods/bubbas_infused_gems/src/main/resources/assets/bubbas_infused_gems/textures/item"
WANDERITE = REPO / "mods/bubbas_wanderings/src/main/resources/assets/bubbas_wanderings/textures/block/wanderite_block.png"
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"

T = gk.Theme(
    ink="#1E2430", accent="#2C8E9C", deep=(34, 92, 110), head="#2E7C8C", head2="#5A5670", border="#28344A",
    card="#F8F8F2", paper="#EDEDE6",
    wash=("radial-gradient(ellipse 60% 45% at 24% 30%, rgba(160,214,220,.5), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 74% 76%, rgba(196,200,214,.5), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 72% 14%, rgba(170,206,214,.35), transparent 70%)"),
    trim="linear-gradient(to right,#2C8E9C,#7A8A9A 50%,#5A5670)", corner="#9AAAB8")
DEEP = T.deep
STONE_DEEP = (70, 66, 86)
STONE_HEAD = "#6E6A64"
SLATE_HEAD = "#4A4658"
GREY = "#7A8090"
RED = "#B8342C"
GREEN = "#3C8A4A"
GOLD = "#C9A227"

NOTES = [
    gb.Note("a diamond,<br>from plain<br>deepslate!?", 1306, 1030, size=24, rotate=-4.0,
            source='specs/reworked-mining.md "Rare finds in plain stone": deepslate finds weigh a diamond 1 in 100 '
                   '(DEEPSLATE_FIND_DIAMOND); about once per 12,500 deepslate blocks'),
]


# ---------- images ----------

def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def jar(path: str, crop: tuple[int, int, int, int] | None = (0, 0, 16, 16)) -> str:
    im = vanilla_jar.open_image(f"textures/{path}.png").convert("RGBA")
    return _uri(im.crop(crop) if crop else im)


def tex(path: Path) -> str:
    im = Image.open(path).convert("RGBA")
    return _uri(im.crop((0, 0, im.width, im.width)))


def jewel(rgb: tuple[int, int, int]) -> tuple[int, int, int]:
    """GemColors.jewel: a potion colour's saturation and brightness moved toward 1 (0.55, 0.35)."""
    h, s, v = colorsys.rgb_to_hsv(*(c / 255 for c in rgb))
    s = s if s < 0.08 else s + (1 - s) * 0.55
    v = v + (1 - v) * 0.35
    return tuple(round(c * 255) for c in colorsys.hsv_to_rgb(h, s, v))


def gem(rgb: tuple[int, int, int]) -> str:
    """The Infused Gems sprite in an effect's jewel colour, with its outline."""
    base = Image.open(IG_TEX / "gem.png").convert("RGBA")
    out = Image.new("RGBA", base.size, (0, 0, 0, 0))
    bp, op = base.load(), out.load()
    for y in range(base.height):
        for x in range(base.width):
            r, g, b, a = bp[x, y]
            if a:
                op[x, y] = (r * rgb[0] // 255, g * rgb[1] // 255, b * rgb[2] // 255, a)
    out.alpha_composite(Image.open(IG_TEX / "gem_outline.png").convert("RGBA"))
    return _uri(out)


def render(name: str) -> tuple[str, tuple[int, int], list]:
    """A render from poses_beacons_mining with its projected marks."""
    uri, size = gk.render(name)
    meta = json.loads((gk.RENDERS / f"{name}.json").read_text())
    return uri, size, meta["marks"]


# ---------- small parts ----------

def px(src: str, w: float, extra: str = "") -> str:
    return f'<img class="px" src="{src}" style="width:{w}px; {extra}" />'


def at(left: float, top: float, inner: str, z: int = 6, extra: str = "") -> str:
    return f'<div class="abs" style="left:{left}px; top:{top}px; z-index:{z}; {extra}">{inner}</div>'


def num(text: str, size: int = 24, color: str = T.ink) -> str:
    return f'<span class="num" style="font-size:{size}px; color:{color};">{text}</span>'


def kw(text: str, size: int = 15, color: str = T.ink) -> str:
    return f'<span class="kw" style="font-size:{size}px; color:{color};">{text}</span>'


def row(*items: str, gap: int = 8, align: str = "center") -> str:
    return f'<div style="display:flex; align-items:{align}; gap:{gap}px;">{"".join(items)}</div>'


def col(*items: str, gap: int = 2) -> str:
    return f'<div style="display:flex; flex-direction:column; align-items:center; gap:{gap}px;">{"".join(items)}</div>'


def vanilla(text: str, size: int = 16) -> str:
    """A vanilla number beside ours, small and grey."""
    return f'<span style="font:700 {size}px Liberation Sans; color:{GREY};">({text})</span>'


def cross(size: int = 30, color: str = RED) -> str:
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 40 40"><path d="M8,8 L32,32 M32,8 L8,32" stroke="{color}" '
            f'stroke-width="6" stroke-linecap="round"/></svg>')


def tick(size: int = 24) -> str:
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 40 40"><path d="M6,22 L16,32 L34,8" fill="none" stroke="{GREEN}" '
            f'stroke-width="6" stroke-linecap="round" stroke-linejoin="round"/></svg>')


def crossed(inner: str, size: int = 28) -> str:
    return (f'<span style="position:relative; display:inline-block;">{inner}'
            f'<span style="position:absolute; left:50%; top:50%; transform:translate(-50%,-50%);">{cross(size)}</span></span>')


def tab(subject: str, late: bool = False, ink: str = T.ink) -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    n = book.pages(subject)[1 if late else 0]
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:#fff; color:{T.ink};">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def arrow_box(word: str, page: int) -> str:
    """A black box with a cipher word and a page, pointing off the page (TUNIC's exits)."""
    return (f'<span style="display:inline-flex; align-items:center; gap:7px; height:30px; padding:0 22px 0 9px; background:#16141A;'
            f' clip-path:polygon(0 0, calc(100% - 14px) 0, 100% 50%, calc(100% - 14px) 100%, 0 100%);'
            f' font:900 17px Liberation Sans; color:#fff;">{gk._sga_img_tag(word, (255, 255, 255), scale=2, opacity=.95)}'
            f'p.{page}</span>')


def silhouette(uri: str, w: float) -> str:
    """A thing the page can't show yet: its shape in shadow with a "?"."""
    return (f'<span style="position:relative; display:inline-block; width:{w}px;">'
            f'<img class="px" src="{uri}" style="width:{w}px; display:block; filter:grayscale(1) brightness(.22) contrast(1.3); opacity:.85;" />'
            f'<span style="position:absolute; left:0; right:0; top:8%; text-align:center; font:900 {w * .8:.0f}px Liberation Serif;'
            f' color:#fff; -webkit-text-stroke:2px {T.ink}; paint-order:stroke fill;">?</span></span>')


def slot(inner: str = "", w: int = 54) -> str:
    """An inventory slot, vanilla's inset grey square."""
    return (f'<span style="display:inline-flex; align-items:center; justify-content:center; width:{w}px; height:{w}px; background:#8B8B8B;'
            f' border:3px solid; border-color:#373737 #FFFFFF #FFFFFF #373737;">{inner}</span>')


def burst(size: int = 28) -> str:
    """A blast, as a pictogram (the Creepers page's)."""
    import math
    pts = " ".join(f"{20 + (19 if i % 2 == 0 else 9) * math.cos(math.pi * i / 8):.1f},{20 + (19 if i % 2 == 0 else 9) * math.sin(math.pi * i / 8):.1f}"
                   for i in range(16))
    inner = " ".join(f"{20 + (11 if i % 2 == 0 else 5) * math.cos(math.pi * i / 8 + .2):.1f},{20 + (11 if i % 2 == 0 else 5) * math.sin(math.pi * i / 8 + .2):.1f}"
                     for i in range(16))
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 40 40"><polygon points="{pts}" fill="#E8742C" stroke="{T.ink}" stroke-width="2.4"'
            f' stroke-linejoin="round"/><polygon points="{inner}" fill="#FFD36A"/></svg>')


def heart(size: int = 24) -> str:
    """One heart of health."""
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 24 24"><path d="M12 21s-7.5-4.7-9.6-9.2C.9 8.6 3.1 5 6.8 5c2.1 0 3.8 1.2 5.2 2.9'
            f'C13.4 6.2 15.1 5 17.2 5c3.7 0 5.9 3.6 4.4 6.8C19.5 16.3 12 21 12 21z" fill="#E0483E" stroke="{T.ink}" stroke-width="1.8"/></svg>')


def item_card(name: str, left: float, top: float, width: float, height: float, body: str, label_left: float) -> str:
    """TUNIC p.17's item card: a framed panel, its name on a raised label sitting on the top edge."""
    return (f'<div class="abs" style="left:{left}px; top:{top}px; width:{width}px; height:{height}px; z-index:4; background:{T.card};'
            f' border:3px solid {T.border}; box-shadow:5px 5px 0 rgba(30,36,48,.16);">{body}</div>'
            f'<div class="abs" style="left:{left + label_left}px; top:{top - 26}px; z-index:7; background:#FBF6E4; border:3px solid {T.border};'
            f' padding:0 22px; height:54px; display:flex; align-items:center; font-family:\'Oranienbaum\',serif; font-size:44px;'
            f' letter-spacing:2px; color:{T.ink}; box-shadow:3px 3px 0 rgba(30,36,48,.16);">{name}</div>')


def font_css() -> str:
    data = base64.b64encode(TITLE_FONT.read_bytes()).decode("ascii")
    return ("<style>@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + data + ") format('truetype'); }</style>")


# ---------- beacon diagrams ----------

def area_from_above(I: dict, w: int = 300) -> str:
    """A beacon's area seen from above: everything living inside gets the effect; a dust column at each corner flashes
    when the effect changes."""
    c = w / 2
    half = w / 2 - 34
    faces = [(-60, -40, I["steve_face"]), (44, -62, I["pig_face"]), (54, 40, I["zombie_face"]), (-40, 58, I["villager_face"])]
    figs = "".join(f'<img class="px" src="{u}" style="position:absolute; left:{c + x - 15}px; top:{c + y - 15}px; width:30px;'
                   f' border:2px solid {T.ink};" />' for x, y, u in faces)
    dots = "".join(f'<circle cx="{c + x:.0f}" cy="{c + y - 22:.0f}" r="7" fill="#7FE0E6" stroke="{T.ink}" stroke-width="1.6"/>'
                   for x, y, _ in faces)
    corners = ""
    for sx in (-1, 1):
        for sy in (-1, 1):
            x, y = c + sx * half, c + sy * half
            corners += "".join(f'<rect x="{x - 4}" y="{y - 26 + i * 7}" width="8" height="5" fill="#3FC4D0" opacity="{.45 + i * .14:.2f}"/>'
                               for i in range(5))
    svg = (f'<svg class="abs" style="left:0; top:0;" width="{w}" height="{w}">'
           f'<rect x="{c - half}" y="{c - half}" width="{2 * half}" height="{2 * half}" fill="rgba(80,190,200,.12)" stroke="{T.accent}"'
           f' stroke-width="2.6" stroke-dasharray="8,6"/>{dots}{corners}'
           f'<text x="{c}" y="{c + half + 22}" text-anchor="middle" font:="" font-family="Liberation Sans" font-weight="900" font-size="17" fill="{T.ink}">20–50</text></svg>')
    beacon = f'<img class="px" src="{I["beacon"]}" style="position:absolute; left:{c - 17}px; top:{c - 17}px; width:34px;" />'
    return f'<div style="position:relative; width:{w}px; height:{w}px;">{svg}{beacon}{figs}</div>'


def boxes_side() -> str:
    """A 1-layer sky beacon's area beside a 1-layer pair's, from the side, to scale (1.4 px a block): the sky's runs 20
    out and up to the build limit; the pair's runs 60 out and 10 past each pyramid."""
    u = 1.4
    ink, fill, line = T.ink, "rgba(80,190,200,.2)", T.accent
    t = lambda x, y, s, a="middle": (f'<text x="{x:.0f}" y="{y:.0f}" text-anchor="{a}" font-family="Liberation Sans" font-weight="900"'  # noqa: E731
                                     f' font-size="16" fill="{ink}">{s}</text>')
    ground = 104
    sx = 44
    sky = (f'<rect x="{sx - 20 * u:.1f}" y="0" width="{40 * u:.1f}" height="{ground + 20 * u:.1f}" fill="{fill}" stroke="{line}" stroke-width="2"'
           f' stroke-dasharray="6,4"/><line x1="{sx}" y1="0" x2="{sx}" y2="{ground - 6}" stroke="#4FC8D4" stroke-width="3"/>'
           f'<rect x="{sx - 4}" y="{ground - 6}" width="8" height="6" fill="{ink}"/>' + t(sx, ground + 20 * u + 18, "20"))
    px_, floor, ceil = 236, 116, 44
    top, bot = ceil - u - 10 * u, floor + u + 10 * u
    pair = (f'<rect x="{px_ - 60 * u:.1f}" y="{top:.1f}" width="{120 * u:.1f}" height="{bot - top:.1f}" fill="{fill}" stroke="{line}" stroke-width="2"'
            f' stroke-dasharray="6,4"/><line x1="{px_}" y1="{ceil + 6}" x2="{px_}" y2="{floor - 6}" stroke="#4FC8D4" stroke-width="3"/>'
            f'<rect x="{px_ - 4}" y="{floor - 6}" width="8" height="6" fill="{ink}"/><rect x="{px_ - 4}" y="{ceil}" width="8" height="6" fill="{ink}"/>'
            + t(px_, bot + 18, "60") + t(px_ + 60 * u + 6, top + 12, "+10", "start") + t(px_ + 60 * u + 6, bot - 2, "−10", "start"))
    lines = (f'<line x1="0" y1="{ground}" x2="{sx + 40}" y2="{ground}" stroke="{ink}" stroke-width="2.4"/>'
             f'<line x1="{px_ - 60 * u - 6:.0f}" y1="{floor}" x2="{px_ + 60 * u + 6:.0f}" y2="{floor}" stroke="{ink}" stroke-width="2.4"/>'
             f'<line x1="{px_ - 60 * u - 6:.0f}" y1="{ceil}" x2="{px_ + 60 * u + 6:.0f}" y2="{ceil}" stroke="{ink}" stroke-width="2.4"/>')
    return f'<svg width="350" height="{bot + 24:.0f}" style="overflow:visible; display:block;">{sky}{pair}{lines}</svg>'


# ---------- mining diagrams ----------

CURVE = {  # MiningReports.curve: seconds per block (vanilla's)
    "stone": [("wooden", 1.8, 1.15), ("stone", 0.9, 0.6), ("copper", 0.75, 0.45), ("iron", 0.55, 0.4), ("diamond", 0.3, 0.3),
              ("netherite", 0.25, 0.25)],
    "deepslate": [("wooden", 7.2, 2.25), ("stone", 3.6, 1.15), ("copper", 2.9, 0.9), ("iron", 2.0, 0.75), ("diamond", 0.6, 0.6),
                  ("netherite", 0.45, 0.5)],
}


def curve_bars(block: str, I: dict, scale: float, color: str, tools=("wooden", "iron", "diamond")) -> str:
    """Seconds per block for each pickaxe: our bar, vanilla's time as a dark tick across it, the numbers right after."""
    rows = []
    for tool, ours, van in [r for r in CURVE[block] if r[0] in tools]:
        w = max(ours, van) * scale + 4
        bar = (f'<div style="position:relative; width:{w:.0f}px; height:24px;">'
               f'<div style="position:absolute; left:0; top:3px; height:18px; width:{max(4, ours * scale):.0f}px; background:{color};'
               f' border:2px solid {T.ink}; border-radius:3px;"></div>'
               f'<div style="position:absolute; left:{van * scale - 1:.0f}px; top:-2px; width:3px; height:28px; background:{T.ink};"></div></div>')
        lab = row(num(f"{ours:g}s", 19), vanilla(f"{van:g}", 14), gap=4)
        rows.append(row(px(I[f"{tool}_pickaxe"], 28), bar, lab, gap=8))
    return f'<div style="display:flex; flex-direction:column; gap:10px;">{"".join(rows)}</div>'


def finds_few(names: list[str], I: dict, cell: int = 26) -> str:
    """A few of the finds and a gap: the rest is left to the pickaxe ("Leave things missing")."""
    unknown = (f'<span style="display:inline-flex; width:{cell}px; height:{cell}px; border:2px dashed {T.border}; border-radius:4px;'
               f' align-items:center; justify-content:center; font:900 16px Liberation Sans; color:{T.border};">?</span>')
    return row(*(px(I[n], cell) for n in names), unknown, unknown, gap=6)


# ---------- pages ----------

def build_html() -> str:
    I = {
        "beacon": jar("block/beacon"), "slot_gem": gem(jewel((51, 235, 255))), "haste_gem": gem(jewel((217, 192, 67))),
        "fatigue_gem": gem(jewel((74, 66, 23))), "warding": tex(TA_TEX / "totem_of_warding.png"),
        "steve_face": jar("entity/player/wide/steve", (8, 8, 16, 16)), "pig_face": jar("entity/pig/pig_temperate", (8, 8, 16, 16)),
        "zombie_face": jar("entity/zombie/zombie", (8, 8, 16, 16)), "villager_face": jar("entity/villager/villager", (8, 8, 16, 18)),
        "iron_block": jar("block/iron_block"), "gold_block": jar("block/gold_block"), "emerald_block": jar("block/emerald_block"),
        "diamond_block": jar("block/diamond_block"), "netherite_block": jar("block/netherite_block"), "wanderite": tex(WANDERITE),
        "stone": jar("block/stone"), "deepslate": jar("block/deepslate"), "glass": jar("block/glass"), "netherrack": jar("block/netherrack"),
        "fatigue": jar("mob_effect/mining_fatigue", None), "haste": jar("mob_effect/haste", None), "clock": gk.item("clock_00"),
        "book": gk.item("enchanted_book"), "angry": jar("particle/angry", None), "raw_gold": gk.item("raw_gold"),
        "iron_nugget": gk.item("iron_nugget"), "gold_nugget": gk.item("gold_nugget"), "lapis": gk.item("lapis_lazuli"),
        "emerald": gk.item("emerald"), "diamond": gk.item("diamond"),
        "quartz": gk.item("quartz"), "lava_bucket": gk.item("lava_bucket"), "debris": jar("block/ancient_debris_side"),
        "fishing_rod": gk.item("fishing_rod"),
    }
    for t in ("wooden", "stone", "copper", "iron", "diamond", "netherite", "golden"):
        I[f"{t}_pickaxe"] = gk.item(f"{t}_pickaxe")
    for q in ("sword", "shovel", "pickaxe", "axe", "hoe", "helmet", "chestplate", "leggings", "boots"):
        I[f"quartz_{q}"] = tex(MINING / f"quartz_{q}.png")
    chest = gk.block("chest")[0]
    table = gk.block("enchanting_table")[0]
    arrow = gk.arrow(T.accent, 34)
    cdeep = lambda lines: gk.cipher(lines, DEEP)  # noqa: E731
    beacon3d = gk.block("beacon")[0]

    # ----- left page: beacons -----
    sky_uri, (sw, sh), sky_marks = render("bm_sky")
    sky_w = 330
    ks = sky_w / sw
    sky_top, sky_left = 84, 6
    caps = ["VI", "V", "III", "I"]
    ranges = [50, 40, 30, 20]
    lab_x = 334
    layer_labels = "".join(
        at(sky_left + mx * ks + 8, sky_top + my * ks - 13,
           row(f'<span style="display:inline-block; width:{max(4, lab_x - (sky_left + mx * ks + 8)):.0f}px; border-top:2px dashed {T.border};'
               f' opacity:.6;"></span>', f'<span style="display:inline-block; width:40px;">{num(caps[j], 22, T.head)}</span>', num(str(ranges[j]), 21), gap=4), z=7)
        for j, (mx, my) in enumerate(sky_marks))
    pair_uri, _, _ = render("bm_pair")
    hang_uri, _ = gk.render("bm_hang")
    pale = lambda lines: gk.cipher(lines, (214, 232, 236))  # noqa: E731

    left = f"""
    {item_card("BEACON", 52, 60, 520, 190, f'''
      <img class="abs px" src="{beacon3d}" style="left:-28px; top:-46px; width:150px; z-index:8;" />
      <div class="abs" style="left:140px; top:44px;">{cdeep(["IT HOLDS ONE ITEM", "AND SHARES ITS POWER", "WITH ALL AROUND IT"])}</div>
      <div class="abs" style="left:24px; top:130px;">{row(slot(px(I["slot_gem"], 36), 50), gk.arrow(T.accent, 28), f'<img src="{beacon3d}" style="width:40px;" />',
          kw("KEEPS IT", 14), px(I["clock"], 26), num("4s", 20), gap=8)}</div>''', 300)}

    {gk.card(592, 40, 274, 210, "BASE", px(I["iron_block"], 22), alt=True, body=f'''
      <div class="abs" style="left:18px; top:56px; display:grid; grid-template-columns:repeat(3, 40px); gap:10px 24px;">
        {"".join(px(I[b], 40, f"border:2px solid {T.ink};") for b in ("iron_block", "gold_block"))}
        <span style="display:inline-flex; width:40px; height:40px; border:2px dashed {T.border}; border-radius:4px; align-items:center; justify-content:center; font:900 20px Liberation Sans; color:{T.border};">?</span>
        <span style="position:relative;">{px(I["wanderite"], 40, f"border:2px solid {T.ink};")}<span style="position:absolute; left:46px; top:10px;">{tab("wander")}</span></span></div>
      <div class="abs" style="left:18px; top:166px;">{cdeep(["ANY MIX WILL DO"])}</div>''')}

    {gk.card(52, 270, 452, 436, "PYRAMID", px(I["iron_block"], 22), overflow=True, body=f'''
      <div class="abs" style="left:16px; top:52px;">{cdeep(["MORE LAYERS: MORE POWER", "AND A WIDER REACH"])}</div>
      <div class="abs" style="left:{sky_left}px; top:{sky_top}px; width:{sky_w}px; height:{sh * ks:.0f}px;
           -webkit-mask-image:linear-gradient(to bottom, transparent 0, #000 60px); mask-image:linear-gradient(to bottom, transparent 0, #000 60px);">
        <img src="{sky_uri}" style="width:{sky_w}px; display:block;" /></div>
      {layer_labels}
      <div class="abs" style="left:16px; top:394px;">{row(px(I["slot_gem"], 30), num("VI", 20, T.head), px(I["iron_block"], 22, f"border:1.5px solid {T.ink};"),
          px(I["iron_block"], 22, f"border:1.5px solid {T.ink};"), gk.arrow(T.accent, 26), num("III", 20, GOLD), gap=6)}</div>
      <div class="abs" style="left:236px; top:390px;">{cdeep(["MORE IS HELD BACK"])}</div>''')}

    {gk.card(520, 270, 346, 214, "IN THE SLOT", slot("", 22), alt=True, overflow=True, body=f'''
      <div class="abs" style="left:16px; top:54px; display:flex; flex-direction:column; gap:10px;">
        {row(px(I["slot_gem"], 34), tab("gems"), px(I["warding"], 34), tab("totems"), gap=8)}
        {row(silhouette(I["fatigue_gem"], 32), arrow_box("FABRICATORS", book.page("fabricators")), gap=8)}
        {cdeep(["A GEM OR A TOTEM", "ONE WAITS IN THE DARK"])}</div>''')}

    {gk.card(520, 500, 346, 206, "EVERYONE", px(I["villager_face"], 22), overflow=True, body=f'''
      <div class="abs" style="left:4px; top:42px; transform:scale(.54); transform-origin:left top;">{area_from_above(I)}</div>
      <div class="abs" style="left:180px; top:50px;">{cdeep(["MONSTERS", "AND YOU TOO"])}</div>
      <div class="abs" style="left:180px; top:116px;">{cdeep(["ITS CORNERS", "FLASH WHEN", "IT CHANGES"])}</div>''')}

    <!-- underground: the pair -->
    <div class="abs" style="left:52px; top:726px; width:814px; height:404px; z-index:3; border:3px solid {T.border}; border-radius:6px; overflow:hidden;
         background:radial-gradient(ellipse 70% 70% at 30% 50%, #2A2E3A, #15171E 80%);">
      <img src="{pair_uri}" style="position:absolute; left:6px; top:6px; height:392px;" />
      {at(470, 14, pale(["UNDERGROUND", "IT NEEDS A PARTNER"]))}
      {at(404, 84, row(gk.mouse(T), gk.arrow("#7FE0E6", 26), f'<img src="{hang_uri}" style="height:92px;" />', gap=10))}
      {at(600, 90, pale(["UNDER A BLOCK", "IT HANGS", "UPSIDE DOWN"]))}
      <div class="abs" style="left:404px; top:190px; background:#F2F1EA; border:2px solid #0E1016; border-radius:6px; padding:10px 12px 6px;">{boxes_side()}</div>
      {at(404, 362, row(px(I["glass"], 24, "border:1.5px solid #ddd;"), tick(20), px(I["stone"], 24, "border:1.5px solid #ddd;"), cross(20),
          pale(["BETWEEN THEM"]), gap=8))}
    </div>
    """

    # ----- right page: mining -----
    gold_uri, _ = gk.render("bm_gold_ore")
    stone_uri, _ = gk.render("bm_stone")
    pick = I["iron_pickaxe"]
    scale = 40
    right = f"""
    {item_card("MINING", 52, 60, 520, 190, f'''
      <img class="abs" src="{stone_uri}" style="left:-22px; top:-40px; width:128px; z-index:8;" />
      <img class="abs px" src="{pick}" style="left:58px; top:-60px; width:80px; z-index:9; transform:rotate(-12deg);" />
      <div class="abs" style="left:140px; top:44px;">{cdeep(["DEEPER STONE IS HARDER", "TOOLS BELOW [DIAMOND]", "FEEL IT MOST"])}</div>
      <div class="abs" style="left:24px; top:134px;">{row(px(I["deepslate"], 30, f"border:2px solid {T.ink};"), px(I["iron_pickaxe"], 30), num("−2", 20),
          px(I["diamond_pickaxe"], 30), num("−1", 20), kw("WEAR A BLOCK", 13), gap=8)}</div>''', 300)}

    {gk.card(592, 40, 274, 210, "WON'T DROP", px(I["angry"], 22), alt=True, overflow=True, body=f'''
      <div class="abs" style="left:14px; top:56px;">{row(px(I["copper_pickaxe"], 34), f'<span style="position:relative;"><img src="{gold_uri}" style="width:64px; display:block;" />'
          f'<img class="px" src="{I["angry"]}" style="position:absolute; left:14px; top:-6px; width:38px;" /></span>', gk.arcs(30, RED), crossed(px(I["raw_gold"], 38), 22), gap=6)}</div>
      <div class="abs" style="left:14px; top:132px;">{cdeep(["A [TINK] AND A CLOUD", "NOTHING WILL DROP"])}</div>''')}

    {gk.card(52, 270, 814, 286, "THE CURVE", px(I["iron_pickaxe"], 22), body=f'''
      <div class="abs" style="left:16px; top:54px;">{row(px(I["stone"], 28, f"border:2px solid {T.ink};"), cdeep(["[STONE] A LITTLE SLOWER"]), gap=8)}</div>
      <div class="abs" style="left:16px; top:100px;">{curve_bars("stone", I, scale, "#B8B4AA")}</div>
      <div class="abs" style="left:376px; top:54px;">{row(px(I["deepslate"], 28, f"border:2px solid {T.ink};"), cdeep(["[DEEPSLATE] MUCH SLOWER"]), gap=8)}</div>
      <div class="abs" style="left:376px; top:100px;">{curve_bars("deepslate", I, scale, "#6E6A80")}</div>
      <div class="abs" style="left:16px; top:232px;">{cdeep(["ONLY [DIAMOND] AND [NETHERITE] MAKE LIGHT WORK OF IT"])}</div>''')}

    {gk.card(52, 576, 388, 236, "EFFICIENCY", px(I["book"], 22), alt=True, body=f'''
      <div class="abs" style="left:16px; top:60px;">{row(px(I["iron_pickaxe"], 28), px(I["deepslate"], 24, f"border:1.5px solid {T.ink};"), num("2s", 20), gk.arrow(T.accent, 24), kw("V", 15), num("0.35s", 20), vanilla("0.15"), gap=6)}</div>
      <div class="abs" style="left:16px; top:106px;">{row(px(I["book"], 28), kw("UNBREAKING III", 13), num("×7", 20), vanilla("4"), gap=6)}</div>
      <div class="abs" style="left:16px; top:154px;">{row(px(I["haste_gem"], 28), px(I["haste"], 24, "background:#1E2630; padding:2px; border-radius:4px;"), tab("gems"), gap=6)}</div>
      <div class="abs" style="left:150px; top:148px;">{cdeep(["[HASTE] ADDS MORE"])}</div>''')}

    {gk.card(456, 576, 410, 236, "QUARTZ", px(I["quartz_pickaxe"], 22), alt=True, overflow=True, body=f'''
      <div class="abs" style="left:12px; top:52px; display:flex; gap:8px;">
        {"".join(px(I[f"quartz_{q}"], 38) for q in ("pickaxe", "sword", "chestplate"))}<span style="font:900 26px Liberation Sans; color:{T.border}; align-self:center;">…?</span></div>
      <div class="abs" style="left:14px; top:102px;">{row(px(I["netherrack"], 24, f"border:1.5px solid {T.ink};"), num("×1.6", 19), px(I["debris"], 24, f"border:1.5px solid {T.ink};"), cross(18),
          px(I["quartz"], 24), num("220", 18), px(I["iron_pickaxe"], 18), vanilla("250"), gap=7)}</div>
      <div class="abs" style="left:14px; top:142px;">{cdeep(["FASTER IN THE [NETHER]"])}</div>
      <div class="abs" style="left:14px; top:180px;">{row(px(I["quartz_pickaxe"], 30), f'<span style="transform:scaleX(-1); display:inline-block;">{gk.arrow(T.accent, 22)}</span>',
          px(I["lava_bucket"], 26), px(I["fishing_rod"], 26), tab("lava_fishing"), gap=6)}</div>''')}

    {gk.card(52, 832, 482, 298, "FINDS", px(I["iron_nugget"], 22), overflow=True, body=f'''
      <div class="abs" style="left:12px; top:50px;">{row(px(I["stone"], 20, f"border:1.5px solid {T.ink};"), num("1:200", 17), gap=5)}</div>
      <div class="abs" style="left:176px; top:50px;">{row(px(I["deepslate"], 20, f"border:1.5px solid {T.ink};"), num("1:125", 17), gap=5)}</div>
      <div class="abs" style="left:12px; top:92px;">{finds_few(["iron_nugget", "gold_nugget"], I)}</div>
      <div class="abs" style="left:176px; top:92px;">{finds_few(["iron_nugget"], I)}</div>
      <div class="abs" style="left:176px; top:142px;">{row(px(I["deepslate"], 22, f"border:1.5px solid {T.ink};"), gk.arrow(T.accent, 24), px(I["diamond"], 30, "filter:drop-shadow(0 0 3px #fff);"), num("!", 20, T.accent), gap=6)}</div>
      <div class="abs" style="left:12px; top:204px;">{cdeep(["A LITTLE [ORE] IN STONE"])}</div>
      <div class="abs" style="left:350px; top:52px; display:flex; flex-direction:column; gap:7px;">
        {row(px(I["book"], 22), kw("FORTUNE", 12), gap=4)}
        {row(num("×2", 17), num("×4", 17), num("×8", 17), gap=7)}
        {row(px(I["book"], 22), kw("SILK", 12), cross(18), gap=4)}
        {row(px(I["stone"], 26, f"border:1.5px solid {T.ink};"), burst(22), tab("creepers_drowned"), gap=4)}</div>''')}

    {gk.card(550, 832, 316, 140, "TRUE UNBREAKING", "", overflow=True, body=f'''
      <div class="abs" style="left:14px; top:54px;">{row(px(I["book"], 30), num("∞", 28), px(I["book"], 22), kw("MENDING", 12), cross(18), gap=6)}</div>
      <div class="abs" style="left:14px; top:98px;">{row(px(chest, 24), kw("CRYPT", 12), num("20%", 18), tab("graveyards"), num("???", 18, T.border), gap=6)}</div>''')}

    {gk.card(550, 990, 316, 140, "PARASITIC", "", alt=True, overflow=True, body=f'''
      <div class="abs" style="left:14px; top:54px;">{row(px(I["book"], 30), heart(24), num("−", 22), gk.arrow(T.accent, 26), px(I["iron_pickaxe"], 28), num("+", 22),
                                                          tab("fortresses_glider", late=True), gap=6)}</div>
      <div class="abs" style="left:14px; top:98px;">{row(px(table, 26), tick(18), num("∞", 20), cross(18), px(I["book"], 22), kw("MENDING", 12), cross(18), gap=6)}</div>''')}
    """
    html = gk.spread("Beacons | Mining", T, PAGES, left, right, NOTES)
    html = html.replace("</head>", font_css() + "</head>", 1)
    html = html.replace(".card-head.alt {", f".page:nth-of-type(2) .card-head {{ background:{STONE_HEAD}; }} .page:nth-of-type(2) .card-head.alt {{ background:{SLATE_HEAD}; }} .card-head.alt {{", 1)
    return html


def render_beacons_mining_poster(out_png: Path = REPO / "build/posters/beacons_mining_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_beacons_mining_poster()
