#!/usr/bin/env python3
# dte:A3
"""Field guide spread: The Beginning (specs/field-guide.md "The Beginning"; specs/totems-artifacts/the-beginning.md;
pages from book.pages("beginning"), a corner title on the left page only, the right page unlabelled).

Seen first on the front old-book page (p.3), understood here. Not lore: it ties the dimensions together and is the
reason to gather every totem. The sanctuary is drawn from the mod's own layout (poses_beginning.layout), so it is the
one the game builds. True to BeginningIsles, BeginningSanctuaryBuilder, BeginningPatterns, BeginningTuning,
BeginningSky, BeginningGlimmers, EchoSpawner, TotemOfUnendingItem:
  left (unlocks on the first Beginning Gate entered): the plan from above on the white of the void (the octagonal quartz
             core, the 12 dark plinths three to a quadrant, the Heart Altar, the four lit rays, the bridges in floating
             pieces with the barrier gaps between them traced as a dashed deck you can't see, the south dissolving with no
             sign), each plinth the player fills tagged with the page of the totem it waits for (the book is the ring;
             vanilla's Undying on Soulfire's page), the Sifting statue already standing untagged with the spread's one
             note on it, two wild Glimmers glimpsed (sketched, unnamed), a numbered key in cipher, edge signs to the three
             linked worlds; the gates 5 wide, 14 runes and two plain keystones round a 3x3 opening; the double-back as
             pictures only: a world's dark gate, the world visited, its runes glowing at home, a copy carved there from its
             own stone; nothing there can be broken or built (a crossed pickaxe and block), a fall lands you in the middle.
  right (unlocks at Finality): the ring filled (twelve and the Keeper of Layers on the Heart Altar), the stub fading out;
             behind the north gate, broken steps climbing into a night sky that was white before (the fifth bridge, faint;
             the sky the real galaxy texture's north face, unexplained); the Totem of Unending whole; its two uses as
             pictures (a pocket gate for 30 s; from a hand or the hotbar, a killing blow leaves 1 heart, then 5 minutes
             of cooldown); a dropped one lost to lava (or the void, or time) stands on its pedestal again, "THERE IS
             ONLY ONE"; its price drawn plainly: Echoes, your own shape in a copy of your gem-socketed armour, pale as
             ghosts, 2 at most within 48 blocks, dropping 1-2 echo shards.
Never spelled out in plain English: the double-back, the fifth bridge, the sky's change, Unending's price.
Halves of links (LINKS), small tabs only: each plinth to the page of its totem (Totems; Undying on Soulfire), Overworld to
the weathered gates' page (overworld_pattern), the plaza seen from the side with the upside-down cairn under it, a tab to
the Endermen (cairn_inverted), the altar's key row to the cairn's offering (Endermen) and the grand vault pedestal (Relic
Vaults), the Chisel's ×14 to the rune panel (Relic Vaults), the Echoes' gems to Infused Gems.
"""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

from PIL import Image, ImageChops

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidekit as gk  # noqa: E402
from guidebook import Note  # noqa: E402
from guidekit import REPO  # noqa: E402

sys.path.insert(0, str(HERE / "model3d"))
import poses_beginning as pb  # noqa: E402
from tunic_creepers_drowned import crossed, jar  # noqa: E402
from tunic_front import engrave  # noqa: E402
from tunic_gems import _tint_gem_uri  # noqa: E402

PAGES = book.pages("beginning")
LINKS = {"sanctuary_seen_first": "front", "ring_plinths": "totems", "undying_plinth": "soulfire",
         "gate_runes": "relic_vaults", "echo_gems": "gems", "overworld_pattern": "gates", "cairn_inverted": "endermen",
         "heart_offering": "endermen", "grand_pedestal_plinth": "relic_vaults", "sift_spoke": "after"}
