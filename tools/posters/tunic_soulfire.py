#!/usr/bin/env python3
# dte:A3
"""Field guide spread: Soulfire, Soulguard and the Eye of the Soul (specs/posters.md "Field guides",
specs/field-guide.md: a title across the gutter, each page readable alone).

Layers, all true to specs/soulfire.md, specs/world-tweaks/soulfire-lava.md, lava-fishing.md and SoulfireTuning:
  pictures   a zombie burning blue on soul sand (FlameFeatureRenderer's own layers, soul_fire_0/1), a pig burning
             blue and orange, soul fire on soul sand and a lit soul campfire from the jar's models, a phasing player
             sunk in stone over bedrock, a blaze and the Soulfire Blaze it becomes;
  numbers    burning 1 / 1.5 a second, lava 4 / 6 a hit, Fire Resistance 0 / 0.5 and 0 / 2, Soulguard 0; books and
             rods 1 in 25 (BOOK_CHANCE, SOULGUARD_ROD_CHANCE); Soulflame skeletons 1 in 4; Soulfire Aspect 4 / 8 s;
             rod 24 items (blaze rod 12), powder 40 brews (20), charge x3, bucket 200 items (100); Phasing 10 s, x16,
             15 s cooldown, Ghost Puffer 3 s;
  secrets    ordinary fire never turns it orange; a Soulfire death skips the Totem of Undying and Keeping unless
             Soulguard; blazes change only in Soulfire Lava, not soul fire; bedrock holds a phasing player;
  links      the Wither Captain's soul lava and helm, Keeping on the Totems page, the Stoker's fuel; beside the Totem
             of Undying a tiny plinth with a "?" and a tab to the Beginning (LINKS).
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

PAGES = book.pages("soulfire")
LINKS = {"captain_soul_lava": "wither_captain", "captains_helm": "wither_captain", "keeping_soulfire": "totems",
         "stoker_soul_lava": "stoker", "soul_lava_rod": "lava_fishing", "ghost_puffer_phasing": "lava_fishing",
         "undying_plinth": "beginning"}

MOBS = REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures"
TWEAKS = REPO / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures"
TOTEMS = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures"
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"

SOUL = "#5FE0EA"
EMBER = "#F08A2C"
T = gk.Theme(
    ink="#18222E", accent=SOUL, deep=(24, 84, 104), head="#2A6E86", head2="#3C4C8C", border="#0B111A",
    card="#DCE5E6", paper="#111A2A",
    wash=("radial-gradient(ellipse 50% 40% at 30% 30%, rgba(70,200,220,.20), transparent 70%),"
          " radial-gradient(ellipse 60% 50% at 75% 75%, rgba(80,90,190,.22), transparent 70%),"
          " radial-gradient(ellipse 45% 35% at 85% 20%, rgba(40,140,170,.16), transparent 70%)"),
    trim="linear-gradient(to right,#2A6E86,#3C4C8C 50%,#2A6E86)", corner="#3A6680", dark=True)
DEEP = T.deep
DUSK = (60, 70, 140)
LIGHT = (132, 220, 232)
PALE = (176, 190, 236)

NOTES = [
    gb.Note("why didn't my totem pop??", 1500, 112, size=32, rotate=-3.0, dark=True,
            source='specs/soulfire.md "Totems": a Soulfire death is not saved by a Totem of Undying'),
]


# ---------- images ----------

def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def tex(path: Path, crop: tuple[int, int, int, int] | None = (0, 0, 16, 16)) -> str:
    im = Image.open(path).convert("RGBA")
    return _uri(im.crop(crop) if crop else im)


def jar(name: str, crop: tuple[int, int, int, int] | None = (0, 0, 16, 16)) -> str:
    im = vanilla_jar.open_image(f"textures/{name}.png").convert("RGBA")
    return _uri(im.crop(crop) if crop else im)


def face(name: str, box=(8, 8, 16, 16)) -> str:
    """A mob's face from its entity texture."""
    return jar(f"entity/{name}", box)


