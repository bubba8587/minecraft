#!/usr/bin/env python3
# dte:A3
"""Field guide spread: Creepers | Drowned, two creatures on one spread, each page wholly its own (specs/posters.md
"Field guides"; specs/field-guide.md: opens with bestiary cards, no banner, as TUNIC p.27 and p.39).

Creepers (left page), true to specs/creepers/ and CreeperTuning:
  pictures   a birch creeper peeking round a birch trunk at night (its middle 0.12 past the edge), tucked away when
             looked at (0.27 behind it); where a watcher appears (15-21 blocks out, outside 70 degrees of your view);
             a creeper carrying a dug grass block on its head and the 2-high pillar it builds, dents on the far side;
             the swelling hiss and a sneaking player who defuses it; biome skins from their own blocks (six of twelve and a "?");
  numbers    startle meter 100: a hit +40, a near miss +25, fast movement +8 a scan within 6, a chase at most 60,
             drains 5 a second; hiss 1.5 s, defused at 7 blocks, out of sight or by sneaking (back to 60); watch range 24 (vanilla
             16); 10 hearts;
  secrets    on open ground it builds its own cover; cave creepers stay by day.
Drowned (right page), true to specs/drowned/ and DrownedTuning:
  pictures   a beach in cross-section: lurking in water 2 deep, eyes just above the surface; stared at, sunk and
             crouched; the player held by the ankles and dragged backwards to deep water; a boat's hull pounded;
  numbers    30 hearts (vanilla 10), armour 6 (2); grip starts 50, full in 10 s; a hit loosens 6 + 3 x damage (axe
             x1.5: iron axe 49.5, iron sword 24, fist 9), Impaling +12, Knockback +10, Riptide frees; 8.5 / 12.7 /
             17.6 s to drown; up to 3 holders; lunge 4.5 blocks at a turned back; swims 0.16 (you 0.11, sprinting
             0.28); a boat breaks on the 4th blow, 3.75 s; a trident in 1 buried treasure chest in 10;
  secrets    while anyone stares at the water it never lunges.
Links (LINKS): Fortification's held totem and a blast (totems), a Blindness gem's hit
(gems), a blast's finds in stone (beacons_mining, not built: an arrow box).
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

PAGES = book.pages("creepers_drowned")
LINKS = {"fortification_blast": "totems", "blindness_creeper": "gems", "blast_finds": "beacons_mining"}

SKINS = REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures/entity/creeper/biome"
TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"
IG_TEX = REPO / "mods/bubbas_infused_gems/src/main/resources/assets/bubbas_infused_gems/textures/item"
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"

T = gk.Theme(
    ink="#1F2620", accent="#4E8A3A", deep=(44, 86, 40), head="#4A7A3C", head2="#6B5A3A", border="#26362A",
    card="#F8F7EF", paper="#EEEDE2",
    wash=("radial-gradient(ellipse 60% 45% at 24% 26%, rgba(178,206,160,.5), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 76% 74%, rgba(206,214,180,.45), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 72% 14%, rgba(150,190,150,.3), transparent 70%)"),
    trim="linear-gradient(to right,#3E6E34,#8A9A5A 50%,#2E6A8C)", corner="#9AAE98")
DEEP = T.deep
NIGHT = (190, 214, 236)
RED = "#B8342C"
SEA = "#2E6A8C"
SEA_DEEP = (30, 74, 110)
SEA_HEAD = "#3A6E92"
SEA_HEAD2 = "#2C5470"
GREY = "#7A8278"

NOTES = [
    gb.Note("where did that pillar come from??", 560, 560, size=27, rotate=-2.0,
            source='specs/creepers/pillars.md: on open ground it digs two surface blocks and stacks them into a 2-high '
                   'pillar, then peeks from behind it'),
    gb.Note("it never comes while<br>I'm looking...?", 1296, 300, size=27, rotate=-3.0,
            source='specs/drowned/mind.md SURGE "nobody is staring"; builder\'s choice 3 (WATCHED_BLOCKS_SURGE): '
                   'while anything stares at it, it won\'t surge at anyone'),
]


# ---------- images ----------

def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def jar(path: str, crop: tuple[int, int, int, int] | None = (0, 0, 16, 16)) -> str:
    im = vanilla_jar.open_image(f"textures/{path}.png").convert("RGBA")
    return _uri(im.crop(crop) if crop else im)


def face(skin: str) -> str:
    """A creeper's face: the head's front from its skin (UV 8..16, 8..16)."""
    im = (Image.open(SKINS / f"{skin}.png") if skin != "vanilla"
          else vanilla_jar.open_image("textures/entity/creeper/creeper.png")).convert("RGBA")
    return _uri(im.crop((8, 8, 16, 16)))


def gem(rgb: tuple[int, int, int]) -> str:
    """The Infused Gems sprite in an effect's jewel colour (GemColorSource: GemColors.jewel), with its outline."""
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