PROPOSED_LINKS: dict = {}
# Reworked Mobs' shared ghostly look on an Echo (specs/ghostly.md): pale blue-white, see-through, lit from within
GHOSTLY = "filter:grayscale(1) brightness(1.7) sepia(.2) hue-rotate(170deg) drop-shadow(0 0 6px #EAF4FF); opacity:.78;"
NOTES = [
    Note("who put this one here?", 150, 668,
         'specs/totems-artifacts/the-beginning.md "Sanctuary layout": the Sifting statue stands from the start',
         size=26, rotate=-9),
]

TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"

T = gk.Theme(
    ink="#1E282C", accent="#2B7A8C", deep=(26, 78, 102), head="#256D7E", head2="#7A5A9A", border="#224D59",
    card="#F9FBF9", paper="#EEF4F2",
    wash=("radial-gradient(ellipse 65% 48% at 24% 24%, rgba(120,202,216,.40), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 78% 76%, rgba(236,208,142,.36), transparent 70%),"
          " radial-gradient(ellipse 42% 32% at 72% 16%, rgba(182,226,232,.40), transparent 70%)"),
    trim="linear-gradient(to right,#256D7E,#D4A84A 50%,#256D7E)", corner="#96BCC4")

# BeginningSanctuaryBuilder.PLINTHS (x, z) and the page of the totem each waits for
PLINTHS = [("warding", 3, -8), ("keeping", 6, -6), ("gathering", 8, -3), ("fortification", 8, 3), ("growth", 6, 6),
           ("seeking", 3, 8), ("end", -6, 6), ("herding", -8, 3), ("clear_skies", -8, -3), ("north_wind", -6, -6),
           ("undying", -3, -8)]   # the Sifting plinth (-3, 8) has its statue from the start: no tab
# the plan's crop: blocks shown each side of the altar (the first two bridge pieces, two gaps, the dissolving south)
MAP_HALF = 27.0
TA_ENV = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/environment"


def ta(name: str) -> str:
    return gk.b64(TA_TEX / f"{name}.png")


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def font_css() -> str:
    data = base64.b64encode(TITLE_FONT.read_bytes()).decode("ascii")
    return ("<style>@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + data + ") format('truetype'); }"
            ".edge { position:absolute; z-index:9; background:#1E282C; color:#F2F6F4; font:900 15px Liberation Sans;"
            " letter-spacing:1px; padding:5px 9px; border-radius:3px; white-space:nowrap; }"
            ".keyn { display:inline-flex; width:28px; height:28px; border-radius:50%; background:#1E282C; color:#fff;"
            " font:900 17px Liberation Sans; align-items:center; justify-content:center; }</style>")


def page_tab(n, ink: str = T.ink, bg: str = "#fff") -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:{bg}; color:{T.ink};">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def map_crop() -> tuple[str, float]:
    """The plan cropped to MAP_HALF blocks round the altar's centre, and its pixels per block (the render's edges are
    the layout's own extent, poses_beginning.plan_extent)."""
    im = Image.open(gk.RENDERS / "bg_sanctuary_top.png").convert("RGBA")
    l, t, r, b = im.getbbox()
    x0, x1, z0, z1 = pb.plan_extent()
    ppb = (r - l) / (x1 - x0 + 1)
    cx, cy = l + (0.5 - x0) * ppb, t + (0.5 - z0) * ppb
    h = MAP_HALF * ppb
    return _uri(im.crop((round(cx - h), round(cy - h), round(cx + h), round(cy + h)))), ppb


def sprite(uri: str, w: int, extra: str = "") -> str:
    return f'<img class="px" src="{uri}" style="width:{w}px; {extra}" />'


