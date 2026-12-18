#!/usr/bin/env python3
# dte:A3
"""Field guide spread: Spiders | Slime geodes, two subjects on one spread, each page wholly its own (specs/posters.md
"Field guides"; specs/field-guide.md: opens with bestiary cards, no banner, as TUNIC p.27, p.29 and p.39).

Spiders (left page), true to specs/spiders/ and SpiderTuning:
  pictures   a tall cave room in section, four times: sleepers upside down in the nest's cobwebs and spun web, a
             player walking under; one dropping head down on its thread; reeling the player up rear first, the player
             hanging below its head; the player cocooned head down under the nest; a shot sleeper dangling on its
             thread; a pig slung in a horizontal cocoon; little spider, spider, giant and player side by side; a giant
             turning to a pig;
  numbers    8 hearts; rooms of 10+ air; 2-3 sleepers; trigger 2.5 round; a 0.25 s hiss; drop 0.9 a tick (18 a
             second), reel 0.12 (2.4 a second); grip 50 to 100 in 12.5 s, an axe frees in 3 hits, a sword in 6;
             silk 300: fist 24 hits, sword 9, shears from outside 6; poison stops at half a heart; 30 s, then bites
             of 1.5 hearts every 2 s; a miss dangles 1 s; giant 20 hearts (8), x1.75, sees 32 (16), little spiders
             x0.5 with 3 hearts, 2 a call, 4 at most, 10 s apart; lairs: 6-8 giant trees, a web dome 17 up, woken
             within 48; webs: 3 hits, shears for 2 string, fire; every web down and it never comes back;
  secrets    a shot sleeper drops straight down and misses you; a giant takes livestock before you.
Slime geodes (right page), true to specs/slimes.md and SlimeTuning:
  pictures   a swamp geode as worldgen leaves it (SlimeGeodeFeature and SlimeGeodeBlend's mound and seep), slimes in
             its bowl; its blocks from the rind in (no shares); merging, the largest only pencil-traced; a Budding Slime spitting a Small Slime; merging at true scale;
  numbers    radius 7-9 (amethyst 5-6); 1 chunk in 110 underground (Y -32 to 36), 1 in 55 in swamps (amethyst 1 in
             24); hearts 1/2, 2, 8, 32 by size; buds spawn with a player within 28, to a cap of 8 small, 4 medium,
             2 large or 1 largest, quiet while a Largest lives within 48; 4-14 buds; a merge once a minute old;
             largest 4.1 wide (large 2.04), grows +0.1 and +4 hearts a creature, 10 at most (72 hearts, 8.2 wide);
             hits: plain hands, blades and arrows bounce; fire, magic, enchantments, gems, water hurt (1/2 heart a
             second in water, 2 hearts from a splash water bottle);
  secrets    a Largest Slime swallows other creatures and grows.
Links: none registered yet. Proposed (PROPOSED_LINKS): a Warding totem keeps nest spiders up and sends a giant off
(totems), a worn Weaving gem walks you through webs (gems), a gemmed weapon hurts a slime (gems).
"""
from __future__ import annotations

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
from tunic_creepers_drowned import _uri, jar, cross  # noqa: E402

PAGES = book.pages("spiders_slimes")
LINKS = {"warding_spiders": "totems"}

TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"
IG_TEX = REPO / "mods/bubbas_infused_gems/src/main/resources/assets/bubbas_infused_gems/textures/item"
MOB_TEX = REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures"

T = gk.Theme(
    ink="#24222C", accent="#6E5A8E", deep=(70, 56, 96), head="#5E4E7A", head2="#4E5A6E", border="#2E2838",
    card="#F8F6F2", paper="#ECE9E6",
    wash=("radial-gradient(ellipse 60% 45% at 24% 26%, rgba(190,180,214,.45), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 76% 74%, rgba(206,200,190,.45), transparent 70%)"),
    trim="linear-gradient(to right,#4E3E6E,#6E7A5A 50%,#5E9A3A)", corner="#A29CB0")