def blindness_jewel() -> tuple[int, int, int]:
    """GemColors.jewel of Blindness's potion colour 0x1F1F23: saturation and brightness moved toward 1 (0.55, 0.35)."""
    import colorsys
    h, s, v = colorsys.rgb_to_hsv(0x1F / 255, 0x1F / 255, 0x23 / 255)
    s = s if s < 0.08 else s + (1 - s) * 0.55
    v = v + (1 - v) * 0.35
    return tuple(round(c * 255) for c in colorsys.hsv_to_rgb(h, s, v))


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
    """A vanilla number beside ours, small and grey."""
    return f'<span style="font:700 17px Liberation Sans; color:{GREY};">({text})</span>'


def cross(size: int = 30, color: str = RED) -> str:
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 40 40"><path d="M8,8 L32,32 M32,8 L8,32" stroke="{color}" '
            f'stroke-width="6" stroke-linecap="round"/></svg>')


def crossed(inner: str, size: int = 30) -> str:
    return (f'<span style="position:relative; display:inline-block;">{inner}'
            f'<span style="position:absolute; left:50%; top:50%; transform:translate(-50%,-50%);">{cross(size)}</span></span>')


def eye(color: str = T.ink, size: int = 40, shut: bool = False) -> str:
    """The player's eye: open (looking), or shut (looking away)."""
    if shut:
        return (f'<svg width="{size}" height="{size * .6:.0f}" viewBox="0 0 40 24"><path d="M3,10 Q20,24 37,10" fill="none" stroke="{color}"'
                f' stroke-width="3.4" stroke-linecap="round"/><path d="M9,16 L6,21 M20,19 L20,24 M31,16 L34,21" stroke="{color}"'
                f' stroke-width="2.6" stroke-linecap="round"/></svg>')
    return (f'<svg width="{size}" height="{size * .6:.0f}" viewBox="0 0 40 24"><path d="M2,12 Q20,-4 38,12 Q20,28 2,12 Z" fill="#fff"'
            f' stroke="{color}" stroke-width="3"/><circle cx="20" cy="12" r="6" fill="{color}"/><circle cx="18" cy="10" r="1.8" fill="#fff"/></svg>')


def burst(size: int = 28) -> str:
    """A blast, as a pictogram: a star of points round a hot core."""
    import math
    pts = " ".join(f"{20 + (19 if i % 2 == 0 else 9) * math.cos(math.pi * i / 8):.1f},{20 + (19 if i % 2 == 0 else 9) * math.sin(math.pi * i / 8):.1f}"
                   for i in range(16))
    inner = " ".join(f"{20 + (11 if i % 2 == 0 else 5) * math.cos(math.pi * i / 8 + .2):.1f},{20 + (11 if i % 2 == 0 else 5) * math.sin(math.pi * i / 8 + .2):.1f}"
                     for i in range(16))
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 40 40"><polygon points="{pts}" fill="#E8742C" stroke="{T.ink}" stroke-width="2.4"'
            f' stroke-linejoin="round"/><polygon points="{inner}" fill="#FFD36A"/></svg>')


def arcs(color: str, size: int = 34) -> str:
    return gk.arcs(size, color)


def tab(n: int, ink: str = T.ink) -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:#fff; color:{T.ink};">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def arrow_box(word: str, page: int) -> str:
    """A black box with a cipher word and a page, pointing off the page (TUNIC's exits)."""
    return (f'<span style="display:inline-flex; align-items:center; gap:7px; height:30px; padding:0 22px 0 9px; background:#16141A;'
            f' clip-path:polygon(0 0, calc(100% - 14px) 0, 100% 50%, calc(100% - 14px) 100%, 0 100%);'
            f' font:900 17px Liberation Sans; color:#fff;">{gk._sga_img_tag(word, (255, 255, 255), scale=2, opacity=.95)}'
            f'p.{page}</span>')


