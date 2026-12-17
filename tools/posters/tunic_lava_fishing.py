#!/usr/bin/env python3
# dte:A3
"""Field guide spread: lava fishing, in the Nether's lava seas and in Soulfire Lava (specs/posters.md "Field guides";
specs/field-guide.md: corner titles, the left page unlocked by a first lava catch, the right by a first Soulfire Lava
catch, each readable alone).

Layers, all true to specs/world-tweaks/lava-fishing.md, soulfire-lava.md, the loot tables and WorldTweaksTuning:
  pictures   a player fishing a lava sea from a netherrack ledge, bobber afloat, the flame wake of a fish coming in;
             a Soulfire Lava pool cut through, one deep at the rim and two in the middle, bubbling over soul sand;
             dripstone under Soulfire Lava over a lava cauldron;
  numbers    a catch in 20: 17 fish, 2 junk, 1 treasure (85 / 10 / 5); fish at vanilla's weights 60 / 25 / 13;
             20 s under open sky, 40 s under a roof (vanilla's wait); Fire Fishing in 1 of 37 bartered ingots,
             8 % of Nether chests; cooked cod 5, salmon 6; Blaze Puffer fire 8 s; Soulfire Lava experience x2;
             Soul Salmon 3-7 experience; Ghost Puffer 3 s of Phasing; a soul book 1 in 87 catches;
  secrets    a bare rod's line burns in lava, and each lava wants its own enchantment; treasure only in open lava,
             so only the biggest soul pools give it; a Bonefish can be eaten (the hidden advancement); the dripstone
             that turns a lava cauldron to Soulfire Lava;
  links      the Soulguard rod, soul books and Ghost Puffer on the Soulfire page, the gems in lava treasure, quartz
             gear on the Mining page (not built: "?" and an arrow box) (LINKS).
"""
from __future__ import annotations

import base64
import io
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
from tunic_gems import _potion_uri, _tint_gem_uri  # noqa: E402
from tunic_totems import silhouette  # noqa: E402

PAGES = book.pages("lava_fishing")
LINKS = {"soul_lava_rod": "soulfire", "ghost_puffer_phasing": "soulfire", "lava_treasure_gems": "gems",
         "lava_treasure_quartz": "beacons_mining"}

TWEAKS = REPO / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures"
MOBS = REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures"
MINING = REPO / "mods/bubbas_reworked_mining/src/main/resources/assets/bubbas_reworked_mining/textures"
EXTRA = REPO / "mods/bubbas_extra_recipes/src/main/resources/assets/bubbas_extra_recipes/textures"
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"

INK = "#2A1A16"
LAVA = "#D8562A"
SOUL = "#2A8C9C"
T = gk.Theme(
    ink=INK, accent=LAVA, deep=(150, 58, 30), head="#B5452B", head2="#2A7486", border="#3A221C",
    card="#FCF8F2", paper="#F5EDE2",
    wash="linear-gradient(transparent, transparent)",
    trim="linear-gradient(to right,#B5452B,#E08A3C 45%,#4AB8C4 55%,#2A7486)", corner="#C08A70")
LAVA_WASH = ("radial-gradient(ellipse 60% 42% at 30% 28%, rgba(246,170,110,.45), transparent 70%),"
             " radial-gradient(ellipse 55% 45% at 70% 80%, rgba(236,140,96,.30), transparent 70%)")
SOUL_WASH = ("radial-gradient(ellipse 60% 42% at 70% 28%, rgba(140,214,222,.45), transparent 70%),"
             " radial-gradient(ellipse 55% 45% at 30% 80%, rgba(150,200,226,.34), transparent 70%)")
DEEP = T.deep
DSOUL = (30, 104, 118)
GREY = "#7A6A64"

NOTES = [
    gb.Note("faster in the overworld lakes?", 560, 150, size=30, rotate=-2.5,
            source='specs/world-tweaks/lava-fishing.md "Timing": open sky 20 s, no sky (every Nether lava sea) 40 s'),
    gb.Note("only the big pools...?", 1262, 924, size=30, rotate=-3.0,
            source='specs/world-tweaks/lava-fishing.md "Open lava in the wild": only a radius 4 pool has open lava, '
                   'and treasure rolls only in open lava'),
]