DEEP = T.deep
PALE = (226, 222, 236)
RED = "#B8342C"
GREY = "#7A7680"
SLIME_INK = "#2C3A1E"
SLIME_DEEP = (52, 86, 34)
SLIME_HEAD = "#5C8A34"
SLIME_HEAD2 = "#9A7428"

NOTES = [
    gb.Note("it went for the pig...?", 520, 1128, size=27, rotate=-2.0,
            source='specs/spiders/giants.md "go for nearby livestock before players, and turn from a player to an animal '
                   'close by" (LURE_RADIUS 10)'),
    gb.Note("it ate the zombie and got BIGGER??", 1240, 1132, size=27, rotate=-2.0,
            source='specs/slimes.md "Largest Slime absorption": size 8+ hunts mobs within 14, each one +0.10 scale and '
                   '+8 max health (ABSORB_SCALE_STEP, ABSORB_HEALTH_STEP)'),
]


# ---------- small parts ----------

def px(src: str, w: float, extra: str = "") -> str:
    return f'<img class="px" src="{src}" style="width:{w}px; {extra}" />'


def fig(name: str, w: float, extra: str = "") -> str:
    return f'<img src="{gk.render(name)[0]}" style="width:{w}px; display:block; {extra}" />'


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


def vanilla(text: str) -> str:
    return f'<span style="font:700 17px Liberation Sans; color:{GREY};">({text})</span>'


def crossed(inner: str, size: int = 26) -> str:
    return (f'<span style="position:relative; display:inline-block;">{inner}'
            f'<span style="position:absolute; left:50%; top:50%; transform:translate(-50%,-50%);">{cross(size)}</span></span>')


def tick(size: int = 24, color: str = "#3C8A4A") -> str:
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 40 40"><path d="M7,21 L16,30 L33,10" fill="none" stroke="{color}" '
            f'stroke-width="6" stroke-linecap="round" stroke-linejoin="round"/></svg>')


def tab(n: int, ink: str = T.ink) -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:#fff; color:{T.ink};">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def bestiary(name: str, text: str, left: float, top: float, width: float, height: float, head_color: str,
             border: str = T.border, card: str = T.card, text_w: float | None = None) -> str:
    """A bestiary card (TUNIC p.27, p.39): the creature's name in heavy capitals, then the manual's dry typewriter line."""
    return (f'<div class="abs" style="left:{left}px; top:{top}px; width:{width}px; height:{height}px; z-index:5; background:{card};'
            f' border:3px solid {border}; box-shadow:5px 5px 0 rgba(30,28,38,.18); padding:16px 20px;">'
            f'<div style="font:900 34px Liberation Sans; letter-spacing:1.5px; color:{head_color}; margin-bottom:8px;">{name}</div>'
            f'<div style="font-family:\'Courier 10 Pitch\',\'Liberation Mono\',monospace; font-size:21px; line-height:1.32; color:{T.ink};'
            f' width:{text_w or width - 150}px;">{text}</div></div>')


def chip(inner: str, left: float, top: float, w: float, border: str = T.border) -> str:
    return (f'<div class="abs" style="left:{left}px; top:{top}px; width:{w}px; height:50px; display:flex; align-items:center;'
            f' justify-content:center; gap:8px; background:{T.card}; border:2.6px solid {border}; border-radius:10px; z-index:5;">'
            f'{inner}</div>')


def hearts(n: str, size: int = 22) -> str:
    return row(px(jar("gui/sprites/hud/heart/full", None), size), num(f"×{n}", size), gap=5)


def window(name: str, w: float, h: float, scale: float, x0: float, y0: float, extra: str = "") -> str:
    """A window onto a render: the render's (x0, y0) at its top left, drawn at scale."""
    uri, (rw, _) = gk.render(name)
    return (f'<div style="position:relative; width:{w}px; height:{h}px; overflow:hidden;">'
            f'<img src="{uri}" style="position:absolute; left:{-x0 * scale:.0f}px; top:{-y0 * scale:.0f}px; width:{rw * scale:.0f}px; {extra}" /></div>')