def bestiary(name: str, text: str, left: float, top: float, width: float, height: float, head_color: str = T.ink) -> str:
    """A bestiary card (TUNIC p.27, p.39): the creature's name in heavy capitals, then the manual's dry typewriter line."""
    return (f'<div class="abs" style="left:{left}px; top:{top}px; width:{width}px; height:{height}px; z-index:5; background:{T.card};'
            f' border:3px solid {T.border}; box-shadow:5px 5px 0 rgba(30,38,32,.18); padding:16px 20px;">'
            f'<div style="font:900 34px Liberation Sans; letter-spacing:1.5px; color:{head_color}; margin-bottom:8px;">{name}</div>'
            f'<div style="font-family:\'Courier 10 Pitch\',\'Liberation Mono\',monospace; font-size:21px; line-height:1.32; color:{T.ink};'
            f' width:{width - 150}px;">{text}</div></div>')


def chip(inner: str, left: float, top: float, w: float) -> str:
    return (f'<div class="abs" style="left:{left}px; top:{top}px; width:{w}px; height:50px; display:flex; align-items:center;'
            f' justify-content:center; gap:8px; background:{T.card}; border:2.6px solid {T.border}; border-radius:10px; z-index:5;">'
            f'{inner}</div>')


def heart(n: int) -> str:
    return row(px(jar("gui/sprites/hud/heart/full", None), 24), num(f"×{n}"), gap=6)


# ---------- creeper diagrams ----------

def spawn_ring(w: int = 250) -> str:
    """Where a watcher appears, seen from above: 15-21 blocks out, outside 70 degrees of where you look."""
    import math
    c = w / 2
    k = (w / 2 - 8) / 21
    r0, r1 = 15 * k, 21 * k

    def arc(a0, a1, r):
        x0, y0 = c + r * math.sin(math.radians(a0)), c - r * math.cos(math.radians(a0))
        x1, y1 = c + r * math.sin(math.radians(a1)), c - r * math.cos(math.radians(a1))
        large = 1 if (a1 - a0) % 360 > 180 else 0
        return x0, y0, x1, y1, large

    a = arc(70, 290, r1)
    b = arc(290, 70, r0)
    band = (f'<path d="M{a[0]:.1f},{a[1]:.1f} A{r1:.1f},{r1:.1f} 0 {a[4]},1 {a[2]:.1f},{a[3]:.1f} '
            f'L{c + r0 * math.sin(math.radians(290)):.1f},{c - r0 * math.cos(math.radians(290)):.1f} '
            f'A{r0:.1f},{r0:.1f} 0 {a[4]},0 {c + r0 * math.sin(math.radians(70)):.1f},{c - r0 * math.cos(math.radians(70)):.1f} Z"'
            f' fill="rgba(150,210,120,.42)" stroke="{"#CFE6C0"}" stroke-width="2"/>')
    cone = (f'<path d="M{c},{c} L{c + r1 * 1.08 * math.sin(math.radians(-70)):.1f},{c - r1 * 1.08 * math.cos(math.radians(-70)):.1f} '
            f'A{r1 * 1.08:.1f},{r1 * 1.08:.1f} 0 0,1 {c + r1 * 1.08 * math.sin(math.radians(70)):.1f},{c - r1 * 1.08 * math.cos(math.radians(70)):.1f} Z"'
            f' fill="rgba(255,240,170,.18)" stroke="#F1E3A0" stroke-width="2" stroke-dasharray="6,5"/>')
    lab = lambda d, y: (f'<text x="{c + 6}" y="{y:.1f}" font-family="Liberation Sans" font-weight="900" font-size="17" fill="#EAF2E0">{d}</text>')  # noqa: E731
    return (f'<svg width="{w}" height="{w}" viewBox="0 0 {w} {w}" style="overflow:visible">{cone}{band}'
            f'<line x1="{c}" y1="{c}" x2="{c}" y2="{c + r1:.1f}" stroke="#EAF2E0" stroke-width="2"/>'
            f'<line x1="{c - 8}" y1="{c + r0:.1f}" x2="{c + 8}" y2="{c + r0:.1f}" stroke="#EAF2E0" stroke-width="2.4"/>'
            f'<line x1="{c - 8}" y1="{c + r1:.1f}" x2="{c + 8}" y2="{c + r1:.1f}" stroke="#EAF2E0" stroke-width="2.4"/>'
            f'{lab(15, c + r0 - 4)}{lab(21, c + r1 - 4)}'
            f'<text x="{c}" y="{c - r1 * 1.08 - 6:.1f}" text-anchor="middle" font-family="Liberation Sans" font-weight="900" font-size="17" fill="#F1E3A0">70°</text>'
            f'<circle cx="{c}" cy="{c}" r="7" fill="#F1E3A0" stroke="#111" stroke-width="2"/></svg>')