def sprite(uri: str, w: int, extra: str = "") -> str:
    return f'<img class="px" src="{uri}" style="width:{w}px; {extra}" />'


def font_css() -> str:
    data = base64.b64encode(TITLE_FONT.read_bytes()).decode("ascii")
    return ("<style>@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + data + ") format('truetype'); }"
            ".gtitle { position:absolute; z-index:12; font-family:'Oranienbaum',serif; font-size:86px; line-height:1; letter-spacing:3px;"
            " color:#EAF6F8; -webkit-text-stroke:2.5px #06090F; paint-order:stroke fill; text-shadow:0 5px 0 #06090F; white-space:nowrap; }"
            ".tile { display:flex; align-items:center; justify-content:center; width:58px; height:58px; border-radius:8px; }</style>")


# ---------- pictograms ----------

def cross(size: int = 34, color: str = "#E0483E") -> str:
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 40 40"><path d="M8,8 L32,32 M32,8 L8,32" stroke="{color}" '
            f'stroke-width="6" stroke-linecap="round"/></svg>')


def tick(size: int = 34, color: str = "#3C9A5A") -> str:
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 30 30"><path d="M5,16 L12,23 L25,7" fill="none" stroke="{color}" '
            f'stroke-width="5" stroke-linecap="round"/></svg>')


def plus(color: str = T.ink) -> str:
    return f'<span style="font:900 28px Liberation Sans; color:{color};">+</span>'


def key(label: str, wide: int = 0) -> str:
    """A keyboard key, as the kit's sneak key."""
    w = f"min-width:{wide}px; text-align:center;" if wide else ""
    return (f'<span style="font:700 15px Liberation Sans; border:2px solid {T.ink}; border-radius:5px; padding:1px 6px; background:#fff;'
            f' color:{T.ink}; {w}">{label}</span>')


def page_tab(n: int, ink: str = T.ink, bg: str = "#fff") -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:{bg}; color:{T.ink};">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def effect(uri: str, w: int) -> str:
    """A mob effect icon on a dark tile, as the HUD shows it."""
    return (f'<span style="display:inline-flex; padding:4px; background:#1E2630; border:2px solid #8A96A0; border-radius:5px;">'
            f'{sprite(uri, w)}</span>')


def num(text: str, size: int = 24, color: str = T.ink) -> str:
    return f'<span class="num" style="font-size:{size}px; color:{color};">{text}</span>'


def row(*items: str, gap: int = 8) -> str:
    return f'<div style="display:flex; align-items:center; gap:{gap}px;">{"".join(items)}</div>'


def col(*items: str, gap: int = 2) -> str:
    return f'<div style="display:flex; flex-direction:column; align-items:center; gap:{gap}px;">{"".join(items)}</div>'


def kw(text: str, size: int = 15, color: str = T.ink) -> str:
    return f'<span class="kw" style="font-size:{size}px; color:{color};">{text}</span>'


def blind_view(w: int, soul: str) -> str:
    """What a phasing player sees: Phasing's fog colour (0, 0.045, 0.05) at full blindness, the blue fire overlay
    in both bottom corners, the crosshair."""
    h = int(w * 0.62)
    f = int(w * 0.46)
    return (f'<div style="position:relative; width:{w}px; height:{h}px; background:rgb(0,11,13); border:2.6px solid {T.ink};'
            f' border-radius:4px; overflow:hidden;">'
            f'<img class="px" src="{soul}" style="position:absolute; left:{-f * 0.18:.0f}px; bottom:{-f * 0.30:.0f}px; width:{f}px; opacity:.9;" />'
            f'<img class="px" src="{soul}" style="position:absolute; right:{-f * 0.18:.0f}px; bottom:{-f * 0.30:.0f}px; width:{f}px; opacity:.9; transform:scaleX(-1);" />'
            f'<div style="position:absolute; left:{w / 2 - 7:.0f}px; top:{h / 2 - 7:.0f}px; width:14px; height:14px;">'
            f'<div style="position:absolute; left:6px; top:0; width:2px; height:14px; background:#cfd8da;"></div>'
            f'<div style="position:absolute; left:0; top:6px; width:14px; height:2px; background:#cfd8da;"></div></div></div>')


