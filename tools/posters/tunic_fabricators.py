#!/usr/bin/env python3
# dte:A3
"""Field guide spread: the Ancient Fabricators (specs/posters.md "Field guides", specs/field-guide.md: the Deep Dark
chapter's one spread, opening on a dark splash with a pale title laid straight on it), built with guidekit.

Every picture is the real build: FactoryDesign.design(1000, zombie) dumped from the mod's own class and drawn block
for block (model3d/poses_fabricators.py), lit by its own light sources. True to specs/mob-factory/ and FabricatorTuning:
  splash     what you see first: the warped growth on the roof, its one long dripper over the pad, a limp zombie on
             the pad mid-count (5 of 8 timer lamps lit, in their order), the zombie face wall in the dark, the paired
             beacons' beam, the Warden at its office window;
  the cycle  rest (a 1 in 60 chance each second), the drop (about 7 blocks, limp), the count (8 lamps, 2 s each), the
             lift (Levitation), sent at least 16 up and within 96 sideways to dark ground, awake 2 s later (about 77 s
             a mob); Mining Fatigue and Slowness from its beacon, 90 blocks sideways;
  secrets    (late page, the build cut open) the hidden spawner over the dripper's root (break it: stopped for good,
             the limp wake); the intake room above it, up twisting vines; one wrong chiseled tile over the reject
             vault; three office chests (two of their finds and two
             blanks: "Leave things missing") and the jukebox looping disc 13; three chests buried to their lids; a powered
             lodestone stops the sending and the limp pile up, 12 at most; step on the pad and ride up; the Warden
             wakes when you reach for the machine unsneaking (6 of the spawner, 5 and 4 of the beacons) and never
             digs away, it goes back to its window.
  links      proposed (PROPOSED_LINKS): the Fabricator's beacon gem, a Mining Fatigue gem that counts as a Fabricator
             Heart and works in any beacon (beacons_mining p.42); office chests hold relic map shreds (odds left out)
             (relic_vaults); expert cartographers sell the map for 20 emeralds and a compass (camps); a Totem of
             Warding over the drop point stops the drops (totems).
"""
from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(HERE / "model3d"))

import book  # noqa: E402
import guidebook as gb  # noqa: E402
import guidekit as gk  # noqa: E402
import vanilla_jar  # noqa: E402
from tunic_wither_captain import page_tab, tex, sprite, cross  # noqa: E402
from tunic_beacons_mining import gem, jewel  # noqa: E402

PAGES = book.pages("fabricators")
LINKS = {"fabricator_pair": "beacons_mining", "fabricator_shreds": "relic_vaults", "fabricator_map": "camps"}
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"
TA = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"

NOTES = [
    gb.Note("why doesn't it<br>hear the music?", 700, 440, size=29, rotate=-4.0, dark=True,
            source='specs/mob-factory/running.md "The Warden": Wardens don\'t hear a Fabricator office\'s jukebox '
                   '(WardenJukeboxMixin); the office jukebox loops disc 13 (design.md "The office")'),
]

SCULK = "#3FC6C0"
THEME = gk.Theme(
    ink="#16202A", accent=SCULK, deep=(22, 84, 92), head="#1E6A72", head2="#4A3C6C", border="#0A0E14",
    card="#D4DCD6", paper="#0E1218",
    wash=("radial-gradient(ellipse 60% 40% at 50% 30%, rgba(40,150,150,.16), transparent 70%),"
          " radial-gradient(ellipse 50% 50% at 30% 85%, rgba(90,60,150,.18), transparent 70%)"),
    trim="linear-gradient(to right,#1E6A72,#4A3C6C 50%,#1E6A72)", corner="#2E5E66", dark=True)
DEEP = THEME.deep
DUSK = (74, 56, 120)
LIGHT = (150, 226, 222)
PALE = (214, 236, 230)


def jar(path: str, crop=(0, 0, 16, 16)) -> str:
    import base64
    import io
    im = vanilla_jar.open_image(f"textures/{path}.png").convert("RGBA")
    if crop:
        im = im.crop(crop)
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def row(*items: str, gap: int = 8) -> str:
    return f'<div style="display:flex; align-items:center; gap:{gap}px;">{"".join(items)}</div>'


def col(*items: str, gap: int = 4) -> str:
    return f'<div style="display:flex; flex-direction:column; align-items:center; gap:{gap}px;">{"".join(items)}</div>'


def num(text: str, size: int = 22, color: str = "#E6F2EE") -> str:
    return f'<span style="font:900 {size}px Liberation Sans; color:{color}; white-space:nowrap;">{text}</span>'