def tinted(path: str, rgb: tuple[int, int, int]) -> Image.Image:
    im = vanilla_jar.open_image(path).convert("RGBA").crop((0, 0, 16, 16))
    p = im.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = p[x, y]
            p[x, y] = (r * rgb[0] // 255, g * rgb[1] // 255, b * rgb[2] // 255, a)
    return im


def splash_water() -> str:
    """A Splash Water Bottle: the splash bottle with its overlay in water's potion colour (0x385DC6)."""
    base = vanilla_jar.open_image("textures/item/splash_potion.png").convert("RGBA").crop((0, 0, 16, 16))
    base.alpha_composite(tinted("textures/item/potion_overlay.png", (0x38, 0x5D, 0xC6)))
    return _uri(base)


def jewel(rgb: int) -> tuple[int, int, int]:
    """GemColors.jewel of an effect's colour: saturation and brightness moved toward 1 (0.55, 0.35)."""
    import colorsys
    h, s, v = colorsys.rgb_to_hsv(((rgb >> 16) & 255) / 255, ((rgb >> 8) & 255) / 255, (rgb & 255) / 255)
    s = s if s < 0.08 else s + (1 - s) * 0.55
    v = v + (1 - v) * 0.35
    return tuple(round(c * 255) for c in colorsys.hsv_to_rgb(h, s, v))


def gem(rgb: tuple[int, int, int]) -> str:
    """The Infused Gems sprite in a jewel colour, with its outline."""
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


def slime_face(w: float) -> str:
    """A slime as a flat face: its outer cube's front with the inner face laid over (slime.png)."""
    sheet = vanilla_jar.open_image("textures/entity/slime/slime.png").convert("RGBA")
    outer = sheet.crop((8, 8, 16, 16))
    face = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
    inner = sheet.crop((6, 22, 12, 28))
    face.alpha_composite(inner, (1, 1))
    eyes = sheet.crop((34, 2, 36, 4))
    face.alpha_composite(eyes, (1, 2))
    face.alpha_composite(sheet.crop((34, 6, 36, 8)), (5, 2))
    face.alpha_composite(sheet.crop((33, 9, 34, 10)), (4, 5))
    out = Image.blend(face, outer, 0.45)
    out.alpha_composite(Image.blend(Image.new("RGBA", (8, 8), (0, 0, 0, 0)), face, 1.0))
    return px(_uri(out), w)


def spider_face(w: float) -> str:
    return px(jar("entity/spider/spider", (40, 12, 48, 20)), w, f"border:2px solid {T.ink};")


# ---------- pages ----------

def build_html() -> str:
    I = {k: gk.item(k) for k in ("iron_sword", "iron_axe", "shears", "bow", "arrow", "clock_00", "string", "flint_and_steel",
                                 "enchanted_book", "iron_pickaxe", "spider_eye", "lead", "slime_ball", "honeycomb")}
    I["cobweb"] = jar("block/cobweb")
    I["fist"] = jar("entity/player/wide/steve", (44, 20, 48, 32))
    I["steve"] = jar("entity/player/wide/steve", (8, 8, 16, 16))
    I["pig"] = jar("entity/pig/pig_temperate", (8, 8, 16, 16))
    I["poison"] = jar("mob_effect/poison", None)
    I["half"] = jar("gui/sprites/hud/heart/half", None)
    I["heart"] = jar("gui/sprites/hud/heart/full", None)
    I["warding"] = gk.b64(TA_TEX / "totem_of_warding.png")
    I["weaving"] = gem(jewel(0x78695A))
    I["strength"] = gem(jewel(0xFFC700))
    I["water"] = splash_water()
    I["bud"] = _uri(Image.open(MOB_TEX / "block/budding_slime.png").convert("RGBA"))
    for b in ("mud", "packed_mud", "muddy_mangrove_roots_side", "honey_block_side", "honeycomb_block", "slime_block", "stone",
              "amethyst_block", "podzol_side", "lily_pad"):
        I[b] = jar(f"block/{b}")
    totems, gems = book.page("totems"), book.page("gems")
    dim = "filter:brightness(.9) saturate(.92);"
    pale = lambda lines: gk.cipher(lines, PALE)  # noqa: E731

    # ----- the nest strip: four moments in one tall room -----
    nw, nh = 190, 432
    sc = nh / 1528 * 1.0
    panel = lambda name: (window(name, nw, nh, 0.55, 195, 120, dim) if name.endswith("wrap")  # noqa: E731
                          else window(name, nw, nh, sc * 1.06, 0, 30, dim))
    panels = ""
    steps = [
        ("ss_nest_sleep", ["IT FEELS YOUR FEET"], row(num("2.5", 20, "#F1E3A0"), kw("ROUND", 13, "#F1E3A0"), gap=4)),
        ("ss_nest_drop", ["IT DROPS AND BITES"], row(num("▼", 18, "#F1E3A0"), num("18", 20, "#F1E3A0"), kw("/S", 13, "#F1E3A0"), gap=3)),
        ("ss_nest_reel", ["IT REELS YOU UP"], row(num("▲", 18, "#F1E3A0"), num("2.4", 20, "#F1E3A0"), kw("/S", 13, "#F1E3A0"), gap=3)),
        ("ss_nest_wrap", ["AND WRAPS YOU"], row(px(I["clock_00"], 22), num("30s", 20, "#F1E3A0"), gap=4)),
    ]
    for i, (name, words, numbers) in enumerate(steps):
        x = 14 + i * (nw + 10)
        panels += (f'<div class="abs" style="left:{x}px; top:14px; width:{nw}px; height:{nh}px; border:2.4px solid #0C0A10; border-radius:4px;'
                   f' overflow:hidden; background:#4A4650;">{panel(name)}'
                   f'<div class="abs" style="left:8px; top:8px; width:30px; height:30px; border-radius:15px; background:#F1E3A0;'
                   f' font:900 19px Liberation Sans; color:#16141A; display:flex; align-items:center; justify-content:center;">{i + 1}</div>'
                   f'</div>'
                   f'{at(x + 4, nh + 22, gk.cipher(words, PALE, scale=2), z=7)}'
                   f'{at(x + 4, nh + 52, numbers, z=7)}')
        if i < 3:
            panels += at(x + nw - 6, 200, gk.arrow("#F1E3A0", 22), z=9)

    left = f"""
    {bestiary("SPIDER", "Sleeping spider that hangs in cave webs. Drops on a passing player and reels them up.", 52, 40, 470, 186, "#4E3E6E")}
    {at(370, 54, fig("ss_spider", 170), z=7)}
    {chip(hearts("8"), 560, 44, 150)}
    {chip(row(px(I["cobweb"], 30), num("9–15"), gap=6), 720, 44, 146)}
    {chip(row(spider_face(26), num("2–3"), gap=6), 560, 106, 150)}
    {chip(row(num("10+", 22), kw("HIGH", 14), gap=6), 720, 106, 146)}
    {at(562, 172, gk.cipher(["NESTS HANG IN [TALL] CAVE ROOMS", "[Y −52 TO 56] IN ANY LAND"], DEEP))}

    <!-- a nest, four moments -->
    <div class="abs" style="left:52px; top:248px; width:814px; height:540px; z-index:3; border:3px solid {T.border}; border-radius:6px;
         overflow:hidden; background:radial-gradient(ellipse 80% 70% at 50% 30%, #2C2836, #121016 80%);">
      {panels}
    </div>

    <!-- grip and silk -->
    {gk.card(52, 806, 410, 314, "GRIP AND SILK", px(I["string"], 22), overflow=True, body=f'''
      <div class="abs" style="left:14px; top:52px;">{row(spider_face(24), gk.arrow(T.accent, 26), px(I["steve"], 24, f"border:2px solid {T.ink};"),
          num("50", 20), gk.arrow(T.ink, 22), num("100", 20), px(I["clock_00"], 22), num("12.5s", 18), gap=6)}</div>
      <div class="abs" style="left:14px; top:94px;">{row(px(I["iron_axe"], 28), num("×3", 20), px(I["iron_sword"], 28), num("×6", 20),
          gk.arrow(T.ink, 22), kw("FREE", 14), gap=6)}</div>
      <div class="abs" style="left:14px; top:134px;">{gk.cipher(["HIT IT TO BREAK ITS GRIP"], DEEP)}</div>
      <div class="abs" style="left:10px; top:168px; width:390px; height:2px; background:{T.border}; opacity:.35;"></div>
      <div class="abs" style="left:14px; top:180px;">{row(px(I["fist"], 14), num("×24", 19), px(I["iron_sword"], 26), num("×9", 19),
          px(I["shears"], 26), num("×6", 19), gap=6)}</div>
      <div class="abs" style="left:14px; top:218px;">{row(px(I["poison"], 24, "background:#1E2630; padding:2px; border-radius:4px;"),
          gk.arrow(T.ink, 20), px(I["half"], 22), px(I["clock_00"], 22), num("30s", 19), gk.arrow(T.ink, 20),
          px(I["heart"], 20), num("1.5", 19), kw("/2S", 13), gap=5)}</div>
      <div class="abs" style="left:14px; top:256px;">{gk.cipher(["CUT FREE FROM IN OR OUT"], DEEP)}</div>
      <div class="abs" style="left:300px; top:174px;">{fig("ss_cocoon_pig", 84)}</div>
      <div class="abs" style="left:296px; top:48px;">{row(px(I["bow"], 26), gk.arrow(T.ink, 18), fig("ss_miss", 44), gap=2)}</div>
      <div class="abs" style="left:298px; top:122px;">{row(px(I["clock_00"], 18), num("1s", 16), gk.arrow(T.ink, 16), spider_face(18), gap=3)}</div>''')}

    <!-- giant spider -->
    {gk.card(480, 806, 386, 314, "GIANT SPIDER", px(I["spider_eye"], 22), alt=True, overflow=True, body=f'''
      <div class="abs" style="left:8px; top:46px;">{fig("ss_lineup", 236)}</div>
      <div class="abs" style="left:254px; top:50px; display:flex; flex-direction:column; gap:5px;">
        {row(hearts("20", 20), vanilla("8"), gap=4)}
        {row(num("×1.75", 20), gap=4)}
        {row(num("32", 20), vanilla("16"), gap=4)}</div>
      <div class="abs" style="left:12px; top:148px;">{row(px(I["spider_eye"], 20), num("×0.5", 17), hearts("3", 17), num("2", 17),
          kw("A CALL", 12), num("≤4", 17), px(I["clock_00"], 18), num("10s", 17), gap=5)}</div>
      <div class="abs" style="left:8px; top:182px;">{fig("ss_lure", 140)}</div>
      <div class="abs" style="left:158px; top:180px;">{gk.cipher(["LAIRS IN [TALL] FORESTS", "A WEB DOME [17] UP", "TEAR EVERY WEB DOWN"], DEEP)}</div>
      <div class="abs" style="left:158px; top:262px;">{row(px(I["cobweb"], 22), num("×3", 16), px(I["shears"], 22), px(I["string"], 20),
          num("2", 16), px(I["flint_and_steel"], 22), gap=4)}</div>''')}

    <!-- links: warding, weaving -->
    {at(120, 1126, row(px(I["warding"], 28), gk.arcs(24, T.accent), spider_face(18), num("↑", 17), tab(totems), gap=4), z=8)}
    {at(300, 1126, row(px(I["weaving"], 24), px(I["cobweb"], 20), gk.arrow(T.accent, 20), px(I["steve"], 18, f"border:2px solid {T.ink};"),
        tab(gems), gap=4), z=8)}
    """

    # ----- right page: slime geodes -----
    swamp_wash = ("radial-gradient(ellipse 60% 45% at 26% 24%, rgba(190,214,150,.55), transparent 70%),"
                  " radial-gradient(ellipse 55% 50% at 76% 76%, rgba(226,200,140,.45), transparent 70%), #EEECE0")
    geo = gk.render("ss_geode")
    layer = lambda b, label: col(px(I[b], 34, f"border:2px solid {SLIME_INK};"), kw(label, 12, SLIME_INK), gap=1)  # noqa: E731
    sizes = [(1, "½"), (2, "2"), (4, "8"), (8, "32")]
    block_px = 11   # a block in the merge rows: the slime renders share one ortho scale, 160 px a block
    fig_w = lambda n: gk.render(f"ss_slime{n}")[1][0] * block_px / 160  # noqa: E731
    merge = ""
    # the largest only glimpsed: a pencil trace of its render ("Somebody put this book together")
    big = gk.sketch("ss_slime8", seed=3, weight=1.8)[0]
    for a, b in ((1, 2), (2, 4), (4, 8)):
        last = (f'<img src="{big}" style="width:{fig_w(b):.0f}px;" />' if b == 8 else fig(f"ss_slime{b}", fig_w(b)))
        merge += row(fig(f"ss_slime{a}", fig_w(a)), num("+", 18, SLIME_INK), fig(f"ss_slime{a}", fig_w(a)), gk.arrow(SLIME_HEAD, 24),
                     last, gap=5, align="flex-end")
    cap = "".join([
        row(*[slime_face(12)] * 8, gap=2), num("=", 18, SLIME_INK), row(*[slime_face(17)] * 4, gap=2), num("=", 18, SLIME_INK),
        row(*[slime_face(24)] * 2, gap=2), num("=", 18, SLIME_INK), slime_face(34)])
    right = f"""
    <div class="abs" style="left:0; top:0; width:918px; height:1172px; z-index:0; background:{swamp_wash};"></div>
    {bestiary("SLIME", "Green cube of ooze that grows by merging. Plain blades bounce off it.", 52, 40, 470, 186, SLIME_HEAD, card="#FAF9F0")}
    {at(392, 40, fig("ss_slime", 120), z=7)}
    {chip(row(*[row(px(I["heart"], 16), num(h, 17), gap=2) for _, h in sizes], gap=7), 560, 44, 306, SLIME_INK)}
    {chip(row(crossed(px(I["iron_sword"], 30)), crossed(px(I["fist"], 14), 20), crossed(px(I["arrow"], 28)), gap=12), 560, 106, 150, SLIME_INK)}
    {chip(row(px(I["water"], 28), num("−½", 20), kw("/S", 13), gap=4), 720, 106, 146, SLIME_INK)}
    {at(562, 172, gk.cipher(["HANDS AND PLAIN WEAPONS", "ONLY MAKE IT [BOUNCE]"], SLIME_DEEP))}

    <!-- the geode -->
    <div class="abs" style="left:52px; top:248px; width:814px; height:448px; z-index:3; border:3px solid {SLIME_INK}; border-radius:6px; overflow:hidden;
         background:linear-gradient(#DDE6C6, #EEF0DC 70%);">
      <img src="{geo[0]}" style="position:absolute; left:14px; top:66px; width:572px;" />
      {at(16, 12, gk.cipher(["HALF OPEN GEODES OF [SLIME]", "WALK RIGHT IN"], SLIME_DEEP))}
      <div class="abs" style="left:600px; top:0; width:214px; height:448px; background:rgba(250,249,240,.88); border-left:2.4px solid {SLIME_INK};"></div>
      {at(614, 12, gk.cipher(["OUTSIDE IN"], SLIME_DEEP))}
      {at(614, 46, row(layer("mud", "MUD"), layer("packed_mud", "PACKED"), layer("muddy_mangrove_roots_side", "ROOTS"), gap=8))}
      {at(614, 128, row(layer("honey_block_side", "HONEY"), layer("honeycomb_block", "COMB"), gap=8))}
      {at(614, 210, row(layer("slime_block", "SLIME"), col(px(I["bud"], 34, f"border:2px solid {SLIME_INK};"), kw("BUDS", 12, SLIME_INK), num("4–14", 15, SLIME_INK), gap=1), gap=8))}
      {at(614, 292, row(kw("R", 15, SLIME_INK), num("7–9", 22, SLIME_INK), px(I["amethyst_block"], 22), vanilla("5–6"), gap=5))}
      {at(614, 330, row(px(I["stone"], 24), num("1:110", 20, SLIME_INK), gap=5))}
      {at(614, 362, row(px(I["lily_pad"], 24, "background:#6A7039; border-radius:3px;"), num("1:55", 20, SLIME_INK), px(I["amethyst_block"], 18), vanilla("1:24"), gap=5))}
      {at(614, 400, gk.cipher(["DEEP IN STONE OR IN SWAMPS"], SLIME_DEEP, scale=1))}
    </div>

    <!-- what hurts it -->
    {gk.card(52, 716, 330, 404, "WHAT HURTS", px(I["slime_ball"], 22), overflow=True, body=f'''
      <div class="abs" style="left:16px; top:54px; display:flex; flex-direction:column; gap:12px;">
        {row(crossed(px(I["iron_sword"], 30)), crossed(px(I["fist"], 14), 20), crossed(px(I["arrow"], 28)), num("0", 20), kw("≤1/S", 13), gap=10)}
        {row(px(I["iron_sword"], 30, "filter:drop-shadow(0 0 4px #C68CFF);"), px(I["enchanted_book"], 26), tick(), gap=10)}
        {row(px(I["flint_and_steel"], 28), px(jar("block/fire_0"), 26), tick(), gap=10)}
        {row(px(I["water"], 30), num("−2", 20), kw("WITHIN 4", 13), tick(), gap=8)}
        {row(px(jar("block/water_still"), 26), num("−½", 20), kw("/S", 13), tick(), gap=8)}
        {row(px(I["iron_sword"], 30), px(I["strength"], 24), tick(), tab(gems), gap=8)}</div>
      <div class="abs" style="left:16px; top:332px;">{gk.cipher(["FIRE MAGIC WATER", "ENCHANTMENTS AND [GEMS]"], SLIME_DEEP)}</div>''')}

    <!-- buds -->
    {gk.card(400, 716, 466, 176, "BUDDING SLIME", px(I["bud"], 22), alt=True, overflow=True, body=f'''
      <div class="abs" style="left:10px; top:46px;">{fig("ss_bud", 66)}</div>
      <div class="abs" style="left:94px; top:50px;">{row(px(I["steve"], 22, f"border:2px solid {SLIME_INK};"), num("28", 19, SLIME_INK), kw("NEAR", 13, SLIME_INK),
          crossed(px(I["iron_pickaxe"], 26)), kw("NO DROP", 13, SLIME_INK), gap=6)}</div>
      <div class="abs" style="left:94px; top:88px;">{row(cap, gap=4)}</div>
      <div class="abs" style="left:94px; top:128px;">{gk.cipher(["BREAK EVERY BUD TO STILL IT"], SLIME_DEEP)}</div>''')}

    <!-- merging -->
    {gk.card(400, 906, 466, 214, "MERGING", slime_face(22), overflow=True, body=f'''
      <div class="abs" style="left:14px; top:50px; display:flex; flex-direction:column; align-items:flex-start; gap:4px;">{merge}</div>
      <div class="abs" style="left:318px; top:50px; display:flex; flex-direction:column; gap:7px;">
        {row(num("4.1", 20, SLIME_INK), vanilla("2.04"), gap=4)}
        {row(px(I["clock_00"], 20), num("1m", 18, SLIME_INK), kw("OLD", 12, SLIME_INK), gap=4)}
        {row(num("1", 18, SLIME_INK), kw("IN", 12, SLIME_INK), num("48", 18, SLIME_INK), gap=4)}
        {row(num("+4", 18, SLIME_INK), px(I["heart"], 16), kw("×10", 13, SLIME_INK), gap=3)}</div>''')}
    """
    html = gk.spread("Spiders | Slime geodes", T, PAGES, left, right, NOTES)
    html = html.replace(".card-head.alt {", f".page:nth-of-type(2) .card-head {{ background:{SLIME_HEAD}; }}"
                        f" .page:nth-of-type(2) .card-head.alt {{ background:{SLIME_HEAD2}; }} .card-head.alt {{", 1)
    return html


def render_spiders_slimes_poster(out_png: Path = REPO / "build/posters/spiders_slimes_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_spiders_slimes_poster()