def startle_meter(h: int = 300) -> str:
    """The startle meter: 0-100, a full one hisses, defusing drops it to 60; chasing alone stops at 60."""
    w = 44
    y = lambda v: 12 + h - v / 100 * h  # noqa: E731
    notches = "".join(f'<line x1="2" y1="{y(v):.1f}" x2="{8 if v % 20 else 14}" y2="{y(v):.1f}" stroke="{T.ink}" stroke-width="1.6"/>'
                      for v in range(5, 100, 5))
    lab = lambda v, text, color: (f'<line x1="2" y1="{y(v):.1f}" x2="{w + 12}" y2="{y(v):.1f}" stroke="{color}" stroke-width="3"/>'  # noqa: E731
                                  f'<text x="{w + 16}" y="{y(v) + 8:.1f}" font-family="Liberation Sans" font-weight="900" font-size="24" fill="{color}">{text}</text>')
    return (f'<svg width="{w + 70}" height="{h + 26}" style="overflow:visible">'
            f'<defs><linearGradient id="startle" x1="0" y1="1" x2="0" y2="0"><stop offset="0" stop-color="#E8C8B8"/>'
            f'<stop offset="1" stop-color="{RED}"/></linearGradient></defs>'
            f'<rect x="2" y="12" width="{w}" height="{h}" rx="6" fill="url(#startle)" stroke="{T.ink}" stroke-width="3"/>{notches}'
            f'{lab(100, "100", RED)}{lab(60, "60", T.ink)}'
            f'<text x="{w + 16}" y="{y(0) + 4:.1f}" font-family="Liberation Sans" font-weight="900" font-size="20" fill="{T.ink}">0</text></svg>')


def skins_grid(I: dict) -> str:
    """Some creepers' coats from their birthplaces (the palette block, then the face recoloured from it): six of the
    twelve, and a "?" for the rest ("Leave things missing")."""
    pairs = [("oak", "block/oak_log"), ("birch", "block/birch_log"), ("jungle", "block/jungle_log"),
             ("sand", "block/sand"), ("snow", "block/snow"), ("stone", "block/stone")]
    cells = "".join(col(px(jar(b), 34, f"border:2px solid {T.ink};"), px(face(s), 34, f"border:2px solid {T.ink};"), gap=3)
                    for s, b in pairs)
    unknown = (f'<span style="display:inline-flex; width:34px; height:34px; border:2px dashed {T.ink}; opacity:.6;'
               f' align-items:center; justify-content:center; font:900 22px Liberation Sans; color:{T.ink};">?</span>')
    cells += col(unknown, unknown, gap=3)
    return f'<div style="display:grid; grid-template-columns:repeat(7, 40px); column-gap:8px;">{cells}</div>'


# ---------- drowned diagrams ----------

def grip_bar(w: int = 300, start: float = 50, color: str = "#4C9ADC") -> str:
    """The grip: 0-100 in 20 notches, a grab starting it at 50."""
    h = 20
    fill = w * start / 100
    notches = "".join(f'<line x1="{w * i / 20:.1f}" y1="3" x2="{w * i / 20:.1f}" y2="{h - 3}" stroke="#1A2A38" stroke-width="1.6" opacity=".7"/>'
                      for i in range(1, 20))
    return (f'<svg width="{w + 4}" height="{h + 4}"><rect x="2" y="2" width="{w}" height="{h}" rx="3" fill="#D8E2EA" stroke="#16222C" stroke-width="2.6"/>'
            f'<rect x="2" y="2" width="{fill:.1f}" height="{h}" rx="3" fill="{color}"/>{notches}'
            f'<rect x="2" y="2" width="{w}" height="{h}" rx="3" fill="none" stroke="#16222C" stroke-width="2.6"/></svg>')