def font_css() -> str:
    import base64
    data = base64.b64encode(TITLE_FONT.read_bytes()).decode("ascii")
    return ("<style>@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + data + ") format('truetype'); }"
            ".splash { position:absolute; z-index:7; font-family:'Oranienbaum',serif; font-size:104px; line-height:.9;"
            " letter-spacing:2px; color:#D6ECE6; white-space:nowrap; text-shadow:0 0 18px rgba(0,0,0,.8); }"
            ".plate { position:absolute; z-index:8; background:rgba(8,12,18,.82); border:2.4px solid #2E5E66; border-radius:8px; }"
            "</style>")


def lamp_ring(lit: int, cell: int = 15) -> str:
    """The timer ring round the lodestone, lit clockwise from the back as the count runs (FactoryDesign.timerLamps)."""
    on, off = jar("block/redstone_lamp_on"), jar("block/redstone_lamp")
    lode, cry, rein = jar("block/lodestone_top"), jar("block/crying_obsidian"), jar("block/reinforced_deepslate_top")
    order = [(2, 0), (4, 0), (4, 2), (4, 4), (2, 4), (0, 4), (0, 2), (0, 0)]
    cells = {}
    for x in range(5):
        for y in range(5):
            cells[(x, y)] = rein
    for x in range(1, 4):
        for y in range(1, 4):
            cells[(x, y)] = cry
    cells[(2, 2)] = lode
    for i, p in enumerate(order):
        cells[p] = on if i < lit else off
    tiles = "".join(f'<img class="px" src="{u}" style="position:absolute; left:{x * cell}px; top:{y * cell}px; width:{cell}px;" />'
                    for (x, y), u in cells.items())
    return f'<span style="position:relative; display:inline-block; width:{5 * cell}px; height:{5 * cell}px;">{tiles}</span>'


def shift() -> str:
    """The sneak key."""
    return ('<span style="font:700 18px Liberation Sans; border:2px solid #16202A; border-radius:5px; padding:2px 10px;'
            ' background:#fff; color:#16202A;">⇧</span>')


def tag(x: float, y: float, tx: float, ty: float, body: str) -> str:
    """A leader from a spot on the section to a dark label."""
    return (f'<svg class="abs" style="left:0; top:0; overflow:visible; z-index:8;" width="1" height="1"><line x1="{x:.0f}" y1="{y:.0f}" '
            f'x2="{tx:.0f}" y2="{ty:.0f}" stroke="#BFEDE6" stroke-width="2"/><circle cx="{x:.0f}" cy="{y:.0f}" r="5" fill="#BFEDE6" '
            f'stroke="#0A0E14" stroke-width="2"/></svg>'
            f'<div class="plate" style="left:{tx:.0f}px; top:{ty:.0f}px; transform:translate(-50%,-50%); padding:4px 10px;">{body}</div>')


