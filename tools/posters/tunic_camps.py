#!/usr/bin/env python3
# dte:A3
"""Field guide spread: monster camps | trader posts (specs/posters.md "Field guides", specs/field-guide.md: chapter I,
opened by a warning plaque across the left page; the right page names itself with the post's own signpost).

Every picture and cipher line is true to specs/monster-camps/ and the code (CampTuning, CampPiece, CampKind, CampDungeon,
TraderPostPiece, TraderPostVisits, TraderPosts):
  camp       a small skeleton camp cut away (model3d/poses_camps.py): cold soul campfire, seats, fire chest, stilt tower
             with its banner and lookout, lean-to, skull pike; room 1 under the fire with its banner, chest and guards,
             the stair tunnel up, the doorway down;
  kinds      CampKind's banners, unevenly known ("Somebody put this book together"): skeleton, zombie and husk with
             their mob and ground, stray and bogged as pencil traces of their banners with a "?", frostbite a blank "?";
  sizes      banners 3 to 6, floors 2 and up ("?"); beside them a white banner, only a pencil trace with a "?" and
             a tab to the world afterwards, where it is drawn whole (echo_banner); members, the size table, how often each is picked and the shred
             odds are left out ("Leave things missing");
  hall       the leader's hall: dais, skull, banner, hoard; the leader 1.25x, 25 hearts (skeleton 20 x 2.5), iron helmet
             and chestplate, a Power II bow;
  banners    break every banner and it stops for good (the soul-flame ring); put one back and it is armed; a dead
             camp with a banner up refills in time while nobody is within 96 (the daily odds left out);
  fire       light its campfire and the camp is quiet while it burns;
  patrols    by night an armed camp's patrols walk 320 blocks round it; the banner carrier may drop a map ("?");
  post       the stall, counter, rug, pen with two trader llamas, lit campfire (TraderPostPiece); the signpost's words;
  arrival    walking onto the plaza calls a wanderer 1 in 2, then the post rests 3 days; vanilla's daily trader comes to a
             post (the bell and range rule left out); vanilla alone: about one every 2-3 weeks, a post about
             every 6 days; the animals leave with their stay (2 days);
  secret     half the posts hide the trader's cache one under the rug (drawn as a dim shape, with the note);
  links      the cartographer's camp map, 8 emeralds and a compass (graveyards sells its own), shreds in camp chests (relic_vaults), four Warding statues (totems), the fire ward (undead), Nether outposts
             (boss_piglin), the wanderers who come (wander): all proposed.
"""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(HERE / "model3d"))

import book  # noqa: E402
import guidebook as gb  # noqa: E402
import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402
import vanilla_jar  # noqa: E402
from poses_camps import banner_flag  # noqa: E402
from tunic_after import haunted_banner_uri  # noqa: E402

PAGES = book.pages("camps")
LINKS = {"camp_shreds": "relic_vaults", "camp_warding": "totems", "camp_fire_ward": "undead",
         "nether_outposts": "boss_piglin", "post_wanderers": "wander", "graveyard_map": "graveyards",
         "fabricator_map": "fabricators", "echo_banner": "after"}
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"
TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"
WA_TEX = REPO / "mods/bubbas_wanderings/src/main/resources/assets/bubbas_wanderings/textures/item"

PLAQUE = "While one of its banners still stands,<br>a monster camp will fill again."

NOTES = [
    gb.Note("only one banner<br>up here...?", 250, 186, size=30, rotate=-3.0, dark=True,
            source='specs/monster-camps/dungeons.md "Banners and chests": one wall banner per room, small camps 3 in all; '
                   'layout.md: the first banner flies from the first tower'),
    gb.Note("what's under<br>the rug?", 1626, 1052, size=32, rotate=-4.0,
            source='specs/monster-camps/trader-posts.md "the trader\'s cache": half the posts, an oxidized copper chest one '
                   'under the floor beneath the rug, with no tell'),
]