def burn_table(I: dict) -> str:
    """Damage next to vanilla's: burning per second and lava per hit, ordinary and soul, for the living, the undead,
    the living under Fire Resistance and a Soulguard wearer (SoulBurning, SoulfireTuning, soulfire-lava.md)."""
    rows = [
        (sprite(I["pig"], 34), ("1", "1.5", "4", "6")),
        (sprite(I["zombie"], 34), ("1", "1", "4", "4")),
        (row(sprite(I["pig"], 34), sprite(I["fire_res"], 26), gap=4), ("0", "0.5", "0", "2")),
        (row(sprite(I["pig"], 34), sprite(I["book"], 28), gap=4), ("1", "0", "4", "0")),
    ]
    hc = lambda icon, unit: f'<div style="display:flex; flex-direction:column; align-items:center;">{icon}{kw(unit, 13)}</div>'  # noqa: E731
    head = ('<div></div>' + hc(sprite(I["fire"], 32), "/s") + hc(sprite(I["soul_fire"], 32), "/s")
            + hc(sprite(I["lava"], 28, f"border:2px solid {T.ink};"), "/hit") + hc(sprite(I["soul_lava"], 28, f"border:2px solid {T.ink};"), "/hit"))
    cells = []
    for icon, vals in rows:
        cells.append(f'<div style="display:flex; align-items:center; height:40px;">{icon}</div>')
        for i, v in enumerate(vals):
            soul = i % 2 == 1
            changed = v != vals[i - 1] if soul else False
            colr = "#1F7E92" if soul and changed else T.ink
            cells.append(f'<div style="text-align:center; font:900 25px Liberation Sans; color:{colr};'
                         f'{" background:rgba(95,224,234,.22); border-radius:6px;" if soul else ""}">{v}</div>')
    return (f'<div style="display:grid; grid-template-columns:96px repeat(4, 66px); column-gap:10px; row-gap:4px; align-items:center;">'
            f'{head}{"".join(cells)}</div>')


# ---------- the title across the gutter ----------

def gutter_title() -> tuple[str, str]:
    """SOULFIRE on the left page, & SOULGUARD on the right: one title over the fold, each half a title alone."""
    left = '<div class="gtitle" style="right:30px; top:36px; text-align:right;">SOULFIRE</div>'
    right = '<div class="gtitle" style="left:30px; top:36px;">&amp; SOULGUARD</div>'
    return left, right


# ---------- pages ----------

def plinth_mark(n: int) -> str:
    """A tiny plinth (chiseled stone bricks on gold, the Undying's), a faint totem shape on it, a "?" and a tab."""
    totem = gk.item("totem_of_undying")
    return (f'<div style="display:flex; flex-direction:column; align-items:center; gap:3px;">'
            f'<div style="position:relative; width:24px; height:46px;">'
            f'<img class="px" src="{totem}" style="position:absolute; left:2px; top:0; width:20px; filter:grayscale(1) brightness(.25); opacity:.55;" />'
            f'<span style="position:absolute; left:24px; top:-6px; font:900 16px Liberation Serif; color:{T.ink};">?</span>'
            f'<img class="px" src="{jar("block/chiseled_stone_bricks")}" style="position:absolute; left:0; top:18px; width:24px;" />'
            f'<img class="px" src="{jar("block/gold_block", (0, 0, 16, 4))}" style="position:absolute; left:0; top:42px; width:24px; height:6px;" /></div>'
            f'{page_tab(n)}</div>')