def build_html() -> str:
    import poses_fabricators as pf
    t = THEME
    splash_uri, (sw, sh) = gk.render("fab_splash")
    sec_uri, (cw, ch) = gk.render("fab_section")
    I = {k: gk.item(k) for k in ("emerald", "compass_16", "filled_map", "enchanted_book", "totem_of_undying", "golden_apple",
                                 "netherite_upgrade_smithing_template", "music_disc_13", "diamond", "echo_shard")}
    B = {k: jar(f"block/{k}") for k in ("crying_obsidian", "spawner", "redstone_block", "beacon",
                                        "lodestone_top", "redstone_lamp", "grass_block_top", "chiseled_deepslate", "twisting_vines",
                                        "jukebox_top")}
    E = {"fatigue": jar("mob_effect/mining_fatigue", None), "slowness": jar("mob_effect/slowness", None),
         "levitation": jar("mob_effect/levitation", None)}
    zombie = jar("entity/zombie/zombie", (8, 8, 16, 16))
    steve = jar("entity/player/wide/steve", (8, 8, 16, 16))
    warden = jar("entity/warden/warden", (10, 42, 26, 58))
    chest = jar("entity/chest/normal", (14, 14, 28, 28))
    heart = gem(jewel((74, 66, 23)))
    shred, warding = tex(TA / "relic_map_shred_4.png"), tex(TA / "totem_of_warding.png")
    harm = gem(jewel((90, 108, 129)))
    p = {k: book.page(k) for k in ("beacons_mining", "relic_vaults", "camps", "totems")}

    # splash: the render covers the page, centred
    k = max(918 / sw, 1172 / sh)
    ox, oy = (918 - sw * k) / 2, (1172 - sh * k) / 2

    step = lambda pic, label: col(pic, num(label, 18), gap=6)  # noqa: E731
    arrow = gk.arrow(SCULK, 26)
    cycle = row(
        step(row(sprite(jar("item/clock_00"), 30)), "~60 s"), arrow,
        step(row(sprite(B["crying_obsidian"], 26), sprite(zombie, 26, "transform:rotate(180deg);")), "7 ↓"), arrow,
        step(lamp_ring(5, 11), "8 × 2 s"), arrow,
        step(sprite(E["levitation"], 34), "1 s"), arrow,
        step(row(num("↑", 30), sprite(B["grass_block_top"], 26)), "≥16 ↑  ≤96 ↔"), arrow,
        step(sprite(zombie, 30), "2 s"), gap=10)

    left = f"""
    <img class="abs" src="{splash_uri}" style="left:{ox:.0f}px; top:{oy:.0f}px; width:{sw * k:.0f}px; z-index:1;" />
    <div class="abs" style="left:0; top:0; width:918px; height:330px; z-index:2;
         background:linear-gradient(to bottom, rgba(6,9,13,.92), rgba(6,9,13,.7) 55%, transparent);"></div>
    <div class="splash" style="left:54px; top:54px;">ANCIENT<br/>FABRICATOR</div>
    <div class="abs" style="left:58px; top:262px; z-index:7;">
      {gk.cipher(["A GROWTH IN THE ROOF DRIPS LIMP MONSTERS", "A PAD SENDS THEM UP TO THE [SURFACE]"], LIGHT)}</div>

    <div class="plate" style="left:618px; top:58px; width:256px; padding:10px 14px;">
      {row(sprite(E["fatigue"], 30), sprite(E["slowness"], 30), num("↔ 90", 22), gap=10)}
      <div style="margin-top:4px;">{gk.cipher(["FROM ITS [BEACON]"], LIGHT)}</div>
      <div style="margin-top:6px;">{row(sprite(I["emerald"], 26), num("20", 18), num("+", 18), sprite(I["compass_16"], 26),
                                         gk.arrow(SCULK, 24), sprite(I["filled_map"], 32), page_tab(p["camps"], "#EAF6F8"), gap=5)}</div>
    </div>

    <div class="abs" style="left:650px; top:540px; z-index:7;">{gk.cipher(["IT WATCHES THE PAD"], LIGHT)}</div>

    <div class="plate" style="left:40px; top:1000px; width:838px; height:136px; padding:10px 16px;">
      <div style="display:flex; justify-content:space-between; align-items:center;">{gk.cipher(["ONE EVERY MINUTE OR SO"], LIGHT)}
        {num("≈ 77 s", 22)}</div>
      <div style="margin-top:8px;">{cycle}</div>
    </div>
    """

    # section: crop box in render pixels, placed at (SX, SY) at scale kk
    cx0, cy0, cx1, cy1 = 0, 40, 1720, 1640
    SX, SY, SW = 30, 22, 858
    kk = SW / (cx1 - cx0)
    trim = pf.CAMERAS["fab_section"]["size"]
    rx, ry = cw / trim[0], ch / trim[1]  # the tunic render is the uncropped raw size

    def at(pt):
        x, y = pf.project("fab_section", pt)
        return SX + (x * rx - cx0) * kk, SY + (y * ry - cy0) * kk
    _, meta = pf.design()
    sec_h = (cy1 - cy0) * kk
    tags = ""
    for pt, (dx, dy), body in (
            (meta["spawner"], (-250, -40), row(sprite(B["spawner"], 26), gk.cipher(["BREAK IT AND IT [STOPS]"], LIGHT), gap=6)),
            (meta["intake"], (210, 30), row(sprite(B["twisting_vines"], 22), gk.cipher(["VINES CLIMB TO A ROOM"], LIGHT), gap=6)),
            (meta["tell"], (-300, 120), row(sprite(B["chiseled_deepslate"], 22), gk.cipher(["ONE TILE IS WRONG"], LIGHT), gap=6)),
            (meta["rejects"][0], (150, 110), gk.cipher(["THE REJECTS"], LIGHT)),
            (meta["pad"], (140, -150), row(sprite(steve, 22), num("↑", 22), gk.cipher(["RIDE IT UP"], LIGHT), gap=6)),
            (meta["jukebox"], (-60, -160), row(sprite(I["music_disc_13"], 24), gk.cipher(["ALWAYS PLAYING"], LIGHT), gap=6)),
            ((23, 5, 0), (-40, 120), row(sprite(chest, 22), num("×3", 18), gap=6)),
            (meta["buried"][0], (60, 120), gk.cipher(["BURIED TO THE LID"], LIGHT))):
        x, y = at(pt)
        tags += tag(x, y, x + dx, y + dy, body)

    take = f'''
      <div class="abs" style="left:18px; top:54px;">{row(sprite(B["redstone_block"], 30), gk.arrow("#1E6A72", 26), sprite(B["lodestone_top"], 34),
                                                          gk.arrow("#1E6A72", 26), lamp_ring(0, 9), gap=6)}</div>
      <div class="abs" style="left:18px; top:112px;">{gk.cipher(["POWER THE [LODESTONE]", "IT STOPS SENDING"], DEEP)}</div>
      <div class="abs" style="left:18px; top:186px;">{row(*(sprite(zombie, 22, "transform:rotate(180deg);") for _ in range(4)), num("×12", 22, "#16202A"), gap=3)}</div>
      <div class="abs" style="left:18px; top:222px;">{gk.cipher(["THEY PILE UP LIMP"], DUSK)}</div>
      <div class="abs" style="left:18px; top:262px;">{row(sprite(warding, 30), sprite(zombie, 22), cross(24), page_tab(p["totems"]), gap=6)}</div>
    '''
    ward = f'''
      <div class="abs" style="left:18px; top:54px;">{row(sprite(warden, 40), shift(), gap=10)}</div>
      <div class="abs" style="left:18px; top:106px;">{row(sprite(B["spawner"], 26), num("6", 20, "#16202A"), sprite(B["beacon"], 26),
                                                           num("5 · 4", 20, "#16202A"), gap=6)}</div>
      <div class="abs" style="left:18px; top:146px;">{gk.cipher(["NEAR THE MACHINE", "SNEAK OR IT WAKES"], DEEP)}</div>
      <div class="abs" style="left:18px; top:220px;">{gk.cipher(["IT NEVER DIGS AWAY", "IT GOES BACK TO", "ITS [WINDOW]"], DUSK)}</div>
    '''
    spoils = f'''
      <div class="abs" style="left:16px; top:56px;">{row(sprite(chest, 30), num("×3", 20, "#16202A"), gk.arrow("#1E6A72", 22),
          sprite(I["enchanted_book"], 30), sprite(I["diamond"], 30), '<span style="display:inline-flex; width:28px; height:28px; border:2px dashed #16202A; border-radius:4px; align-items:center; justify-content:center; font:900 16px Liberation Sans; color:#16202A;">?</span>', '<span style="display:inline-flex; width:28px; height:28px; border:2px dashed #16202A; border-radius:4px; align-items:center; justify-content:center; font:900 16px Liberation Sans; color:#16202A;">?</span>', gap=7)}</div>
      <div class="abs" style="left:16px; top:116px;">{row(sprite(harm, 30), num("?", 22, "#16202A"), sprite(shred, 30),
          num("?", 22, "#16202A"), page_tab(p["relic_vaults"]), gap=8)}</div>
      <div class="abs" style="left:16px; top:178px;">{row(sprite(B["beacon"], 30), gk.arrow("#1E6A72", 22), sprite(heart, 32),
          page_tab(p["beacons_mining"]), gap=6)}</div>
      <div class="abs" style="left:16px; top:228px;">{gk.cipher(["ITS [HEART] WORKS IN", "ANY BEACON"], DEEP)}</div>
    '''
    right = f"""
    <div class="abs" style="left:{SX}px; top:{SY}px; width:{SW}px; height:{sec_h:.0f}px; overflow:hidden; z-index:2;">
      <img src="{sec_uri}" style="position:absolute; left:{-cx0 * kk * rx:.0f}px; top:{-cy0 * kk:.0f}px; width:{cw * kk / rx:.0f}px;" /></div>
    {tags}
    <div class="abs" style="left:44px; top:40px; z-index:7;">{gk.cipher(["THE [FABRICATOR]", "CUT OPEN"], LIGHT)}</div>
    {gk.card(40, 818, 268, 308, "TAKE IT OVER", sprite(B["lodestone_top"], 22), body=take)}
    {gk.card(322, 818, 262, 308, "THE WARDEN", sprite(warden, 22), alt=True, body=ward)}
    {gk.card(598, 818, 280, 308, "SPOILS", sprite(chest, 22), body=spoils)}
    """
    html = gk.spread("Ancient Fabricators", t, PAGES, left, right, NOTES)
    return html.replace("</head>", font_css() + "</head>", 1)


def render_fabricators_poster(out_png: Path = REPO / "build/posters/fabricators_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_fabricators_poster()