RUST = "#A8432E"
NIGHT = "#2E3A52"
T = gk.Theme(
    ink="#24201C", accent=RUST, deep=(78, 52, 36), head="#4E4032", head2="#355A86", border="#2A221C",
    card="#FBF8F1", paper="#F2ECE0",
    wash=("radial-gradient(ellipse 60% 40% at 24% 30%, rgba(150,164,196,.42), transparent 70%),"
          " radial-gradient(ellipse 50% 40% at 30% 85%, rgba(190,170,140,.35), transparent 70%),"
          " radial-gradient(ellipse 55% 45% at 78% 40%, rgba(236,196,150,.40), transparent 70%),"
          " radial-gradient(ellipse 45% 40% at 76% 86%, rgba(176,200,232,.35), transparent 70%)"),
    trim="linear-gradient(to right,#4E4032,#A8432E 50%,#355A86)", corner="#9C8A74")
DEEP = T.deep
BLUE = (40, 70, 120)


# ---------- images ----------

def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def jar(name: str, crop=(0, 0, 16, 16), tint=None) -> str:
    im = vanilla_jar.open_image(f"textures/{name}.png").convert("RGBA")
    im = im.crop(crop) if crop else im
    if tint:
        r, g, b, a = im.split()
        im = Image.merge("RGBA", (r.point(lambda v: v * tint[0] // 255), g.point(lambda v: v * tint[1] // 255),
                                  b.point(lambda v: v * tint[2] // 255), a))
    return _uri(im)


def face(tex: str, hat: str | None = None, hat_box=(40, 8, 48, 16)) -> str:
    """A mob's face from its entity texture, its hat or overlay layer on top."""
    im = vanilla_jar.open_image(f"textures/entity/{tex}.png").convert("RGBA").crop((8, 8, 16, 16))
    if hat:
        over = vanilla_jar.open_image(f"textures/entity/{hat}.png").convert("RGBA")
        im.alpha_composite(over.crop(hat_box))
    else:
        base = vanilla_jar.open_image(f"textures/entity/{tex}.png").convert("RGBA")
        im.alpha_composite(base.crop(hat_box))
    return _uri(im)


def flag(kind: str) -> str:
    return _uri(banner_flag(kind))


def mod_item(path: Path) -> str:
    return gk.b64(path)


def sprite(uri: str, w: int, extra: str = "") -> str:
    return f'<img class="px" src="{uri}" style="width:{w}px; {extra}" />'


def num(text: str, size: int = 24, color: str = T.ink) -> str:
    return f'<span class="num" style="font-size:{size}px; color:{color};">{text}</span>'


def row(*items: str, gap: int = 8, extra: str = "") -> str:
    return f'<div style="display:flex; align-items:center; gap:{gap}px; {extra}">{"".join(items)}</div>'


def cross(size: int = 30, color: str = "#D0402E") -> str:
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 40 40"><path d="M8,8 L32,32 M32,8 L8,32" stroke="{color}" '
            f'stroke-width="6" stroke-linecap="round"/></svg>')


def crossed(uri: str, w: int, pixel: bool = True) -> str:
    return (f'<div style="position:relative; display:inline-block; width:{w}px;">{sprite(uri, w) if pixel else uri}'
            f'<div style="position:absolute; left:50%; top:50%; transform:translate(-50%,-50%);">{cross(int(w * 0.8))}</div></div>')


def page_tab(n: int, ink: str = T.ink, bg: str = "#fff") -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:{bg}; color:{T.ink};">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def stairs_icon(size: int = 30, color: str = T.ink) -> str:
    """Floors going down: a stair profile."""
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 30 30"><path d="M2,6 H10 V14 H18 V22 H28" fill="none" stroke="{color}" '
            f'stroke-width="3.4" stroke-linejoin="round"/><path d="M22,26 L28,22 L22,18" fill="none" stroke="{color}" stroke-width="2.6"/></svg>')


def moon(size: int = 30) -> str:
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 30 30"><path d="M19,3 A12,12 0 1,0 27,21 A10,10 0 1,1 19,3 Z" '
            f'fill="#E8E0B8" stroke="{T.ink}" stroke-width="2"/></svg>')


def font_css() -> str:
    data = base64.b64encode(TITLE_FONT.read_bytes()).decode("ascii")
    return ("<style>@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + data + ") format('truetype'); }"
            ".sign-text { font-family:'Oranienbaum',serif; color:#1C2C8E; text-align:center; line-height:1.0; }"
            ".dusk { position:absolute; left:0; top:0; width:918px; height:1172px; z-index:0; background:"
            "radial-gradient(ellipse 70% 50% at 30% 35%, rgba(92,108,148,.55), transparent 75%),"
            "linear-gradient(to bottom, #2C3448 0%, #3A4258 55%, #4A4A52 100%); }</style>")