def sweep(label: str, frac: float = 0.7, size: int = 46) -> str:
    """The item cooldown sweep (a darkened slot with the clock face cut away), with its time."""
    import math
    a = 2 * math.pi * frac
    x, y = 23 + 20 * math.sin(a), 23 - 20 * math.cos(a)
    large = 1 if frac > 0.5 else 0
    return (f'<span style="display:inline-flex; align-items:center; gap:8px;"><svg width="{size}" height="{size}" viewBox="0 0 46 46">'
            f'<rect x="2" y="2" width="42" height="42" fill="#8B8B8B" stroke="#373737" stroke-width="3"/>'
            f'<path d="M23,23 L23,3 A20,20 0 {large},1 {x:.1f},{y:.1f} Z" fill="#FFFFFF" opacity=".55"/></svg>'
            f'<span class="num">{label}</span></span>')


def gate_strip() -> str:
    """The double-back, pictures only: dark gate, the world, its runes at home, the copy carved there."""
    dark, lit, copy = (gk.render(n) for n in ("bg_gate_west_dark", "bg_gate_west_lit", "bg_gate_copy"))
    w = 190

    def g(r, left):
        return gk.img(r[0], left, 70, w)
    return f"""
      {g(dark, 18)}
      <div class="abs" style="left:214px; top:112px; display:flex; flex-direction:column; align-items:center; gap:4px;">
        {sprite(gk.item("ender_eye"), 40)}{gk.arrow(T.accent, 50)}</div>
      {g(lit, 270)}
      <div class="abs" style="left:466px; top:92px; display:flex; flex-direction:column; align-items:center; gap:4px;">
        {sprite(ta("chisel"), 40)}<span class="num" style="font-size:20px;">×14</span>{page_tab(book.pages("relic_vaults")[1])}{gk.arrow(T.accent, 50)}</div>
      {g(copy, 524)}
      <div class="abs" style="left:556px; top:252px;">{sprite(gk.item("ender_eye"), 26, "opacity:.9;")}</div>
      <div class="abs" style="left:720px; top:76px; width:60px; display:flex; flex-direction:column; gap:10px; align-items:center;">
        <span class="keyn" style="background:#2B7A8C;">5</span><span style="font:900 16px Liberation Sans;">×</span><span class="keyn" style="background:#2B7A8C;">5</span>
        <span class="num" style="font-size:20px;">3×3</span></div>"""