# ---------- images ----------

def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def tex(path: Path, crop=(0, 0, 16, 16)) -> str:
    im = Image.open(path).convert("RGBA")
    return _uri(im.crop(crop) if crop else im)


def jar(name: str, crop=(0, 0, 16, 16)) -> str:
    im = vanilla_jar.open_image(f"textures/{name}.png").convert("RGBA")
    return _uri(im.crop(crop) if crop else im)


def orb() -> str:
    """An experience orb (the 4th size), tinted as ExperienceOrbRenderer colours it."""
    im = vanilla_jar.open_image("textures/entity/experience/experience_orb.png").convert("RGBA").crop((48, 0, 64, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = (r * 190 // 255, g, b * 40 // 255, a)
    return _uri(im)


def font_css() -> str:
    data = base64.b64encode(TITLE_FONT.read_bytes()).decode("ascii")
    return ("<style>@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + data + ") format('truetype'); }"
            ".ctitle { position:absolute; z-index:12; font-family:'Oranienbaum',serif; line-height:.9; color:" + INK + "; white-space:nowrap; }"
            ".ctitle .the { font-size:40px; letter-spacing:2px; display:block; margin-left:4px; }"
            ".ctitle .big { font-size:112px; letter-spacing:1px; display:block; }</style>")


# ---------- pictograms ----------

def sprite(uri: str, w: int, extra: str = "") -> str:
    return f'<img class="px" src="{uri}" style="width:{w}px; {extra}" />'


def cross(size: int = 30, color: str = "#D03A30") -> str:
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 40 40"><path d="M8,8 L32,32 M32,8 L8,32" stroke="{color}" '
            f'stroke-width="6" stroke-linecap="round"/></svg>')


def tick(size: int = 30, color: str = "#3C9A5A") -> str:
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 30 30"><path d="M5,16 L12,23 L25,7" fill="none" stroke="{color}" '
            f'stroke-width="5" stroke-linecap="round"/></svg>')


def plus() -> str:
    return f'<span style="font:900 26px Liberation Sans; color:{INK};">+</span>'


def num(text: str, size: int = 24, color: str = INK) -> str:
    return f'<span class="num" style="font-size:{size}px; color:{color};">{text}</span>'


def kw(text: str, size: int = 15, color: str = INK) -> str:
    return f'<span class="kw" style="font-size:{size}px; color:{color};">{text}</span>'


def row(*items: str, gap: int = 8) -> str:
    return f'<div style="display:flex; align-items:center; gap:{gap}px;">{"".join(items)}</div>'


def col(*items: str, gap: int = 2) -> str:
    return f'<div style="display:flex; flex-direction:column; align-items:center; gap:{gap}px;">{"".join(items)}</div>'


def page_tab(subject: str, late: bool = False) -> str:
    n = book.pages(subject)[1 if late else 0]
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{INK};">'
            f'<span style="border:2px solid {INK}; border-radius:3px; padding:0 4px; background:#fff;">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{INK}"/></svg></span>')


def effect(uri: str, w: int) -> str:
    """A mob effect icon on a dark tile, as the HUD shows it (the Soulfire page's own)."""
    return (f'<span style="display:inline-flex; padding:4px; background:#1E2630; border:2px solid #8A96A0; border-radius:5px;">'
            f'{sprite(uri, w)}</span>')


def tile(uri: str, w: int, border: str = INK) -> str:
    return sprite(uri, w, f"border:2px solid {border};")


def icons(uri: str, n: float, w: int = 18, half: str = "") -> str:
    """n of an icon in a row (hearts, drumsticks); a trailing half when n isn't whole."""
    full = int(n)
    out = "".join(sprite(uri, w) for _ in range(full))
    if n - full >= 0.5 and half:
        out += sprite(half, w)
    return f'<span style="display:inline-flex; gap:1px;">{out}</span>'