def build_html() -> str:
    t = T
    I = {
        "fire": jar("block/fire_0"), "soul_fire": jar("block/soul_fire_0"), "lava": jar("block/lava_still"),
        "soul_lava": tex(TWEAKS / "block/soulfire_lava_still.png"), "pig": face("pig/pig_temperate"),
        "zombie": face("zombie/zombie"), "blaze": face("blaze/blaze"), "skeleton": face("skeleton/skeleton"), "fire_res": jar("mob_effect/fire_resistance", None),
        "book": gk.item("enchanted_book"), "bow": gk.item("bow"), "sword": gk.item("iron_sword"), "arrow": gk.item("arrow"),
        "totem": gk.item("totem_of_undying"), "pearl": gk.item("ender_pearl"), "rod_fishing": gk.item("fishing_rod"),
        "blaze_rod": gk.item("blaze_rod"), "blaze_powder": gk.item("blaze_powder"), "gunpowder": gk.item("gunpowder"),
        "coal": gk.item("coal"), "clock": gk.item("clock_00"), "lava_bucket": gk.item("lava_bucket"), "milk": gk.item("milk_bucket"),
        "bedrock": jar("block/bedrock"), "stone": jar("block/stone"), "soul_sand": jar("block/soul_sand"),
        "rod": tex(MOBS / "item/soul_blaze_rod.png"), "powder": tex(MOBS / "item/soul_blaze_powder.png"),
        "charge": tex(MOBS / "item/soul_fire_charge.png"), "eye": tex(MOBS / "item/eye_of_the_soul.png"),
        "helm": tex(MOBS / "item/captains_helm.png"), "phasing": tex(MOBS / "mob_effect/phasing.png", None),
        "soul_bucket": tex(TWEAKS / "item/soulfire_lava_bucket.png"), "puffer": tex(TWEAKS / "item/ghost_puffer.png"),
        "keeping": tex(TOTEMS / "item/totem_of_keeping.png", None),
    }
    zombie = gk.render("sf_zombie_soul")
    ZW = int(290 * zombie[1][0] / zombie[1][1])  # 2.7 blocks of zombie and flame at the block's scale
    pig_soul, pig_fire = gk.render("sf_pig_soul"), gk.render("sf_pig_fire")
    blaze, sblaze = gk.render("sf_blaze"), gk.render("sf_soulfire_blaze")
    phasing = gk.render("sf_phasing")
    soul_sand, soul_fire_b, campfire = gk.block("sf_soul_sand"), gk.block("sf_soul_fire"), gk.block("sf_soul_campfire")
    furnace, brewing, chest = gk.block("furnace_on"), gk.block("brewing_stand"), gk.block("chest")
    tl, tr = gutter_title()
    captain, totems, stoker = book.page("wither_captain"), book.page("totems"), book.page("stoker")
    pools = book.pages("lava_fishing")[1]
    arrow = gk.arrow(SOUL, 44)
    arrow_d = gk.arrow("#2A6E86", 40)

    # ----- left page: the fire itself -----
    left = f"""
    <svg class="abs" style="left:0; top:0; z-index:0;" width="918" height="1172" viewBox="0 0 918 1172">
      <polygon points="560,140 918,90 918,640 520,640" fill="#18304A"/>
      <polygon points="640,150 918,120 918,600 600,640" fill="#1F4560" opacity=".8"/>
    </svg>
    {tl}
    {gk.blurb("SOULFIRE", "Fire with a soul in it. Burns the living hotter and the dead no worse.", 56, 150, 400)}
    <div class="abs" style="left:60px; top:318px; width:470px; z-index:7;">
      {gk.cipher(["IT BURNS [BLUE] AND LOUD WITH SOULS", "THE LIVING TAKE HALF AGAIN", "THE DEAD TAKE ONLY FIRE"], LIGHT)}
    </div>

    <!-- blue stays blue: ordinary fire only tops it up -->
    <div class="abs" style="left:56px; top:420px; z-index:7; display:flex; align-items:center; gap:10px;">
      <img src="{pig_soul[0]}" style="width:112px;" />{plus("#EAF6F8")}{sprite(I["fire"], 46)}{arrow}
      <img src="{pig_soul[0]}" style="width:112px;" />
      <span style="margin-left:14px; opacity:.55; display:flex; align-items:center;"><img src="{pig_fire[0]}" style="width:66px;" />{cross(26)}</span>
    </div>
    <div class="abs" style="left:60px; top:552px; z-index:7;">{gk.cipher(["[ORANGE] FIRE CANNOT TAKE ITS PLACE"], PALE)}</div>

    <!-- hero: a zombie burning blue, on soul sand -->
    {gk.stand(soul_sand, zombie, 640, 372, 170, ZW)}

    <!-- where it catches -->
    {gk.card(56, 606, 806, 212, "WHERE IT CATCHES", sprite(I["soul_fire"], 22), body=f'''
      <div class="abs" style="left:18px; top:90px; width:770px; height:104px; display:flex; justify-content:space-between; align-items:flex-end;">
        {col(f'<img src="{soul_fire_b[0]}" style="width:62px;" />', kw("SOUL FIRE"))}
        {col(f'<img src="{campfire[0]}" style="width:94px;" />', kw("SOUL CAMPFIRE"))}
        {col(row(sprite(I["charge"], 44), arrow_d, gap=4), kw("CHARGE"))}
        {col(row(sprite(I["arrow"], 40), sprite(I["soul_fire"], 34), arrow_d, gap=2), kw("ARROW"))}
        {col(row(sprite(I["zombie"], 36), sprite(I["soul_fire"], 22, "margin-left:-14px; margin-top:16px;"), arrow_d, sprite(I["pig"], 36), gap=4), kw("FIST"))}
      </div>
      <div class="abs" style="left:22px; top:50px;">{gk.cipher(["IT IS PASSED ON WHERE FIRE IS PASSED ON"], DEEP)}</div>''')}

    <!-- the numbers -->
    {gk.card(56, 836, 476, 294, "BURN", sprite(I["fire"], 22), body=f'''
      <div class="abs" style="left:18px; top:50px;">{burn_table(I)}</div>''')}

    <!-- the twins -->
    {gk.card(552, 836, 310, 294, "TWINS", sprite(I["book"], 22), alt=True, body=f'''
      <div class="abs" style="left:16px; top:54px;">{row(sprite(I["bow"], 38), sprite(I["soul_fire"], 26), cross(22, "#3C4C8C"), sprite(I["bow"], 38), sprite(I["fire"], 26), gap=4)}</div>
      <div class="abs" style="left:16px; top:104px;">{row(sprite(I["sword"], 38), sprite(I["soul_fire"], 26), num("4s · 8s", 20), gap=4)}</div>
      <div class="abs" style="left:16px; top:154px;">{row(sprite(I["skeleton"], 32), sprite(I["soul_sand"], 26), sprite(I["bow"], 30), sprite(I["soul_fire"], 20), num("1 : 4", 20), gap=5)}</div>
      <div class="abs" style="left:196px; top:56px;">{gk.cipher(["ONE", "OR THE", "OTHER"], DUSK, scale=2)}</div>
      <div class="abs" style="left:16px; top:206px;">{gk.cipher(["[SOUL SAND] VALLEY", "BOWS BURN BLUE"], DEEP)}</div>''')}
    """

    # ----- right page: Soulguard, the Eye, the blazes -----
    right = f"""
    {tr}

    <!-- Soulguard: where it's found, what it does -->
    {gk.card(56, 150, 420, 270, "SOULGUARD", "", overflow=True, body=f'''
      <div class="abs" style="left:18px; top:52px;">{gk.cipher(["NO [TABLE] TEACHES IT", "FOUND IN [NETHER] CHESTS"], DEEP)}</div>
      <div class="abs" style="left:18px; top:116px;">{row(f'<img src="{chest[0]}" style="width:58px;" />', arrow_d, sprite(I["book"], 40), num("1 : 25", 21), sprite(I["rod_fishing"], 36), num("1 : 25", 21), page_tab(pools), gap=7)}</div>
      <div class="abs" style="left:18px; top:180px;">{row(sprite(I["soul_fire"], 34), cross(24, "#2A6E86"), sprite(I["soul_lava"], 34, f"border:2px solid {t.ink};"), cross(24, "#2A6E86"), gap=4)}</div>
      <div class="abs" style="left:190px; top:180px;">{gk.cipher(["THE SOUL CANNOT", "TOUCH YOU"], DUSK)}</div>
      <div class="abs" style="left:330px; top:-30px; z-index:8;">{sprite(I["helm"], 70, "filter:drop-shadow(0 0 7px #9C70FF);")}</div>
      <div class="abs" style="left:346px; top:46px;">{page_tab(captain)}</div>''')}

    <!-- what Soulfire takes -->
    {gk.card(496, 150, 366, 270, "WHAT IT TAKES", sprite(I["totem"], 22), alt=True, body=f'''
      <div class="abs" style="left:18px; top:58px;">{row(sprite(I["soul_fire"], 40), arrow_d,
          f'<div style="position:relative;">{sprite(I["totem"], 52)}<div style="position:absolute; left:8px; top:8px;">{cross(36)}</div></div>',
          f'<div style="position:relative;"><div class="tile" style="background:{t.card}; border:2.4px solid {t.border};">{sprite(I["keeping"], 44)}</div>'
          f'<div style="position:absolute; left:11px; top:11px;">{cross(36)}</div></div>', page_tab(totems), gap=8)}</div>
      <div class="abs" style="left:18px; top:130px;">{row(sprite(I["soul_fire"], 40), plus(), sprite(I["book"], 40), arrow_d, sprite(I["totem"], 52), tick(30), gap=8)}</div>
      <div class="abs" style="left:300px; top:112px;">{plinth_mark(book.page("beginning"))}</div>
      <div class="abs" style="left:18px; top:196px;">{gk.cipher(["WHAT SOUL FIRE TAKES", "NO [TOTEM] GIVES BACK"], DEEP)}</div>''')}

    <!-- the Eye of the Soul -->
    {gk.card(56, 440, 806, 410, "EYE OF THE SOUL", sprite(I["eye"], 22), overflow=True, body=f'''
      <div class="abs" style="left:18px; top:54px;">{row(sprite(I["powder"], 40), plus(), sprite(I["pearl"], 40), arrow_d, sprite(I["eye"], 50), gap=8)}</div>
      <div class="abs" style="left:18px; top:106px;">{row(gk.mouse(t), sprite(I["eye"], 34), arrow_d, effect(I["phasing"], 28), num("10s"), gap=8)}</div>
      <div class="abs" style="left:18px; top:152px;">{row(sprite(I["eye"], 30), num("×16", 20), sprite(I["clock"], 30), num("15s", 20), gap=8)}</div>
      <div class="abs" style="left:576px; top:362px;">{row(sprite(I["puffer"], 36), arrow_d, effect(I["phasing"], 24), num("3s", 20), page_tab(pools), gap=8)}</div>
      <div class="abs" style="left:336px; top:318px;">{gk.cipher(["ANY BLOCK YOU", "COULD BREAK IS", "[SCAFFOLDING] TO YOU"], DEEP)}</div>
      <img class="abs" src="{phasing[0]}" style="left:330px; top:44px; width:240px; z-index:6;" />
      <div class="abs" style="left:500px; top:276px;">{row(sprite(I["bedrock"], 30, f"border:2px solid {t.ink};"), tick(24, "#2A6E86"), gap=4)}</div>
      <div class="abs" style="left:596px; top:52px; display:flex; flex-direction:column; gap:12px;">
        {row(sprite(I["stone"], 30, f"border:2px solid {t.ink};"), arrow_d, kw("WALK"), gap=6)}
        {row(key("⇧"), num("↓", 26), kw("SINK"), gap=6)}
        {row(key("SPACE", 50), num("↑", 26), kw("CLIMB"), gap=6)}
      </div>
      <div class="abs" style="left:596px; top:186px;">{blind_view(196, I["soul_fire"])}</div>
      <div class="abs" style="left:596px; top:322px;">{row(sprite(I["milk"], 30), cross(22, "#2A6E86"), kw("BLIND", 15), gap=6)}</div>''')}
    {gk.blurb("EYE OF THE SOUL", "Ender pearl soaked in soul powder. Walks you through walls, blind and burning.", 66, 634, 296)}

    <!-- blazes -->
    {gk.card(56, 870, 404, 260, "SOULFIRE BLAZE", "", alt=True, overflow=True, body=f'''
      <div class="abs" style="left:10px; top:62px; display:flex; align-items:center; gap:6px;">
        <img src="{blaze[0]}" style="width:84px;" />{arrow_d}
        {sprite(I["soul_lava"], 92, "border:2.6px solid #0E0F14;")}{arrow_d}</div>
      <img class="abs" src="{sblaze[0]}" style="left:272px; top:-16px; width:120px; z-index:8;" />
      <div class="abs" style="left:150px; top:164px;">{page_tab(captain)}</div>
      <div class="abs" style="left:14px; top:196px;">{row(sprite(I["soul_fire"], 30), sprite(I["blaze"], 28), cross(22, "#3C4C8C"), gap=4)}</div>
      <div class="abs" style="left:124px; top:196px;">{gk.cipher(["ONLY THE [LAVA]", "CHANGES THEM"], DUSK)}</div>''')}

    <!-- what they drop and what it makes -->
    {gk.card(480, 870, 382, 260, "SOUL BLAZE RODS", sprite(I["powder"], 22), body=f'''
      <div class="abs" style="left:14px; top:52px;">{row(sprite(I["rod"], 34), arrow_d, sprite(I["powder"], 30), num("×2", 18),
          f'<span style="width:10px;"></span>', sprite(I["powder"], 28), plus(), sprite(I["gunpowder"], 28), plus(), sprite(I["coal"], 28), num("×3", 18), gap=3)}</div>
      <div class="abs" style="left:14px; top:104px;">{row(f'<img src="{furnace[0]}" style="width:44px;" />', sprite(I["rod"], 30), num("24", 22),
          sprite(I["blaze_rod"], 26, "opacity:.6;"), num("12", 18, "#5C6A78"), gap=5)}</div>
      <div class="abs" style="left:14px; top:152px;">{row(f'<img src="{brewing[0]}" style="width:44px;" />', sprite(I["powder"], 30), num("40", 22),
          sprite(I["blaze_powder"], 26, "opacity:.6;"), num("20", 18, "#5C6A78"), gap=5)}</div>
      <div class="abs" style="left:14px; top:200px;">{row(f'<img src="{furnace[0]}" style="width:44px;" />', sprite(I["soul_bucket"], 30), num("200", 22),
          sprite(I["lava_bucket"], 26, "opacity:.6;"), num("100", 18, "#5C6A78"), page_tab(stoker), gap=5)}</div>
      <div class="abs" style="left:262px; top:112px;">{gk.cipher(["TWICE", "THE", "HEAT"], DEEP)}</div>''')}
    """
    html = gk.spread("Soulfire", t, PAGES, left, right, NOTES)
    return html.replace("</head>", font_css() + "</head>", 1)


def render_soulfire_poster(out_png: Path = REPO / "build/posters/soulfire_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_soulfire_poster()