def left_page() -> str:
    uri, ppb = map_crop()
    size = 640
    s = size / (2 * MAP_HALF)
    mx, my = 139, 196

    def at(x, z):
        return mx + size / 2 + x * s, my + size / 2 + z * s
    tabs = []
    for name, x, z in PLINTHS:
        px, py = at(x * 1.55, z * 1.55)
        page = book.page("soulfire") if name == "undying" else book.page("totems")
        tabs.append(f'<div class="abs" style="left:{px - 18:.0f}px; top:{py - 11:.0f}px; z-index:8;">{page_tab(page, bg="#FFF8E6")}</div>')
    sx, sy = at(-3, 8)   # the Sifting statue, standing from the start: its own colours, no tab
    tabs.append(f'<div class="abs" style="left:{sx - 15:.0f}px; top:{sy - 19:.0f}px; z-index:8;">{sprite(ta("totem_of_sifting"), 30)}</div>')
    ax, ay = at(0, 0)
    key = gk.cipher(["ELEVEN FIRST"], T.deep)
    # the barrier gaps: a dashed deck where the bridge goes on unseen (each gap's run of cells, inside the crop)
    gaps, seen = [], set()
    cells = set(pb.bridge_gaps())
    for c in sorted(cells):
        if c in seen:
            continue
        run, todo = [], [c]
        while todo:
            q = todo.pop()
            if q in seen or q not in cells:
                continue
            seen.add(q)
            run.append(q)
            todo += [(q[0] + 1, q[1]), (q[0] - 1, q[1]), (q[0], q[1] + 1), (q[0], q[1] - 1)]
        x0, x1 = min(q[0] for q in run), max(q[0] for q in run) + 1
        z0, z1 = min(q[1] for q in run), max(q[1] for q in run) + 1
        if max(abs(x0), abs(x1), abs(z0), abs(z1)) > MAP_HALF:
            continue
        (l, t), (r, b) = at(x0 - 0.5, z0 - 0.5), at(x1 - 0.5, z1 - 0.5)
        gaps.append(f'<rect x="{l - mx:.1f}" y="{t - my:.1f}" width="{r - l:.1f}" height="{b - t:.1f}" fill="none" stroke="{T.border}"'
                    f' stroke-width="2" stroke-dasharray="6 5" opacity=".7"/>')
    glim = gk.sketch("bg_glimmer", seed=4, weight=3.2, line="#1E282C")[0]
    return f"""
    {font_css()}
    <div class="abs" style="left:56px; top:36px; z-index:9;">
      <div style="font:900 18px Liberation Sans; letter-spacing:4px; color:{T.head};">THE</div>
      <div style="font:400 66px Oranienbaum, Georgia, serif; letter-spacing:2px; line-height:0.95; color:{T.ink};">BEGINNING</div>
    </div>
    <div class="abs" style="left:{mx - 22}px; top:{my - 22}px; width:{size + 44}px; height:{size + 44}px; border:3px solid {T.border};
      border-radius:10px; background:radial-gradient(circle at 50% 50%, #F6FAF8 30%, #D6E6EA 80%); z-index:3;"></div>
    <img class="abs" src="{uri}" style="left:{mx}px; top:{my}px; width:{size}px; z-index:4;" />
    <svg class="abs" style="left:{mx}px; top:{my}px; z-index:5;" width="{size}" height="{size}" viewBox="0 0 {size} {size}">{''.join(gaps)}</svg>
    <img class="abs" src="{glim}" style="left:{at(4.6, 2.2)[0]:.0f}px; top:{at(4.6, 2.2)[1]:.0f}px; width:60px; z-index:7; transform:scaleX(-1);" />
    <img class="abs" src="{glim}" style="left:{at(-6.2, -2.6)[0]:.0f}px; top:{at(-6.2, -2.6)[1]:.0f}px; width:48px; z-index:7;" />
    {''.join(tabs)}
    <div class="abs" style="left:{ax + 26:.0f}px; top:{ay - 50:.0f}px; z-index:8;"><span class="keyn">1</span></div>
    <div class="abs" style="left:{at(2.0, -6.0)[0] - 14:.0f}px; top:{at(2.0, -6.0)[1] - 14:.0f}px; z-index:8;"><span class="keyn">2</span></div>
    <div class="abs" style="left:{mx + 8}px; top:{my + size - 118}px; z-index:9; background:{T.card}; border:2.4px solid {T.border};
      border-radius:8px; padding:4px 12px;">
      <div style="display:flex; align-items:center; gap:10px;">{crossed(sprite(gk.item("iron_pickaxe"), 30), 26)}{crossed(sprite(jar("block/cobblestone"), 26, f"border:1.5px solid {T.ink};"), 26)}{gk.cipher(["NOTHING HERE BREAKS"], T.deep)}</div>
      <div style="display:flex; align-items:center; gap:10px;">{gk.cipher(["FALL AND LAND IN THE MIDDLE"], T.deep)}</div>
    </div>
    <div class="edge" style="left:{mx + size / 2 - 58}px; top:{my - 36}px;">▲ OVERWORLD</div>
    <div class="abs" style="left:{mx + size / 2 + 96}px; top:{my - 31}px; z-index:9;">{page_tab(book.page("gates"))}</div>
    <div class="edge" style="left:{mx + size - 30}px; top:{my + size / 2 + 26}px;">NETHER ▶</div>
    <div class="edge" style="left:{mx - 40}px; top:{my + size / 2 + 26}px;">◀ THE END</div>
    <div class="abs" style="left:{mx + size - 250}px; top:{my + 18}px; z-index:9; background:{T.card}; border:2.4px solid {T.border};
      border-radius:8px; padding:6px 12px;">
      <div style="display:flex; align-items:center; gap:10px;"><span class="keyn">1</span>{key}{page_tab(book.pages("endermen")[1])}{page_tab(book.pages("relic_vaults")[1])}</div>
      <div style="display:flex; align-items:center; gap:10px;"><span class="keyn">2</span>{gk.cipher(["ONE EACH"], T.deep)}</div>
    </div>
    <img class="abs" src="{_uri(engrave(gk.RENDERS / "bg_plaza_side.png", width=150))}" style="left:474px; top:24px; width:128px; z-index:6; opacity:.85;" />
    <div class="abs" style="left:420px; top:118px; z-index:7;">{page_tab(book.pages("endermen")[0])}</div>
    <img class="abs" src="{_uri(engrave(gk.RENDERS / "bg_sanctuary_bird.png", width=190))}" style="left:640px; top:28px; width:190px; z-index:6; opacity:.85;" />
    <div class="abs" style="left:836px; top:120px; z-index:7;">{page_tab(book.page("front") + 1)}</div>
    {gk.card(56, 896, 806, 236, "EVERY DOOR HAS TWO SIDES", f'<img class="px" src="{ta("chisel")}" style="width:22px;" />', body=gate_strip())}
    """