# ---------- the opening: a warning plaque, a camp banner on its crest ----------

def plaque() -> str:
    crest = flag("skeleton")
    return f"""
    <div class="abs" style="left:64px; top:52px; width:790px; height:96px; z-index:9;">
      <div class="abs" style="left:-10px; top:8px; width:16px; height:102px; background:#3A3028; border:2.6px solid #1A1410;"></div>
      <div class="abs" style="right:-10px; top:8px; width:16px; height:102px; background:#3A3028; border:2.6px solid #1A1410;"></div>
      <div class="abs" style="left:0; top:0; right:0; bottom:0; background:#8C7350; border:2.6px solid #1A1410; border-radius:3px;"></div>
      <div class="abs" style="left:7px; top:7px; right:7px; bottom:7px; background:#26262E; border:2.6px solid #1A1410;
        box-shadow:inset 0 0 0 3px #3E3C46; display:flex; align-items:center; justify-content:center; padding:20px 40px 6px;">
        <div style="font-family:'Courier 10 Pitch','Liberation Mono',monospace; font-size:19px; line-height:1.45; color:#E4DCCC;
          text-align:center;">{PLAQUE}</div></div>
      <div class="abs" style="left:373px; top:-34px; width:44px; height:58px; background:#8C7350; border:2.6px solid #1A1410;
        border-radius:6px; display:flex; align-items:center; justify-content:center;">{sprite(crest, 20)}</div>
    </div>"""


# ---------- the right page's own name: the post's signpost ----------

def signboard() -> str:
    im = vanilla_jar.open_image("textures/gui/signs/spruce.png").convert("RGBA").crop((0, 0, 24, 12))
    from PIL import ImageEnhance
    board = _uri(ImageEnhance.Brightness(im).enhance(1.35))
    return f"""
    <div class="abs" style="left:56px; top:46px; width:400px; height:200px; z-index:8;">
      <img class="abs px" src="{board}" style="left:0; top:0; width:400px; height:200px; border:3px solid #1E1812; box-sizing:border-box;" />
      <div class="abs sign-text" style="left:0; top:44px; width:400px; font-size:64px;">Trader Post</div>
      <div class="abs sign-text" style="left:0; top:118px; width:400px; font-size:40px;">All welcome</div>
    </div>"""


def tag(x: float, y: float, tx: float, ty: float, body: str) -> str:
    """A label on a drawing: a white box, a line to the spot it names."""
    return (f'<svg class="abs" style="left:0; top:0; z-index:8; overflow:visible;" width="1" height="1"><line x1="{x}" y1="{y}" x2="{tx}" y2="{ty}" '
            f'stroke="{T.ink}" stroke-width="2.4"/><circle cx="{tx}" cy="{ty}" r="5" fill="#fff" stroke="{T.ink}" stroke-width="2.4"/></svg>'
            f'<div class="abs" style="left:{x}px; top:{y}px; transform:translate(-50%,-50%); z-index:9; background:{T.card}; border:2.4px solid {T.ink};'
            f' border-radius:6px; padding:3px 8px;">{body}</div>')