def pool_map(r: int, cell: int = 13) -> str:
    """A pool seen from above, a square a block, as SoulfireLavaPoolFeature digs it (without its edge jitter): lava within
    the radius, two deep (darker) inside radius - 1.2 and, in a radius 4 pool, over the whole 5x5 core."""
    n = r * 2 + 1
    rects = []
    for i in range(n):
        for j in range(n):
            x, z = i - r, j - r
            d = (x * x + z * z) ** 0.5
            if d > r:
                continue
            deep = d < r - 1.2 or (r >= 4 and abs(x) <= 2 and abs(z) <= 2)
            rects.append(f'<rect x="{i * cell}" y="{j * cell}" width="{cell}" height="{cell}" fill="{"#1F7E8C" if deep else "#5FD0D6"}" '
                         f'stroke="#173A40" stroke-width="1.2"/>')
    s = n * cell
    return f'<svg width="{s}" height="{s}" viewBox="-1 -1 {s + 2} {s + 2}">{"".join(rects)}</svg>'


def silhouette(uri: str, w: float) -> str:
    """A thing the page can't show yet: its shape in shadow with a "?" (the Totems page's, inked for light paper)."""
    return (f'<span style="position:relative; display:inline-block; width:{w}px;">'
            f'<img class="px" src="{uri}" style="width:{w}px; display:block; filter:grayscale(1) brightness(.22) contrast(1.3); opacity:.8;" />'
            f'<span style="position:absolute; left:0; right:0; top:8%; text-align:center; font:900 {w * .8:.0f}px Liberation Serif;'
            f' color:#fff; -webkit-text-stroke:2px {INK}; paint-order:stroke fill;">?</span></span>')


def mining_box() -> str:
    """An arrow box to the Mining page (the late page of its spread), as the Totems page draws its exits."""
    return (f'<span style="display:inline-flex; align-items:center; gap:7px; height:30px; padding:0 22px 0 9px; background:#16141A;'
            f' clip-path:polygon(0 0, calc(100% - 14px) 0, 100% 50%, calc(100% - 14px) 100%, 0 100%);'
            f' font:900 17px Liberation Sans; color:#fff;">{gk._sga_img_tag("MINING", (255, 255, 255), scale=2, opacity=.95)}'
            f'p.{book.pages("beacons_mining")[1]}</span>')


def catch_strip(fish: str, junk: str, chest: str, w: int = 26) -> str:
    """A catch in 20: 17 fish, 2 junk, 1 treasure (weights 85, 10, 5)."""
    cells = [fish] * 17 + [junk] * 2 + [chest]
    return f'<div style="display:flex; gap:3px;">{"".join(sprite(c, w) for c in cells)}</div>'


# ---------- pages ----------