# ---------- pages ----------

def build_html() -> str:
    I = {
        "sword": gk.item("iron_sword"), "axe": gk.item("iron_axe"), "snowball": gk.item("snowball"), "arrow": gk.item("arrow"),
        "bow": gk.item("bow"), "gunpowder": gk.item("gunpowder"), "flint": gk.item("flint_and_steel"), "clock": gk.item("clock_00"),
        "trident": gk.item("trident"), "boat": gk.item("oak_boat"), "heart_sea": gk.item("heart_of_the_sea"), "book": gk.item("enchanted_book"),
        "iron_chest": gk.item("iron_chestplate"), "diamond_chest": gk.item("diamond_chestplate"), "map": gk.item("filled_map"),
        "nugget": gk.item("iron_nugget"), "lapis": gk.item("lapis_lazuli"), "emerald": gk.item("emerald"),
        "speed": jar("mob_effect/speed", None), "blind": jar("mob_effect/blindness", None), "bubble": jar("particle/bubble", None),
        "boom": jar("particle/explosion_0", None), "stone": jar("block/stone"), "deepslate": jar("block/deepslate"),
        "armor": jar("gui/sprites/hud/armor_full", None), "heart": jar("gui/sprites/hud/heart/full", None),
        "fortify": gk.b64(TA_TEX / "totem_of_fortification.png"), "blind_gem": gem(blindness_jewel()),
        "drowned_face": jar("entity/zombie/drowned", (8, 8, 16, 16)), "steve_face": jar("entity/player/wide/steve", (8, 8, 16, 16)),
        "fist": jar("entity/player/wide/steve", (44, 20, 48, 32)),
    }
    chest = gk.block("chest")
    arrow = gk.arrow(T.accent, 40)
    arrow_s = gk.arrow(SEA, 40)
    pale = lambda lines: gk.cipher(lines, NIGHT)  # noqa: E731
    boom = burst
    dim = "filter:brightness(.8) saturate(.9);"

    def window(name: str, w: float, h: float, scale: float, x0: float, y0: float, extra: str = "") -> str:
        """A window onto a render: the full-size render's (x0, y0) at its top left, drawn at scale."""
        uri, (rw, _) = gk.render(name)
        return (f'<div style="position:relative; width:{w}px; height:{h}px; overflow:hidden;">'
                f'<img src="{uri}" style="position:absolute; left:{-x0 * scale:.0f}px; top:{-y0 * scale:.0f}px; width:{rw * scale:.0f}px; {extra}" /></div>')

    stars = "".join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="#DDE6F0" opacity=".7"/>' for x, y, r in (
        (300, 130, 1.4), (330, 70, 1.2), (470, 150, 1.2), (600, 70, 1.1), (640, 140, 1.3), (690, 26, 1.5), (780, 120, 1.2),
        (500, 100, 1), (560, 40, 1.2), (250, 34, 1.2)))

    # ----- left page: creepers -----
    left = f"""
    {bestiary("CREEPER", "Nervous watcher that peeks from behind cover. Ducks out of sight when looked at.", 52, 40, 470, 186, "#3E6A30")}
    {at(392, 22, fig("cd_creeper", 112), z=7)}
    {chip(heart(10), 560, 44, 150)}
    {chip(row(eye(T.ink, 34), num("24"), vanilla("16"), gap=6), 720, 44, 146)}
    {chip(row(arcs(RED, 30), num("1.5s"), gap=4), 560, 106, 150)}
    {chip(row(px(I["flint"], 30), gk.arrow(T.accent, 30), boom(26), gap=6), 720, 106, 146)}
    {at(562, 172, gk.cipher(["IT WATCHES YOU WITHIN [24]", "[FLINT AND STEEL] LIGHTS IT"], DEEP))}

    <!-- night: the peek, where a watcher appears, peekaboo -->
    <div class="abs" style="left:52px; top:248px; width:814px; height:300px; z-index:3; border:3px solid {T.border}; border-radius:6px; overflow:hidden;
         background:radial-gradient(ellipse 70% 60% at 60% 30%, #23364E, #0E1724 75%);">
      <svg class="abs" style="left:0; top:0;" width="814" height="318">{stars}</svg>
      {at(-6, 0, window("cd_peek", 300, 300, .44, 240, 620, dim), z=4)}
      {at(300, 16, pale(["AT NIGHT IT WATCHES", "FROM BEHIND COVER"]))}
      {at(316, 96, spawn_ring(184))}
      {at(560, 16, pale(["LOOK AT IT: IT HIDES", "LOOK AWAY: IT PEEKS"]))}
      {at(546, 112, window("cd_hidden", 110, 186, .26, 300, 600, "filter:brightness(.85);"))}
      {at(680, 112, window("cd_peek", 110, 186, .26, 300, 600, "filter:brightness(.85);"))}
      {at(560, 84, eye("#F1E3A0", 42))}
      {at(694, 88, eye("#F1E3A0", 42, shut=True))}
      {at(646, 200, gk.arrow("#F1E3A0", 32))}
    </div>

    <!-- startle meter -->
    {gk.card(52, 590, 418, 530, "STARTLE", px(I["gunpowder"], 22), overflow=True, body=f'''
      <div class="abs" style="left:14px; top:58px;">{startle_meter(270)}</div>
      <div class="abs" style="left:140px; top:58px; display:flex; flex-direction:column; gap:12px;">
        {row(px(I["sword"], 32), num("+40", 22), kw("×3", 15), gk.arrow(T.ink, 24), boom(22), gap=7)}
        {row(px(I["snowball"], 30), num("+25", 22), kw("×4", 15), gk.arrow(T.ink, 24), boom(22), gap=7)}
        {row(px(I["speed"], 28, "background:#1E2630; padding:3px; border-radius:4px;"), num("+8", 22), kw("WITHIN 6", 14), gap=7)}
        {row(px(I["steve_face"], 26, f"border:2px solid {T.ink};"), gk.arrow(T.ink, 28), px(face("plains"), 26, f"border:2px solid {T.ink};"), num("≤60", 22), gap=6)}
        {row(px(I["clock"], 30), num("−5/s", 22), gap=7)}
      </div>
      <div class="abs" style="left:140px; top:286px;">{gk.cipher(["HITS, NEAR MISSES,", "SPEED AND CHASES"], DEEP)}</div>
      <div class="abs" style="left:10px; top:362px; width:396px; height:2px; background:{T.border}; opacity:.35;"></div>
      <div class="abs" style="left:14px; top:374px;">{gk.cipher(["FULL IT HISSES", "SNEAK OR STEP BACK"], DEEP)}</div>
      <div class="abs" style="left:24px; top:440px;">{fig("cd_hiss", 40)}</div>
      <div class="abs" style="left:70px; top:446px;">{arcs(RED, 28)}</div>
      <div class="abs" style="left:116px; top:430px;">{fig("cd_sneak", 44)}</div>
      <div class="abs" style="left:172px; top:448px;">{row(kw("OR", 14), num("7+", 22), kw("· A WALL", 14), gk.arrow(T.ink, 24), num("60", 22), gap=6)}</div>
      <div class="abs" style="left:250px; top:374px;">{row(px(I["blind_gem"], 30), gk.arrow(T.ink, 22), px(I["blind"], 24, "background:#1E2630; padding:2px; border-radius:4px;"), tab(book.page("gems")), gap=5)}</div>
      <div class="abs" style="left:250px; top:410px;">{row(num("↓", 20), arcs(RED, 20), cross(18), gap=5)}</div>''')}

    <!-- open ground: its own cover -->
    {gk.card(490, 590, 376, 254, "NO COVER", px(jar("block/grass_block_side"), 22), overflow=True, body=f'''
      <div class="abs" style="left:12px; top:52px;">{fig("cd_carry", 66)}</div>
      <div class="abs" style="left:80px; top:118px;">{arrow}</div>
      <div class="abs" style="left:132px; top:64px;">{fig("cd_pillar", 206)}</div>
      <div class="abs" style="left:14px; top:212px;">{gk.cipher(["IN THE OPEN IT BUILDS COVER"], DEEP)}</div>''')}

    <!-- coats -->
    {gk.card(490, 858, 376, 152, "COATS", px(face("birch"), 22), alt=True, body=f'''
      <div class="abs" style="left:14px; top:50px; transform:scale(.62); transform-origin:left top;">{skins_grid(I)}</div>
      <div class="abs" style="left:14px; top:98px;">{gk.cipher(["IT WEARS ITS BIRTHPLACE", "IN CAVES [STONE] BY DAY TOO"], DEEP)}</div>''')}

    <!-- blast: link halves -->
    {gk.card(490, 1022, 376, 98, "BLAST", boom(16), alt=True, body=f'''
      <div class="abs" style="left:14px; top:48px;">{row(px(I["fortify"], 34), boom(24), px(jar("block/grass_block_side"), 26), num("✓", 22, "#3C8A4A"), tab(book.page("totems")), gap=5)}</div>
      <div class="abs" style="left:196px; top:50px;">{row(px(I["stone"], 26), boom(22), arrow_box("FINDS", book.pages("beacons_mining")[1]), gap=4)}</div>''')}
    """

    # ----- right page: drowned -----
    sea_wash = ("radial-gradient(ellipse 60% 45% at 26% 24%, rgba(160,196,214,.55), transparent 70%),"
                " radial-gradient(ellipse 55% 50% at 76% 76%, rgba(180,204,222,.5), transparent 70%), #EAEEEC")
    lurk = gk.render("cd_lurk")
    ls = 560 / lurk[1][0]
    right = f"""
    <div class="abs" style="left:0; top:0; width:918px; height:1172px; z-index:0; background:{sea_wash};"></div>
    {bestiary("DROWNED", "Patient corpse that waits in shallow water. Drags you under by the ankles.", 52, 40, 470, 186, SEA_HEAD2)}
    {at(392, 26, fig("cd_drowned", 150), z=7)}
    {chip(row(heart(30), vanilla("10"), gap=6), 560, 44, 150)}
    {chip(row(px(I["armor"], 24), num("6"), vanilla("2"), gap=6), 720, 44, 146)}
    {chip(row(crossed(px(I["trident"], 34), 30), gap=6), 560, 106, 150)}
    {chip(row(px(chest[0], 30), px(I["trident"], 28), num("1:10", 20), gap=5), 720, 106, 146)}
    {at(562, 172, gk.cipher(["IT NEVER THROWS ONE", "[BURIED TREASURE] HAS SOME"], SEA_DEEP))}

    <!-- the shallows, in section -->
    <div class="abs" style="left:52px; top:248px; width:814px; height:372px; z-index:3; border:3px solid #1E3444; border-radius:6px; overflow:hidden;
         background:linear-gradient(#F4E6C2, #DDEAF0 60%);">
      <img src="{lurk[0]}" style="position:absolute; left:-4px; top:36px; width:560px;" />
      <svg class="abs" style="left:0; top:0; z-index:5;" width="560" height="372">
        <defs><marker id="lunge" markerWidth="9" markerHeight="9" refX="5" refY="4.5" orient="auto"><path d="M0,0 L9,4.5 L0,9 z" fill="#B8342C"/></marker></defs>
        <path d="M{730 * ls:.0f},{36 + 250 * ls:.0f} Q{580 * ls:.0f},{36 + 40 * ls:.0f} {425 * ls:.0f},{36 + 140 * ls:.0f}" fill="none" stroke="#B8342C"
              stroke-width="3.4" stroke-dasharray="9,6" marker-end="url(#lunge)"/>
        <text x="{560 * ls:.0f}" y="{36 + 70 * ls:.0f}" font-family="Liberation Sans" font-weight="900" font-size="24" fill="#B8342C" stroke="#F4E6C2" stroke-width="4" paint-order="stroke">4.5</text>
        <path d="M{900 * ls:.0f},{36 + 292 * ls:.0f} l10,0 l0,{250 * ls:.0f} l-10,0" fill="none" stroke="#14303F" stroke-width="3"/>
        <text x="{900 * ls + 16:.0f}" y="{36 + 425 * ls:.0f}" font-family="Liberation Sans" font-weight="900" font-size="26" fill="#14303F">2</text>
      </svg>
      <div class="abs" style="left:0; top:298px; width:560px; height:74px; z-index:6; background:rgba(20,40,54,.82);"></div>
      {at(16, 304, gk.cipher(["IT WAITS IN WATER TWO DEEP", "TURN YOUR BACK AND IT LUNGES"], (236, 240, 228)), z=7)}
      <div class="abs" style="left:574px; top:12px; width:226px; height:220px; overflow:hidden; border:2.6px solid #1E3444; border-radius:4px; background:#F4EEDC;">
        {window("cd_sunk", 226, 220, .62, 560, 210)}</div>
      {at(586, 22, eye(T.ink, 42), z=8)}
      {at(578, 244, gk.cipher(["STARE AND IT SINKS"], SEA_DEEP))}
      {at(578, 282, row(num("&gt;100°", 22), kw("BACK TURNED", 14), gap=8))}
      {at(578, 322, row(px(I["clock"], 28), kw("DAY AND NIGHT", 14), gap=8))}
    </div>

    <!-- the grip -->
    {gk.card(52, 644, 470, 476, "GRIP", px(I["drowned_face"], 22), overflow=True, body=f'''
      <div class="abs" style="left:8px; top:50px; border:2.4px solid #1E3444; border-radius:4px; overflow:hidden;">{window("cd_drag", 178, 290, .43, 524, 170)}</div>
      <div class="abs" style="left:96px; top:308px; z-index:8;">{gk.arrow("#F4F0E0", 70)}</div>
      <div class="abs" style="left:196px; top:54px;">{gk.cipher(["HELD BY THE ANKLES", "DRAGGED DEEPER"], SEA_DEEP)}</div>
      <div class="abs" style="left:196px; top:124px;">{grip_bar(252)}</div>
      <div class="abs" style="left:196px; top:150px; width:258px; display:flex; justify-content:space-between;">{kw("50")}{kw("10s → 100", 15)}</div>
      <div class="abs" style="left:196px; top:184px; display:flex; flex-direction:column; gap:9px;">
        {row(px(I["axe"], 30), num("−49.5", 21), px(I["sword"], 30), num("−24", 21), kw("FIST", 14), num("−9", 21), gap=6)}
        {row(px(I["book"], 26), kw("IMPALING", 14), num("+12", 20), kw("KNOCKBACK", 14), num("+10", 20), gap=5)}
        {row(px(I["trident"], 28), px(I["book"], 24), kw("RIPTIDE", 14), gk.arrow(SEA, 24), kw("FREE", 14), gap=6)}</div>
      <div class="abs" style="left:14px; top:352px; display:flex; gap:18px; align-items:center;">
        {row(px(I["steve_face"], 26, "border:2px solid #16222C;"), num("8.5s", 21), gap=5)}
        {row(px(I["iron_chest"], 28), num("12.7s", 21), gap=5)}
        {row(px(I["diamond_chest"], 28), num("17.6s", 21), gap=5)}
        {row(px(I["drowned_face"], 22, "border:2px solid #16222C;"), num("×3", 21), gap=4)}</div>
      <div class="abs" style="left:14px; top:398px;">{gk.cipher(["HIT IT HARD AND FAST TO BREAK FREE"], SEA_DEEP)}</div>''')}

    <!-- at sea -->
    {gk.card(542, 644, 324, 476, "AT SEA", px(I["boat"], 22), alt=True, overflow=True, body=f'''
      <div class="abs" style="left:10px; top:48px;">{window("cd_boat", 300, 250, .33, 120, 0)}</div>
      <div class="abs" style="left:16px; top:306px;">{row(px(I["boat"], 34), kw("×4", 16), arrow_s, crossed(px(I["boat"], 34), 26), num("3.75s", 21), gap=6)}</div>
      <div class="abs" style="left:16px; top:354px;">{row(px(I["drowned_face"], 24, "border:2px solid #16222C;"), num("0.16", 21),
          px(I["steve_face"], 24, "border:2px solid #16222C;"), num("0.11", 21), px(I["speed"], 22, "background:#1E2630; padding:2px; border-radius:4px;"), num("0.28", 21), gap=6)}</div>
      <div class="abs" style="left:16px; top:400px;">{gk.cipher(["IT HUNTS SWIMMERS", "AND POUNDS ON HULLS"], SEA_DEEP)}</div>''')}
    """
    html = gk.spread("Creepers | Drowned", T, PAGES, left, right, NOTES)
    html = html.replace(".card-head.alt {", f".page:nth-of-type(2) .card-head {{ background:{SEA_HEAD}; }} .card-head.alt {{", 1)
    return html


def render_creepers_drowned_poster(out_png: Path = REPO / "build/posters/creepers_drowned_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_creepers_drowned_poster()