def arrow_box(n: int, inner: str) -> str:
    """The manual's arrow box off a page's edge: a black box with what lies that way and its page."""
    return (f'<div style="display:inline-flex; align-items:center; gap:10px; background:#15120F; color:#F2E6CC; padding:6px 34px 6px 14px;'
            f' clip-path:polygon(0 0, 88% 0, 100% 50%, 88% 100%, 0 100%);">{inner}'
            f'<span style="font:900 17px Liberation Sans;">p.{n}</span></div>')


def days(n: int, light: int = 0, mark: bool = False) -> str:
    """Days as a row of little boxes: n counted, light more maybe, the last one marked."""
    out = ""
    for i in range(n + light):
        bg = "#E8DEC6" if i >= n else (RUST if mark and i == n - 1 else "#B99E6E")
        out += (f'<span style="display:inline-block; width:9px; height:18px; margin-right:3px; border-radius:2px; background:{bg};'
                f' border:1.6px solid {T.ink};"></span>')
    return f'<div style="display:flex;">{out}</div>'


def build_html() -> str:
    t = T
    hero = gk.render("camp_hero")
    hall = gk.render("camp_hall")
    fire_off, fire_lit = gk.render("camp_fire_off"), gk.render("camp_fire_lit")
    post, trader = gk.render("post_hero"), gk.render("post_trader")
    cache = gk.render("post_cache")

    I = {k: gk.item(k) for k in ("bow", "iron_helmet", "iron_chestplate", "flint_and_steel", "filled_map", "clock_00",
                                 "emerald", "bell", "lantern", "wandering_trader_spawn_egg", "trader_llama_spawn_egg",
                                 "mule_spawn_egg", "goat_spawn_egg", "frog_spawn_egg", "campfire")}
    shred = mod_item(TA_TEX / "relic_map_shred_4.png")
    eggs = {n: mod_item(WA_TEX / f"wandering_{n}_spawn_egg.png") for n in ("explorer", "apothecary", "drover")}
    soul = jar("block/soul_fire_0")
    savanna = jar("block/grass_block_top", tint=(191, 183, 85))
    tiles = {"grass": jar("block/grass_block_top", tint=(145, 189, 89)), "snow": jar("block/snow"), "sand": jar("block/sand"),
             "mud": jar("block/mud")}
    faces = {"skeleton": face("skeleton/skeleton"), "zombie": face("zombie/zombie"), "husk": face("zombie/husk"),
             "stray": face("skeleton/stray", "skeleton/stray_overlay", (8, 8, 16, 16)),
             "bogged": face("skeleton/bogged", "skeleton/bogged_overlay", (8, 8, 16, 16)),
             "frostbite": face("zombie/frostbite", "zombie/frostbite_outer_layer", (8, 8, 16, 16))}
    skull = faces["skeleton"]
    tab = {k: book.page(k) for k in ("relic_vaults", "totems", "undead", "boss_piglin")}
    wander_late = book.pages("wander")[1]

    # ---------- left: monster camps ----------
    # camp kinds, unevenly known: seen, pencil-traced, or never seen
    kinds = [("skeleton", "grass", "seen"), ("zombie", "grass", "seen"), ("husk", "sand", "seen"),
             ("stray", "snow", "sketch"), ("bogged", "mud", "faint"), ("frostbite", "snow", "unknown")]
    kind_html = ""
    for i, (k, ground, known) in enumerate(kinds):
        x, y = 14 + (i % 3) * 80, 54 + (i // 3) * 132
        if known == "seen":
            inner = f'{sprite(flag(k), 32)}{row(sprite(faces[k], 22), sprite(tiles[ground], 22), gap=4)}'
        elif known == "unknown":
            inner = (f'<div style="width:34px; height:66px; border:2px dashed {t.border}; border-radius:3px; display:flex; align-items:center;'
                     f' justify-content:center; font:400 34px/1 Oranienbaum, serif; color:{t.ink}; opacity:.75;">?</div>')
        else:
            inner = (f'<img src="{gk.sketch_sprite(flag(k), px=200, seed=20 + i, faint=known == "faint", weight=7, line="#2E2A30")}" style="width:40px;" />'
                     f'<span style="font:400 24px/1 Oranienbaum, serif; color:{t.ink};">?</span>')
        kind_html += (f'<div class="abs" style="left:{x}px; top:{y}px; width:74px; display:flex; flex-direction:column; align-items:center; gap:6px;">'
                      f'{inner}</div>')

    HX, HY, HW = 22, 166, 540
    compass = jar("item/compass_16")
    cartographer = row(sprite(gk.item("emerald"), 26), num("8", 19), f'<span class="kw" style="font-size:18px;">+</span>', sprite(compass, 26),
                       gk.arrow(RUST, 30), sprite(I["filled_map"], 32), page_tab(book.page("graveyards")), page_tab(book.page("fabricators")), gap=6)
    statue = gk.render("tr_statue_warding")[0]
    statues = "".join(f'<img class="abs" src="{statue}" style="left:{x}px; top:{y}px; width:19px;" />' for x, y in ((2, -6), (58, -6), (2, 34), (58, 34)))
    ward_box = (f'<div style="position:relative; width:78px; height:74px;">'
                f'<div class="abs" style="left:10px; top:10px; width:58px; height:54px; border:2.4px dashed {t.head2};"></div>{statues}'
                f'<div class="abs" style="left:28px; top:26px;">{sprite(skull, 22)}</div></div>')
    night = f"""
      <div class="abs" style="left:14px; top:50px;">{row(moon(30), sprite(flag("skeleton"), 14), num("320", 22), gk.arrow(RUST, 30), sprite(I["filled_map"], 30), num("?", 20, RUST), gap=8)}</div>
      <div class="abs" style="left:300px; top:48px;">{ward_box}</div>
      <div class="abs" style="left:386px; top:52px;">{row(num("4", 22), page_tab(tab["totems"]), gap=6)}</div>
      <div class="abs" style="left:386px; top:86px;">{gk.cipher(["NO PATROLS"], DEEP)}</div>
      <div class="abs" style="left:14px; top:90px;">{gk.cipher(["ITS [PATROLS] ROAM"], DEEP)}</div>"""
    hall_body = f"""
      <img class="abs" src="{hall[0]}" style="left:12px; top:46px; width:238px;" />
      <div class="abs" style="left:14px; top:282px;">{row(gk.heart_row(25, t.ink), sprite(I["bow"], 26), num("II", 20), gap=10)}</div>
      <div class="abs" style="left:14px; top:322px;">{row(sprite(I["iron_helmet"], 24), sprite(I["iron_chestplate"], 24), num("×1.25", 19), sprite(shred, 22), num("?", 18, RUST), gap=7)}</div>"""
    banner_body = f"""
      <div class="abs" style="left:14px; top:56px;">{row(crossed(flag("skeleton"), 24), crossed(flag("skeleton"), 24), crossed(flag("skeleton"), 24), gk.arrow(RUST, 34),
          sprite(soul, 30), sprite(soul, 30), gk.arcs(28, "#4FA8C0"), gap=6)}</div>
      <div class="abs" style="left:14px; top:122px;">{gk.cipher(["BREAK ALL AND", "IT NEVER RETURNS"], DEEP)}</div>
      <div class="abs" style="left:14px; top:196px;">{row(sprite(flag("skeleton"), 16), gk.arrow(RUST, 30), sprite(I["clock_00"], 28), gk.arrow(RUST, 30), sprite(skull, 26), gap=8)}</div>
      <div class="abs" style="left:100px; top:244px;">{gk.cipher(["[96] AWAY"], DEEP)}</div>"""
    fire_body = f"""
      <img class="abs" src="{fire_off[0]}" style="left:10px; top:58px; width:92px;" />
      <div class="abs" style="left:106px; top:70px;">{row(sprite(I["flint_and_steel"], 30), gk.arrow(t.head2, 30), gap=2, extra="flex-direction:column;")}</div>
      <img class="abs" src="{fire_lit[0]}" style="left:162px; top:42px; width:92px;" />
      <div class="abs" style="left:16px; top:160px;">{row(crossed(skull, 30), gk.cipher(["IT GOES QUIET"], DEEP), gap=10)}</div>
      <div class="abs" style="left:16px; top:206px;">{gk.cipher(["WHILE IT BURNS"], DEEP)}</div>
      <div class="abs" style="left:16px; top:244px;">{row(sprite(I["campfire"], 24), page_tab(tab["undead"]), gap=6)}</div>"""
    sizes = f"""
    <div class="strip" style="left:604px; top:508px; width:262px; height:188px; flex-direction:column; align-items:flex-start;
      justify-content:center; gap:22px; padding:0 30px; z-index:8;">
      {row(sprite(flag("skeleton"), 13, "margin:0 10px 0 6px;"), num("3 … 6", 26), gap=8)}
      {row(stairs_icon(24), num("2 … ?", 26), gap=12)}
      <div class="abs" style="left:184px; top:30px; display:flex; flex-direction:column; align-items:center; gap:4px;">
        <img src="{gk.sketch_sprite(haunted_banner_uri(), px=200, seed=5, weight=2.6, line="#3A342C")}" style="width:42px;" />
        <span style="font:400 26px/1 Georgia, serif; color:{t.ink};">?</span>{page_tab(book.page("after"))}</div>
    </div>"""

    left = f"""
    <div class="dusk"></div>
    {plaque()}
    <img class="abs" src="{hero[0]}" style="left:{HX}px; top:{HY}px; width:{HW}px; z-index:5;" />
    {tag(HX + 430, HY + 232, HX + 316, HY + 276, row(sprite(shred, 22), num("?", 18, RUST), page_tab(tab["relic_vaults"]), gap=5))}
    {tag(HX + 80, HY + 456, HX + 182, HY + 412, row(sprite(shred, 22), num("?", 18, RUST), gap=5))}
    <div class="abs" style="left:282px; top:652px; z-index:8; background:{t.card}; border:2.4px solid {t.ink}; border-radius:8px; padding:4px 10px;">{cartographer}</div>
    {gk.card(22, 708, 540, 124, "BY NIGHT", moon(22), body=night)}
    {gk.card(604, 166, 262, 330, "WHOSE CAMP", sprite(flag("skeleton"), 12), body=kind_html + f'<div class="abs" style="left:14px; top:292px;">{gk.cipher(["THE [BANNER] TELLS"], DEEP)}</div>')}
    {sizes}
    <div class="abs" style="left:604px; top:708px; z-index:8;">{arrow_box(tab["boss_piglin"], row(sprite(flag("piglin"), 13), gk.cipher(["[NETHER] CAMPS"], (242, 230, 204)), gap=8))}</div>
    {gk.card(604, 760, 262, 370, "THE DEEPEST HALL", sprite(skull, 20), overflow=True, body=hall_body)}
    {gk.card(22, 844, 286, 286, "EVERY BANNER", sprite(flag("skeleton"), 12), body=banner_body)}
    {gk.card(320, 844, 272, 286, "LIGHT IT", sprite(I["flint_and_steel"], 20), alt=True, body=fire_body)}
    """

    # ---------- right: trader posts ----------
    visitors = row(f'<div style="display:flex; flex-direction:column; align-items:center; gap:6px;">{sprite(I["wandering_trader_spawn_egg"], 52)}'
                   f'{row(sprite(I["trader_llama_spawn_egg"], 22), sprite(I["trader_llama_spawn_egg"], 22), gap=2)}</div>',
                   *[f'<div style="display:flex; flex-direction:column; align-items:center; gap:6px;">'
                     f'<div style="position:relative;">{sprite(eggs[n], 52, "filter:brightness(0) opacity(.3) blur(1px);")}'
                     f'<span style="position:absolute; left:15px; top:2px; font:400 44px/1 Oranienbaum, serif; color:{t.ink};">?</span></div>'
                     f'{row(*[sprite(I[c], 22) for c in comp], gap=2)}</div>'
                     for n, comp in (("explorer", ("mule_spawn_egg", "mule_spawn_egg")),
                                     ("apothecary", ("trader_llama_spawn_egg", "trader_llama_spawn_egg")),
                                     ("drover", ("goat_spawn_egg", "frog_spawn_egg")))], gap=24)
    arrival = f"""
      <div class="abs" style="left:16px; top:58px;">{gk.cipher(["WALK ONTO", "THE [PLAZA]"], BLUE)}</div>
      <div class="abs" style="left:16px; top:136px;">{row(num("1 : 2", 26), gk.arrow(t.head2, 50), gap=12)}</div>
      <img class="abs" src="{trader[0]}" style="left:212px; top:50px; width:62px; z-index:6;" />
      <div class="abs" style="left:296px; top:96px;">{row(sprite(I["clock_00"], 28), num("3", 24), gap=6)}</div>
      <div class="abs" style="left:296px; top:136px;">{gk.cipher(["DAYS"], BLUE)}</div>
      <div class="abs" style="left:16px; top:186px;">{gk.cipher(["[ALONE]"], BLUE)}</div>
      <div class="abs" style="left:16px; top:220px;">{row(days(14, 7), num("14–21", 18), gap=6)}</div>
      <div class="abs" style="left:16px; top:250px;">{gk.cipher(["[AT A POST]"], BLUE)}</div>
      <div class="abs" style="left:16px; top:284px;">{row(days(6, mark=True), num("6", 20, RUST), gap=6)}</div>
      <div class="abs" style="left:16px; top:350px;">{gk.cipher(["THE DAILY TRADER COMES HERE"], BLUE)}</div>"""
    who = f"""
      <div class="abs" style="left:18px; top:58px;">{visitors}</div>
      <div class="abs" style="left:346px; top:76px;">{page_tab(wander_late)}</div>
      <div class="abs" style="left:18px; top:196px;">{row(sprite(I["clock_00"], 24), num("2", 20), gk.cipher(["DAYS THEN THEY GO"], BLUE), gap=8)}</div>"""
    rug = f"""
      <img class="abs" src="{cache[0]}" style="left:14px; top:50px; width:168px;" />
      <div class="abs" style="left:222px; top:56px;">{row(num("1 : 2", 24), num("?", 30), gap=10)}</div>"""

    right = f"""
    {signboard()}
    <div class="abs" style="left:484px; top:60px; width:380px; z-index:7;">{gk.cipher(["A [WANDERING TRADER]", "SETS UP SHOP HERE", "ITS ANIMALS WAIT IN THE PEN"], BLUE)}</div>
    <div class="abs" style="left:484px; top:176px; z-index:7;">{row(sprite(tiles["grass"], 26), sprite(savanna, 26), sprite(tiles["sand"], 26), gap=6)}</div>
    <div class="abs" style="left:582px; top:166px; z-index:7;">{gk.cipher(["[PLAINS] [SAVANNA]", "AND [DESERT] EDGES"], BLUE)}</div>
    <img class="abs" src="{post[0]}" style="left:30px; top:248px; width:858px; z-index:5;" />
    {gk.card(56, 690, 404, 440, "STEP ON IT", sprite(I["emerald"], 20), alt=True, overflow=True, body=arrival)}
    {gk.card(472, 690, 390, 244, "WHO COMES", sprite(I["wandering_trader_spawn_egg"], 20), body=who)}
    {gk.card(472, 946, 390, 184, "THE RUG", sprite(jar("block/red_wool"), 20), alt=True, overflow=True, body=rug)}
    """
    html = gk.spread("Monster camps and trader posts", t, PAGES, left, right, NOTES)
    return html.replace("</head>", font_css() + "</head>", 1)


def render_camps_poster(out_png: Path = REPO / "build/posters/monster_camps_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_camps_poster()