def build_html() -> str:
    t = T
    I = {
        "rod": gk.item("fishing_rod"), "rod_cast": gk.item("fishing_rod_cast"), "book": gk.item("enchanted_book"),
        "lava": jar("block/lava_still"), "soul_lava": tex(TWEAKS / "block/soulfire_lava_still.png"),
        "netherrack": jar("block/netherrack"), "smoke": jar("particle/big_smoke_4", None), "flame": jar("particle/flame", None),
        "hook": jar("entity/fishing/fishing_hook", None), "gold": gk.item("gold_ingot"), "piglin": jar("entity/piglin/piglin", (8, 8, 18, 16)),
        "cod": gk.item("cod"), "salmon": gk.item("salmon"), "puffer": gk.item("pufferfish"),
        "magma_cod": tex(TWEAKS / "item/magma_cod.png"), "ember_salmon": tex(TWEAKS / "item/ember_salmon.png"),
        "blaze_puffer": tex(TWEAKS / "item/blaze_puffer.png"), "bonefish": tex(TWEAKS / "item/bonefish.png"),
        "soul_salmon": tex(TWEAKS / "item/soul_salmon.png"), "ghost_puffer": tex(TWEAKS / "item/ghost_puffer.png"),
        "food": jar("gui/sprites/hud/food_full", None), "food_half": jar("gui/sprites/hud/food_half", None),
        "heart": jar("gui/sprites/hud/heart/full", None), "heart_half": jar("gui/sprites/hud/heart/half", None),
        "fire": jar("block/fire_0"), "clock": gk.item("clock_00"), "fire_res": jar("mob_effect/fire_resistance", None),
        "water_breathing": jar("mob_effect/water_breathing", None), "phasing": tex(MOBS / "mob_effect/phasing.png", None),
        "ghast_tear": gk.item("ghast_tear"), "blaze_rod": gk.item("blaze_rod"), "gilded": jar("block/gilded_blackstone"),
        "bow": gk.item("bow"), "charcoal": gk.item("charcoal"), "coal": gk.item("coal"), "basalt": jar("block/basalt_side"),
        "nugget": gk.item("gold_nugget"), "iron_nugget": gk.item("iron_nugget"), "magma_cream": gk.item("magma_cream"),
        "blaze_powder": gk.item("blaze_powder"), "shard": tex(EXTRA / "item/quartz_shard.png"),
        "bone": gk.item("bone"), "bone_meal": gk.item("bone_meal"), "xp_bottle": gk.item("experience_bottle"),
        "soul_rod": tex(MOBS / "item/soul_blaze_rod.png"), "soul_powder": tex(MOBS / "item/soul_blaze_powder.png"),
        "bucket": tex(TWEAKS / "item/soulfire_lava_bucket.png"), "grass": jar("block/grass_block_side"),
        "soul": jar("particle/soul_6", None), "pickaxe": tex(MINING / "item/quartz_pickaxe.png"),
        "frame": jar("gui/sprites/advancements/task_frame_unobtained", None), "orb": orb(), "water": jar("block/water_still"),
        "awkward": _potion_uri((0x38, 0x5D, 0xC6)), "fire_potion": _potion_uri((0xFF, 0x99, 0x00)),
        "breath_potion": _potion_uri((0x98, 0xDA, 0xC0)), "gem": _tint_gem_uri("gem", (0xFF, 0x99, 0x00)),
        "chest_item": jar("entity/chest/normal", (14, 14, 28, 28)),
    }
    sea, pool = gk.render("lf_lava_sea"), gk.render("lf_soul_pool")
    drip, cauld = gk.render("lf_drip"), gk.render("lf_cauldron_soul")
    chest, furnace, brewing = gk.block("chest"), gk.block("furnace_on"), gk.block("brewing_stand")
    table = gk.block("enchanting_table")
    ar = gk.arrow(LAVA, 40)
    ars = gk.arrow(SOUL, 40)
    arrow_d = gk.arrow("#2A6E86", 40)
    faded = "opacity:.5; filter:grayscale(.3);"

    def fish_row(van: str, ours: str, weight: str, extra: str, color: str) -> str:
        return (f'<div style="display:flex; align-items:center; gap:8px; height:46px;">'
                f'{sprite(I[van], 30, faded)}{gk.arrow(color, 26)}{sprite(I[ours], 42)}'
                f'<span style="width:44px; text-align:right;">{num(weight, 20, GREY)}</span>'
                f'<span style="margin-left:10px; display:flex; align-items:center; gap:6px;">{extra}</span></div>')

    def hurt(n: float) -> str:
        return row(num("−", 20, "#B03030"), icons(I["heart"], n, 16, I["heart_half"]), gap=2)

    secret = (f'<span style="position:relative; display:inline-block; width:32px; height:32px;">{sprite(I["frame"], 32)}'
              f'<span style="position:absolute; left:0; right:0; top:3px; text-align:center; font:900 19px Liberation Serif; color:#2A2A2A;">?</span></span>')
    hooked = (f'<span style="position:relative; display:inline-block; width:38px; height:38px;">{tile(I["lava"], 34)}'
              f'<img class="px" src="{I["hook"]}" style="position:absolute; left:9px; top:1px; width:20px;" /></span>')

    # ----- left page: lava -----
    left = f"""
    <div class="abs" style="inset:0; z-index:0; background:{LAVA_WASH};"></div>
    <div class="trim" style="top:0; z-index:21; background:linear-gradient(to right,#9A3A22,#E08A3C);"></div>
    <div class="trim" style="bottom:0; z-index:21; background:linear-gradient(to right,#9A3A22,#E08A3C);"></div>
    <div class="ctitle" style="left:58px; top:46px;"><span class="the">THE</span><span class="big">LAVA SEA</span></div>
    <div class="abs" style="left:62px; top:204px; z-index:7;">{gk.cipher(["WHERE THE FISH COME [COOKED]"], DEEP)}</div>

    <img class="abs" src="{sea[0]}" style="left:404px; top:186px; width:476px; z-index:5;" />

    {gk.blurb("LAVA FISH", "Lava-cooked fish, eaten as caught. No furnace will take them.", 58, 262, 360)}
    <div class="abs" style="left:62px; top:418px; z-index:7;">{gk.cipher(["IT FLOATS ON [LAVA]", "[FLAMES] MARK A BITE",
        "THE CATCH IS THROWN CLEAR"], DEEP)}</div>

    <!-- treasure -->
    <div class="abs" style="left:62px; top:556px; z-index:7; display:flex; align-items:center; gap:9px;">
      {sprite(I["chest_item"], 30)}{gk.arrow(LAVA, 30)}
      {"".join(sprite(I[k], 30) for k in ("ghast_tear", "blaze_rod", "gold", "gilded", "book", "bow", "rod"))}
      <span style="width:6px;"></span>{sprite(I["gem"], 30, "filter:drop-shadow(0 0 3px #fff) drop-shadow(0 0 2px #fff);")}{page_tab("gems")}
      <span style="width:6px;"></span>{silhouette(I["pickaxe"], 30)}{mining_box()}
    </div>

    <!-- the rod -->
    {gk.card(56, 606, 420, 262, "THE ROD", sprite(I["rod"], 22), body=f'''
      <div class="abs" style="left:16px; top:52px;">{row(sprite(I["rod"], 36), plus(), tile(I["lava"], 34), ar,
          sprite(I["smoke"], 40), cross(26), gap=7)}</div>
      <div class="abs" style="left:16px; top:98px;">{row(sprite(I["rod"], 36), plus(), sprite(I["book"], 36), ar, hooked, tick(26), gap=7)}</div>
      <div class="abs" style="left:262px; top:58px;">{gk.cipher(["THE LINE", "BURNS"], DEEP)}</div>
      <div class="abs" style="left:262px; top:112px;">{kw("FIRE FISHING", 17, "#963A1E")}</div>
      <div class="abs" style="left:16px; top:150px;">{row(f'<span style="display:inline-flex; padding:3px; border:2.4px solid {INK}; border-radius:4px; background:#fff;">{sprite(I["piglin"], 34)}</span>',
          sprite(I["gold"], 30), num("1 : 37", 20), f'<span style="width:10px;"></span>', f'<img src="{chest[0]}" style="width:46px;" />', num("8%", 20),
          f'<span style="width:10px;"></span>', f'<img src="{table[0]}" style="width:44px;" />', cross(24), gap=6)}</div>
      <div class="abs" style="left:16px; top:202px;">{gk.cipher(["FOUND IN THE [NETHER]", "NEVER TAUGHT"], DEEP)}</div>''')}

    <!-- the wait -->
    {gk.card(496, 606, 366, 262, "THE WAIT", sprite(I["clock"], 22), alt=True, body=f'''
      <div class="abs" style="left:22px; top:56px;">{row(f'<span style="display:inline-block; width:44px; height:44px; background:linear-gradient(#7FB4F0,#B8D8F6); border:2px solid {INK};"></span>',
          sprite(I["clock"], 32), num("20s"), gap=10)}</div>
      <div class="abs" style="left:22px; top:114px;">{row(tile(I["netherrack"], 44), sprite(I["clock"], 32), num("40s"), gap=10)}</div>
      <div class="abs" style="left:236px; top:56px;">{col(kw("LURE III", 14), num("7s", 20, GREY), num("14s", 20, GREY), gap=14)}</div>
      <div class="abs" style="left:22px; top:180px;">{gk.cipher(["UNDER A ROOF HALF AS FAST", "IN [WATER] OR [LAVA]"], DSOUL)}</div>''')}

    <!-- the catch -->
    {gk.card(56, 886, 806, 244, "THE CATCH", sprite(I["magma_cod"], 22), body=f'''
      <div class="abs" style="left:18px; top:54px;">{catch_strip(I["magma_cod"], I["charcoal"], I["chest_item"], 26)}</div>
      <div class="abs" style="left:610px; top:52px;">{row(sprite(I["magma_cod"], 22), num("85", 16, GREY), sprite(I["charcoal"], 22), num("10", 16, GREY), sprite(I["chest_item"], 22), num("5", 16, GREY), gap=3)}</div>
      <div class="abs" style="left:18px; top:92px;">
        {fish_row("cod", "magma_cod", "60", icons(I["food"], 2.5, 26, I["food_half"]), LAVA)}
        {fish_row("salmon", "ember_salmon", "25", icons(I["food"], 3, 26), LAVA)}
        {fish_row("puffer", "blaze_puffer", "13", row(sprite(I["fire"], 26), num("8s", 18), hurt(4.5), gap=6), LAVA)}
      </div>
      <div class="abs" style="left:540px; top:100px;">{row(f'<img src="{furnace[0]}" style="width:44px;" />', sprite(I["magma_cod"], 30), cross(24), gap=6)}</div>
      <div class="abs" style="left:540px; top:156px;">{row(f'<img src="{brewing[0]}" style="width:40px;" />', sprite(I["awkward"], 28), plus(), sprite(I["blaze_puffer"], 30), ar, sprite(I["fire_potion"], 30), gap=4)}</div>
      <div class="abs" style="left:594px; top:204px;">{row(sprite(I["puffer"], 24, faded), gk.arrow(GREY, 22), sprite(I["breath_potion"], 24, "opacity:.6;"), gap=4)}</div>''')}
    """

    # ----- right page: Soulfire Lava -----
    right = f"""
    <div class="abs" style="inset:0; z-index:0; background:{SOUL_WASH};"></div>
    <div class="trim" style="top:0; z-index:21; background:linear-gradient(to right,#4AB8C4,#21606E);"></div>
    <div class="trim" style="bottom:0; z-index:21; background:linear-gradient(to right,#4AB8C4,#21606E);"></div>
    <div class="ctitle" style="left:58px; top:46px;"><span class="the">THE</span><span class="big">SOUL POOLS</span></div>
    <div class="abs" style="left:62px; top:204px; z-index:7;">{gk.cipher(["[SOULFIRE LAVA] IN", "[SOUL SAND VALLEYS]"], DSOUL)}</div>

    <img class="abs" src="{pool[0]}" style="left:446px; top:4px; width:482px; z-index:5;" />

    <!-- the rod for Soulfire Lava -->
    {gk.card(56, 286, 384, 196, "SOULGUARD", sprite(I["soul_lava"], 22), alt=True, body=f'''
      <div class="abs" style="left:14px; top:52px;">{row(sprite(I["rod"], 36), plus(), sprite(I["book"], 40), page_tab("soulfire"), gap=6)}</div>
      <div class="abs" style="left:14px; top:106px; display:grid; grid-template-columns:112px 34px 34px; gap:4px 6px; align-items:center;">
        <span></span>{tile(I["lava"], 26)}{tile(I["soul_lava"], 26)}
        {kw("FIRE FISHING", 13)}<span>{tick(22)}</span><span>{cross(20)}</span>
        {kw("SOULGUARD", 13)}<span>{cross(20)}</span><span>{tick(22, SOUL)}</span>
      </div>
      <div class="abs" style="left:208px; top:118px;">{gk.cipher(["TO EACH [LAVA]", "ITS OWN"], DSOUL)}</div>''')}

    <!-- the soul catch -->
    {gk.card(56, 502, 806, 238, "THE SOUL CATCH", sprite(I["bonefish"], 22), alt=True, body=f'''
      <div class="abs" style="left:18px; top:52px;">
        {fish_row("cod", "bonefish", "60", row(sprite(I["bone_meal"], 26), num("×3", 18), f'<span style="width:14px;"></span>',
            gk.mouse(t), sprite(I["bonefish"], 26), ars, hurt(1), secret, gap=5), SOUL)}
        {fish_row("salmon", "soul_salmon", "25", row(gk.mouse(t), sprite(I["soul_salmon"], 26), ars, sprite(I["orb"], 24), num("3–7", 18), gap=5), SOUL)}
        {fish_row("puffer", "ghost_puffer", "13", row(sprite(I["ghost_puffer"], 36), arrow_d, effect(I["phasing"], 24), num("3s", 20), page_tab("soulfire", late=True), gap=8), SOUL)}
      </div>
      <div class="abs" style="left:590px; top:56px;">{col(row(tile(I["lava"], 26), sprite(I["orb"], 26), gap=6),
          row(tile(I["soul_lava"], 26), sprite(I["orb"], 26), sprite(I["orb"], 26), gap=6), gap=10)}</div>
      <div class="abs" style="left:590px; top:148px;">{gk.cipher(["TWICE THE", "[EXPERIENCE]"], DSOUL)}</div>
      <div class="abs" style="left:18px; top:194px;">{gk.cipher(["BONES AND [EXPERIENCE] NOT FOOD"], DSOUL)}</div>''')}

    <!-- treasure: only open lava -->
    {gk.card(56, 760, 470, 370, "SOUL TREASURE", sprite(I["soul_rod"], 22), alt=True, body=f'''
      <div class="abs" style="left:16px; top:56px;">{row(col(pool_map(2), kw("2", 13)), cross(22),
          col(pool_map(4), kw("4", 13)), tick(24, SOUL), gap=10)}</div>
      <div class="abs" style="left:16px; top:204px;">{gk.cipher(["ONLY [OPEN] LAVA HOLDS TREASURE", "FIVE BY FIVE AND TWO DEEP"], DSOUL)}</div>
      <div class="abs" style="left:16px; top:268px;">{row(sprite(I["chest_item"], 28), gk.arrow(SOUL, 26), sprite(I["ghast_tear"], 28), num("×2", 15, GREY), sprite(I["gold"], 28),
          sprite(I["xp_bottle"], 28), sprite(I["rod"], 28), sprite(I["soul_rod"], 28), silhouette(I["pickaxe"], 28), mining_box(), gap=6)}</div>
      <div class="abs" style="left:16px; top:316px;">{row(sprite(I["book"], 28), sprite(I["book"], 28), sprite(I["book"], 28),
          num("1 : 87", 18), page_tab("soulfire"), gap=5)}</div>''')}

    <!-- bringing it home -->
    {gk.card(546, 760, 316, 370, "TAKE IT HOME", sprite(I["bucket"], 22), alt=True, body=f'''
      <div class="abs" style="left:14px; top:56px;">{row(sprite(I["bucket"], 32), tile(I["grass"], 28), ars, sprite(I["soul"], 30), cross(22), gap=5)}</div>
      <img class="abs" src="{drip[0]}" style="left:26px; top:108px; width:78px;" />
      <div class="abs" style="left:122px; top:272px;">{row(ars, f'<img src="{cauld[0]}" style="width:66px;" />', gap=6)}</div>
      <div class="abs" style="left:126px; top:116px;">{gk.cipher(["A DRIP TURNS", "A FULL [LAVA]", "CAULDRON"], DSOUL)}</div>''')}
    """
    html = gk.spread("Lava fishing", t, PAGES, left, right, NOTES)
    return html.replace("</head>", font_css() + "</head>", 1)


def render_lava_fishing_poster(out_png: Path = REPO / "build/posters/lava_fishing_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_lava_fishing_poster()