def sky_glimpse(height: int = 240) -> str:
    """The top of the page in the sky after Finality: the galaxy texture's north face (-Z, where Finality lies; the warm
    core of the band), fading down into the white the sky was before. Nothing says so."""
    sky = Image.open(TA_ENV / "beginning_galaxy.png").convert("RGBA")
    f = sky.width // 3
    face = sky.crop((2 * f, f, 3 * f, 2 * f)).crop((0, 0, f, round(f * height / 918)))
    face = face.resize((918, height), Image.NEAREST)
    fade = Image.linear_gradient("L").resize((918, height)).transpose(Image.Transpose.FLIP_TOP_BOTTOM)
    fade = fade.point(lambda v: min(255, int(v * 1.5)))
    face.putalpha(fade)
    return f'<img class="abs" src="{_uri(face)}" style="left:0; top:0; width:918px; height:{height}px; z-index:2;" />'


def right_page() -> str:
    ring = Image.open(gk.RENDERS / "bg_ring_full.png").convert("RGBA")
    ring = ring.crop((0, 0, ring.width, int(ring.height * 0.74)))
    fade = Image.linear_gradient("L").resize((ring.width, ring.height // 5)).transpose(Image.Transpose.FLIP_TOP_BOTTOM)
    alpha = ring.getchannel("A")
    box = (0, ring.height - fade.height, ring.width, ring.height)
    alpha.paste(ImageChops.multiply(alpha.crop(box), fade), box[:2])
    ring.putalpha(alpha)   # the dissolving south stub fades out at the crop
    rw = 720
    rh = round(ring.height * rw / ring.width)
    echo = gk.render("fr_echo")
    statue = gk.render("bg_statue_unending")
    pocket = gk.render("bg_pocket")
    gems = "".join(sprite(_tint_gem_uri("infused_gem", c), 30) for c in ((124, 175, 198), (147, 36, 35), (31, 31, 161)))
    # the fifth bridge: steps rising north, some missing (Finality's bridge has barrier gaps on its level runs)
    steps = "".join(f'<rect x="{386 - i * 0.8:.1f}" y="{168 - i * 15}" width="{30 - i * 1.6:.0f}" height="12" fill="none"'
                    f' stroke="#DCE2FF" stroke-width="2" stroke-dasharray="5 4" opacity="{0.8 - i * 0.06:.2f}"/>'
                    for i in range(10) if i not in (3, 6, 7))
    return f"""
    {sky_glimpse()}
    <svg class="abs" style="left:66px; top:16px; z-index:6;" width="800" height="200" viewBox="0 0 800 200">{steps}
      </svg>
    <img class="abs" src="{_uri(ring)}" style="left:{459 - rw / 2:.0f}px; top:170px; width:{rw}px; z-index:4;" />
    <div class="abs" style="left:56px; top:236px; z-index:7;">{gk.cipher(["TWELVE AND ONE"], T.deep)}</div>

    {gk.card(56, 170 + rh + 20, 806, 1110 - (170 + rh + 20), "UNENDING", f'<img class="px" src="{ta("totem_of_unending")}" style="width:22px;" />', alt=True, body=f'''
      {gk.img(statue[0], 30, 52, 96)}
      <div class="abs" style="left:134px; top:86px;">{sprite(ta("totem_of_unending"), 62)}</div>
      <div class="abs" style="left:212px; top:56px; width:292px; height:150px; border-right:2px dashed {T.border};">
        {gk.img(pocket[0], 0, 10, 138)}
        <div class="abs" style="left:142px; top:30px; display:flex; flex-direction:column; gap:10px;">{gk.mouse(T)}<span style="white-space:nowrap;">{sweep("30 s", 0.6, size=38)}</span></div>
      </div>
      <div class="abs" style="left:522px; top:50px; display:flex; flex-direction:column; gap:7px;">
        <div style="display:flex; align-items:center; gap:10px;">{gk.heart_row(0, T.ink)}{gk.arrow(T.head2, 40)}{gk.heart_row(1, T.ink)}</div>
        <div style="display:flex; align-items:center; gap:10px;">{sprite(ta("totem_of_unending"), 34)}{sweep("5 min", 0.15, size=38)}</div>
        <div style="display:flex; align-items:center; gap:8px;">{sprite(jar("block/lava_still"), 30, f"border:1.5px solid {T.ink};")}{sprite(ta("totem_of_unending"), 28)}{gk.arrow(T.head2, 34)}<img src="{statue[0]}" style="width:34px;" /></div>
        <div style="margin-top:-6px;">{gk.cipher(["THERE IS ONLY ONE"], T.deep)}</div>
      </div>
      <div class="abs" style="left:18px; top:226px; right:18px; bottom:16px; background:#232C30; border:3px solid #7A5A9A; border-radius:8px;">
        <img class="abs" src="{echo[0]}" style="left:34px; top:7px; width:70px; z-index:4; {GHOSTLY}" />
        <img class="abs" src="{echo[0]}" style="left:628px; top:7px; width:70px; z-index:4; {GHOSTLY}" />
        <svg class="abs" style="left:150px; top:16px;" width="440" height="{1110 - (170 + rh + 20) - 280}" viewBox="0 0 440 200">
          <ellipse cx="220" cy="100" rx="200" ry="86" fill="none" stroke="#C9B6E4" stroke-width="2.4" stroke-dasharray="8 6"/></svg>
        <div class="abs" style="left:338px; top:60px;">{sprite(ta("totem_of_unending"), 56)}</div>
        <div class="abs" style="left:300px; top:20px; font:900 22px Liberation Sans; color:#E6DAF6;">48</div>
        <div class="abs" style="left:134px; top:20px; display:flex; flex-direction:column; align-items:center; gap:4px;">{gems}{page_tab(book.page("gems"), ink="#E6DAF6")}</div>
        <div class="abs" style="left:444px; top:110px; font:900 26px Liberation Sans; color:#E6DAF6;">×2</div>
        <div class="abs" style="left:506px; top:98px; height:48px; padding:0 10px; background:#8B8B8B; border:3px solid #373737;
          display:flex; align-items:center; gap:6px; font:900 20px Liberation Sans; color:#F2F6F4;">{sprite(gk.item("echo_shard"), 28)}<span>1–2</span></div>
      </div>''')}
    """


def build_html() -> str:
    return gk.spread("The Beginning", T, PAGES, left_page(), right_page(), NOTES)


def render_beginning_poster(out_png: Path = REPO / "build/posters/the_beginning_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_beginning_poster()
